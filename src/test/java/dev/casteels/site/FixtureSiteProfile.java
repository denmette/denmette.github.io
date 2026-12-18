package dev.casteels.site;

import io.quarkus.test.junit.QuarkusTestProfile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Comparator;
import java.util.Map;

/** A complete Roq fixture site, assembled with the production templates and synthetic posts. */
public class FixtureSiteProfile implements QuarkusTestProfile {

    /** The synthetic content laid over the production templates; a profile of another small site names its own. */
    protected Path source() {
        return Path.of("src/test/fixture-site");
    }

    /** Where the site is assembled. */
    protected Path target() {
        return Path.of("target/fixture-site");
    }

    @Override
    public Map<String, String> getConfigOverrides() {
        Path fixture = target();
        try {
            if (Files.exists(fixture)) {
                try (var files = Files.walk(fixture)) {
                    for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                        Files.delete(file);
                    }
                }
            }
            for (String folder : List.of("templates", "static", "data")) {
                copy(Path.of("site", folder), fixture.resolve(folder));
            }
            for (String page : List.of("404.html", "artikels.html", "index.html", "index.xml", "sitemap.xml", "tags/index.html")) {
                copy(Path.of("site/content", page), fixture.resolve("content").resolve(page));
            }
            copy(source(), fixture);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot assemble the fixture site", e);
        }
        return Map.of("quarkus.roq.dir", fixture.toString());
    }

    private static void copy(Path source, Path target) throws IOException {
        if (Files.isRegularFile(source)) {
            Files.createDirectories(target.getParent());
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            return;
        }
        try (var files = Files.walk(source)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                copy(file, target.resolve(source.relativize(file)));
            }
        }
    }
}
