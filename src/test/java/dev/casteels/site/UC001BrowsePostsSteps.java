package dev.casteels.site;

import dev.casteels.site.SiteSupport.Post;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static dev.casteels.site.SiteSupport.*;
import static io.restassured.RestAssured.when;
import static org.assertj.core.api.Assertions.assertThat;

/** The steps of UC-001 (src/test/resources/features/UC-001-browse-posts.feature) on the pages of the site. */
public class UC001BrowsePostsSteps {

    private static final String CARD = "(<article class=\"relative rounded-2xl.*?</article>)";

    @Inject
    Visit visit;

    private String list;
    private final List<String> shown = new ArrayList<>();
    private String card;
    private Post cardPost;

    /** The address of page n of a list. */
    static String page(String list, int n) {
        return n == 1 ? list : list + "page/" + n + "/";
    }

    /** The number of pages of a list of every published post. */
    static int pages() {
        return (released().size() + 4) / 5;
    }

    @When("the Reader pages through the list at {string}")
    public void pagesThrough(String list) {
        this.list = list;
        for (int n = 1; n <= pages(); n++) {
            List<String> cards = cardLinks(get(page(list, n)));
            assertThat(cards).as("%s page %d", list, n).hasSizeLessThanOrEqualTo(5).isNotEmpty();
            shown.addAll(cards);
        }
    }

    @Then("the list shows every published post, newest first, at most five per page")
    public void everyPostNewestFirst() {
        assertThat(shown).as(list).isEqualTo(released().stream().map(Post::path).toList());
    }

    @Then("the page after the last page of the list does not exist")
    public void noPageAfterLast() {
        when().get(page(list, pages() + 1)).then().statusCode(404);
    }

    @Then("{string} shows the introduction")
    public void showsIntroduction(String path) {
        assertThat(get(path)).contains("Nieuwste stukken");
    }

    @Then("{string} does not show the introduction")
    public void noIntroduction(String path) {
        assertThat(get(path)).doesNotContain("Nieuwste stukken");
    }

    @Then("the first card is the newest post, with its tags as labels and not as links")
    public void featuredCard() {
        assertThat(first(CARD, visit.html())).contains("href=\"" + released().getFirst().path() + "\"")
                .doesNotContain("href=\"/tags/");
    }

    @Then("the second card shows its tags as links")
    public void secondCard() {
        assertThat(all(CARD, visit.html()).get(1)).contains("href=\"/tags/");
    }

    @Then("every card shows the title, the date in Dutch, the summary and the tag titles of its post")
    public void cardContents() {
        List<Post> posts = released();
        List<String> cards = all(CARD, visit.html());
        for (int i = 0; i < cards.size(); i++) {
            Post post = posts.get(i);
            String text = text(cards.get(i));
            assertThat(text).as(post.folder()).contains(post.title()).contains(dutchDate(post.date()));
            assertThat(text).as(post.folder()).contains(post.text("summary").strip());
            for (String tag : post.tags()) {
                assertThat(text).as(post.folder()).contains(tags(REAL).path(tag).path("title").asText());
            }
        }
    }

    @Then("the first card is the fixture post {string}")
    public void firstCardIsFixturePost(String folder) {
        cardPost = SiteSteps.fixturePost(folder);
        card = first(CARD, visit.html());
        assertThat(card).contains("href=\"" + cardPost.path() + "\"");
    }

    @Then("that card shows the first seventy words of its text and not the seventy-first")
    public void seventyWords() {
        String expected = String.join(" ", Arrays.copyOf(cardPost.body().strip().split("\\s+"), 70)) + "…";
        assertThat(text(card)).contains(expected).doesNotContain("woord71");
    }

    @Then("the released content has a draft or a post dated in the future")
    public void hasUnreleased() {
        assertThat(unreleased(REAL)).isNotEmpty();
    }

    @Then("no draft and no post dated in the future is served, listed or in the sitemap")
    public void unreleasedNowhere() {
        String sitemap = get("/sitemap.xml");
        for (Post post : unreleased(REAL)) {
            when().get(post.path()).then().statusCode(404);
            assertThat(sitemap).doesNotContain(post.path());
            assertThat(get("/index.xml")).doesNotContain(post.path());
            for (int n = 1; n <= pages(); n++) {
                assertThat(get(page("/", n))).doesNotContain(post.path());
            }
        }
    }

    @Then("the fixture site has {int} published posts")
    public void fixturePosts(int count) {
        assertThat(released(FIXTURE)).hasSize(count);
    }

    @Then("the fixture posts {string} and {string} are not served, not listed and not in the sitemap")
    public void fixtureUnreleased(String draft, String future) {
        String sitemap = get("/sitemap.xml");
        for (Post post : List.of(SiteSteps.fixturePost(draft), SiteSteps.fixturePost(future))) {
            when().get(post.path()).then().statusCode(404);
            assertThat(get("/") + get("/page/2/")).doesNotContain(post.path());
            assertThat(sitemap).doesNotContain(post.path());
        }
    }

    @Then("the list at {string} spans several pages")
    public void severalPages(String list) {
        assertThat(pages()).isGreaterThan(1);
    }

