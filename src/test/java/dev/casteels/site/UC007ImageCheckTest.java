package dev.casteels.site;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static dev.casteels.site.ScriptRunner.write;
import static org.assertj.core.api.Assertions.assertThat;

/** UC-007 step 4 and A2: the image check of the built site (scripts/verify-image-output.sh), on small builds. */
@Tag("UC-007")
@DisplayName("UC-007 Publish Post: the image check")
class UC007ImageCheckTest {

    @TempDir
    Path out;

    @BeforeEach
    void builtSite() throws Exception {
        write(out.resolve("index.html"), "<meta property=\"og:image\" content=\"https://casteels.dev/maarten.png\">");
        write(out.resolve("posts/index.html"), "x");
        write(out.resolve("tags/index.html"), "x");
        write(out.resolve("posts/een/index.html"),
                "<img src=\"/posts/een/cover.webp\" srcset=\"/posts/een/cover-320w.webp 320w, /posts/een/cover.webp 600w\">");
        write(out.resolve("posts/een/cover.webp"), "x");
        write(out.resolve("posts/een/cover-320w.webp"), "x");
        // Every Hugo image address of the real site, so the check of those addresses passes.
        for (String line : Files.readAllLines(Path.of("src/main/resources/legacy-images.tsv"))) {
            if (!line.isBlank() && !line.startsWith("#")) {
                write(out.resolve(line.split("\t")[0].substring(1)), "x");
            }
        }
    }

    private ScriptRunner.Result check() throws Exception {
        return ScriptRunner.run(Path.of("."), Map.of("OUTPUT_DIR", out.toString()),
                List.of("sh", ScriptRunner.SCRIPTS.resolve("verify-image-output.sh").toString()));
    }

    @Test
    @DisplayName("Step 4: a build with every image and width passes")
    void everyImagePresent() throws Exception {
        ScriptRunner.Result result = check();
        assertThat(result.out()).contains("image output verification passed: 1 posts, 136 Hugo image addresses");
        assertThat(result.exitCode()).as(result.err()).isZero();
    }

    @Test
    @DisplayName("A2, UC-002 BR-008: a width a page names but the build lacks stops the publication")
    void missingWidth() throws Exception {
        Files.delete(out.resolve("posts/een/cover-320w.webp"));
        ScriptRunner.Result result = check();
        assertThat(result.err()).contains("missing width: /posts/een/cover-320w.webp");
        assertThat(result.exitCode()).isEqualTo(1);
    }

    @Test
    @DisplayName("A2, UC-002 BR-009: a Hugo image address the build lacks stops the publication")
    void missingHugoAddress() throws Exception {
        String first = Files.readAllLines(Path.of("src/main/resources/legacy-images.tsv")).stream()
                .filter(l -> !l.isBlank() && !l.startsWith("#")).findFirst().orElseThrow().split("\t")[0];
        Files.delete(out.resolve(first.substring(1)));
        ScriptRunner.Result result = check();
        assertThat(result.err()).contains("missing Hugo image address: " + first);
        assertThat(result.exitCode()).isEqualTo(1);
    }
}
