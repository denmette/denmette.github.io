package dev.casteels.site;

import io.quarkiverse.cucumber.CucumberOptions;
import io.quarkiverse.cucumber.CucumberQuarkusTest;
import io.quarkiverse.roq.testing.RoqAndRoll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;

/**
 * The scenarios of UC-007 tagged {@code @generated-site}: what the site Roq generates from the released content shows
 * of the rules of publication (BR-010 section addresses, BR-014 only published posts). The scripts and workflows of
 * UC-007 run in {@link UC007PublishPostTest}, the edge cases in {@link FixtureSiteTest}.
 */
@RoqAndRoll(port = 18307) // its own port, see RoqServerReady
@Tag("UC-007")
@DisplayName("UC-007 Publish Post (generated site)")
@CucumberOptions(features = "classpath:features/UC-007-publish-post.feature", glue = "dev.casteels.site",
        tags = "@generated-site", plugin = "summary")
class UC007PublishPostSiteTest extends CucumberQuarkusTest {
}
