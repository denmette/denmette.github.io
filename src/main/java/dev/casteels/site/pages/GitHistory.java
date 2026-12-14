package dev.casteels.site.pages;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.Map;

/** Repository history stays rooted at Git, even when the Roq site lives in a subdirectory. */
final class GitHistory {

    private GitHistory() {
    }

    static Path root(Path siteDir) throws IOException, InterruptedException {
        Process git = new ProcessBuilder("git", "rev-parse", "--show-toplevel").directory(siteDir.toFile())
                .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        String root = new String(git.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
        if (git.waitFor() != 0 || root.isEmpty()) {
            throw new IOException("No Git repository for " + siteDir);
        }
        return Path.of(root);
    }

    /**
     * Latest file changes, carrying the original author date across pure renames.
     * Author dates stay stable when commits are rebased; committer dates do not.
     */
    static Map<String, ZonedDateTime> lastChanges(Path siteDir) {
        try {
            Path root = root(siteDir);
            Process git = new ProcessBuilder("git", "log", "--reverse", "--raw", "-M", "--no-abbrev", "--format=@%aI")
                    .directory(root.toFile()).redirectError(ProcessBuilder.Redirect.DISCARD).start();
            String log = new String(git.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (git.waitFor() != 0) {
                return Map.of();
            }
            Map<String, ZonedDateTime> changed = new HashMap<>();
            ZonedDateTime date = null;
            for (String line : log.split("\n")) {
                if (line.startsWith("@")) {
                    date = ZonedDateTime.parse(line.substring(1));
                } else if (line.startsWith(":") && date != null) {
                    String[] fields = line.split("\t");
                    String[] metadata = fields[0].split(" ");
                    String path = fields[fields.length - 1];
                    String status = metadata[4];
                    if (status.startsWith("R")) {
                        ZonedDateTime previous = changed.remove(fields[1]);
                        changed.put(path, status.equals("R100") && previous != null ? previous : date);
                    } else if (status.equals("D")) {
                        changed.remove(path);
                    } else {
                        changed.put(path, date);
                    }
                }
            }
            return relativeTo(siteDir, root, changed);
        } catch (IOException | RuntimeException noHistory) {
            return Map.of();
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return Map.of();
        }
    }

    static Map<String, ZonedDateTime> relativeTo(Path siteDir, Path root, Map<String, ZonedDateTime> history) throws IOException {
        Map<String, ZonedDateTime> relative = new HashMap<>();
        Path site = siteDir.toRealPath();
        history.forEach((path, date) -> {
            String name = site.relativize(root.resolve(path).normalize()).toString().replace('\\', '/');
            relative.put(path.endsWith("/") ? name + "/" : name, date);
        });
        return relative;
    }
}
