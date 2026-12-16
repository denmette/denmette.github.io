package dev.casteels.site;

import dev.casteels.site.SiteSupport.Post;
import io.cucumber.java.en.Then;

import java.util.Comparator;

import static dev.casteels.site.SiteSupport.*;
import static org.assertj.core.api.Assertions.assertThat;

/** The steps of UC-007 about the addresses and dates of the built site, on the fixture site (BR-005, BR-007). */
public class UC007PublishPostSteps {

    @Then("the fixture post {string} has the alias {string}")
    public void alias(String folder, String alias) {
        assertThat(SiteSteps.fixturePost(folder).aliases()).containsExactly(alias);
    }

    @Then("{string} leads to the fixture post {string}")
    public void redirect(String alias, String folder) {
        assertThat(get(alias)).containsPattern("http-equiv=\"refresh\" content=\"0; ?url=[^\"]*"
                + SiteSteps.fixturePost(folder).path());
    }

    @Then("the sitemap lists the fixture post {string} and not {string}")
    public void sitemapListsNewAddress(String folder, String alias) {
        assertThat(get("/sitemap.xml")).contains(SITE + SiteSteps.fixturePost(folder).path()).doesNotContain(alias);
    }

    @Then("the sitemap dates the fixture post {string} at its last change date")
    public void postDate(String folder) {
        Post post = SiteSteps.fixturePost(folder);
        assertThat(first("<loc>" + SITE + post.path() + "</loc>\\s*<lastmod>([^<]+)</lastmod>", get("/sitemap.xml")))
                .startsWith(post.lastmod().toString());
    }

    @Then("the sitemap dates the home page at the newest last change of a published fixture post")
    public void homeDate() {
        assertThat(first("<loc>" + SITE + "/</loc>\\s*<lastmod>([^<]+)</lastmod>", get("/sitemap.xml")))
                .startsWith(released(FIXTURE).stream().map(Post::lastmod).max(Comparator.naturalOrder()).orElseThrow()
                        .toString());
    }
}
