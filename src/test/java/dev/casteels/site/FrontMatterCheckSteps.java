package dev.casteels.site;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import jakarta.inject.Inject;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import static dev.casteels.site.ScriptRunner.write;

/**
 * The front matter check (scripts/validate/Frontmatter.java) on a small site of its own, with one post that passes
 * every rule; a step changes one thing about it. Used by UC-007 (step 3, A3, BR-001 to BR-004, BR-010 to BR-012).
 */
public class FrontMatterCheckSteps {

    private static final Path COVER = Path.of("src/test/fixture-site/content/posts/2026-01-01-een/cover.webp");
    private static final String POST = "2026-01-01-eerste";

    @Inject
    ScriptRun run;

    private Path site;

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
        Files.copy(COVER, site.resolve("content/posts/" + folder + "/cover.webp"), StandardCopyOption.REPLACE_EXISTING);
    }

    private Path index() {
        return site.resolve("content/posts/" + POST + "/index.adoc");
    }

    private void change(String from, String to) throws Exception {
        String text = Files.readString(index());
        if (!text.contains(from)) {
            throw new IllegalStateException("the post has no " + from);
        }
        Files.writeString(index(), text.replace(from, to));
    }

    @Given("a site with one valid post")
    public void validPost() throws Exception {
        validPostWithSlug("202601-eerste");
    }

    @Given("a site with one valid post with the slug {string}")
    public void validPostWithSlug(String slug) throws Exception {
        site = run.folder("front-matter");
        write(site.resolve("data/tags.yml"), """
                tags:
                  homelab:
                    title: "Homelab"
                    description: "Over mijn homelab."
                """);
        post(POST, frontMatter(slug));
    }

    @Given("a site with one draft post with the slug {string}")
    public void draftWithSlug(String slug) throws Exception {
        validPostWithSlug(slug);
        change("draft: false", "draft: true");
    }

    @Given("the post has no summary")
    public void noSummary() throws Exception {
        change("summary: \"Een samenvatting.\"\n", "");
    }

    @Given("the post has no author")
    public void noAuthor() throws Exception {
        change("author: \"Maarten\"\n", "");
    }

    @Given("the post has the unknown key {string}")
    public void unknownKey(String key) throws Exception {
        change("images: [\"cover.webp\"]\n", "images: [\"cover.webp\"]\n" + key + ": \"typo\"\n");
    }

    @Given("the description of the post spans two lines")
    public void twoLines() throws Exception {
        change("description: \"Een beschrijving.\"", "description: >\n  Een beschrijving\n  over twee regels.");
    }

    @Given("the post also has the tag {string}")
    public void extraTag(String tag) throws Exception {
        change("[homelab]", "[homelab, " + tag + "]");
    }

    @Given("the post was last changed on {string}, before its date {string}")
    public void lastChangeBefore(String lastmod, String date) throws Exception {
        change("lastmod: " + date, "lastmod: " + lastmod);
    }

    @Given("the tag list also has the tag {string} that no post uses")
    public void unusedTag(String tag) throws Exception {
        Path tags = site.resolve("data/tags.yml");
        Files.writeString(tags, Files.readString(tags) + "  " + tag + ":\n    title: \"Ongebruikt\"\n"
                + "    description: \"Een tag zonder posts.\"\n");
    }

    @Given("the post has no cover.webp")
    public void noCover() throws Exception {
        Files.delete(site.resolve("content/posts/" + POST + "/cover.webp"));
    }

    @Given("the cover of the post has an empty alt text")
    public void emptyAlt() throws Exception {
        change("alt: \"Een groen vlak\"", "alt: \"\"");
    }

    @Given("a second post {string} with the slug {string}")
    public void secondPostWithSlug(String folder, String slug) throws Exception {
        post(folder, frontMatter(slug));
    }

    @Given("a second post {string} with the alias {string}")
    public void secondPostWithAlias(String folder, String alias) throws Exception {
        post(folder, frontMatter("202601-tweede") + "aliases: [\"" + alias + "\"]\n");
    }

    @Given("the text of the post holds a Hugo shortcode")
    public void hugoShortcode() throws Exception {
        Files.writeString(index(), Files.readString(index()) + "\n{{< note title=\"x\" >}}y{{< /note >}}\n");
    }

    @Given("the post has no index.adoc")
    public void noIndex() throws Exception {
        Files.delete(index());
    }

    @Given("the site has the template {string} and the repository documentation {string}")
    public void templateAndDocumentation(String template, String documentation) throws Exception {
        write(site.resolve(template), "---\ntitle: Dynamic\n---\n<p>Template content.</p>");
        write(site.resolve(documentation), "# Repository documentation\n");
    }

    @Given("the site has the Markdown page {string}")
    public void markdownPage(String page) throws Exception {
        write(site.resolve(page), "---\ntitle: Draft\n---\nText.");
    }

    @Given("the site has the page {string} in a format other than AsciiDoc")
    public void otherFormat(String page) throws Exception {
        write(site.resolve(page), "Text.");
    }

    @Given("the text of the post is:")
    public void text(String text) throws Exception {
        String current = Files.readString(index());
        Files.writeString(index(), current.substring(0, current.indexOf("\n---\n", 4) + 5) + "\n" + text + "\n");
    }

    @Given("a page {string} with the text:")
    public void page(String file, String text) throws Exception {
        write(site.resolve(file), "---\ntitle: \"Pagina\"\n---\n\n" + text + "\n");
    }

    @When("the front matter is checked")
    public void check() throws Exception {
        run.needs("jbang");
        run.ran(ScriptRunner.jbang(Path.of("."), "validate/Frontmatter.java", site.toString()));
    }

    @When("the front matter of the released site is checked")
    public void checkReleased() throws Exception {
        run.needs("jbang");
        run.ran(ScriptRunner.jbang(Path.of("."), "validate/Frontmatter.java", "site"));
    }
}
