package dev.casteels.site;

import dev.casteels.site.SiteSupport.Post;
import io.quarkiverse.roq.testing.RoqAndRoll;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static dev.casteels.site.SiteSupport.*;
import static io.restassured.RestAssured.when;
import static org.assertj.core.api.Assertions.assertThat;

/** UC-002 on the released content: every published post, as a reader sees it. */
@QuarkusTest
@RoqAndRoll(port = 18302) // its own port, see RoqServerReady
@Tag("UC-002")
@DisplayName("UC-002 Read Post")
class UC002ReadPostTest {

    private static final List<Post> POSTS = released();

    /** The text of the post as rendered: from the prose block up to the post footer. */
    private static String prose(String html) {
        return first("<div class=\"prose [^\"]*\">(.*?)<footer class=\"border-t", html);
    }

    @Test
    @Tag("UC-009")
    @DisplayName("UC-009 BR-002: explicit published section addresses survive AsciiDoc rendering")
    void explicitSectionAddresses() {
        for (Post post : POSTS) {
            String html = get(post.path());
            for (String id : all("(?m)^\\[id=\"([^\"]+)\"]$", post.body())) {
                assertThat(html).as(post.path() + "#" + id).contains("id=\"" + id + "\"");
            }
        }
    }

    @Test
    @DisplayName("Step 2, BR-001, BR-002, A3: title, publication date, last change only when a day later, reading time from the words shown")
    void header() {
        for (Post post : POSTS) {
            String html = get(post.path());
            String header = text(first("(<header class=\"space-y-2\">.*?</header>)", html));
            assertThat(text(first("<h1 id=\"post-title\"[^>]*>(.*?)</h1>", html))).isEqualTo(post.title());
            assertThat(header).as(post.folder()).contains("Gepubliceerd op " + dutchDate(post.date()));
            if (post.lastmod().isAfter(post.date().plusDays(1))) {
                assertThat(header).as(post.folder()).contains("bijgewerkt " + dutchDate(post.lastmod()));
            } else {
                assertThat(header).as(post.folder()).doesNotContain("bijgewerkt");
            }
            // The external-link icon sits right before the punctuation that follows a link: it is no word break.
            int words = text(prose(html).replaceAll("(?s)<svg\\b.*?</svg>", "")).split(" ").length;
            int shownWords = Integer.parseInt(first("<p>(\\d+) woorden</p>", html));
            assertThat(shownWords).as("%s: words shown, words of the text", post.folder()).isEqualTo(words);
            assertThat(Integer.parseInt(first("<p>(\\d+) min leestijd</p>", html))).as(post.folder())
                    .isEqualTo((words + 212) / 213);
        }
    }

    @Test
    @DisplayName("BR-005: every post keeps the exact og:title it had on the Hugo site, and utterances finds its comments by it")
    void commentsFollowTheTitle() {
        Map<String, String> live = liveOgTitles();
        int checked = 0;
        for (Post post : POSTS) {
            String html = get(post.path());
            String expected = live.get(SITE + post.path());
            if (expected != null) {
                assertThat(meta(html, "og:title")).as(post.path()).isEqualTo(expected);
                checked++;
            }
            assertThat(html).contains("script.src = \"https://utteranc.es/client.js\"")
                    .contains("setAttribute(\"issue-term\", \"og:title\")")
                    .contains("setAttribute(\"repo\", \"" + dataFile(REAL, "blog.yml").at("/comments/repo").asText()
                            + "\")");
        }
        assertThat(checked).as("posts that were live").isGreaterThan(10);
    }

    @Test
    @DisplayName("BR-003 and BR-004: up to two related posts by shared tags, then the newer and the older post")
    void relatedNewerAndOlder() {
        List<Post> byDate = POSTS.reversed();
        for (int i = 0; i < byDate.size(); i++) {
            Post post = byDate.get(i);
            String html = get(post.path());
            List<Post> related = new ArrayList<>(POSTS.stream().filter(o -> o != post)
                    .filter(o -> shared(o, post) > 0).toList());
            related.sort(Comparator.comparingLong((Post o) -> shared(o, post)).reversed()
                    .thenComparing(Post::date, Comparator.reverseOrder()));
            List<String> expected = related.stream().limit(2).map(Post::path).toList();
            List<String> shown = all("<article class=\"rounded-2xl[^\"]*\">\\s*<a\\s+class=\"[^\"]*\"\\s+href=\"([^\"]+)\"",
                    html);
            assertThat(shown).as("%s: related", post.folder()).isEqualTo(expected);

            String newer = firstMatch(html, "href=\"([^\"]+)\"\\s+rel=\"next\"\\s+aria-label=\"Ga naar de volgende");
            String older = firstMatch(html, "href=\"([^\"]+)\"\\s+rel=\"prev\"\\s+aria-label=\"Ga naar de vorige");
            assertThat(newer).as("%s: newer", post.folder())
                    .isEqualTo(i + 1 < byDate.size() ? byDate.get(i + 1).path() : null);
            assertThat(older).as("%s: older", post.folder()).isEqualTo(i > 0 ? byDate.get(i - 1).path() : null);
        }
    }

