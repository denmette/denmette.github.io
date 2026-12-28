package dev.casteels.site;

import io.quarkiverse.cucumber.CucumberOptions;
import io.quarkiverse.cucumber.CucumberQuarkusTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;

/**
 * UC-006 as Gherkin: runs src/test/resources/features/UC-006-give-analytics-consent.feature without the site: it
 * checks scripts and files of the repository. The scenarios tagged {@code @fixture-site} run in {@link
 * FixtureSiteTest}, those tagged {@code @built-site} in {@link BuiltSiteTest}.
 */
@Tag("UC-006")
@DisplayName("UC-006 Give Analytics Consent")
@CucumberOptions(features = "classpath:features/UC-006-give-analytics-consent.feature", glue = "dev.casteels.site",
        tags = "not @fixture-site and not @one-post-site and not @built-site", plugin = "summary")
class UC006AnalyticsConsentTest extends CucumberQuarkusTest {
}
