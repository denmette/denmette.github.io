package dev.casteels.site;

import io.quarkiverse.cucumber.CucumberOptions;
import io.quarkiverse.cucumber.CucumberQuarkusTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;

/**
 * The scenarios of every use case tagged {@code @built-site}: in a browser, on the finished site of target/roq/ with
 * its search index, under the security policy of the live site (see {@link BrowserSteps}). They need the generator and
 * Pagefind to have run, so they are left out of {@code verify}:
 * {@code ./mvnw surefire:test -Dgroups=built-site -Dtests.excluded=}
 */
@Tag("built-site")
@Tag("NFR-001")
@Tag("NFR-003")
@Tag("UC-001")
@Tag("UC-002")
@Tag("UC-003")
@Tag("UC-004")
@Tag("UC-005")
@Tag("UC-006")
@Tag("UC-008")
@Tag("UC-010")
@DisplayName("Browser scenarios (built site)")
@CucumberOptions(features = "classpath:features", glue = "dev.casteels.site", tags = "@built-site",
        plugin = "summary")
class BuiltSiteTest extends CucumberQuarkusTest {
}
