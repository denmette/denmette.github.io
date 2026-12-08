package dev.casteels.site;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.LoadState;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

/** UC-004 in a browser, on the finished site with its search index, under the security policy of the live site. */
@Tag("UC-004")
@Tag("built-site")
@ExtendWith(BrowserEvidence.KeptOnFailure.class)
@DisplayName("UC-004 Search Posts (built site)")
class UC004SearchPostsBrowserTest {

    private static Playwright playwright;
    private static Browser browser;
    private static BuiltSiteServer site;
    private BrowserEvidence evidence;

    @BeforeAll
    static void start() throws Exception {
        site = new BuiltSiteServer();
        playwright = Playwright.create();
        browser = BuiltSiteServer.launch(playwright);
    }

    @AfterAll
    static void stop() {
        if (playwright != null) {
            playwright.close();
        }
        if (site != null) {
            site.close();
        }
    }

    @BeforeEach
    void record(TestInfo test) {
        evidence = new BrowserEvidence(test);
    }

    private BrowserEvidence.Visit visit(List<String> outside) {
        return evidence.open(BuiltSiteServer.context(browser, outside, Map.of()));
    }

    private Page search(BrowserEvidence.Visit visit, String query) {
        Page page = visit.newPage();
        page.navigate(site.url("/zoeken/"));
        page.waitForLoadState(LoadState.NETWORKIDLE);
        page.locator("#search-input").fill(query);
        return page;
    }

    @Test
    @DisplayName("Steps 2 and 3, BR-002, BR-003: a search finds posts with title, date and summary, within the security policy")
    void searchFindsPosts() {
        List<String> outside = new CopyOnWriteArrayList<>();
        try (BrowserEvidence.Visit visit = visit(outside)) {
            Page page = search(visit, "homelab");
            Locator results = page.locator("#search-results li");
            results.first().waitFor();
            assertThat(results.count()).isGreaterThan(0);
            String first = results.first().innerText();
            assertThat(first).isNotBlank();
            assertThat(results.first().locator("a").first().getAttribute("href")).startsWith("/posts/");
            assertThat(page.locator("#search-status").innerText()).containsPattern("\\d+ resulta");
            assertThat(BuiltSiteServer.violations(page)).as("security policy violations").isEmpty();
        }
    }

    @Test
    @DisplayName("A1: a search without match says so")
    void nothingFound() {
        try (BrowserEvidence.Visit visit = visit(new CopyOnWriteArrayList<>())) {
            Page page = search(visit, "xqzwvplk");
            page.waitForCondition(() -> page.locator("#search-status").innerText().contains("Geen resultaten"));
            assertThat(page.locator("#search-results li").count()).isZero();
        }
    }

    @Test
    @DisplayName("BR-004: the keyboard shortcut opens the search page from any page")
    void keyboardShortcut() {
        try (BrowserEvidence.Visit visit = visit(new CopyOnWriteArrayList<>())) {
            Page page = visit.newPage();
            page.navigate(site.url("/over-mij/"));
            page.waitForLoadState(LoadState.NETWORKIDLE);
            boolean mac = (Boolean) page.evaluate("/Mac/.test(navigator.platform || '')");
            page.keyboard().press(mac ? "Meta+k" : "Control+k");
            page.waitForURL("**/zoeken/**");
            assertThat(page.url()).contains("/zoeken/");
        }
    }
}
