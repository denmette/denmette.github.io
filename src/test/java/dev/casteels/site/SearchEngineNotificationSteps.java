package dev.casteels.site;

import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import jakarta.inject.Inject;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static dev.casteels.site.ScriptRunner.write;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Telling the Search Engine what changed (scripts/submit-indexnow.sh, UC-007 step 8), run with bash in a git
 * repository of its own. A stand-in for curl records the request it would send, so nothing goes over the network.
 */
public class SearchEngineNotificationSteps {

    private static final String CURL = """
            #!/bin/bash
            while [ $# -gt 0 ]; do
              case "$1" in -o) out="$2"; shift;; -d) body="$2"; shift;; http*) url="$1";; esac
              shift
            done
            case "$url" in */sitemap.xml) cat "$LIVE_SITEMAP"; exit 0;; esac
            [ "$ANSWER" = none ] && exit 7
            printf '%s\\n' "$body" >> "$REQUESTS"
            echo '{}' > "$out"
            printf "${ANSWER:-200}"
            """;

    @Inject
    ScriptRun run;

    private Path repository;
    private String post;
    private String before;
    private Path requests;
    private Path state;
    private Path curl;
    private Path summary;
    private final Map<String, String> env = new HashMap<>();

    private ScriptRunner.Result git(String... args) throws Exception {
        List<String> command = new ArrayList<>(List.of("git"));
        command.addAll(List.of(args));
        ScriptRunner.Result result = ScriptRunner.run(repository, Map.of(), command);
        assertThat(result.exitCode()).as("git %s: %s", String.join(" ", args), result.err()).isZero();
        return result;
    }

    @Given("a repository with one commit of the post {string} with the slug {string}")
    public void repository(String post, String slug) throws Exception {
        for (String tool : List.of("git", "jq", "python3")) {
            run.needs(tool);
        }
        this.post = post;
        repository = run.folder("indexnow");
        Path outside = run.folder("indexnow-outside");
        git("init", "-q");
        git("config", "user.email", "test@example.org");
        git("config", "user.name", "Test");
        // Temporary fixture commits must not depend on a personal signing agent.
        git("config", "commit.gpgsign", "false");
        write(repository.resolve(post), "---\ntitle: a\nslug: \"" + slug + "\"\n---\n");
        write(repository.resolve("site/templates/layout.html"), "layout 1");
        git("add", ".");
        git("commit", "-q", "-m", "first");
        before = git("rev-parse", "HEAD").out().strip();
        requests = outside.resolve("requests.txt");
        state = outside.resolve("state.json");
        curl = outside.resolve("curl.sh");
        Files.writeString(curl, CURL);
        curl.toFile().setExecutable(true);
        write(repository.resolve("out/posts/" + slug + "/index.html"), "x");
    }

    private static String sitemap(DataTable table) {
        StringBuilder xml = new StringBuilder("<urlset>");
        for (Map<String, String> row : table.asMaps()) {
            xml.append("<url><loc>https://casteels.dev").append(row.get("address")).append("</loc>");
            if (row.get("lastmod") != null) {
                xml.append("<lastmod>").append(row.get("lastmod")).append("</lastmod>");
            }
            xml.append("</url>");
        }
        return xml.append("</urlset>").toString();
    }

    @Given("the live sitemap lists:")
    public void liveSitemap(DataTable table) throws Exception {
        Path previous = repository.resolve("live-sitemap.xml");
        write(previous, sitemap(table));
        env.put("PREVIOUS_SITEMAP", previous.toString());
    }

    @Given("the sitemap of the build lists:")
    public void buildSitemap(DataTable table) throws Exception {
        write(repository.resolve("out/sitemap.xml"), sitemap(table));
    }

    @Given("the build answers {string} with the redirect of an alias")
    public void aliasRedirect(String address) throws Exception {
        write(repository.resolve("out" + address + "index.html"),
                "<meta http-equiv=\"refresh\" content=\"0; url=/posts/a/\">");
    }

    @Given("{string} was told to the Search Engine a minute ago")
    public void toldRecently(String address) throws Exception {
        long now = System.currentTimeMillis() / 1000;
        Files.writeString(state, "{\"" + address + "\": " + (now - 60) + "}");
    }

