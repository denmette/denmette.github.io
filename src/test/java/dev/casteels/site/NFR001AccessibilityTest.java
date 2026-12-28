package dev.casteels.site;

import io.quarkiverse.cucumber.CucumberOptions;
import io.quarkiverse.cucumber.CucumberQuarkusTest;
import io.quarkiverse.roq.testing.RoqAndRoll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;

/**
 * NFR-001 as Gherkin: runs the scenarios of src/test/resources/features/NFR-001-accessibility.feature that read the
 * generated site (the skip link, the landmarks, the first-level heading, the current page in the main menu). The
 * scenarios tagged {@code @built-site} run in {@link BuiltSiteTest}.
 */
@RoqAndRoll(port = 18331) // its own port, see RoqServerReady
@Tag("NFR-001")
@DisplayName("NFR-001 Accessibility")
@CucumberOptions(features = "classpath:features/NFR-001-accessibility.feature", glue = "dev.casteels.site",
        tags = "not @built-site", plugin = "summary")
class NFR001AccessibilityTest extends CucumberQuarkusTest {
}
