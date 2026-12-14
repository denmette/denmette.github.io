package dev.casteels.site;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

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
 * UC-007 step 8: telling the Search Engine what changed (scripts/submit-indexnow.sh), run with bash in a fixture git
 * repository. A stand-in for curl records the request it would send, so nothing goes over the network.
 */
@Tag("UC-007")
@DisplayName("UC-007 Publish Post: the notification of the Search Engine")
class UC007SearchEngineNotificationTest {

    private static final String POST = "site/content/posts/2026-01-02-artikel/index.md";

    @TempDir
    Path repository;

    private String before;
    private Path requests;
    private Path state;
    private Path curl;

    @BeforeAll
    static void needsTools() {
        for (String tool : List.of("git", "jq", "python3")) {
            assertThat(ScriptRunner.available(tool, "--version"))
                    .as("%s is required for validation; see README.md", tool).isTrue();
        }
    }

    @BeforeEach
    void repositoryWithOneCommit() throws Exception {
        git("init", "-q");
        git("config", "user.email", "test@example.org");
        git("config", "user.name", "Test");
        // Temporary fixture commits must not depend on a personal signing agent.
        git("config", "commit.gpgsign", "false");
        write(repository.resolve(POST), "---\ntitle: a\nslug: \"202601-artikel\"\n---\n");
        write(repository.resolve("site/templates/layout.html"), "layout 1");
        git("add", ".");
        git("commit", "-q", "-m", "first");
        before = git("rev-parse", "HEAD").out().strip();

        Path outside = repository.getParent();
        String name = repository.getFileName().toString();
        requests = outside.resolve(name + "-requests.txt");
        state = outside.resolve(name + "-state.json");
        curl = outside.resolve(name + "-curl.sh");
        Files.writeString(curl, """
                #!/bin/bash
                while [ $# -gt 0 ]; do
                  case "$1" in -o) out="$2"; shift;; -d) body="$2"; shift;; http*) url="$1";; esac
                  shift
                done
                case "$url" in */sitemap.xml) cat "$LIVE_SITEMAP"; exit 0;; esac
                printf '%s\\n' "$body" >> "$REQUESTS"
                echo '{}' > "$out"
                printf "${ANSWER:-200}"
                """);
        curl.toFile().setExecutable(true);
        write(repository.resolve("out/posts/202601-artikel/index.html"), "x");
    }

    private ScriptRunner.Result git(String... args) throws Exception {
        List<String> command = new ArrayList<>(List.of("git"));
        command.addAll(List.of(args));
        ScriptRunner.Result result = ScriptRunner.run(repository, Map.of(), command);
        assertThat(result.exitCode()).as("git %s: %s", String.join(" ", List.of(args)), result.err()).isZero();
        return result;
    }

    private ScriptRunner.Result notify(Map<String, String> extra) throws Exception {
        Map<String, String> env = new HashMap<>(Map.of("BEFORE_SHA", before, "OUTPUT_DIR", "out",
                "CURL_BIN", curl.toString(), "REQUESTS", requests.toString(), "STATE_FILE", state.toString()));
        env.putAll(extra);
        return ScriptRunner.run(repository, env,
                List.of("bash", ScriptRunner.SCRIPTS.resolve("submit-indexnow.sh").toString()));
    }

    private String sent() throws IOException {
        return Files.exists(requests) ? Files.readString(requests) : "";
    }

    private static String sitemap(String... entries) {
        StringBuilder xml = new StringBuilder("<urlset>");
        for (int i = 0; i < entries.length; i += 2) {
            xml.append("<url><loc>https://casteels.dev").append(entries[i]).append("</loc>");
            if (entries[i + 1] != null) {
                xml.append("<lastmod>").append(entries[i + 1]).append("</lastmod>");
            }
            xml.append("</url>");
        }
        return xml.append("</urlset>").toString();
    }

    /** Runs the script with a live sitemap and the build's sitemap. */
    private ScriptRunner.Result compare(String live, String build, Map<String, String> extra) throws Exception {
        Path previous = repository.resolve("live-sitemap.xml");
        write(previous, live);
        write(repository.resolve("out/sitemap.xml"), build);
        Map<String, String> env = new HashMap<>(extra);
        env.put("PREVIOUS_SITEMAP", previous.toString());
        return notify(env);
    }

    @Test
    @DisplayName("The Git fallback notifies a changed AsciiDoc post at its front matter slug")
    void asciidocGitFallback() throws Exception {
        Path markdown = repository.resolve(POST);
        Path asciidoc = markdown.resolveSibling("index.adoc");
        Files.move(markdown, asciidoc);
        git("add", ".");
        git("commit", "-qm", "convert to AsciiDoc");
        before = git("rev-parse", "HEAD").out().strip();
        Files.writeString(asciidoc, Files.readString(asciidoc) + "Updated prose.\n");
        git("add", ".");
        git("commit", "-qm", "edit AsciiDoc");
        ScriptRunner.Result result = notify(Map.of());
        assertThat(result.exitCode()).as(result.out() + result.err()).isZero();
        assertThat(sent()).contains("https://casteels.dev/posts/202601-artikel/");
    }

