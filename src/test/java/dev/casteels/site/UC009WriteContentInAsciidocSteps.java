package dev.casteels.site;

import dev.casteels.site.SiteSupport.Post;
import io.cucumber.java.en.Then;
import jakarta.inject.Inject;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.util.stream.Collectors;

import static dev.casteels.site.SiteSupport.*;
import static org.assertj.core.api.Assertions.assertThat;

/** The steps of UC-009 (src/test/resources/features/UC-009-write-content-in-asciidoc.feature) on the rendered pages. */
public class UC009WriteContentInAsciidocSteps {

    @Inject
    Visit visit;

    private Document page() {
        return Jsoup.parse(visit.html());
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

    @Then("the post names its own address as canonical address")
    public void canonical() {
        assertThat(visit.html()).contains("rel=\"canonical\" href=\"" + SITE + visit.path() + "\"");
    }

    @Then("the post describes itself as a blog post")
    public void blogPosting() {
        assertThat(visit.html()).contains("BlogPosting");
    }

    @Then("the post has no collapsible example and no empty example control")
    public void noExample() {
        assertThat(page().select("details, summary, [data-collapsible]")).isEmpty();
        assertThat(visit.html()).doesNotContain("Bekijk het");
    }

    @Then("the headings, list items, links and images written in every published post are in its page")
    public void contentKept() {
        int headings = 0, items = 0, links = 0, images = 0;
        for (Post post : released()) {
            Document page = Jsoup.parse(get(post.path()));
            String prose = page.select(".prose").text().replace('’', '\'').replace('“', '"').replace('”', '"')
                    .replace("…", "...");
            for (String heading : all("(?m)^={2,4} ([^*_`+<\\[]+?)\\s*$", post.body())) {
                assertThat(page.select(".prose h2, .prose h3, .prose h4").eachText().stream()
                        .map(t -> t.replace('’', '\'')).toList()).as("%s: heading", post.folder())
                        .contains(heading.strip().replace('’', '\''));
                headings++;
            }
            int bullets = allMatches(post.body(), "(?m)^\\*{1,3} \\S").size();
            assertThat(page.select(".prose li").size()).as("%s: list items", post.folder())
                    .isGreaterThanOrEqualTo(bullets);
            items += bullets;
            for (String url : all("(?<![\\w:\"])(https?://[^\\s\\[\"]+)\\[[^\\]]+]", post.body())) {
                assertThat(page.select(".prose a[href]").eachAttr("href")).as("%s: link", post.folder())
                        .contains(unescape(url));
                links++;
            }
            for (String image : all("image::([^\\[]+)\\[\"", post.body())) {
                assertThat(page.select(".prose img").eachAttr("src").stream().anyMatch(s -> s.contains(
                        image.substring(image.lastIndexOf('/') + 1).replaceAll("\\.\\w+$", ""))))
                        .as("%s: image %s", post.folder(), image).isTrue();
                images++;
            }
        }
        assertThat(headings).as("headings").isPositive();
        assertThat(items).as("list items").isPositive();
        assertThat(links).as("links").isPositive();
        assertThat(images).as("images").isPositive();
    }

    @Then("the post has a closed example titled {string}")
    public void closedExample(String title) {
        Element details = page().selectFirst("details");
        assertThat(details).isNotNull();
        assertThat(details.hasAttr("open")).isFalse();
        assertThat(details.selectFirst("summary").text()).contains(title);
    }

    @Then("the code of the example is in a block the keyboard can reach")
    public void reachable() {
        assertThat(visit.html()).contains("<pre tabindex=\"0\"", "<code");
    }

    @Then("the example has the numbered explanations {string} and {string} below its code")
    public void numbers(String one, String two) {
        assertThat(visit.html()).contains("<b class=\"conum\">" + one + "</b>", "<b class=\"conum\">" + two + "</b>");
    }

    @Then("the explanations read {string} and {string}")
    public void explanations(String one, String two) {
        assertThat(text(visit.html())).contains(one, two);
    }

    @Then("the numbers are not part of the JSON of the example")
    public void literalJson() {
        Element json = page().select("details pre code").first().clone();
        json.select(".conum").remove();
        String literal = json.wholeText().lines().map(String::stripTrailing).collect(Collectors.joining("\n"))
                .stripTrailing();
        assertThat(literal).isEqualTo("""
                {
                  "@context": "https://schema.org",
                  "@type": "Person",
                  "name": "Voorbeeldpersoon"
                }
                """.stripTrailing());
    }

    @Then("no AsciiDoc markup is left in the page")
    public void noMarkup() {
        assertThat(visit.html()).doesNotContain("[%collapsible]", "&lt;1&gt;");
    }

    @Then("the script in the last code block is shown as code and never run")
    public void literalScript() {
        Document page = page();
        assertThat(page.select(".prose script")).isEmpty();
        assertThat(page.select(".prose pre code").last().wholeText().strip())
                .isEqualTo("<script>alert(\"voorbeeld\")</script>");
    }
}