    private static long shared(Post a, Post b) {
        return a.tags().stream().filter(b.tags()::contains).count();
    }

    @Test
    @DisplayName("Step 4, BR-006: the tags link to their page; links to other sites open in a new tab; share links carry the address")
    void tagsLinksAndSharing() {
        for (Post post : POSTS) {
            String html = get(post.path());
            String footer = first("(<footer class=\"border-t.*?</footer>)", html);
            for (String tag : post.tags()) {
                assertThat(footer).contains("href=\"/tags/" + tag + "/\"");
            }
            String address = URLEncoder.encode(SITE + post.path(), StandardCharsets.UTF_8);
            assertThat(footer).contains("https://www.linkedin.com/sharing/share-offsite/?url=" + address)
                    .contains("https://twitter.com/intent/tweet?url=" + address)
                    .contains("https://bsky.app/intent/compose?text=" + address);
            for (String link : all("(<a href=\"https?://[^\"]*\"[^>]*>)", prose(html))) {
                assertThat(link).as(post.folder()).contains("target=\"_blank\"").contains("rel=\"noopener\"");
            }
        }
    }

    @Test
    @DisplayName("BR-007: quotes in the text are typographic, code keeps what was written")
    void typographicPunctuation() {
        Post agile = POSTS.stream().filter(p -> p.body().contains("\"Agile is not a set of ceremonies.")).findFirst()
                .orElseThrow();
        String text = prose(get(agile.path()));
        assertThat(text).contains("&ldquo;Agile is not a set of ceremonies.").doesNotContain("\"Agile is not");
        Post withCode = POSTS.stream().filter(p -> p.body().contains("state_not: \"on\"")).findFirst().orElseThrow();
        assertThat(prose(get(withCode.path()))).contains("state_not: &quot;on&quot;");
    }

    @Test
    @DisplayName("BR-008 and BR-010: every image of a post has a description, its size, and every width it names is served")
    @Tag("UC-009")
    void imagesInEveryWidth() {
        int images = 0;
        for (Post post : POSTS) {
            String html = get(post.path());
            for (String img : all("(<img\\b[^>]*>)", first("<article[^>]*>(.*)</article>", html))) {
                images++;
                assertThat(first("alt=\"([^\"]*)\"", img)).as("%s: %s", post.folder(), img).isNotBlank();
                assertThat(img).as(post.folder()).containsPattern("width=\"\\d+\"").containsPattern("height=\"\\d+\"");
                String srcset = firstMatch(img, "srcset=\"([^\"]*)\"");
                if (srcset != null) {
                    // The standard widths up to the original's, then the original itself, served at its own address.
                    List<Integer> widths = new ArrayList<>();
                    for (String candidate : srcset.split(",")) {
                        String[] parts = candidate.strip().split(" ");
                        widths.add(Integer.parseInt(parts[1].replace("w", "")));
                        when().get(parts[0]).then().statusCode(200);
                    }
                    int original = widths.getLast();
                    assertThat(srcset).as(img).endsWith(first("src=\"([^\"]+)\"", img) + " " + original + "w");
                    assertThat(widths.subList(0, widths.size() - 1)).as(img)
                            .isEqualTo(List.of(320, 480, 768, 1024, 1280).stream().filter(w -> w < original).toList());
                }
            }
            when().get(post.path() + "cover.webp").then().statusCode(200).contentType("image/webp");
        }
        assertThat(images).isGreaterThan(POSTS.size());
    }

    @Test
    @DisplayName("BR-009: every image address of the Hugo site is still served")
    void earlierImageAddresses() {
        List<String> legacy = liveLines("asset-addresses.txt").stream().filter(a -> a.contains("_hu_")).toList();
        assertThat(legacy).hasSizeGreaterThan(100);
        for (String address : legacy) {
            when().get(address).then().statusCode(200);
        }
    }
}
