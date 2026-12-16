package dev.casteels.site;

import com.sun.net.httpserver.HttpServer;
import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import jakarta.inject.Inject;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static dev.casteels.site.ScriptRunner.write;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The scripts that ask the live site something, against a local server that stands in for it: waiting until it serves
 * the new build (scripts/verify-live.sh, UC-007 step 7, A8) and finding the posts that came due
 * (scripts/publish/DuePages.java, UC-007 A7).
 */
public class LiveSiteSteps {

    @Inject
    ScriptRun run;

    private HttpServer server;
    private Path out;
    private Path live;
    private Path repository;
    private String liveSitemap;
    private int sitemapStatus = 200;

    @After
    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private String serverUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    // ------------------------------------------------------------------ waiting for the live site

    @Given("a live site that serves the same files as the build")
    public void liveSite() throws Exception {
        out = run.folder("build");
        live = run.folder("live");
        for (Path site : List.of(out, live)) {
            write(site.resolve("index.html"), "home");
            write(site.resolve("posts/een/index.html"), "een");
            write(site.resolve("robots.txt"), "User-agent: *\n");
            write(site.resolve("sitemap.xml"), "<urlset><url><loc>https://casteels.dev/</loc></url>"
                    + "<url><loc>https://casteels.dev/posts/een/</loc></url></urlset>");
        }
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            Path file = live.resolve(path.substring(1) + (path.endsWith("/") ? "index.html" : ""));
            byte[] body = Files.exists(file) ? Files.readAllBytes(file) : "not found".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(Files.exists(file) ? 200 : 404, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    @Given("the build has a new version of {string}")
    public void newVersion(String path) throws Exception {
        write(out.resolve(path.substring(1) + "index.html"), "een, nieuw");
    }

    @When("the publication waits for the live site")
    public void waitForLive() throws Exception {
        run.ran(ScriptRunner.run(Path.of("."), Map.of("OUTPUT_DIR", out.toString(), "BASE_URL", serverUrl(),
                "TIMEOUT_SECONDS", "2", "INTERVAL_SECONDS", "1"),
                List.of("bash", ScriptRunner.SCRIPTS.resolve("verify-live.sh").toString())));
    }

    // ------------------------------------------------------------------ posts that came due

    @Given("the main line has a post that is live, a post dated today, a post dated tomorrow and a draft dated yesterday")
    public void mainLine() throws Exception {
        repository = run.folder("due");
        LocalDate today = LocalDate.now(SiteSupport.BRUSSELS);
        post("live", "202601-live", today.minusDays(10), false);
        post("vandaag", "202601-vandaag", today, false);
        post("morgen", "202601-morgen", today.plusDays(1), false);
        post("concept", "202601-concept", today.minusDays(1), true);
        liveSitemap = "<urlset><url><loc>https://casteels.dev/posts/202601-live/</loc></url></urlset>";
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/sitemap.xml", exchange -> {
            byte[] body = liveSitemap.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(sitemapStatus, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    private void post(String folder, String slug, LocalDate date, boolean draft) throws Exception {
        write(repository.resolve("site/content/posts/" + folder + "/index.adoc"),
                "---\ntitle: x\nslug: \"" + slug + "\"\ndate: " + date + "\ndraft: " + draft + "\n---\n");
    }

    @Given("the live sitemap answers with status {int}")
    public void sitemapStatus(int status) {
        sitemapStatus = status;
    }

    @When("the Release Scheduler looks for posts that came due")
    public void due() throws Exception {
        run.needs("jbang");
        run.ran(ScriptRunner.run(repository, Map.of(), List.of("jbang",
                ScriptRunner.SCRIPTS.resolve("publish/DuePages.java").toString(), serverUrl() + "/sitemap.xml")));
    }

    @Then("only {string} is due")
    public void onlyDue(String address) {
        assertThat(run.result().out().strip()).isEqualTo(address);
    }

    @Then("no post is due")
    public void noneDue() {
        assertThat(run.result().out()).isEmpty();
    }
}