    @Test
    @DisplayName("Step 8, BR-007: a page whose last change date moved, and a new page, are told; an unchanged one not")
    void changedAndNewPages() throws Exception {
        ScriptRunner.Result result = compare(
                sitemap("/", "2026-01-01T00:00:00+01:00", "/posts/a/", "2026-01-01T00:00:00+01:00"),
                sitemap("/", "2026-01-01T00:00:00+01:00", "/posts/a/", "2026-02-01T00:00:00+01:00",
                        "/posts/b/", "2026-02-02T00:00:00+01:00"), Map.of());
        assertThat(result.exitCode()).as(result.out()).isZero();
        assertThat(sent()).contains("https://casteels.dev/posts/a/").contains("https://casteels.dev/posts/b/")
                .doesNotContain("\"https://casteels.dev/\"");
        assertThat(sent()).contains("\"key\": \"a9396471fd0ec31f789c1992bb07f313\"").contains("\"host\": \"casteels.dev\"");
    }

    @Test
    @DisplayName("A5: the same day written in another time zone, as Hugo wrote it, is no change")
    void sameDayInAnotherZoneIsNoChange() throws Exception {
        ScriptRunner.Result result = compare(
                sitemap("/posts/a/", "2025-01-29T00:00:00&#43;00:00", "/over-mij/", null),
                sitemap("/posts/a/", "2025-01-29T00:00:00+01:00", "/over-mij/", "2026-08-06T10:00:00+02:00"), Map.of());
        assertThat(result.exitCode()).as(result.out()).isZero();
        assertThat(sent()).isEmpty();
        assertThat(result.out()).contains("nothing to submit");
    }

    @Test
    @DisplayName("Step 8: the summary of the publication names every address, with why it was told or left out")
    void summaryNamesEveryAddress() throws Exception {
        Path summary = repository.resolve("summary.md");
        ScriptRunner.Result result = compare(
                sitemap("/", "2026-01-01T00:00:00+01:00", "/posts/a/", "2026-01-01T00:00:00+01:00"),
                sitemap("/", "2026-01-01T00:00:00+01:00", "/posts/a/", "2026-02-01T00:00:00+01:00"),
                Map.of("GITHUB_STEP_SUMMARY", summary.toString()));
        assertThat(result.exitCode()).as(result.out()).isZero();
        assertThat(Files.readString(summary))
                .contains("| https://casteels.dev/posts/a/ | changed for its readers: lastmod 2026-01-01 -> 2026-02-01 |")
                .contains("| https://casteels.dev/ | unchanged: lastmod 2026-01-01 |");
    }

    @Test
    @DisplayName("Step 8: a dry run, as every review shows, reports what it would tell and sends nothing")
    void dryRunSendsNothing() throws Exception {
        Path summary = repository.resolve("summary.md");
        ScriptRunner.Result result = compare(sitemap("/posts/a/", "2026-01-01"), sitemap("/posts/a/", "2026-02-01"),
                Map.of("DRY_RUN", "true", "GITHUB_STEP_SUMMARY", summary.toString()));
        assertThat(result.exitCode()).as(result.out()).isZero();
        assertThat(sent()).isEmpty();
        assertThat(Files.exists(state)).isFalse();
        assertThat(Files.readString(summary)).contains("dry run: nothing sent").contains("Would submit 1 address(es).");
    }

    @Test
    @DisplayName("A11, BR-008: a page told less than five minutes ago is left out, the others are still told")
    void recentlyToldPageIsLeftOut() throws Exception {
        long now = System.currentTimeMillis() / 1000;
        Files.writeString(state, "{\"https://casteels.dev/posts/a/\": " + (now - 60) + "}");
        ScriptRunner.Result result = compare(
                sitemap("/posts/a/", "2026-01-01", "/posts/b/", "2026-01-01"),
                sitemap("/posts/a/", "2026-02-01", "/posts/b/", "2026-02-01"), Map.of());
        assertThat(result.exitCode()).as(result.out()).isZero();
        assertThat(sent()).contains("https://casteels.dev/posts/b/").doesNotContain("https://casteels.dev/posts/a/");
    }

    @Test
    @DisplayName("Step 8: without the live sitemap, a changed post is told at the address of its slug; a layout change tells nothing")
    void withoutLiveSitemapTheSlugCounts() throws Exception {
        write(repository.resolve(POST), "---\ntitle: a2\nslug: \"202601-artikel\"\n---\n");
        write(repository.resolve("site/templates/layout.html"), "layout 2");
        git("add", ".");
        git("commit", "-q", "-m", "change");
        ScriptRunner.Result result = notify(Map.of());
        assertThat(result.exitCode()).as(result.out()).isZero();
        assertThat(sent()).contains("https://casteels.dev/posts/202601-artikel/").doesNotContain("2026-01-02-artikel");
    }

    @Test
    void pureSiteDirectoryMoveDoesNotNotify() throws Exception {
        git("mv", "site/content", "content");
        git("commit", "-q", "-m", "Legacy location");
        before = git("rev-parse", "HEAD").out().strip();
        git("mv", "content", "site/content");
        git("commit", "-q", "-m", "Move site sources");

        ScriptRunner.Result result = notify(Map.of());
        assertThat(result.exitCode()).as(result.err()).isZero();
        assertThat(sent()).isEmpty();
        assertThat(result.out()).contains("No changes under site/content/");
    }

    @Test
    @DisplayName("Step 8: when IndexNow refuses, the publication reports it and records nothing")
    void refusedSubmission() throws Exception {
        ScriptRunner.Result result = compare(sitemap("/posts/a/", "2026-01-01"), sitemap("/posts/a/", "2026-02-01"),
                Map.of("ANSWER", "403"));
        assertThat(result.exitCode()).isEqualTo(1);
        assertThat(result.out()).contains("IndexNow response code: 403");
        assertThat(Files.exists(state) ? Files.readString(state) : "{}").doesNotContain("posts/a");
    }
}
