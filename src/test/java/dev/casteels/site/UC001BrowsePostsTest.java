package dev.casteels.site;

import dev.casteels.site.SiteSupport.Post;
import io.quarkiverse.roq.testing.RoqAndRoll;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static dev.casteels.site.SiteSupport.*;
import static io.restassured.RestAssured.when;
import static org.assertj.core.api.Assertions.assertThat;

/** UC-001 on the released content: the lists of posts on the home page and the post overview. */
@QuarkusTest
@RoqAndRoll(port = 18301) // its own port, see RoqServerReady
@Tag("UC-001")
@DisplayName("UC-001 Browse Posts")
class UC001BrowsePostsTest {

    private static final List<Post> POSTS = released();

    /** The address of page n of a list. */
    private static String page(String list, int n) {
        return n == 1 ? list : list + "page/" + n + "/";
    }

    private static int pages() {
        return (POSTS.size() + 4) / 5;
    }

    @Test
    @DisplayName("Steps 2 and 5, BR-001: the home page and the post overview list every published post, newest first, five per page")
    void listsEveryPostNewestFirstFivePerPage() {
        List<String> expected = POSTS.stream().map(Post::path).toList();
        for (String list : List.of("/", "/posts/")) {
            List<String> shown = new ArrayList<>();
            for (int n = 1; n <= pages(); n++) {
                List<String> cards = cardLinks(get(page(list, n)));
                assertThat(cards).as("%s page %d", list, n).hasSizeLessThanOrEqualTo(5).isNotEmpty();
                shown.addAll(cards);
            }
            assertThat(shown).as(list).isEqualTo(expected);
            when().get(page(list, pages() + 1)).then().statusCode(404);
        }
    }

    @Test
    @DisplayName("Step 2, A1: the home page has the introduction, the post overview not; the newest post is featured on both")
    void introductionAndFeaturedPost() {
        String home = get("/");
        assertThat(home).contains("Nieuwste stukken");
        assertThat(get("/posts/")).doesNotContain("Nieuwste stukken");
        assertThat(get("/page/2/")).doesNotContain("Nieuwste stukken");
        // The featured card shows its tags as labels, the others as links.
        String firstCard = first("(<article class=\"relative rounded-2xl.*?</article>)", home);
        assertThat(firstCard).contains("href=\"" + POSTS.getFirst().path() + "\"").doesNotContain("href=\"/tags/");
        String secondCard = all("(<article class=\"relative rounded-2xl.*?</article>)", home).get(1);
        assertThat(secondCard).contains("href=\"/tags/");
    }

    @Test
    @DisplayName("Step 3, BR-002 and BR-003: a card shows the title, the date in Dutch, the summary and the tags")
    void cardShowsTitleDateSummaryAndTags() {
        String home = get("/");
        List<String> cards = all("(<article class=\"relative rounded-2xl.*?</article>)", home);
        for (int i = 0; i < cards.size(); i++) {
            Post post = POSTS.get(i);
            String card = text(cards.get(i));
            assertThat(card).as(post.folder()).contains(post.title()).contains(dutchDate(post.date()));
            assertThat(card).as(post.folder()).contains(post.text("summary").strip());
            for (String tag : post.tags()) {
                assertThat(card).as(post.folder()).contains(tags(REAL).path(tag).path("title").asText());
            }
        }
    }

    @Test
    @DisplayName("BR-004: drafts and future posts are nowhere on the site")
    void unreleasedPostsAreNowhere() {
        List<Post> unreleased = unreleased(REAL);
        assertThat(unreleased).as("the released content has drafts").isNotEmpty();
        String sitemap = get("/sitemap.xml");
        for (Post post : unreleased) {
            when().get(post.path()).then().statusCode(404);
            assertThat(sitemap).doesNotContain(post.path());
            for (int n = 1; n <= pages(); n++) {
                assertThat(get(page("/", n))).doesNotContain(post.path());
            }
        }
    }

    @Test
    @DisplayName("BR-005: the page navigation links every page, marks the current one and has a previous and next link")
    void pageNavigation() {
        assertThat(pages()).as("the released content spans several pages").isGreaterThan(1);
        for (int n = 1; n <= pages(); n++) {
            String html = get(page("/", n));
            String nav = first("(<nav aria-label=\"Paginering\".*?</nav>)", html);
            assertThat(first("<span aria-current=\"page\"[^>]*>\\s*(\\d+)", nav)).isEqualTo(String.valueOf(n));
            if (n > 1) {
                assertThat(nav).contains("href=\"" + page("/", n - 1) + "\" rel=\"prev\"");
            } else {
                assertThat(nav).doesNotContain("rel=\"prev\"");
            }
            if (n < pages()) {
                assertThat(nav).contains("href=\"" + page("/", n + 1) + "\" rel=\"next\"");
            } else {
                assertThat(nav).doesNotContain("rel=\"next\"");
            }
        }
    }

    @Test
    @DisplayName("BR-006: every page has a skip link first, the landmarks, one first-level heading, and marks its menu item")
    void pageFrame() {
        for (String path : List.of("/", "/posts/", "/page/2/", "/tags/", "/zoeken/", "/over-mij/", "/privacy/",
                POSTS.getFirst().path(), "/404.html")) {
            String html = get(path);
            String body = first("<body[^>]*>(.*)</body>", html);
            assertThat(first("(<a\\b[^>]*>)", body)).as("%s: first link", path).contains("href=\"#main\"");
            assertThat(body).as(path).contains("<header").contains("<main id=\"main\"").contains("<footer")
                    .contains("aria-label=\"Hoofdnavigatie\"");
            assertThat(allMatches(body, "<h1\\b")).as("%s: first-level headings", path).hasSize(1);
        }
        String menu = first("(<nav aria-label=\"Hoofdnavigatie\".*?</nav>)", get("/tags/"));
        assertThat(first("<a[^>]*href=\"([^\"]+)\"[^>]*aria-current=\"page\"", menu)).isEqualTo("/tags/");
    }
}
