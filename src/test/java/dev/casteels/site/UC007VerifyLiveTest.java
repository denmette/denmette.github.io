package dev.casteels.site;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static dev.casteels.site.ScriptRunner.write;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * UC-007 step 7 and A8: waiting until the live site serves the new build (scripts/verify-live.sh). A local server
 * stands in for the live site.
 */
@Tag("UC-007")
@DisplayName("UC-007 Publish Post: waiting for the live site")
class UC007VerifyLiveTest {

    @TempDir
    Path out;

    @TempDir
    Path live;

    private HttpServer server;

    @BeforeEach
    void liveSiteAndBuild() throws Exception {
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

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private ScriptRunner.Result verify() throws Exception {
        return ScriptRunner.run(Path.of("."), Map.of("OUTPUT_DIR", out.toString(),
                "BASE_URL", "http://127.0.0.1:" + server.getAddress().getPort(),
                "TIMEOUT_SECONDS", "2", "INTERVAL_SECONDS", "1"),
                List.of("bash", ScriptRunner.SCRIPTS.resolve("verify-live.sh").toString()));
    }

    @Test
    @DisplayName("Step 7: when every page, the sitemap and the files at the root match the build, the live site serves it")
    void liveServesTheBuild() throws Exception {
        ScriptRunner.Result result = verify();
        assertThat(result.out()).contains("serves this build: 4 addresses match");
        assertThat(result.exitCode()).isZero();
    }

    @Test
    @DisplayName("A8: a page that still differs after the wait is named, and the publication stops before telling anyone")
    void liveStillDiffers() throws Exception {
        write(out.resolve("posts/een/index.html"), "een, nieuw");
        ScriptRunner.Result result = verify();
        assertThat(result.out()).contains("/posts/een/ (still the previous version)");
        assertThat(result.exitCode()).isEqualTo(1);
    }
}
