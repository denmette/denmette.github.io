package dev.casteels.site;

import dev.casteels.site.SiteSupport.Post;
import io.cucumber.java.en.Then;
import jakarta.inject.Inject;

import java.time.LocalDate;
import java.time.OffsetDateTime;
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

    /** The date the sitemap states for an address, in Brussels, or null when the address is not in it. */
    private static LocalDate sitemapDate(String path) {
        String value = firstMatch(get("/sitemap.xml"), "<loc>" + java.util.regex.Pattern.quote(SITE + path)
                + "</loc>\\s*<lastmod>([^<]+)</lastmod>");
        return value == null ? null : OffsetDateTime.parse(value).atZoneSameInstant(BRUSSELS).toLocalDate();
    }

    private static LocalDate stated(Post post) {
        return post.lastmod().isBefore(post.date()) ? post.date() : post.lastmod();
    }

    @Then("the sitemap dates the fixture post {string} at its own date, not at its earlier last change")
    public void postNotBeforeItsDate(String folder) {
        Post post = SiteSteps.fixturePost(folder);
        assertThat(post.lastmod()).as("the post states a last change before its date").isBefore(post.date());
        assertThat(sitemapDate(post.path())).isEqualTo(post.date());
    }

    @Then("the sitemap dates every published fixture post at its last change date or its date, whichever is later")
    public void fixturePostsNotBeforeTheirDate() {
        for (Post post : released(FIXTURE)) {
            assertThat(sitemapDate(post.path())).as(post.folder()).isEqualTo(stated(post));
        }
    }

    @Then("the sitemap dates every published post at its last change date or its date, whichever is later")
    public void postsNotBeforeTheirDate() {
        for (Post post : released()) {
            assertThat(sitemapDate(post.path())).as(post.folder()).isEqualTo(stated(post));
        }
    }

    @Then("the sitemap dates the tag page {string} at the newest post with that tag")
    public void tagPageDate(String path) {
        String tag = path.replaceAll("^/tags/|/$", "");
        LocalDate newest = taggedWith(FIXTURE, tag).stream().map(UC007PublishPostSteps::stated)
                .max(Comparator.naturalOrder()).orElseThrow();
        assertThat(sitemapDate(path)).isEqualTo(newest);
    }

    @Then("the sitemap dates the page {string} of {string} at the last commit that changed its source")
    public void pageDate(String path, String file) throws Exception {
        // The oracle is Git itself: the author date of the last commit that added or changed the file.
        Process git = new ProcessBuilder("git", "log", "-1", "--diff-filter=AM", "--format=%aI", "--",
                file).redirectErrorStream(true).start();
        String date = new String(git.getInputStream().readAllBytes()).strip();
        assertThat(git.waitFor()).isZero();
        assertThat(date).as("the source of the page is committed").isNotBlank();
        assertThat(sitemapDate(path))
                .isEqualTo(OffsetDateTime.parse(date).atZoneSameInstant(BRUSSELS).toLocalDate());
    }

    @Then("the contribution guide {string} names each rule, in Dutch, with the words it is known by:")
    public void contributionGuide(String file, io.cucumber.datatable.DataTable table) throws Exception {
        String guide = java.nio.file.Files.readString(java.nio.file.Path.of(file));
        assertThat(guide).as(file).contains("Bijdragen aan casteels.dev");
        for (java.util.Map<String, String> row : table.asMaps()) {
            String rule = row.get("rule");
            assertThat(guide).as(rule + " is named").contains("(" + rule + ")");
            for (String word : row.get("words").split(",\\s*")) {
                assertThat(guide).as(rule + ": " + word).containsIgnoringCase(word);
            }
        }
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
