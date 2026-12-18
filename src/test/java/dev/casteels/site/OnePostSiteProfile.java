package dev.casteels.site;

import java.nio.file.Path;

/** A complete Roq site with exactly one published post (src/test/one-post-site/), for a post with nothing to continue with. */
public class OnePostSiteProfile extends FixtureSiteProfile {

    @Override
    protected Path source() {
        return Path.of("src/test/one-post-site");
    }

    @Override
    protected Path target() {
        return Path.of("target/one-post-site");
    }
}
