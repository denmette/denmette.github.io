package dev.casteels.site;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static dev.casteels.site.ScriptRunner.write;
import static org.assertj.core.api.Assertions.assertThat;

/** UC-007 step 5 and A4: the link check of the built site (scripts/validate/BuiltSite.java), on small builds. */
@Tag("UC-007")
@DisplayName("UC-007 Publish Post: the link check")
class UC007LinkCheckTest {

    @TempDir
    Path out;

    @BeforeAll
    static void needsJbang() {
        // JUnit assumption: AssertJ cannot skip a test; the check runs with JBang.
        Assumptions.assumeTrue(ScriptRunner.available("jbang", "--version"), "jbang is needed");
    }

    @BeforeEach
    void builtSite() throws Exception {
        write(out.resolve("index.html"), "<a href=\"/posts/een/\">een</a><img src=\"/posts/een/cover.webp\">");
        write(out.resolve("posts/een/index.html"), "<div class=\"prose\"><p>tekst</p></div><a href=\"/\">home</a>");
        write(out.resolve("posts/een/cover.webp"), "x");
        write(out.resolve("sitemap.xml"), "<urlset><url><loc>https://casteels.dev/posts/een/</loc></url></urlset>");
    }

    private ScriptRunner.Result check(String... liveSitemap) throws Exception {
        String[] args = liveSitemap.length == 0 ? new String[] {out.toString()}
                : new String[] {out.toString(), liveSitemap[0]};
        return ScriptRunner.jbang(Path.of("."), "validate/BuiltSite.java", args);
    }

    @Test
    @DisplayName("Step 5: a build whose every link points at a file passes")
    void everyLinkResolves() throws Exception {
        ScriptRunner.Result result = check();
        assertThat(result.out()).contains("0 error(s), 0 warning(s)");
        assertThat(result.exitCode()).isZero();
    }

    @Test
    @DisplayName("A4, BR-006: a link of a template that points nowhere stops the publication")
    void brokenTemplateLink() throws Exception {
        write(out.resolve("index.html"), "<a href=\"/posts/twee/\">twee</a>");
        ScriptRunner.Result result = check();
        assertThat(result.out()).contains("error: /index.html: /posts/twee/ is not in the site");
        assertThat(result.exitCode()).isEqualTo(1);
    }

    @Test
    @DisplayName("BR-006: a link in the text of a post that points nowhere is a warning")
    void brokenLinkInText() throws Exception {
        write(out.resolve("posts/een/index.html"), "<div class=\"prose\"><a href=\"/oud/\">oud</a></div>");
        ScriptRunner.Result result = check();
        assertThat(result.out()).contains("warning: /posts/een/index.html: /oud/ is not in the site");
        assertThat(result.exitCode()).isZero();
    }

    @Test
    @DisplayName("A4, BR-005: an address of the live sitemap that the build lost stops the publication")
    void lostLiveAddress() throws Exception {
        Path live = out.resolveSibling(out.getFileName() + "-live.xml");
        write(live, "<urlset><url><loc>https://casteels.dev/posts/een/</loc></url>"
                + "<url><loc>https://casteels.dev/posts/weg/</loc></url></urlset>");
        ScriptRunner.Result result = check(live.toString());
        assertThat(result.out()).contains("error: /posts/weg/ is live but not in the build");
        assertThat(result.exitCode()).isEqualTo(1);
    }

    @Test
    @DisplayName("A10: without the live sitemap the other checks still run, and the live addresses are reported as not checked")
    void liveSitemapNotRead() throws Exception {
        Path live = out.resolveSibling(out.getFileName() + "-empty.xml");
        write(live, "");
        ScriptRunner.Result result = check(live.toString());
        assertThat(result.out()).contains("the addresses of the live site are not checked");
        assertThat(result.exitCode()).isZero();
    }
}
