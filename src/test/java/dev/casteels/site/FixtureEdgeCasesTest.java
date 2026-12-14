package dev.casteels.site;

import dev.casteels.site.SiteSupport.Post;
import io.quarkiverse.roq.testing.RoqAndRoll;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static dev.casteels.site.SiteSupport.*;
import static io.restassured.RestAssured.when;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The edge cases the released content has no example of, on the fixture site (src/test/fixture-site): a tag with more
 * than one page, a draft and a future post, a moved post, a post without summary, a post changed later and a tag
 * missing from the tag list. Each test carries the tag of its use case.
 */
@QuarkusTest
@TestProfile(FixtureSiteProfile.class)
@RoqAndRoll(port = 18310) // its own port, see RoqServerReady
@DisplayName("Edge cases (fixture site)")
class FixtureEdgeCasesTest {

    private static final List<Post> POSTS = released(FIXTURE);

    private static Post post(String folder) {
        return all(FIXTURE).stream().filter(p -> p.folder().equals(folder)).findFirst().orElseThrow();
    }

    @Test
    @Tag("UC-001")
    @DisplayName("UC-001 BR-004: a draft and a future post are not built, not listed and not in the sitemap")
    void unreleasedPosts() {
        assertThat(POSTS).hasSize(8);
        String sitemap = get("/sitemap.xml");
        for (Post post : List.of(post("2026-01-09-concept"), post("2099-01-01-toekomst"))) {
            when().get(post.path()).then().statusCode(404);
            assertThat(get("/") + get("/page/2/")).doesNotContain(post.path());
            assertThat(sitemap).doesNotContain(post.path());
        }
    }

    @Test
    @Tag("UC-001")
    @DisplayName("UC-001 BR-003: a post without summary shows its first seventy words")
    void summaryFallback() {
        Post post = post("2026-01-08-zonder-samenvatting");
        String expected = String.join(" ", Arrays.copyOf(post.body().strip().split("\\s+"), 70)) + "…";
        String card = first("(<article class=\"relative rounded-2xl.*?</article>)", get("/"));
        assertThat(card).contains("href=\"" + post.path() + "\"");
        assertThat(text(card)).contains(expected).doesNotContain("woord71");
    }

    @Test
    @Tag("UC-002")
    @DisplayName("UC-002 BR-002: a post changed more than a day later shows both dates")
    void changedLater() {
        Post post = post("2026-01-07-bijgewerkt");
        assertThat(text(first("(<header class=\"space-y-2\">.*?</header>)", get(post.path()))))
                .contains("Gepubliceerd op " + dutchDate(post.date()))
                .contains("bijgewerkt " + dutchDate(post.lastmod()));
    }

    @Test
    @Tag("UC-002")
    @DisplayName("AsciiDoc keeps its URL and metadata and renders collapsible, annotated code")
    @Tag("UC-009")
    void asciidocPost() {
        Post post = post("2026-01-07-bijgewerkt");
        String html = get(post.path());
        assertThat(html).contains("<details", "<summary", "Bekijk het JSON-LD-voorbeeld", "<pre tabindex=\"0\"", "<code")
                .doesNotContain("[%collapsible]", "&lt;1&gt;");
        assertThat(html).contains("<b class=\"conum\">(1)</b>", "<b class=\"conum\">(2)</b>");
        assertThat(text(html)).contains("De gedeelde woordenschat.", "Dit beschrijft een persoon.");
        assertThat(html).contains("rel=\"canonical\" href=\"" + SITE + post.path() + "\"");
        assertThat(html).contains("BlogPosting");
        var rendered = org.jsoup.Jsoup.parse(html);
        assertThat(rendered.select(".prose script")).isEmpty();
        assertThat(rendered.select(".prose pre code").last().wholeText().strip())
                .isEqualTo("<script>alert(\"voorbeeld\")</script>");
        var json = rendered.select("details pre code").first().clone();
        json.select(".conum").remove();
        String literal = json.wholeText().lines().map(String::stripTrailing)
                .collect(java.util.stream.Collectors.joining("\n")).stripTrailing();
        assertThat(literal).isEqualTo("""
                {
                  "@context": "https://schema.org",
                  "@type": "Person",
                  "name": "Voorbeeldpersoon"
                }
                """.stripTrailing());

    }

    @Test
    @Tag("UC-003")
    @DisplayName("UC-003 Step 4: a tag with more than five posts has a second page")
    void tagWithTwoPages() {
        List<String> alpha = taggedWith(FIXTURE, "alpha").stream().map(Post::path).toList();
        assertThat(alpha).hasSize(6);
        assertThat(cardLinks(get("/tags/alpha/"))).isEqualTo(alpha.subList(0, 5));
        assertThat(cardLinks(get("/tags/alpha/page/2/"))).isEqualTo(alpha.subList(5, 6));
        assertThat(get("/tags/alpha/")).contains("href=\"/tags/alpha/page/2/\" rel=\"next\"");
        assertThat(get("/tags/beta/")).doesNotContain("aria-label=\"Paginering\"");
    }

    @Test
    @Tag("UC-003")
    @DisplayName("UC-003 BR-003 and BR-004: a tag only a draft uses has no page; a tag without entry takes its key as title")
    void tagEdgeCases() {
        when().get("/tags/concept/").then().statusCode(404);
        assertThat(get("/tags/")).doesNotContain("href=\"/tags/concept/\"");
        assertThat(text(first("<h1[^>]*>(.*?)</h1>", get("/tags/zonder-entry/")))).isEqualTo("Zonder Entry");
    }

    @Test
    @Tag("UC-007")
    @DisplayName("UC-007 BR-005: a moved post keeps its earlier address, which leads to the new one; only the new one is in the sitemap")
    void movedPost() {
        Post post = post("2026-01-06-verhuisd");
        assertThat(post.aliases()).containsExactly("/oude-post/");
        String redirect = get("/oude-post/");
        assertThat(redirect).containsPattern("http-equiv=\"refresh\" content=\"0; ?url=[^\"]*" + post.path());
        String sitemap = get("/sitemap.xml");
        assertThat(sitemap).contains(SITE + post.path()).doesNotContain("/oude-post/");
    }

    @Test
    @Tag("UC-007")
    @DisplayName("UC-007 BR-007: the sitemap dates a post at its stated last change, a list at its newest post")
    void sitemapDates() {
        String sitemap = get("/sitemap.xml");
        Post changed = post("2026-01-07-bijgewerkt");
        assertThat(first("<loc>" + SITE + changed.path() + "</loc>\\s*<lastmod>([^<]+)</lastmod>", sitemap))
                .startsWith(changed.lastmod().toString());
        assertThat(first("<loc>" + SITE + "/</loc>\\s*<lastmod>([^<]+)</lastmod>", sitemap))
                .startsWith(POSTS.stream().map(Post::lastmod).max(java.util.Comparator.naturalOrder()).orElseThrow()
                        .toString());
        assertThat(sitemap).doesNotContain("/page/2/");
    }
}
