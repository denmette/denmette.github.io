package dev.casteels.site;

import com.fasterxml.jackson.databind.JsonNode;
import dev.casteels.site.SiteSupport.Post;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static dev.casteels.site.SiteSupport.*;
import static io.restassured.RestAssured.when;
import static org.assertj.core.api.Assertions.assertThat;

/** The steps of UC-005 (src/test/resources/features/UC-005-index-the-site.feature) on the pages of the site. */
public class UC005IndexTheSiteSteps {

    @Inject
    Visit visit;

    private String sitemap;

    @When("the Search Engine reads the sitemap")
    public void readsSitemap() {
        sitemap = get("/sitemap.xml");
    }

    /** The sitemap: as the scenario read it, else fresh. */
    String sitemap() {
        return sitemap != null ? sitemap : get("/sitemap.xml");
    }

    @Then("the frozen live sitemap had {int} addresses")
    public void liveSitemapSize(int count) {
        assertThat(liveLines("sitemap-addresses.txt")).hasSize(count);
    }

    @Then("the sitemap lists exactly the addresses of the live sitemap and every published post")
    public void sitemapAddresses() {
        List<String> expected = new ArrayList<>(liveLines("sitemap-addresses.txt"));
        released().stream().map(p -> SITE + p.path()).filter(a -> !expected.contains(a)).forEach(expected::add);
        assertThat(all("<loc>([^<]+)</loc>", sitemap())).containsExactlyInAnyOrderElementsOf(expected);
    }

    @Then("every address in the sitemap is served")
    public void sitemapServed() {
        for (String address : all("<loc>([^<]+)</loc>", sitemap())) {
            when().get(address.substring(SITE.length())).then().statusCode(200);
        }
    }

    @Then("every other address and file of the frozen live site is served")
    public void liveFilesServed() {
        for (String file : List.of("extra-addresses.txt", "asset-addresses.txt")) {
            for (String address : liveLines(file)) {
                when().get(address).then().statusCode(200);
            }
        }
    }

    @Then("the robots rule allows every page")
    public void robots() {
        assertThat(get("/robots.txt")).isEqualTo("User-agent: *\n");
    }

    @Then("the IndexNow key is served at the root of the site")
    public void indexNowKey() {
        assertThat(get("/a9396471fd0ec31f789c1992bb07f313.txt").strip()).isEqualTo("a9396471fd0ec31f789c1992bb07f313");
    }

    @Then("every page of the frozen live site keeps its og:title, character for character")
    public void ogTitles() {
        Map<String, String> live = liveOgTitles();
        assertThat(live).hasSizeGreaterThanOrEqualTo(34);
        live.forEach((address, title) -> assertThat(meta(get(address.substring(SITE.length())), "og:title"))
                .as(address).isEqualTo(title));
    }

    @Then("the page title is {string}")
    public void pageTitle(String title) {
        assertThat(text(first("<title>(.*?)</title>", visit.html()))).isEqualTo(title);
    }

    @Then("every published post has its title as page title")
    public void postTitles() {
        for (Post post : released()) {
            assertThat(text(first("<title>(.*?)</title>", get(post.path())))).as(post.folder()).isEqualTo(post.title());
        }
    }

    @Then("every published post has its description, at most {int} characters, as description")
    public void postDescriptions(int max) {
        for (Post post : released()) {
            assertThat(meta(get(post.path()), "description")).as(post.folder()).hasSizeLessThanOrEqualTo(max + 1)
                    .startsWith(post.text("description").strip().substring(0, 40));
        }
    }

    @Then("every published post names its own address as canonical address and in its preview")
    public void canonical() {
        for (Post post : released()) {
            String html = get(post.path());
            assertThat(first("<link rel=\"canonical\" href=\"([^\"]+)\"", html)).isEqualTo(SITE + post.path());
            assertThat(meta(html, "og:url")).isEqualTo(SITE + post.path());
        }
    }

    private static JsonNode blogPosting(JsonNode graph) {
        for (JsonNode node : graph) {
            if ("BlogPosting".equals(node.path("@type").asText())) {
                return node;
            }
        }
        return null;
    }

    @Then("every published post describes itself as a blog post with its title, its dates and its cover")
    public void blogPostings() {
        for (Post post : released()) {
            JsonNode posting = blogPosting(jsonLd(get(post.path())).get("@graph"));
            assertThat(posting).as(post.folder()).isNotNull();
            assertThat(posting.path("headline").asText()).isEqualTo(post.title());
            assertThat(posting.path("datePublished").asText()).startsWith(post.date().toString());
            if (post.lastmod().isAfter(post.date().plusDays(1))) {
                assertThat(posting.path("dateModified").asText()).startsWith(post.lastmod().toString());
            } else {
                assertThat(posting.has("dateModified")).as("%s: dateModified only after a day", post.folder()).isFalse();
            }
            assertThat(posting.path("image").toString()).contains(SITE + post.path() + "cover.webp");
        }
    }

    @Then("every published post describes the site, the blog and the author")
    public void siteBlogAuthor() {
        for (Post post : released()) {
            assertThat(jsonLd(get(post.path())).get("@graph").toString()).as(post.folder()).contains("\"Person\"")
                    .contains("\"WebSite\"").contains("\"Blog\"");
        }
    }

    @Then("every published post shows its cover in its preview")
    public void coverPreview() {
        for (Post post : released()) {
            assertThat(meta(get(post.path()), "og:image")).isEqualTo(SITE + post.path() + "cover.webp");
        }
    }

    @Then("the page about the author shows the portrait of the author in its preview")
    public void portraitPreview() {
        assertThat(meta(get("/over-mij/"), "og:image")).isEqualTo(SITE + "/maarten.png");
    }

    @Then("the page asks not to be indexed")
    public void noindex() {
        assertThat(meta(visit.html(), "robots")).as(visit.path()).startsWith("noindex,follow");
    }

    @Then("the page may be indexed")
    public void index() {
        assertThat(meta(visit.html(), "robots")).as(visit.path()).startsWith("index,follow");
    }

    @Then("the page asks only not to be indexed")
    public void onlyNoindex() {
        assertThat(allMatches(visit.html(), "<meta name=\"robots\" content=\"([^\"]*)\"")).containsExactly("noindex");
    }

    @Then("the preview of the page names {string} as its address")
    public void previewAddress(String path) {
        assertThat(meta(visit.html(), "og:url")).isEqualTo(SITE + path);
    }

    @Then("the sitemap does not list {string}")
    public void notInSitemap(String path) {
        assertThat(sitemap()).doesNotContain(path);
    }
}
