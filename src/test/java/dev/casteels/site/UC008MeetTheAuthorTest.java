package dev.casteels.site;

import io.quarkiverse.roq.testing.RoqAndRoll;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static dev.casteels.site.SiteSupport.*;
import static org.assertj.core.api.Assertions.assertThat;

/** UC-008: the page about the author, the privacy page and the page for an unknown address. */
@QuarkusTest
@RoqAndRoll(port = 18308) // its own port, see RoqServerReady
@Tag("UC-008")
@DisplayName("UC-008 Meet The Author")
class UC008MeetTheAuthorTest {

    @Test
    @DisplayName("Step 2, BR-001: the about page shows the portrait with its size, and every profile opens elsewhere with a name")
    void aboutPage() {
        String html = get("/over-mij/");
        assertThat(text(first("<h1[^>]*>(.*?)</h1>", html))).isNotBlank();
        String portrait = first("(<img\\b[^>]*avatar[^>]*>)", html);
        assertThat(portrait).containsPattern("width=\"\\d+\"").containsPattern("height=\"\\d+\"")
                .containsPattern("alt=\"[^\"]+\"");
        java.util.List<String> profiles = all("(<a\\b[^>]*href=\"https://(?:github\\.com|www\\.linkedin\\.com|bsky\\.app|x\\.com)/[^\"]*\".*?</a>)", html);
        assertThat(profiles).hasSizeGreaterThanOrEqualTo(4);
        for (String link : profiles) {
            assertThat(link).contains("target=\"_blank\"").contains("rel=\"noopener\"");
            assertThat(text(link)).as(link).isNotBlank();
        }
    }

    @Test
    @DisplayName("Step 4: the privacy page explains what is stored and measured")
    void privacyPage() {
        String html = get("/privacy/");
        assertThat(text(first("<h1[^>]*>(.*?)</h1>", html))).isEqualTo(frontMatter(REAL, "privacy/index.adoc")
                .path("title").asText());
        assertThat(text(html)).containsIgnoringCase("cookie");
    }

    @Test
    @DisplayName("A1: the page for an unknown address links to the home page and the tags")
    void unknownAddress() {
        String html = first("<main[^>]*>(.*?)</main>", get("/404.html"));
        assertThat(html).contains("href=\"/\"").contains("href=\"/tags/\"");
    }
}
