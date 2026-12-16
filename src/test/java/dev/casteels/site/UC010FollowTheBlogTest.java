package dev.casteels.site;

import io.quarkiverse.cucumber.CucumberOptions;
import io.quarkiverse.cucumber.CucumberQuarkusTest;
import io.quarkiverse.roq.testing.RoqAndRoll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;

/**
 * UC-010 as Gherkin: runs src/test/resources/features/UC-010-follow-the-blog.feature against the generated site, with
 * the steps of {@link UC010FollowTheBlogSteps}.
 */
@RoqAndRoll(port = 18320) // its own port, see RoqServerReady
@Tag("UC-010")
@DisplayName("UC-010 Follow The Blog")
@CucumberOptions(features = "classpath:features/UC-010-follow-the-blog.feature", glue = "dev.casteels.site",
        plugin = "summary")
class UC010FollowTheBlogTest extends CucumberQuarkusTest {
}
