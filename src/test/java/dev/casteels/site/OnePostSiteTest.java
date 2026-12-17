package dev.casteels.site;

import io.quarkiverse.cucumber.CucumberOptions;
import io.quarkiverse.cucumber.CucumberQuarkusTest;
import io.quarkiverse.roq.testing.RoqAndRoll;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;

/**
 * The scenarios tagged {@code @one-post-site}: a site with exactly one published post (src/test/one-post-site/, see
 * {@link OnePostSiteProfile}), where the post has no related, no newer and no older post.
 */
@TestProfile(OnePostSiteProfile.class)
@RoqAndRoll(port = 18312) // its own port, see RoqServerReady
@Tag("UC-001")
@Tag("UC-002")
@DisplayName("A site with one post")
@CucumberOptions(features = "classpath:features", glue = "dev.casteels.site",
        tags = "@one-post-site", plugin = "summary")
class OnePostSiteTest extends CucumberQuarkusTest {
}
