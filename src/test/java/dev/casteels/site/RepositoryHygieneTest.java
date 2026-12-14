package dev.casteels.site;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RepositoryHygieneTest {

    @Test
    void generatedOutputAndRetiredSourceRootsAreNotTracked() throws Exception {
        var result = ScriptRunner.run(Path.of("."), Map.of(), List.of("git", "ls-files", "-z"));
        assertThat(result.exitCode()).as("git ls-files: %s", result.err()).isZero();

        var generatedOrRetiredDirectories = List.of("target/", "node_modules/", "public/", "resources/_gen/",
                "old/", "themes/", "archetypes/", "layouts/", "content/", "data/", "templates/", "static/", "web/", "config/");
        var retiredFiles = Set.of("hugo.toml", "hugo.yaml", "hugo.yml", "hugo_stats.json", ".hugo_build.lock");
        var unwanted = Arrays.stream(result.out().split("\\x00"))
                .filter(path -> retiredFiles.contains(path)
                        || generatedOrRetiredDirectories.stream().anyMatch(path::startsWith))
                .toList();

        assertThat(unwanted)
                .as("Website sources belong in site/, configuration in src/main/resources, and the redirect on gh-pages; do not track generated output")
                .isEmpty();
    }
}
