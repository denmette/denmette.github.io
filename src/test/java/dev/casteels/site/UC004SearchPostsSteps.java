package dev.casteels.site;

import io.cucumber.java.en.Then;
import jakarta.inject.Inject;

import static dev.casteels.site.SiteSupport.*;
import static org.assertj.core.api.Assertions.assertThat;

/** The steps of UC-004 (src/test/resources/features/UC-004-search-posts.feature) on the head of the generated pages. */
public class UC004SearchPostsSteps {

    @Inject
    Visit visit;

    // UC-004 BR-002: a page with neither description nor summary offers the site's description, at most 240.
    @Then("the search summary of the page is the {word} description of the site, at most {int} characters")
    public void searchSummaryIsSiteDescription(String which, int max) {
        String key = "long".equals(which) ? "descriptionLong" : "description";
        String expected = dataFile(REAL, "blog.yml").get(key).asText();
        String summary = unescape(first("<meta data-pagefind-meta=\"summary:([^\"]*)\"", visit.html()));
        assertThat(summary.codePointCount(0, summary.length())).as(visit.path()).isLessThanOrEqualTo(max);
        if (expected.codePointCount(0, expected.length()) <= max) {
            assertThat(summary).as(visit.path()).isEqualTo(expected);
        } else {
            assertThat(summary).as(visit.path()).startsWith(expected.substring(0, max - 40));
        }
    }

    // UC-004 BR-002: a page with a summary and no description offers its summary, at most 240.
    @Then("the search summary of the page is the summary written in {string} of the fixture site, at most {int} characters")
    public void searchSummaryIsPageSummary(String file, int max) throws Exception {
        String source = java.nio.file.Files.readString(java.nio.file.Path.of("src/test/fixture-site/content", file));
        String expected = first("(?m)^summary:\\s*\"([^\"]*)\"", source);
        String summary = unescape(first("<meta data-pagefind-meta=\"summary:([^\"]*)\"", visit.html()));
        assertThat(summary.codePointCount(0, summary.length())).as(visit.path()).isLessThanOrEqualTo(max);
        assertThat(summary).as(visit.path()).isEqualTo(expected);
    }
}
