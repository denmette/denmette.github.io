package dev.casteels.site;

import io.quarkiverse.cucumber.CucumberOptions;
import io.quarkiverse.cucumber.CucumberQuarkusTest;
import io.quarkiverse.roq.testing.RoqAndRoll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;

/**
 * UC-004 as Gherkin: runs src/test/resources/features/UC-004-search-posts.feature against the generated site. The
 * scenarios that search in a browser are tagged {@code @built-site} and run in {@link BuiltSiteTest}.
 */
@RoqAndRoll(port = 18304) // its own port, see RoqServerReady
@Tag("UC-004")
@DisplayName("UC-004 Search Posts")
@CucumberOptions(features = "classpath:features/UC-004-search-posts.feature", glue = "dev.casteels.site",
        tags = "not @fixture-site and not @one-post-site and not @built-site", plugin = "summary")
class UC004SearchPostsTest extends CucumberQuarkusTest {
}
