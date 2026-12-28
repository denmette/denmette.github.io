package dev.casteels.site;

import io.quarkiverse.cucumber.CucumberOptions;
import io.quarkiverse.cucumber.CucumberQuarkusTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;

/**
 * UC-007 as Gherkin: runs src/test/resources/features/UC-007-publish-post.feature without the site: it checks scripts
 * and files of the repository. The scenarios tagged {@code @fixture-site} run in {@link FixtureSiteTest}, those tagged
 * {@code @built-site} in {@link BuiltSiteTest}.
 */
@Tag("UC-007")
@DisplayName("UC-007 Publish Post")
@CucumberOptions(features = "classpath:features/UC-007-publish-post.feature", glue = "dev.casteels.site",
        tags = "not @fixture-site and not @one-post-site and not @broken-page-site and not @built-site and not @generated-site", plugin = "summary")
class UC007PublishPostTest extends CucumberQuarkusTest {
}
