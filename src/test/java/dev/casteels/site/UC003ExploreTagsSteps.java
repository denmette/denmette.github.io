package dev.casteels.site;

import com.fasterxml.jackson.databind.JsonNode;
import dev.casteels.site.SiteSupport.Post;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.List;

import static dev.casteels.site.SiteSupport.*;
import static dev.casteels.site.UC001BrowsePostsSteps.page;
import static io.restassured.RestAssured.when;
import static org.assertj.core.api.Assertions.assertThat;

/** The steps of UC-003 (src/test/resources/features/UC-003-explore-tags.feature) on the pages of the site. */
public class UC003ExploreTagsSteps {

    @Inject
    Visit visit;

    @Given("at least one post is published")
    public void onePublished() {
        assertThat(releasedTags(REAL)).as("tags of published posts").isNotEmpty();
        assertThat(released()).isNotEmpty();
    }

    @Then("every tag link of the post leads to a tag page that lists the post")
    public void tagLinkLeadsToPage() {
        Post post = released().getFirst();
        List<String> links = all("href=\"/tags/([^/\"]+)/\"", visit.html());
        assertThat(links).as("tag links on the post").containsExactlyInAnyOrderElementsOf(post.tags());
        for (String tag : links) {
            assertThat(cardLinks(get("/tags/" + tag + "/"))).as(tag).contains(post.path());
        }
    }

    @Then("the overview lists every tag of a published post, in alphabetical order")
    public void overviewLists() {
        assertThat(all("href=\"/tags/([^/\"]+)/\">\\s*<span class=\"space-y-1\">", visit.html()))
                .isEqualTo(releasedTags(REAL));
    }

    @Then("every tag in the overview shows its title, its description and its number of published posts")
    public void overviewCards() {
        JsonNode tags = tags(REAL);
        for (String tag : releasedTags(REAL)) {
            String card = first("href=\"/tags/" + tag + "/\">(.*?)</a>", visit.html());
            assertThat(text(card)).as(tag).isEqualTo(tags.path(tag).path("title").asText() + " "
                    + tags.path(tag).path("description").asText() + " " + taggedWith(REAL, tag).size());
        }
    }

    @Then("every tag page shows the title and the description of its tag")
    public void tagPageHeader() {
        JsonNode tags = tags(REAL);
        for (String tag : releasedTags(REAL)) {
            String html = get("/tags/" + tag + "/");
            assertThat(text(first("<h1[^>]*>(.*?)</h1>", html))).isEqualTo(tags.path(tag).path("title").asText());
            assertThat(text(first("(<header class=\"space-y-1\">.*?</header>)", html)))
                    .contains(tags.path(tag).path("description").asText());
        }
    }

    @Then("every tag page shows the first five published posts with its tag, newest first")
    public void tagPagePosts() {
        for (String tag : releasedTags(REAL)) {
            assertThat(cardLinks(get("/tags/" + tag + "/"))).as(tag)
                    .isEqualTo(taggedWith(REAL, tag).stream().limit(5).map(Post::path).toList());
        }
    }

    @Then("a tag with five posts or fewer has no second page")
    public void noSecondPage() {
        for (String tag : releasedTags(REAL)) {
            if (taggedWith(REAL, tag).size() <= 5) {
                when().get("/tags/" + tag + "/page/2/").then().statusCode(404);
            }
        }
    }

    @Then("no tag that only drafts or future posts use has a page, a feed or is in the overview")
    public void unreleasedTags() {
        List<String> released = releasedTags(REAL);
        List<String> onlyUnreleased = unreleased(REAL).stream().flatMap(p -> p.tags().stream())
                .filter(t -> !released.contains(t)).distinct().toList();
        String overview = get("/tags/");
        for (String tag : onlyUnreleased) {
            when().get("/tags/" + tag + "/").then().statusCode(404);
            when().get("/tags/" + tag + "/index.xml").then().statusCode(404);
            assertThat(overview).doesNotContain("href=\"/tags/" + tag + "/\"");
        }
    }

    @Then("the tag {string} has {int} published posts on the fixture site")
    public void fixtureTagSize(String tag, int count) {
        assertThat(taggedWith(FIXTURE, tag)).hasSize(count);
    }

    @Then("{string} shows its first five posts and links its second page")
    public void firstFive(String path) {
        String tag = path.split("/")[2];
        String html = get(path);
        assertThat(cardLinks(html)).isEqualTo(taggedWith(FIXTURE, tag).stream().limit(5).map(Post::path).toList());
        assertThat(html).contains("href=\"" + path + "page/2/\" rel=\"next\"");
    }

    @Then("{string} shows its sixth post")
    public void sixth(String path) {
        String tag = path.split("/")[2];
        assertThat(cardLinks(get(path))).isEqualTo(List.of(taggedWith(FIXTURE, tag).get(5).path()));
    }

    @Then("{string} has no page navigation")
    public void noNavigation(String path) {
        assertThat(get(path)).doesNotContain("aria-label=\"Paginering\"");
    }

    @Then("{string} marks page {int} as the current page and links {string} as the {word} page")
    public void navigation(String path, int number, String link, String direction) {
        String nav = first("(<nav aria-label=\"Paginering\".*?</nav>)", get(path));
        assertThat(first("<span aria-current=\"page\"[^>]*>\\s*(\\d+)", nav)).isEqualTo(String.valueOf(number));
        assertThat(nav).contains("href=\"" + link + "\" rel=\"" + (direction.equals("next") ? "next" : "prev") + "\"");
    }

    @Then("the overview does not list the tag {string}")
    public void notInOverview(String tag) {
        assertThat(get("/tags/")).doesNotContain("href=\"/tags/" + tag + "/\"");
    }

    @Then("the page is titled {string}")
    public void titled(String title) {
        assertThat(text(first("<h1[^>]*>(.*?)</h1>", visit.html()))).isEqualTo(title);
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
}