    @Given("the Author asks to notify every page")
    public void notifyEveryPage() {
        env.put("INDEXNOW_FULL", "true");
        env.put("LIVE_SITEMAP", env.get("PREVIOUS_SITEMAP"));
    }

    @Given("IndexNow answers with status {int}")
    public void answer(int status) {
        env.put("ANSWER", String.valueOf(status));
    }

    @Given("IndexNow does not answer")
    public void noAnswer() {
        env.put("ANSWER", "none");
    }

    @Given("a new commit changes the title of the post and the layout")
    public void changeTitleAndLayout() throws Exception {
        String text = Files.readString(repository.resolve(post));
        write(repository.resolve(post), text.replace("title: a\n", "title: a2\n"));
        write(repository.resolve("site/templates/layout.html"), "layout 2");
        git("add", ".");
        git("commit", "-q", "-m", "change");
    }

    @Given("a new commit changes the text of the AsciiDoc post")
    public void changeText() throws Exception {
        Path file = repository.resolve(post);
        Files.writeString(file, Files.readString(file) + "Updated prose.\n");
        git("add", ".");
        git("commit", "-qm", "edit AsciiDoc");
    }

    @Given("the previous commit had the content outside site\\/, and a new commit moves it to {string}")
    public void moveSources(String target) throws Exception {
        git("mv", target, "content");
        git("commit", "-q", "-m", "Legacy location");
        before = git("rev-parse", "HEAD").out().strip();
        git("mv", "content", target);
        git("commit", "-q", "-m", "Move site sources");
    }

    private void notifySearchEngine() throws Exception {
        Map<String, String> all = new HashMap<>(Map.of("BEFORE_SHA", before, "OUTPUT_DIR", "out",
                "CURL_BIN", curl.toString(), "REQUESTS", requests.toString(), "STATE_FILE", state.toString()));
        all.putAll(env);
        run.ran(ScriptRunner.run(repository, all,
                List.of("bash", ScriptRunner.SCRIPTS.resolve("submit-indexnow.sh").toString())));
    }

    @When("the Search Engine is told what changed")
    public void tell() throws Exception {
        assertThat(env).as("a live sitemap").containsKey("PREVIOUS_SITEMAP");
        notifySearchEngine();
    }

    @When("the Search Engine is told what changed since the previous commit")
    public void tellFromGit() throws Exception {
        notifySearchEngine();
    }

    @When("the Search Engine is told what changed, with a summary of the publication")
    public void tellWithSummary() throws Exception {
        summary = repository.resolve("summary.md");
        env.put("GITHUB_STEP_SUMMARY", summary.toString());
        tell();
    }

    @When("a review previews what the Search Engine would be told")
    public void dryRun() throws Exception {
        env.put("DRY_RUN", "true");
        tellWithSummary();
    }

    private String sent() throws IOException {
        return Files.exists(requests) ? Files.readString(requests) : "";
    }

    @Then("the Search Engine is told {string}")
    public void told(String address) throws Exception {
        assertThat(sent()).contains(address);
    }

    @Then("the Search Engine is not told {string}")
    public void notTold(String address) throws Exception {
        // An address is sent between quotes, so "https://casteels.dev/" does not match the start of another address.
        assertThat(sent()).doesNotContain(address.startsWith("https://") ? "\"" + address + "\"" : address);
    }

    @Then("the Search Engine is told nothing")
    public void toldNothing() throws Exception {
        assertThat(sent()).isEmpty();
    }

    @Then("the notification names the key {string} and the host {string}")
    public void keyAndHost(String key, String host) throws Exception {
        assertThat(sent()).contains("\"key\": \"" + key + "\"").contains("\"host\": \"" + host + "\"");
    }

    @Then("the summary of the publication has the line {string}")
    public void summaryLine(String line) throws Exception {
        assertThat(Files.readString(summary)).contains(line);
    }

    @Then("nothing is recorded as told")
    public void nothingRecorded() {
        assertThat(Files.exists(state)).isFalse();
    }

    @Then("{string} is not recorded as told")
    public void notRecorded(String address) throws Exception {
        assertThat(Files.exists(state) ? Files.readString(state) : "{}").doesNotContain(address);
    }
}
