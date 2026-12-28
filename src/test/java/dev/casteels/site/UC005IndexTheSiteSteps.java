package dev.casteels.site;

import com.fasterxml.jackson.databind.JsonNode;
import dev.casteels.site.SiteSupport.Post;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import jakarta.inject.Inject;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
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

    /** Later pages of a list: one of the home page, of the post overview and of a tag. */
    private static final List<String> LATER_PAGES = List.of("/page/2/", "/posts/page/2/", "/tags/java/page/2/");

    private String sitemap;

    private HttpResponse<String> answer;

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
        releasedTags(REAL).stream().map(tag -> SITE + "/tags/" + tag + "/")
                .filter(a -> !expected.contains(a)).forEach(expected::add);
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
            String description = meta(get(post.path()), "description");
            assertThat(description.codePointCount(0, description.length())).as(post.folder()).isLessThanOrEqualTo(max);
            assertThat(description).as(post.folder()).startsWith(post.text("description").strip().substring(0, 40));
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

    @Then("the page says that the address does not exist")
    public void saysNotExisting() {
        assertThat(text(first("<main[^>]*>(.*?)</main>", visit.html()))).containsIgnoringCase("bestaat niet");
    }

    @Then("the main content links the home page and the tag overview")
    public void notFoundLinks() {
        assertThat(first("<main[^>]*>(.*?)</main>", visit.html())).contains("href=\"/\"").contains("href=\"/tags/\"");
    }

    @Then("the preview of the page names {string} as its address")
    public void previewAddress(String path) {
        assertThat(meta(visit.html(), "og:url")).isEqualTo(SITE + path);
    }

    @Then("the sitemap does not list {string}")
    public void notInSitemap(String path) {
        assertThat(sitemap()).doesNotContain(path);
    }

    /** Every page the Search Engine can reach: the sitemap, the later pages of a list, the search page, the 404 page. */
    private List<String> everyPage() {
        List<String> pages = new ArrayList<>(all("<loc>([^<]+)</loc>", sitemap()).stream()
                .map(a -> a.substring(SITE.length())).toList());
        pages.addAll(LATER_PAGES);
        pages.add("/zoeken/");
        pages.add("/404.html");
        return pages;
    }

    @Then("every published post offers its tags as keywords")
    public void postKeywords() {
        for (Post post : released()) {
            assertThat(meta(get(post.path()), "keywords")).as(post.folder()).isEqualTo(String.join(",", post.tags()));
        }
    }

    @Then("the page {string} offers the keywords {string}")
    public void keywords(String path, String keywords) {
        assertThat(meta(get(path), "keywords")).isEqualTo(keywords);
    }

    @Then("the pages {string}, {string}, {string}, {string}, {string}, {string} and {string} offer no keywords")
    public void noKeywords(String p1, String p2, String p3, String p4, String p5, String p6, String p7) {
        for (String path : List.of(p1, p2, p3, p4, p5, p6, p7)) {
            assertThat(meta(get(path), "keywords")).as(path).isNull();
        }
    }

    @Then("every address in the sitemap may be indexed")
    public void sitemapIndexable() {
        for (String address : all("<loc>([^<]+)</loc>", sitemap())) {
            assertThat(meta(get(address.substring(SITE.length())), "robots")).as(address).startsWith("index,follow");
        }
    }

    @Then("every published post may be indexed")
    public void postsIndexable() {
        for (Post post : released()) {
            assertThat(meta(get(post.path()), "robots")).as(post.folder()).startsWith("index,follow");
        }
    }

    @Then("the description of the page is {string}")
    public void description(String description) {
        assertThat(meta(visit.html(), "description")).as(visit.path()).isEqualTo(description);
    }

    @Then("every address in the sitemap, every later page of a list, the search page and the page for an unknown address have a description of at most {int} characters")
    public void shortDescriptions(int max) {
        for (String path : everyPage()) {
            String description = meta(get(path), "description");
            assertThat(description).as(path).isNotBlank();
            assertThat(description.codePointCount(0, description.length())).as(path).isLessThanOrEqualTo(max);
        }
    }

    @Then("every address in the sitemap, every later page of a list, the search page and the page for an unknown address name their own address as canonical address")
    public void canonicalEverywhere() {
        for (String path : everyPage()) {
            assertThat(first("<link rel=\"canonical\" href=\"([^\"]+)\"", get(path))).as(path).isEqualTo(SITE + path);
        }
    }

    @Then("every address in the sitemap, every later page of a list, the search page and the page for an unknown address describe the site, the blog and the author with the profiles the page about the author links")
    public void siteBlogAuthorEverywhere() {
        List<String> profiles = all("href=\"([^\"]+)\"", first("<nav aria-label=\"Profielen\"[^>]*>(.*?)</nav>",
                get("/over-mij/")));
        assertThat(profiles).isNotEmpty();
        for (String path : everyPage()) {
            JsonNode graph = jsonLd(get(path)).get("@graph");
            List<String> types = new ArrayList<>();
            graph.forEach(node -> types.add(node.path("@type").asText()));
            assertThat(types).as(path).contains("WebSite", "Blog", "Person");
            for (JsonNode node : graph) {
                if ("Person".equals(node.path("@type").asText())) {
                    List<String> sameAs = new ArrayList<>();
                    node.path("sameAs").forEach(link -> sameAs.add(link.asText()));
                    assertThat(sameAs).as("%s: the author's profiles", path).containsExactlyInAnyOrderElementsOf(profiles);
                }
            }
        }
    }

    @Then("every published post states its tags and the number of words it shows")
    public void postWordsAndTags() {
        for (Post post : released()) {
            String html = get(post.path());
            JsonNode posting = blogPosting(jsonLd(html).get("@graph"));
            assertThat(posting.path("wordCount").asInt()).as("%s: words", post.folder())
                    .isEqualTo(Integer.parseInt(first("<p>(\\d+) woorden</p>", html)));
            List<String> keywords = new ArrayList<>();
            posting.path("keywords").forEach(k -> keywords.add(k.asText()));
            assertThat(keywords).as("%s: tags", post.folder()).containsExactlyElementsOf(post.tags());
        }
    }

    @Then("the pages {string}, {string}, {string}, {string}, {string}, {string} and {string} each name the posts they show")
    public void listsNamePosts(String p1, String p2, String p3, String p4, String p5, String p6, String p7) {
        for (String path : List.of(p1, p2, p3, p4, p5, p6, p7)) {
            String html = get(path);
            List<String> shown = cardLinks(html).stream().map(l -> l.startsWith("/") ? SITE + l : l).toList();
            assertThat(shown).as("%s: posts shown", path).isNotEmpty();
            List<String> named = new ArrayList<>();
            for (JsonNode node : jsonLd(html).get("@graph")) {
                if ("ItemList".equals(node.path("@type").asText())) {
                    node.path("itemListElement").forEach(item -> named.add(item.path("@id").asText(
                            item.path("item").path("@id").asText(item.path("url").asText()))));
                }
            }
            assertThat(named).as("%s: posts named in the structured description", path)
                    .containsExactlyElementsOf(shown);
        }
    }

    @When("the Search Engine asks the generated site for {string}")
    public void asksGeneratedSite(String path) throws IOException, InterruptedException {
        answer = askGeneratedSite(path);
    }

    @Then("the answer is the page for an unknown address, with status {int}")
    public void unknownAddressAnswer(int status) throws IOException {
        assertThat(answer.statusCode()).isEqualTo(status);
        assertThat(answer.body()).isEqualTo(java.nio.file.Files.readString(java.nio.file.Path.of("target/roq/404.html")));
    }

    @Then("the answer asks only not to be indexed")
    public void answerOnlyNoindex() {
        assertThat(allMatches(answer.body(), "<meta name=\"robots\" content=\"([^\"]*)\"")).containsExactly("noindex");
    }

    @Then("the preview for social media shows the description of the page")
    public void previewDescription() {
        String description = meta(visit.html(), "description");
        assertThat(meta(visit.html(), "og:description")).as(visit.path()).isEqualTo(description);
        assertThat(meta(visit.html(), "twitter:description")).as(visit.path()).isEqualTo(description);
    }

    @Then("every address in the sitemap, every later page of a list, the search page and the page for an unknown address show that description in their preview for social media")
    public void previewDescriptions() {
        for (String path : everyPage()) {
            String html = get(path);
            String description = meta(html, "description");
            assertThat(meta(html, "og:description")).as(path).isEqualTo(description);
            assertThat(meta(html, "twitter:description")).as(path).isEqualTo(description);
        }
    }

    private HttpResponse<String> askGeneratedSite(String path) throws IOException, InterruptedException {
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(HttpRequest.newBuilder(URI.create(BrowserSteps.site().url(path))).build(),
                    HttpResponse.BodyHandlers.ofString());
        }
    }

    @Then("the answer allows every page")
    public void answerAllowsEveryPage() {
        assertThat(answer.statusCode()).isEqualTo(200);
        assertThat(answer.body()).isEqualTo("User-agent: *\n");
    }

    @Then("the generated site answers every address the sitemap lists with status {int}")
    public void generatedSitemapServed(int status) throws IOException, InterruptedException {
        assertThat(answer.statusCode()).isEqualTo(200);
        List<String> addresses = all("<loc>([^<]+)</loc>", answer.body());
        assertThat(addresses).isNotEmpty();
        for (String address : addresses) {
            assertThat(askGeneratedSite(address.substring(SITE.length())).statusCode()).as(address).isEqualTo(status);
        }
    }

    @Then("every published post the generated site serves offers its title, its own canonical address, may be indexed and shows its cover in its preview")
    public void generatedPostHeads() throws IOException, InterruptedException {
        for (Post post : released()) {
            HttpResponse<String> page = askGeneratedSite(post.path());
            assertThat(page.statusCode()).as(post.folder()).isEqualTo(200);
            String html = page.body();
            assertThat(text(first("<title>(.*?)</title>", html))).as(post.folder()).isEqualTo(post.title());
            assertThat(first("<link rel=\"canonical\" href=\"([^\"]+)\"", html)).isEqualTo(SITE + post.path());
            assertThat(meta(html, "robots")).as(post.folder()).startsWith("index,follow");
            assertThat(meta(html, "og:image")).isEqualTo(SITE + post.path() + "cover.webp");
        }
    }
}
