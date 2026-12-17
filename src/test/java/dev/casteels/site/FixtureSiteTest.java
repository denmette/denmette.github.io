package dev.casteels.site;

import io.quarkiverse.cucumber.CucumberOptions;
import io.quarkiverse.cucumber.CucumberQuarkusTest;
import io.quarkiverse.roq.testing.RoqAndRoll;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;

/**
 * The scenarios of every use case tagged {@code @fixture-site}: the edge cases the released content has no example of,
 * on the fixture site (src/test/fixture-site/, see {@link FixtureSiteProfile}): a tag with more than one page, a draft
 * and a future post, a moved post, a post without summary, a post changed later, a tag missing from the tag list and an
 * AsciiDoc post with an annotated example.
 */
@TestProfile(FixtureSiteProfile.class)
@RoqAndRoll(port = 18310) // its own port, see RoqServerReady
@Tag("UC-001")
@Tag("UC-002")
@Tag("UC-003")
@Tag("UC-005")
@Tag("UC-007")
@Tag("UC-009")
@Tag("UC-010")
@Tag("UC-011")
@DisplayName("Edge cases (fixture site)")
@CucumberOptions(features = "classpath:features", glue = "dev.casteels.site",
        tags = "@fixture-site and not @browser", plugin = "summary")
class FixtureSiteTest extends CucumberQuarkusTest {
}
