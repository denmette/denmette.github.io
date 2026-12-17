package dev.casteels.site;

import dev.casteels.site.SiteSupport.Post;
import io.cucumber.java.en.Then;
import jakarta.inject.Inject;

import java.util.Comparator;
import java.util.List;

import static dev.casteels.site.SiteSupport.*;
import static org.assertj.core.api.Assertions.assertThat;

/** The steps of UC-007 about the addresses and dates of the built site, on the fixture site (BR-005, BR-007). */
public class UC007PublishPostSteps {

    @Inject
    Visit visit;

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

    @Then("every section address a published post names explicitly is an anchor on its page")
    public void sectionAddresses() {
        for (Post post : released()) {
            String html = get(post.path());
            for (String id : all("(?m)^\\[id=\"([^\"]+)\"]$", post.body())) {
                assertThat(html).as(post.path() + "#" + id).contains("id=\"" + id + "\"");
            }
        }
    }

    @Then("the section address {string} the post names explicitly is an anchor on its page")
    public void sectionAddress(String id) {
        assertThat(visit.html()).contains("id=\"" + id + "\"");
    }

    @Then("the fixture posts {string} and {string} are in no feed and no related or neighbouring post")
    public void fixtureNotInFeedsOrNeighbours(String draft, String future) {
        for (Post post : List.of(SiteSteps.fixturePost(draft), SiteSteps.fixturePost(future))) {
            assertThat(get("/index.xml")).doesNotContain(post.path());
            for (Post other : released(FIXTURE)) {
                assertThat(get(other.path())).as(other.path()).doesNotContain("href=\"" + post.path() + "\"");
            }
        }
    }

    @Then("the post names its own address as canonical address")
    public void canonical() {
        assertThat(visit.html()).contains("rel=\"canonical\" href=\"" + SITE + visit.path() + "\"");
    }

    @Then("the post describes itself as a blog post")
    public void blogPosting() {
        assertThat(visit.html()).contains("BlogPosting");
    }
}
