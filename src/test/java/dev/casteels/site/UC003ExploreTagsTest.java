package dev.casteels.site;

import com.fasterxml.jackson.databind.JsonNode;
import dev.casteels.site.SiteSupport.Post;
import io.quarkiverse.roq.testing.RoqAndRoll;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static dev.casteels.site.SiteSupport.*;
import static io.restassured.RestAssured.when;
import static org.assertj.core.api.Assertions.assertThat;

/** UC-003 on the released content: the tag overview and the page of every tag. */
@QuarkusTest
@RoqAndRoll(port = 18303) // its own port, see RoqServerReady
@Tag("UC-003")
@DisplayName("UC-003 Explore Tags")
class UC003ExploreTagsTest {

    @Test
    @DisplayName("Step 2, BR-002, BR-003: the overview lists every tag of a published post, alphabetically, with title, description and count")
    void overview() {
        String html = get("/tags/");
        List<String> expected = releasedTags(REAL);
        assertThat(all("href=\"/tags/([^/\"]+)/\">\\s*<span class=\"space-y-1\">", html)).isEqualTo(expected);
        JsonNode tags = tags(REAL);
        for (String tag : expected) {
            String card = first("href=\"/tags/" + tag + "/\">(.*?)</a>", html);
            assertThat(text(card)).as(tag).isEqualTo(tags.path(tag).path("title").asText() + " "
                    + tags.path(tag).path("description").asText() + " " + taggedWith(REAL, tag).size());
        }
    }

    @Test
    @DisplayName("Step 4, BR-001: a tag page shows the title and description of the tag and its posts, newest first")
    void tagPage() {
        JsonNode tags = tags(REAL);
        for (String tag : releasedTags(REAL)) {
            String html = get("/tags/" + tag + "/");
            assertThat(text(first("<h1[^>]*>(.*?)</h1>", html))).isEqualTo(tags.path(tag).path("title").asText());
            assertThat(text(first("(<header class=\"space-y-1\">.*?</header>)", html)))
                    .contains(tags.path(tag).path("description").asText());
            List<Post> posts = taggedWith(REAL, tag);
            assertThat(cardLinks(html)).as(tag).isEqualTo(posts.stream().limit(5).map(Post::path).toList());
            if (posts.size() <= 5) {
                when().get("/tags/" + tag + "/page/2/").then().statusCode(404);
            }
        }
    }

    @Test
    @DisplayName("BR-003: a tag that only unpublished posts use has no page")
    void tagOfUnpublishedPostsOnly() {
        List<String> released = releasedTags(REAL);
        List<String> onlyUnreleased = unreleased(REAL).stream().flatMap(p -> p.tags().stream())
                .filter(t -> !released.contains(t)).distinct().toList();
        for (String tag : onlyUnreleased) {
            when().get("/tags/" + tag + "/").then().statusCode(404);
        }
        String overview = get("/tags/");
        onlyUnreleased.forEach(t -> assertThat(overview).doesNotContain("href=\"/tags/" + t + "/\""));
    }
}
