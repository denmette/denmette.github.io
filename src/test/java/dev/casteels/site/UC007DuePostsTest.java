package dev.casteels.site;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;

import static dev.casteels.site.ScriptRunner.write;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * UC-007 A7: the posts whose date came but that the live site does not show yet (scripts/publish/DuePages.java). A
 * local server stands in for the live sitemap.
 */
@Tag("UC-007")
@DisplayName("UC-007 Publish Post: posts that came due")
class UC007DuePostsTest {

    @TempDir
    Path site;

    private HttpServer server;
    private String liveSitemap;
    private int status = 200;

    @BeforeAll
    static void needsJbang() {
        assertThat(ScriptRunner.available("jbang", "--version"))
                .as("JBang is required for validation; see README.md").isTrue();
    }

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/sitemap.xml", exchange -> {
            byte[] body = liveSitemap.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        liveSitemap = "<urlset><url><loc>https://casteels.dev/posts/202601-live/</loc></url></urlset>";
        LocalDate today = LocalDate.now(SiteSupport.BRUSSELS);
        post("live", "202601-live", today.minusDays(10), false);
        post("vandaag", "202601-vandaag", today, false);
        post("morgen", "202601-morgen", today.plusDays(1), false);
        post("concept", "202601-concept", today.minusDays(1), true);
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private void post(String folder, String slug, LocalDate date, boolean draft) throws Exception {
        write(site.resolve("site/content/posts/" + folder + "/index.md"),
                "---\ntitle: x\nslug: \"" + slug + "\"\ndate: " + date + "\ndraft: " + draft + "\n---\n");
    }

    private ScriptRunner.Result due() throws Exception {
        return ScriptRunner.run(site, java.util.Map.of(), java.util.List.of("jbang",
                ScriptRunner.SCRIPTS.resolve("publish/DuePages.java").toString(),
                "http://127.0.0.1:" + server.getAddress().getPort() + "/sitemap.xml"));
    }

    @Test
    @DisplayName("AsciiDoc posts obey the same draft, future and already-live publication rules")
    void asciidocDuePosts() throws Exception {
        try (var files = java.nio.file.Files.walk(site)) {
            for (Path file : files.filter(p -> p.getFileName().toString().equals("index.md")).toList()) {
                java.nio.file.Files.move(file, file.resolveSibling("index.adoc"));
            }
        }
        duePosts();
    }

    @Test
    @DisplayName("A7: a post dated today that is not live is due; a live post, a future post and a draft are not")
    void duePosts() throws Exception {
        ScriptRunner.Result result = due();
        assertThat(result.exitCode()).as(result.err()).isZero();
        assertThat(result.out().strip()).isEqualTo("https://casteels.dev/posts/202601-vandaag/");
    }

    @Test
    @DisplayName("A7: when the live sitemap cannot be read, nothing is decided and the run fails")
    void liveSitemapNotRead() throws Exception {
        status = 503;
        ScriptRunner.Result result = due();
        assertThat(result.exitCode()).isEqualTo(1);
        assertThat(result.out()).isEmpty();
        assertThat(result.err()).contains("not deciding what is due");
    }
}
