package dev.casteels.site;

import io.quarkiverse.cucumber.CucumberOptions;
import io.quarkiverse.cucumber.CucumberQuarkusTest;
import io.quarkiverse.roq.testing.RoqAndRoll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;

/**
 * UC-005 as Gherkin: runs src/test/resources/features/UC-005-index-the-site.feature against the generated site. The
 * scenarios tagged {@code @fixture-site} run in {@link FixtureSiteTest}, those tagged {@code @built-site} in {@link
 * BuiltSiteTest}.
 */
@RoqAndRoll(port = 18305) // its own port, see RoqServerReady
@Tag("UC-005")
@DisplayName("UC-005 Index The Site")
@CucumberOptions(features = "classpath:features/UC-005-index-the-site.feature", glue = "dev.casteels.site",
        tags = "not @fixture-site and not @one-post-site and not @built-site", plugin = "summary")
class UC005IndexTheSiteTest extends CucumberQuarkusTest {
}
