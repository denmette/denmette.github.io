package dev.casteels.site;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import jakarta.inject.Inject;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static dev.casteels.site.ScriptRunner.write;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The checks of a built site, on small builds of their own: the image check (scripts/verify-image-output.sh, UC-007
 * step 4, A2) and the link check (scripts/validate/BuiltSite.java, UC-007 step 5, A4, A10).
 */
public class BuiltSiteCheckSteps {

    private static final Path LEGACY_IMAGES = Path.of("src/main/resources/legacy-images.tsv");

    @Inject
    ScriptRun run;

    private Path out;
    private Path liveSitemap;
    private Path sources;

    private static List<String> hugoImageAddresses() throws Exception {
        return Files.readAllLines(LEGACY_IMAGES).stream().filter(l -> !l.isBlank() && !l.startsWith("#"))
                .map(l -> l.split("\t")[0]).toList();
    }

    // ------------------------------------------------------------------ the image check

    @Given("a built site with one post whose cover has every width it names, and every Hugo image address")
    public void imageBuild() throws Exception {
        out = run.folder("image-check");
        write(out.resolve("index.html"), "<meta property=\"og:image\" content=\"https://casteels.dev/maarten.png\">");
        write(out.resolve("posts/index.html"), "x");
        write(out.resolve("tags/index.html"), "x");
        write(out.resolve("posts/een/index.html"),
                "<img src=\"/posts/een/cover.webp\" srcset=\"/posts/een/cover-320w.webp 320w, /posts/een/cover.webp 600w\">");
        write(out.resolve("posts/een/cover.webp"), "x");
        write(out.resolve("posts/een/cover-320w.webp"), "x");
        // Every Hugo image address of the real site, so the check of those addresses passes.
        for (String address : hugoImageAddresses()) {
            write(out.resolve(address.substring(1)), "x");
        }
    }

    @Given("the built site lacks {string}")
    public void lacks(String path) throws Exception {
        Files.delete(out.resolve(path.substring(1)));
    }

    @Given("the built site lacks the first Hugo image address")
    public void lacksHugoAddress() throws Exception {
        lacks(hugoImageAddresses().getFirst());
    }

    @When("the images of the built site are checked")
    public void checkImages() throws Exception {
        run.ran(ScriptRunner.run(Path.of("."), Map.of("OUTPUT_DIR", out.toString()),
                List.of("sh", ScriptRunner.SCRIPTS.resolve("verify-image-output.sh").toString())));
    }

    @Then("the check names the missing Hugo image address")
    public void namesHugoAddress() throws Exception {
        assertThat(run.result().err()).contains("missing Hugo image address: " + hugoImageAddresses().getFirst());
    }

    // ------------------------------------------------------------------ the link check

    @Given("a built site whose every link points at a file")
    public void linkBuild() throws Exception {
        out = run.folder("link-check");
        write(out.resolve("index.html"), "<a href=\"/posts/een/\">een</a><img src=\"/posts/een/cover.webp\">");
        write(out.resolve("posts/een/index.html"), "<div class=\"prose\"><p>tekst</p></div><a href=\"/\">home</a>");
        write(out.resolve("posts/een/cover.webp"), "x");
        write(out.resolve("sitemap.xml"), "<urlset><url><loc>https://casteels.dev/posts/een/</loc></url></urlset>");
    }

    @Given("the home page links {string}, which is not in the build")
    public void templateLinksNowhere(String path) throws Exception {
        write(out.resolve("index.html"), "<a href=\"" + path + "\">weg</a>");
    }

    @Given("the text of the post links {string}, which is not in the build")
    public void textLinksNowhere(String path) throws Exception {
        write(out.resolve("posts/een/index.html"), "<div class=\"prose\"><a href=\"" + path + "\">oud</a></div>");
    }

    @Given("the live sitemap also lists {string}")
    public void liveSitemapAlsoLists(String path) throws Exception {
        liveSitemap = run.folder("live-sitemap").resolve("sitemap.xml");
        write(liveSitemap, "<urlset><url><loc>https://casteels.dev/posts/een/</loc></url>"
                + "<url><loc>https://casteels.dev" + path + "</loc></url></urlset>");
    }

    @Given("the live sitemap could not be read")
    public void liveSitemapEmpty() throws Exception {
        liveSitemap = run.folder("live-sitemap").resolve("sitemap.xml");
        write(liveSitemap, "");
    }

    @Given("the built site has the tag page {string} and its feed")
    public void tagPageWithFeed(String path) throws Exception {
        write(out.resolve(path.substring(1) + "index.html"), "<p>tag</p>");
        write(out.resolve(path.substring(1) + "index.xml"), "<rss/>");
    }

    @Given("the built site has the tag page {string} without its feed")
    public void tagPageWithoutFeed(String path) throws Exception {
        write(out.resolve(path.substring(1) + "index.html"), "<p>tag</p>");
    }

    @Given("the feed of the built site lists {string}, which is not in the build")
    public void feedListsNowhere(String path) throws Exception {
        write(out.resolve("index.xml"), "<rss><channel><item><link>https://casteels.dev" + path
                + "</link></item></channel></rss>");
    }

    @Given("the sources have the post {string} with the tag {string}, {word}")
    public void sourcePost(String slug, String tag, String state) throws Exception {
        sources = sources == null ? run.folder("sources") : sources;
        String date = state.equals("dated-in-the-future") ? "2099-01-01" : "2026-01-01";
        write(sources.resolve("content/posts/" + date + "-" + slug + "/index.adoc"), "---\ntitle: x\nslug: \"" + slug
                + "\"\ndate: " + date + "\ndraft: " + state.equals("draft") + "\ntags: [" + tag + "]\n---\n\nTekst.\n");
    }

    @When("the links of the built site are checked against the live sitemap and the sources")
    public void checkLinksAgainstLiveAndSources() throws Exception {
        run.needs("jbang");
        run.ran(ScriptRunner.jbang(Path.of("."), "validate/BuiltSite.java", out.toString(), liveSitemap.toString(),
                sources.toString()));
    }

    @When("the links of the built site are checked")
    public void checkLinks() throws Exception {
        run.needs("jbang");
        run.ran(ScriptRunner.jbang(Path.of("."), "validate/BuiltSite.java", out.toString()));
    }

    @When("the links of the built site are checked against the live sitemap")
    public void checkLinksAgainstLive() throws Exception {
        run.needs("jbang");
        run.ran(ScriptRunner.jbang(Path.of("."), "validate/BuiltSite.java", out.toString(), liveSitemap.toString()));
    }
}
