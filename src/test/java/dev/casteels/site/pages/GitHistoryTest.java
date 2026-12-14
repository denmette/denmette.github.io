package dev.casteels.site.pages;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GitHistoryTest {

    private static final String ORIGINAL = "2024-01-01T12:00:00+01:00";
    private static final String MOVED = "2025-01-01T12:00:00+01:00";
    private static final String CHANGED = "2025-02-01T12:00:00+01:00";

    @TempDir
    Path repository;

    @BeforeEach
    void originalSite() throws Exception {
        git("init", "-q");
        git("config", "user.name", "Test");
        git("config", "user.email", "test@example.org");
        git("config", "commit.gpgsign", "false");
        Files.createDirectories(repository.resolve("content/posts/example"));
        Files.writeString(repository.resolve("content/privacy.md"), "Privacy policy.");
        Files.writeString(repository.resolve("content/posts/example/index.md"), "---\ntitle: Example\n---\nOriginal text.");
        commit(ORIGINAL);
    }

    @Test
    void movingTheSiteKeepsFileAndVisiblePostDates() throws Exception {
        Path site = moveSite();
        assertThat(GitHistory.lastChanges(site).get("content/privacy.md")).isEqualTo(ZonedDateTime.parse(ORIGINAL));
        assertThat(VisibleChanges.read(site).get("content/posts/example/")).isEqualTo(ZonedDateTime.parse(ORIGINAL));
    }

    @Test
    void editsAfterTheMoveAdvanceDates() throws Exception {
        Path site = moveSite();
        Files.writeString(site.resolve("content/privacy.md"), "Updated privacy policy.");
        Files.writeString(site.resolve("content/posts/example/index.md"), "---\ntitle: Example\n---\nUpdated text.");
        commit(CHANGED);
        assertThat(GitHistory.lastChanges(site).get("content/privacy.md")).isEqualTo(ZonedDateTime.parse(CHANGED));
        assertThat(VisibleChanges.read(site).get("content/posts/example/")).isEqualTo(ZonedDateTime.parse(CHANGED));
    }

    @Test
    void asciidocPostHistoryFollowsRenamesAndLaterEdits() throws Exception {
        Path markdown = repository.resolve("content/posts/example/index.md");
        Path asciidoc = markdown.resolveSibling("index.adoc");
        Files.move(markdown, asciidoc);
        commit(MOVED);
        assertThat(VisibleChanges.read(repository).get("content/posts/example/"))
                .isEqualTo(ZonedDateTime.parse(ORIGINAL));
        Files.writeString(asciidoc, "---\ntitle: Example\n---\nUpdated text.");
        commit(CHANGED);
        assertThat(VisibleChanges.read(repository).get("content/posts/example/"))
                .isEqualTo(ZonedDateTime.parse(CHANGED));
    }

    private Path moveSite() throws Exception {
        Path site = Files.createDirectory(repository.resolve("site"));
        Files.move(repository.resolve("content"), site.resolve("content"));
        commit(MOVED);
        return site;
    }

    private void commit(String date) throws Exception {
        git("add", ".");
        var builder = command("commit", "-q", "-m", "Fixture change");
        builder.environment().put("GIT_AUTHOR_DATE", date);
        builder.environment().put("GIT_COMMITTER_DATE", date);
        run(builder);
    }

    private void git(String... args) throws Exception {
        run(command(args));
    }

    private ProcessBuilder command(String... args) {
        List<String> command = new ArrayList<>(List.of("git"));
        command.addAll(List.of(args));
        return new ProcessBuilder(command).directory(repository.toFile()).redirectErrorStream(true);
    }

    private static void run(ProcessBuilder builder) throws Exception {
        Process process = builder.start();
        String output = new String(process.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        assertThat(process.waitFor()).as(output).isZero();
    }
}
