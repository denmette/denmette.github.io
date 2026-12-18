package dev.casteels.site;

import io.quarkiverse.cucumber.CucumberOptions;
import io.quarkiverse.cucumber.CucumberQuarkusTest;
import io.quarkiverse.roq.testing.RoqAndRoll;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;

/**
 * The scenarios tagged {@code @broken-page-site}: a site with one page that does not render (see
 * {@link BrokenPageSiteProfile}), generated the way the publication does.
 */
@TestProfile(BrokenPageSiteProfile.class)
@RoqAndRoll(port = 18316) // its own port, see RoqServerReady
@Tag("UC-007")
@DisplayName("A site with a page that does not render")
@CucumberOptions(features = "classpath:features", glue = "dev.casteels.site",
        tags = "@broken-page-site", plugin = "summary")
class BrokenPageSiteTest extends CucumberQuarkusTest {
}
