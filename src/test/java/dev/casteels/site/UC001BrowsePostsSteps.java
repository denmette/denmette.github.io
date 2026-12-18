package dev.casteels.site;

import dev.casteels.site.SiteSupport.Post;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import jakarta.inject.Inject;

import java.util.ArrayList;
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
    public void newestCard() {
        assertThat(first(CARD, visit.html())).contains("href=\"" + released().getFirst().path() + "\"")
                .doesNotContain("href=\"/tags/");
    }

    @Then("the first card shows its tags as links")
    public void firstCardLinks() {
        assertThat(all(CARD, visit.html()).getFirst()).contains("href=\"/tags/");
    }

    @Then("the second card shows its tags as links")
    public void secondCard() {
        assertThat(all(CARD, visit.html()).get(1)).contains("href=\"/tags/");
    }

    @Then("every card shows the cover, the title, the date in Dutch, the summary and the tag titles of its post")
    public void cardContents() {
        List<Post> posts = released();
        List<String> cards = all(CARD, visit.html());
        for (int i = 0; i < cards.size(); i++) {
            Post post = posts.get(i);
            String text = text(cards.get(i));
            String cover = post.path() + post.data().path("cover").path("image").asText();
            assertThat(first("(<img\\b[^>]*>)", cards.get(i))).as(post.folder() + " cover")
                    .contains("src=\"" + cover + "\"")
                    .contains("alt=\"" + escape(post.data().path("cover").path("alt").asText()) + "\"");
            assertThat(text).as(post.folder()).contains(post.title()).contains(dutchDate(post.date()));
            assertThat(text).as(post.folder()).contains(post.text("summary").strip());
            for (String tag : post.tags()) {
                assertThat(text).as(post.folder()).contains(tags(REAL).path(tag).path("title").asText());
            }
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

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("\"", "&quot;");
    }

    private static String navigation(String list, int n) {
        return first("(<nav aria-label=\"Paginering\".*?</nav>)", get(page(list, n)));
    }
}
