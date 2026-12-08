package dev.casteels.site;

import com.microsoft.playwright.Browser;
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

/** UC-001 BR-006 in a browser: the page frame works with the keyboard, on the finished site. */
@Tag("UC-001")
@Tag("built-site")
@ExtendWith(BrowserEvidence.KeptOnFailure.class)
@DisplayName("UC-001 Browse Posts: keyboard (built site)")
class UC001KeyboardBrowserTest {

    private static final List<String> PAGES = List.of("/", "/posts/", "/tags/", "/over-mij/", "/zoeken/");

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

    @Test
    @DisplayName("BR-006: the first Tab shows the skip link, and Enter moves the focus to the content")
    void skipLink() {
        try (BrowserEvidence.Visit visit = evidence.open(BuiltSiteServer.context(browser, new CopyOnWriteArrayList<>(),
                Map.of()))) {
            for (String path : PAGES) {
                Page page = visit.newPage();
                page.navigate(site.url(path));
                page.waitForLoadState(LoadState.NETWORKIDLE);
                page.keyboard().press("Tab");
                assertThat(page.evaluate("document.activeElement.getAttribute('href')")).as(path).isEqualTo("#main");
                assertThat(page.evaluate("document.activeElement.getBoundingClientRect().width > 1")).as(path)
                        .isEqualTo(true);
                page.keyboard().press("Enter");
                assertThat(page.evaluate("document.activeElement.id")).as(path).isEqualTo("main");
                assertThat(BuiltSiteServer.violations(page)).as(path).isEmpty();
                page.close();
            }
        }
    }

    @Test
    @DisplayName("BR-006: every link and button can be reached with Tab and shows where the focus is")
    void focusIsVisible() {
        try (BrowserEvidence.Visit visit = evidence.open(BuiltSiteServer.context(browser, new CopyOnWriteArrayList<>(),
                Map.of()))) {
            Page page = visit.newPage();
            page.navigate(site.url("/"));
            page.waitForLoadState(LoadState.NETWORKIDLE);
            page.locator("[data-cookie-accept-necessary]").click();
            page.evaluate("document.activeElement && document.activeElement.blur()");
            for (int i = 0; i < 25; i++) {
                page.keyboard().press("Tab");
                Object outline = page.evaluate("""
                        (() => { const e = document.activeElement; if (!e || e === document.body) return 'body';
                          const s = getComputedStyle(e);
                          return (s.outlineStyle !== 'none' && parseFloat(s.outlineWidth) > 0) || s.boxShadow !== 'none'
                            || e.matches(':focus-visible') && s.textDecorationLine.includes('underline') ? 'visible'
                            : e.tagName + ' ' + (e.getAttribute('href') || e.textContent.trim()); })()""");
                assertThat(outline).as("focus %d", i).isIn("visible", "body");
            }
        }
    }
}
