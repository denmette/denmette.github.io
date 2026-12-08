package dev.casteels.site;

import com.fasterxml.jackson.databind.JsonNode;
import dev.casteels.site.SiteSupport.Post;
import io.quarkiverse.roq.testing.RoqAndRoll;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static dev.casteels.site.SiteSupport.*;
import static io.restassured.RestAssured.when;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * UC-005 on the released content, held against the frozen live site (src/test/resources/live/): no address of the
 * Hugo site is lost, and every page keeps its og:title.
 */
@QuarkusTest
@RoqAndRoll(port = 18305) // its own port, see RoqServerReady
@Tag("UC-005")
@DisplayName("UC-005 Index The Site")
class UC005IndexTheSiteTest {

    @Test
    @DisplayName("Steps 1 and 2: every address of the live sitemap is in the sitemap and served; nothing else is listed")
    void sitemapKeepsEveryLiveAddress() {
        List<String> live = liveLines("sitemap-addresses.txt");
        assertThat(live).hasSize(31);
        String sitemap = get("/sitemap.xml");
        List<String> listed = all("<loc>([^<]+)</loc>", sitemap);
        List<String> expected = new ArrayList<>(live);
        released().stream().map(p -> SITE + p.path()).filter(a -> !expected.contains(a)).forEach(expected::add);
        assertThat(listed).containsExactlyInAnyOrderElementsOf(expected);
        for (String address : listed) {
            when().get(address.substring(SITE.length())).then().statusCode(200);
        }
    }

    @Test
    @DisplayName("Steps 1 and 3: every other address and file of the live site is still served")
    void everyLiveFileIsServed() {
        for (String file : List.of("extra-addresses.txt", "asset-addresses.txt")) {
            for (String address : liveLines(file)) {
                when().get(address).then().statusCode(200);
            }
        }
        assertThat(get("/robots.txt")).isEqualTo("User-agent: *\n");
        assertThat(get("/a9396471fd0ec31f789c1992bb07f313.txt").strip()).isEqualTo("a9396471fd0ec31f789c1992bb07f313");
        when().get("/index.xml").then().statusCode(404);
    }

    @Test
    @DisplayName("UC-002 BR-005: every page keeps the og:title it had on the live site, character for character")
    void ogTitlesUnchanged() {
        Map<String, String> live = liveOgTitles();
        assertThat(live).hasSizeGreaterThanOrEqualTo(34);
        live.forEach((address, title) -> assertThat(meta(get(address.substring(SITE.length())), "og:title"))
                .as(address).isEqualTo(title));
    }

    @Test
    @DisplayName("Step 4, BR-001, BR-002, BR-005: title, description of at most 220 characters, canonical address")
    void titleDescriptionAndCanonical() {
        assertThat(text(first("<title>(.*?)</title>", get("/")))).isEqualTo("Maarten's Blog | Software en samenwerking");
        assertThat(text(first("<title>(.*?)</title>", get("/tags/")))).isEqualTo("Onderwerpen | Maarten's Blog");
        assertThat(text(first("<title>(.*?)</title>", get("/tags/homelab/")))).isEqualTo("Onderwerp: homelab | Maarten's Blog");
        assertThat(text(first("<title>(.*?)</title>", get("/posts/page/2/")))).isEqualTo("Artikels - Pagina 2 | Maarten's Blog");
        assertThat(text(first("<title>(.*?)</title>", get("/over-mij/")))).isEqualTo("Over mij | Maarten's Blog");
        for (Post post : released()) {
            String html = get(post.path());
            assertThat(text(first("<title>(.*?)</title>", html))).isEqualTo(post.title());
            assertThat(meta(html, "description")).as(post.folder()).hasSizeLessThanOrEqualTo(221)
                    .startsWith(post.text("description").strip().substring(0, 40));
            assertThat(first("<link rel=\"canonical\" href=\"([^\"]+)\"", html)).isEqualTo(SITE + post.path());
            assertThat(meta(html, "og:url")).isEqualTo(SITE + post.path());
        }
    }

    @Test
    @DisplayName("BR-003 and BR-006: the structured description names the site, the author and the post with its cover")
    void structuredDescription() {
        for (Post post : released()) {
            String html = get(post.path());
            JsonNode graph = jsonLd(html).get("@graph");
            JsonNode posting = null;
            for (JsonNode node : graph) {
                if ("BlogPosting".equals(node.path("@type").asText())) {
                    posting = node;
                }
            }
            assertThat(posting).as(post.folder()).isNotNull();
            assertThat(posting.path("headline").asText()).isEqualTo(post.title());
            assertThat(posting.path("datePublished").asText()).startsWith(post.date().toString());
            if (post.lastmod().isAfter(post.date().plusDays(1))) {
                assertThat(posting.path("dateModified").asText()).startsWith(post.lastmod().toString());
            } else {
                assertThat(posting.has("dateModified")).as("%s: dateModified only after a day", post.folder()).isFalse();
            }
            assertThat(posting.path("image").toString()).contains(SITE + post.path() + "cover.webp");
            assertThat(meta(html, "og:image")).isEqualTo(SITE + post.path() + "cover.webp");
            assertThat(graph.toString()).contains("\"Person\"").contains("\"WebSite\"").contains("\"Blog\"");
        }
        assertThat(meta(get("/over-mij/"), "og:image")).isEqualTo(SITE + "/maarten.png");
    }

    @Test
    @DisplayName("A1, BR-004: a later page of a list asks not to be indexed and names the first page in its preview")
    void laterPagesNotIndexed() {
        assertThat(meta(get("/"), "robots")).startsWith("index,follow");
        for (String path : List.of("/page/2/", "/posts/page/2/")) {
            String html = get(path);
            assertThat(meta(html, "robots")).as(path).startsWith("noindex,follow");
            assertThat(meta(html, "og:url")).as(path).isEqualTo(SITE + path.replaceFirst("page/2/$", ""));
            assertThat(get("/sitemap.xml")).doesNotContain(path);
        }
    }

    @Test
    @DisplayName("A2: an unknown address gets the page for it, which asks not to be indexed")
    void unknownAddress() {
        String html = get("/404.html");
        assertThat(allMatches(html, "<meta name=\"robots\" content=\"([^\"]*)\"")).containsExactly("noindex");
    }
}
