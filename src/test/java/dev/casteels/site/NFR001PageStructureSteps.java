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

/** The steps of NFR-001 for the structure of a page: skip link, landmarks, one heading, the current menu item. */
public class NFR001PageStructureSteps {

    @Inject
    Visit visit;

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
