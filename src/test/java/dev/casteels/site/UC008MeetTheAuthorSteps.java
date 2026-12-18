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

    /** What BR-002 names, in the words of the page's own source privacy/index.adoc. */
    static final List<String> PRIVACY_STORED = List.of("je gekozen thema", "je keuze over cookies", "onthouden");
    static final List<String> PRIVACY_MEASURING = List.of("Alleen als jij toestemming geeft", "Google Analytics", "Zonder toestemming wordt er niets geladen",
            "anoniem", "populair");
    static final List<String> PRIVACY_CHANGE = List.of("Cookievoorkeuren", "in de footer", "op elk moment");

    @Then("the page names what the site keeps on the Reader's device: the colour theme and the choice about cookies")
    public void privacyStored() {
        assertThat(PRIVACY_STORED).allSatisfy(w -> assertThat(text(visit.html())).containsIgnoringCase(w));
    }

    @Then("the page says that Google Analytics is loaded only after the Reader agreed, and what it measures")
    public void privacyMeasuring() {
        assertThat(PRIVACY_MEASURING).allSatisfy(w -> assertThat(text(visit.html())).containsIgnoringCase(w));
    }

    @Then("the page tells how to change the choice at any time through the cookie preferences in the footer")
    public void privacyChange() {
        assertThat(PRIVACY_CHANGE).allSatisfy(w -> assertThat(text(visit.html())).containsIgnoringCase(w));
    }

    static final List<String> PRIVACY_CONCEPTS = java.util.stream.Stream
            .of(PRIVACY_STORED, PRIVACY_MEASURING, PRIVACY_CHANGE).flatMap(List::stream).toList();
}
