package dev.casteels.site;

import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.PlaywrightException;
import com.microsoft.playwright.Tracing;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

/**
 * What a browser test saw, for when it fails: a screenshot of every page still open when its browser closes, and a
 * Playwright trace of the whole visit, with a snapshot of every step (open it with
 * {@code npx playwright show-trace <file>} or at trace.playwright.dev). Every browser scenario writes it to
 * {@code target/browser-evidence/<feature>/<scenario>/}; {@link #finish} removes it again when the scenario passed, so
 * only the evidence of a failure is left, for the workflow to keep.
 *
 * <p>
 * {@link BrowserSteps} makes one per scenario and opens every browser context through it.
 */
final class BrowserEvidence {

    static final Path ROOT = Path.of("target", "browser-evidence");

    private final Path folder;
    private int visits;

    BrowserEvidence(String feature, String scenario) {
        folder = ROOT.resolve(feature).resolve(scenario);
        delete(folder);
    }

    /** Removes the evidence of a scenario that did not fail; names where the evidence of a failure is. */
    void finish(boolean failed) {
        if (!failed) {
            delete(folder);
        } else if (Files.isDirectory(folder)) {
            System.err.println("Browser evidence of the failure: " + folder.toAbsolutePath());
        }
    }

    /** A browser context whose visit is recorded from now on. */
    Visit open(BrowserContext context) {
        context.tracing().start(new Tracing.StartOptions().setScreenshots(true).setSnapshots(true).setSources(false));
        return new Visit(context, this, "visit-" + ++visits);
    }

    /** A recorded browser context: closing it writes the screenshots and the trace, then closes the context. */
    record Visit(BrowserContext context, BrowserEvidence evidence, String name) implements AutoCloseable {

        Page newPage() {
            return context.newPage();
        }

        @Override
        public void close() {
            try {
                Files.createDirectories(evidence.folder);
                int number = 0;
                for (Page page : context.pages()) {
                    number++;
                    screenshot(page, evidence.folder.resolve(name + "-page-" + number + ".png"));
                }
                context.tracing().stop(new Tracing.StopOptions().setPath(evidence.folder.resolve(name + "-trace.zip")));
            } catch (IOException | PlaywrightException e) {
                // The evidence never hides the outcome of the test itself.
                System.err.println("No browser evidence for " + evidence.folder + ": " + e.getMessage());
            } finally {
                context.close();
            }
        }

        private static void screenshot(Page page, Path file) {
            if (!page.isClosed()) {
                page.screenshot(new Page.ScreenshotOptions().setPath(file).setFullPage(true));
            }
        }
    }

    private static void delete(Path folder) {
        if (!Files.exists(folder)) {
            return;
        }
        try (Stream<Path> files = Files.walk(folder)) {
            files.sorted(Comparator.reverseOrder()).forEach(file -> {
                try {
                    Files.delete(file);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
