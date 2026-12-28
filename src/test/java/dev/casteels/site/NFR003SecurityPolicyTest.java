package dev.casteels.site;

import io.quarkiverse.cucumber.CucumberOptions;
import io.quarkiverse.cucumber.CucumberQuarkusTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;

/**
 * NFR-003 as Gherkin: runs the scenario of src/test/resources/features/NFR-003-security-policy.feature that reads
 * infra/cloudfront.tf, without the site. The scenarios tagged {@code @built-site} run in {@link BuiltSiteTest}.
 */
@Tag("NFR-003")
@DisplayName("NFR-003 Security Policy")
@CucumberOptions(features = "classpath:features/NFR-003-security-policy.feature", glue = "dev.casteels.site",
        tags = "not @built-site", plugin = "summary")
class NFR003SecurityPolicyTest extends CucumberQuarkusTest {
}
