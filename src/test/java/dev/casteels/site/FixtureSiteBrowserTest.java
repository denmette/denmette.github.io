package dev.casteels.site;

import io.quarkiverse.cucumber.CucumberOptions;
import io.quarkiverse.cucumber.CucumberQuarkusTest;
import io.quarkiverse.roq.testing.RoqAndRoll;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;

/**
 * The scenarios tagged {@code @fixture-site} and {@code @browser}: in a browser on the fixture site, under the security
 * policy of the live site (see {@link BrowserSteps}). Like {@link BuiltSiteTest} they need Chromium, so they are left
 * out of {@code verify} and run with the built site: {@code ./mvnw surefire:test -Dgroups=built-site -Dtests.excluded=}
 */
@TestProfile(FixtureSiteProfile.class)
@RoqAndRoll(port = 18311) // its own port, see RoqServerReady
@Tag("built-site")
@Tag("UC-009")
@Tag("UC-011")
@DisplayName("Browser scenarios (fixture site)")
@CucumberOptions(features = "classpath:features", glue = "dev.casteels.site", tags = "@fixture-site and @browser",
        plugin = "summary")
class FixtureSiteBrowserTest extends CucumberQuarkusTest {
}
