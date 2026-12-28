package dev.casteels.site;

import io.quarkiverse.cucumber.CucumberOptions;
import io.quarkiverse.cucumber.CucumberQuarkusTest;
import io.quarkiverse.roq.testing.RoqAndRoll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;

/**
 * UC-008 as Gherkin: runs src/test/resources/features/UC-008-meet-the-author.feature against the generated site. The
 * scenarios tagged {@code @fixture-site} run in {@link FixtureSiteTest}, those tagged {@code @built-site} in {@link
 * BuiltSiteTest}.
 */
@RoqAndRoll(port = 18308) // its own port, see RoqServerReady
@Tag("UC-008")
@DisplayName("UC-008 Meet The Author")
@CucumberOptions(features = "classpath:features/UC-008-meet-the-author.feature", glue = "dev.casteels.site",
        tags = "not @fixture-site and not @one-post-site and not @built-site", plugin = "summary")
class UC008MeetTheAuthorTest extends CucumberQuarkusTest {
}
