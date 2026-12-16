package dev.casteels.site;

import io.quarkiverse.cucumber.ScenarioScope;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A script of scripts/ that a scenario runs, with the folders it made for it: the step classes of each script record
 * their result here, and {@link ScriptSteps} checks it. The folders are removed after the scenario.
 */
@ScenarioScope
public class ScriptRun {

    private static final List<String> CHECKED = new ArrayList<>();

    private final List<Path> folders = new ArrayList<>();
    private ScriptRunner.Result result;

    /** A new empty folder for this scenario. */
    public Path folder(String name) {
        try {
            Path folder = Files.createTempDirectory(name);
            folders.add(folder);
            return folder;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Fails when a tool a script needs is missing, once per tool. */
    public void needs(String tool) {
        synchronized (CHECKED) {
            if (!CHECKED.contains(tool)) {
                assertThat(ScriptRunner.available(tool, "--version"))
                        .as("%s is required for validation; see README.md", tool).isTrue();
                CHECKED.add(tool);
            }
        }
    }

    public void ran(ScriptRunner.Result result) {
        this.result = result;
    }

    public ScriptRunner.Result result() {
        assertThat(result).as("the scenario ran no script yet").isNotNull();
        return result;
    }

    public void clean() {
        for (Path folder : folders) {
            try (Stream<Path> files = Files.walk(folder)) {
                files.sorted(Comparator.reverseOrder()).forEach(file -> file.toFile().delete());
            } catch (IOException ignored) {
                // A temporary folder left behind does not change the outcome.
            }
        }
        folders.clear();
    }
}
