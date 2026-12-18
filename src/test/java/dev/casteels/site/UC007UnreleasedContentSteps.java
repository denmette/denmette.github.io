package dev.casteels.site;

import dev.casteels.site.SiteSupport.Post;
import io.cucumber.java.en.Then;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.List;

import static dev.casteels.site.SiteSupport.*;
import static dev.casteels.site.UC001BrowsePostsSteps.page;
import static dev.casteels.site.UC001BrowsePostsSteps.pages;
import static io.restassured.RestAssured.when;
import static org.assertj.core.api.Assertions.assertThat;

/** The steps of UC-007 BR-014 (drafts and posts dated in the future stay out of the site), used by the UC-001 list scenarios. */
public class UC007UnreleasedContentSteps {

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
}
