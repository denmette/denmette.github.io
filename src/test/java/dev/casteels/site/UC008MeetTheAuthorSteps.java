package dev.casteels.site;

import io.cucumber.java.en.Then;
import jakarta.inject.Inject;

import java.util.List;

import static dev.casteels.site.SiteSupport.*;
import static org.assertj.core.api.Assertions.assertThat;

/** The steps of UC-008 (src/test/resources/features/UC-008-meet-the-author.feature) on the pages of the site. */
public class UC008MeetTheAuthorSteps {

    private static final String PROFILE =
            "(<a\\b[^>]*href=\"https://(?:github\\.com|www\\.linkedin\\.com|bsky\\.app|x\\.com)/[^\"]*\".*?</a>)";

    @Inject
    Visit visit;

    @Then("the page has a first-level heading")
    public void heading() {
        assertThat(text(first("<h1[^>]*>(.*?)</h1>", visit.html()))).isNotBlank();
    }

    @Then("the portrait states its width, its height and a description")
    public void portrait() {
        assertThat(first("(<img\\b[^>]*avatar[^>]*>)", visit.html())).containsPattern("width=\"\\d+\"")
                .containsPattern("height=\"\\d+\"").containsPattern("alt=\"[^\"]+\"");
    }

    @Then("the page links at least {int} profiles of the author")
    public void profiles(int count) {
        assertThat(all(PROFILE, visit.html())).hasSizeGreaterThanOrEqualTo(count);
    }

    @Then("every profile opens on the other site, in a new tab, with a name a screen reader reads out")
    public void profileLinks() {
        List<String> profiles = all(PROFILE, visit.html());
        for (String link : profiles) {
            assertThat(link).contains("target=\"_blank\"").contains("rel=\"noopener\"");
            assertThat(text(link)).as(link).isNotBlank();
        }
    }

    @Then("the page has the title of its front matter in {string}")
    public void frontMatterTitle(String file) {
        assertThat(text(first("<h1[^>]*>(.*?)</h1>", visit.html())))
                .isEqualTo(frontMatter(REAL, file).path("title").asText());
    }

    @Then("the page explains the cookies")
    public void cookies() {
        assertThat(text(visit.html())).containsIgnoringCase("cookie");
    }

    @Then("the page says what is stored, what is measured only with consent, and why")
    public void privacyExplains() {
        assertThat(PRIVACY_CONCEPTS).allSatisfy(concept -> assertThat(text(visit.html())).containsIgnoringCase(concept));
    }

    /** What step 4 names (stores, measures, why), in the words of the page's own source privacy/index.adoc. */
    static final List<String> PRIVACY_CONCEPTS = List.of("thema", "Google Analytics", "toestemming", "betere content");

    @Then("the main content links the home page and the tag overview")
    public void notFoundLinks() {
        assertThat(first("<main[^>]*>(.*?)</main>", visit.html())).contains("href=\"/\"").contains("href=\"/tags/\"");
    }
}