    @Then("every page of the list at {string} marks its own number as the current page")
    public void marksCurrent(String list) {
        for (int n = 1; n <= pages(); n++) {
            assertThat(first("<span aria-current=\"page\"[^>]*>\\s*(\\d+)", navigation(list, n)))
                    .isEqualTo(String.valueOf(n));
        }
    }

    @Then("every page of the list at {string} links the previous page, except the first")
    public void linksPrevious(String list) {
        for (int n = 1; n <= pages(); n++) {
            String nav = navigation(list, n);
            if (n > 1) {
                assertThat(nav).contains("href=\"" + page(list, n - 1) + "\" rel=\"prev\"");
            } else {
                assertThat(nav).doesNotContain("rel=\"prev\"");
            }
        }
    }

    @Then("every page of the list at {string} links the next page, except the last")
    public void linksNext(String list) {
        for (int n = 1; n <= pages(); n++) {
            String nav = navigation(list, n);
            if (n < pages()) {
                assertThat(nav).contains("href=\"" + page(list, n + 1) + "\" rel=\"next\"");
            } else {
                assertThat(nav).doesNotContain("rel=\"next\"");
            }
        }
    }

    @Then("every page of the list at {string} links the first page, the last page and the pages around it, with a gap mark where pages are left out")
    public void linksFirstLastAndGaps(String list) {
        int total = pages();
        for (int n = 1; n <= total; n++) {
            java.util.TreeSet<Integer> shownNumbers = new java.util.TreeSet<>(List.of(1, total, n));
            if (n > 1) {
                shownNumbers.add(n - 1);
            }
            if (n < total) {
                shownNumbers.add(n + 1);
            }
            String nav = navigation(list, n);
            for (int number = 1; number <= total; number++) {
                if (number == n) {
                    continue;
                }
                String link = "href=\"" + page(list, number) + "\" aria-label=\"Pagina " + number + "\"";
                if (shownNumbers.contains(number)) {
                    assertThat(nav).as("%s page %d links page %d", list, n, number).contains(link);
                } else {
                    assertThat(nav).as("%s page %d leaves out page %d", list, n, number).doesNotContain(link);
                }
            }
            long gaps = 0;
            Integer previous = null;
            for (int number : shownNumbers) {
                if (previous != null && number - previous > 1) {
                    gaps++;
                }
                previous = number;
            }
            assertThat(allMatches(nav, "aria-hidden=\"true\">…</span>")).as("%s page %d gap marks", list, n)
                    .hasSize((int) gaps);
        }
    }

    @Then("every tag page of five published posts or fewer shows no page navigation")
    public void smallTagsNoNavigation() {
        List<String> small = releasedTags(REAL).stream().filter(t -> taggedWith(REAL, t).size() <= 5).toList();
        assertThat(small).as("a tag with five posts or fewer").isNotEmpty();
        for (String tag : small) {
            assertThat(get("/tags/" + tag + "/")).as(tag).doesNotContain("aria-label=\"Paginering\"");
        }
    }

    @Then("every tag page of more than five published posts shows five per page, newest first")
    public void bigTagsFivePerPage() {
        List<String> big = releasedTags(REAL).stream().filter(t -> taggedWith(REAL, t).size() > 5).toList();
        assertThat(big).as("a tag with more than five posts").isNotEmpty();
        for (String tag : big) {
            List<String> expected = taggedWith(REAL, tag).stream().map(Post::path).toList();
            List<String> shown = new ArrayList<>();
            for (int n = 1; n <= (expected.size() + 4) / 5; n++) {
                List<String> cards = cardLinks(get(page("/tags/" + tag + "/", n)));
                assertThat(cards).as("%s page %d", tag, n).hasSize(Math.min(5, expected.size() - shown.size()));
                shown.addAll(cards);
            }
            assertThat(shown).as(tag).isEqualTo(expected);
        }
    }

    private static String navigation(String list, int n) {
        return first("(<nav aria-label=\"Paginering\".*?</nav>)", get(page(list, n)));
    }

    @Then("the first link of the page skips to the main content")
    public void skipLinkFirst() {
        assertThat(first("(<a\\b[^>]*>)", body())).as(visit.path()).contains("href=\"#main\"");
    }

    @Then("the page has a header, the main menu, the main content and a footer")
    public void landmarks() {
        assertThat(body()).as(visit.path()).contains("<header").contains("<main id=\"main\"").contains("<footer")
                .contains("aria-label=\"Hoofdnavigatie\"");
    }

    @Then("the page has exactly one first-level heading")
    public void oneHeading() {
        assertThat(allMatches(body(), "<h1\\b")).as(visit.path()).hasSize(1);
    }

    @Then("the main menu marks {string} as the current page")
    public void menuMarks(String path) {
        String menu = first("(<nav aria-label=\"Hoofdnavigatie\".*?</nav>)", visit.html());
        assertThat(first("<a[^>]*href=\"([^\"]+)\"[^>]*aria-current=\"page\"", menu)).isEqualTo(path);
    }

    private String body() {
        return first("<body[^>]*>(.*)</body>", visit.html());
    }
}
