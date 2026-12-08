package dev.casteels.site;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The fixture site (see {@link FixtureSiteProfile}) needs the site's own list pages and sitemap: Roq reads one content
 * folder and does not follow symbolic links, so they are copies. They must stay the pages the site serves, or the
 * fixture tests would check an old version.
 */
class FixtureSiteTest {

    private static final Path SITE = Path.of("content");
    private static final Path FIXTURE = Path.of("src/test/fixture-site/content");
    private static final List<String> COPIES = List.of("404.html", "artikels.html", "index.html", "sitemap.xml",
            "tags/index.html");

    @Test
    void listPagesAreCopiesOfTheSite() throws IOException {
        for (String page : COPIES) {
            assertThat(Files.readString(FIXTURE.resolve(page)))
                    .as("%s changed: copy content/%s to %s again", page, page, FIXTURE)
                    .isEqualTo(Files.readString(SITE.resolve(page)));
        }
        for (String data : List.of("blog.yml", "icons.yml")) {
            assertThat(Files.readString(Path.of("src/test/fixture-site/data").resolve(data)))
                    .as("data/%s changed: copy it to the fixture site again", data)
                    .isEqualTo(Files.readString(Path.of("data").resolve(data)));
        }
    }
}
