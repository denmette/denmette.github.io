package dev.casteels.site;

import dev.casteels.site.SiteSupport.Post;
import io.cucumber.java.en.Then;
import jakarta.inject.Inject;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static dev.casteels.site.SiteSupport.*;
import static io.restassured.RestAssured.when;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The steps of UC-011 (src/test/resources/features/UC-011-view-a-larger-image.feature) on the rendered pages. The
 * steps in a browser are in {@link BrowserSteps}.
 */
public class UC011ViewALargerImageSteps {

    /** A link in the text of a post to an image file next to it: as HTML in a figure, or as an AsciiDoc link. */
    private static final String IMAGE_LINK_IN_TEXT =
            "<a href=\"((?!/|[a-z]+:)[^\"?#]+\\.(?:webp|png|jpe?g))\"|\\blink:((?!/|[a-z]+:)[^\\[\\s]+\\.(?:webp|png|jpe?g))\\[";
    private static final String VIEWER = "a[data-image-viewer]";
    private static final String SCRIPT = "<script src=\"/js/image-viewer.js\" defer></script>";

    @Inject
    Visit visit;

    @Then("every link in a published post to an image of that post is marked to open in the pop-over")
    public void everyLinkMarked() {
        for (Post post : released()) {
            Elements marked = Jsoup.parse(get(post.path())).select(VIEWER);
            for (String name : linkedImages(post)) {
                String href = post.path() + (name.startsWith("./") ? name.substring(2) : name);
                assertThat(marked.select("[href=" + href + "]")).as(post.path() + ": the link to " + name).isNotEmpty();
            }
            assertThat(marked.eachAttr("href")).as(post.path() + ": every link marked for the pop-over")
                    .allMatch(href -> href.startsWith(post.path()));
        }
    }

    @Then("every image such a link leads to is served, with the width and height the link states, and has a description")
    public void everyImageServed() throws IOException {
        for (Post post : released()) {
            for (Element link : Jsoup.parse(get(post.path())).select(VIEWER)) {
                String href = link.attr("href");
                byte[] bytes = when().get(href).then().statusCode(200).extract().asByteArray();
                BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
                assertThat(image).as(href + " is an image").isNotNull();
                assertThat(link.attr("data-image-width")).as(href + " width").isEqualTo("" + image.getWidth());
                assertThat(link.attr("data-image-height")).as(href + " height").isEqualTo("" + image.getHeight());
                assertThat(link.attr("data-image-alt")).as(href + " description").isNotBlank();
            }
        }
    }

    @Then("the links to a larger image are:")
    public void linksAre(List<Map<String, String>> expected) {
        List<Map<String, String>> actual = new ArrayList<>();
        for (Element link : Jsoup.parse(visit.html()).select(VIEWER)) {
            assertThat(link.hasAttr("title")).as("the title became the description, without a tooltip").isFalse();
            assertThat(link.attr("href")).as("the image of the post itself").startsWith(visit.path());
            actual.add(Map.of("text", link.text(), "image", link.attr("href").substring(visit.path().length()),
                    "description", link.attr("data-image-alt"), "width", link.attr("data-image-width"),
                    "height", link.attr("data-image-height")));
        }
        assertThat(actual).isEqualTo(expected);
    }

    // UC-011 A3: a link to an image outside the post's folder stays an ordinary link; one to another site opens in a new tab.
    @Then("the link {string} is an ordinary link that opens in a new tab")
    public void ordinaryLink(String text) {
        Element link = Jsoup.parse(visit.html()).select("main a").stream().filter(a -> a.text().equals(text))
                .findFirst().orElseThrow(() -> new AssertionError("no link " + text));
        assertThat(link.hasAttr("data-image-viewer")).isFalse();
        assertThat(link.attr("target")).isEqualTo("_blank");
    }

    @Then("the link {string} is an ordinary link without the pop-over")
    public void noViewer(String text) {
        Element link = Jsoup.parse(visit.html()).select("main a").stream().filter(a -> a.text().equals(text))
                .findFirst().orElseThrow(() -> new AssertionError("no link " + text));
        assertThat(link.hasAttr("data-image-viewer")).isFalse();
        assertThat(link.hasAttr("data-image-alt")).isFalse();
    }

    @Then("the page loads the script of the pop-over")
    public void loadsScript() {
        assertThat(visit.html()).contains(SCRIPT);
        when().get("/js/image-viewer.js").then().statusCode(200);
    }

    private static List<String> linkedImages(Post post) {
        List<String> names = new ArrayList<>();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(IMAGE_LINK_IN_TEXT).matcher(post.body());
        while (m.find()) {
            names.add(m.group(1) != null ? m.group(1) : m.group(2));
        }
        return names;
    }
}
