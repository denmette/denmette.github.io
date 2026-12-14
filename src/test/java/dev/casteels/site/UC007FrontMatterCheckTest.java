package dev.casteels.site;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static dev.casteels.site.ScriptRunner.write;
import static org.assertj.core.api.Assertions.assertThat;

/** UC-007 step 3 and A3: the front matter check (scripts/validate/Frontmatter.java), on small sites of its own. */
@Tag("UC-007")
@DisplayName("UC-007 Publish Post: the front matter check")
class UC007FrontMatterCheckTest {

    private static final Path COVER = Path.of("src/test/fixture-site/content/posts/2026-01-01-een/cover.webp");

    @TempDir
    Path site;

    @BeforeAll
    static void needsJbang() {
        assertThat(ScriptRunner.available("jbang", "--version"))
                .as("JBang is required for validation; see README.md").isTrue();
    }

    @BeforeEach
    void siteWithOnePost() throws Exception {
        write(site.resolve("data/tags.yml"), """
                tags:
                  homelab:
                    title: "Homelab"
                    description: "Over mijn homelab."
                """);
        post("2026-01-01-eerste", frontMatter("202601-eerste"));
    }

    private static String frontMatter(String slug) {
        return """
                title: "Eerste"
                description: "Een beschrijving."
                summary: "Een samenvatting."
                author: "Maarten"
                date: 2026-01-01
                lastmod: 2026-01-01
                slug: "%s"
                draft: false
                tags: [homelab]
                cover:
                  image: "cover.webp"
                  alt: "Een groen vlak"
                images: ["cover.webp"]
                """.formatted(slug);
    }

