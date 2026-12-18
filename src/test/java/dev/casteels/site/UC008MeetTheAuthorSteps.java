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

    // UC-008 Step 2: the roles line names a role and its organisation of person.memberOf in site/data/blog.yml.
    @Then("the page shows the roles of the author written in {string} of the site data")
    public void roles(String key) {
        var members = dataFile(REAL, "blog.yml").path("person").path(key);
        assertThat(members.size()).isPositive();
        String roles = text(first("<h1[^>]*>.*?</h1>\\s*<p[^>]*>(.*?)</p>", visit.html()));
        var entry = members.get(0);
        assertThat(roles).contains(entry.path("roleName").asText()).contains(entry.path("name").asText());
        for (var member : members) {
            assertThat(text(visit.html())).contains(member.path("name").asText());
        }
    }

    // UC-008 Step 2: the story is the body of site/content/over-mij/index.adoc.
    @Then("the page shows the story written in {string}, section by section")
    public void story(String file) throws Exception {
        List<String> sections = java.nio.file.Files.readAllLines(java.nio.file.Path.of("site/content", file)).stream()
                .filter(l -> l.startsWith("== ")).map(l -> l.substring(3).strip()).toList();
        assertThat(sections).isNotEmpty();
        List<String> headings = all("<h2[^>]*>(.*?)</h2>", visit.html()).stream().map(h -> text(h)).toList();
        assertThat(headings).containsAll(sections);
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
