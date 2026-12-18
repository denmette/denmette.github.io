package dev.casteels.site;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * The one-post site with one page that cannot render: a template that fails while it renders. Separate
 * from the other fixture sites, so the normal builds stay whole (UC-007 A2).
 */
public class BrokenPageSiteProfile extends OnePostSiteProfile {

    @Override
    protected Path target() {
        return Path.of("target/broken-page-site");
    }

    @Override
    public Map<String, String> getConfigOverrides() {
        Map<String, String> overrides = super.getConfigOverrides();
        try {
            Path layout = target().resolve("templates/layouts/kapot.html");
            Files.createDirectories(layout.getParent());
            Files.writeString(layout, "<p>{=page.title.substring(99)}</p>\n");
            Files.writeString(target().resolve("content/kapot.html"), "---\nlayout: kapot\n---\nTekst.\n");
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot add the broken page", e);
        }
        // the generation writes its output here, never over the real build in target/roq
        return Map.of("quarkus.roq.dir", overrides.get("quarkus.roq.dir"),
                "quarkus.roq.generator.output-dir", "broken-page-site-out");
    }
}