    private void post(String folder, String frontMatter) throws Exception {
        write(site.resolve("content/posts/" + folder + "/index.adoc"), "---\n" + frontMatter + "---\n\nTekst.\n");
        Files.copy(COVER, site.resolve("content/posts/" + folder + "/cover.webp"),
                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    private ScriptRunner.Result check() throws Exception {
        return ScriptRunner.jbang(Path.of("."), "validate/Frontmatter.java", site.toString());
    }

    private void fails(String expected) throws Exception {
        ScriptRunner.Result result = check();
        assertThat(result.out()).contains("error: ").contains(expected);
        assertThat(result.exitCode()).as(result.out()).isEqualTo(1);
    }

    @Test
    @Tag("UC-009")
    @DisplayName("UC-009 BR-001: AsciiDoc content passes while HTML templates and repository Markdown remain allowed")
    void templateAndRepositoryDocumentationAreOutsideThePolicy() throws Exception {
        write(site.resolve("content/dynamic.html"), "---\ntitle: Dynamic\n---\n<p>Template content.</p>");
        write(site.resolve("README.md"), "# Repository documentation\n");
        ScriptRunner.Result result = check();
        assertThat(result.exitCode()).as(result.out()).isZero();
        assertThat(result.out()).contains("0 error(s)");
    }

    @Test
    @Tag("UC-009")
    @DisplayName("UC-009 A1, BR-001: Markdown content is rejected, including nested draft content")
    void markdownContentIsRejected() throws Exception {
        write(site.resolve("content/nested/draft/index.md"), "---\ntitle: Draft\n---\nText.");
        ScriptRunner.Result result = check();
        assertThat(result.exitCode()).as(result.out()).isEqualTo(1);
        assertThat(result.out()).contains("content/nested/draft/index.md", "website text must use AsciiDoc (.adoc)");
    }

    @Test
    @Tag("UC-009")
    @DisplayName("UC-009 A1, BR-001: a post without index.adoc is rejected")
    void postWithoutAsciidocIsRejected() throws Exception {
        Files.delete(site.resolve("content/posts/2026-01-01-eerste/index.adoc"));
        fails("a post bundle must contain index.adoc");
    }

    @Test
    @DisplayName("UC-009 BR-006: AsciiDoc posts receive all required-field checks")
    @Tag("UC-009")
    void invalidAsciidocIsRejected() throws Exception {
        Path markdown = site.resolve("content/posts/2026-01-01-eerste/index.adoc");
        Path asciidoc = markdown.resolveSibling("index.adoc");
        Files.writeString(asciidoc, Files.readString(asciidoc).replace("author: \"Maarten\"\n", ""));
        fails("author");
    }

    @Test
    @DisplayName("Step 3: the released content passes without errors")
    void releasedContentPasses() throws Exception {
        ScriptRunner.Result result = ScriptRunner.jbang(Path.of("."), "validate/Frontmatter.java", "site");
        assertThat(result.out()).contains("0 error(s)");
        assertThat(result.exitCode()).as(result.out()).isZero();
    }

    @Test
    @DisplayName("BR-004: a cover of another size is a warning, not an error")
    void coverSizeIsAWarning() throws Exception {
        ScriptRunner.Result result = check();
        assertThat(result.out()).contains("warning: ").contains("preferably 2400x1260").contains("0 error(s)");
        assertThat(result.exitCode()).isZero();
    }

    @Test
    @DisplayName("A3, BR-003: a missing summary stops the publication")
    void missingSummary() throws Exception {
        post("2026-01-01-eerste", frontMatter("202601-eerste").replace("summary: \"Een samenvatting.\"\n", ""));
        fails("no summary");
    }

    @Test
    @DisplayName("A3, BR-003: an unknown key stops the publication")
    void unknownKey() throws Exception {
        post("2026-01-01-eerste", frontMatter("202601-eerste") + "titel: \"typo\"\n");
        fails("unknown key 'titel'");
    }

    @Test
    @DisplayName("A3, BR-001: a description over several lines stops the publication")
    void descriptionOnSeveralLines() throws Exception {
        post("2026-01-01-eerste", frontMatter("202601-eerste").replace("description: \"Een beschrijving.\"",
                "description: >\n  Een beschrijving\n  over twee regels."));
        fails("description must stay on one line");
    }

    @Test
    @DisplayName("A3, BR-003: a tag that is not in the tag list stops the publication")
    void unknownTag() throws Exception {
        post("2026-01-01-eerste", frontMatter("202601-eerste").replace("[homelab]", "[homelab, onbekend]"));
        fails("tag 'onbekend' is not in data/tags.yml");
    }

    @Test
    @DisplayName("A3, BR-003: a last change before the date stops the publication")
    void lastChangeBeforeDate() throws Exception {
        post("2026-01-01-eerste", frontMatter("202601-eerste").replace("lastmod: 2026-01-01", "lastmod: 2025-12-31"));
        fails("lastmod 2025-12-31 is before the date 2026-01-01");
    }

    @Test
    @DisplayName("A3, BR-004: a post without cover, or without alt text, stops the publication")
    void coverMissing() throws Exception {
        Files.delete(site.resolve("content/posts/2026-01-01-eerste/cover.webp"));
        fails("the bundle has no cover.webp");
        post("2026-01-01-eerste", frontMatter("202601-eerste").replace("alt: \"Een groen vlak\"", "alt: \"\""));
        fails("cover.alt is empty");
    }

    @Test
    @DisplayName("BR-002: every slug, including drafts, needs a valid YYYYMM prefix")
    void datedSlugRequired() throws Exception {
        for (String slug : java.util.List.of("interviews", "20261-interviews", "202600-interviews",
                "202613-interviews", "202601-", "202601-two--words", "202601-Upper")) {
            post("2026-01-01-eerste", frontMatter(slug).replace("draft: false", "draft: true"));
            fails("must start with YYYYMM-");
        }
    }

    @Test
    @DisplayName("BR-002: an existing dated address survives a corrected publication date")
    void slugMonthCanDifferFromDate() throws Exception {
        post("2026-01-01-eerste", frontMatter("202612-eerste"));
        ScriptRunner.Result result = check();
        assertThat(result.exitCode()).as(result.out()).isZero();
    }

    @Test
    @DisplayName("A3, BR-002: two posts with the same slug stop the publication")
    void duplicateSlug() throws Exception {
        post("2026-01-02-tweede", frontMatter("202601-eerste"));
        fails("slug '202601-eerste' is also the slug of");
    }

    @Test
    @DisplayName("A3, BR-005: an alias that is the address of another post stops the publication")
    void aliasTakesAnotherAddress() throws Exception {
        post("2026-01-02-tweede", frontMatter("202601-tweede") + "aliases: [\"/posts/202601-eerste/\"]\n");
        fails("alias '/posts/202601-eerste/' is the address of");
    }

    @Test
    @DisplayName("A3: a Hugo shortcode left in the text stops the publication")
    void hugoShortcode() throws Exception {
        write(site.resolve("content/posts/2026-01-01-eerste/index.adoc"),
                "---\n" + frontMatter("202601-eerste") + "---\n\n{{< note title=\"x\" >}}y{{< /note >}}\n");
        fails("holds a Hugo shortcode");
    }
}
