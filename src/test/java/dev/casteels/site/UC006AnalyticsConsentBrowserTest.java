package dev.casteels.site;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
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

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * UC-006 in a browser, on the finished site under the security policy of the live site. Every request to Google is
 * recorded and aborted, so the test sees whether analytics would load without anything leaving the machine.
 */
@Tag("UC-006")
@Tag("built-site")
@ExtendWith(BrowserEvidence.KeptOnFailure.class)
@DisplayName("UC-006 Give Analytics Consent (built site)")
class UC006AnalyticsConsentBrowserTest {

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

    private static List<String> google(List<String> outside) {
        return outside.stream().filter(u -> u.contains("googletagmanager") || u.contains("google-analytics")).toList();
    }

    private Page home(BrowserEvidence.Visit visit) {
        Page page = visit.newPage();
        page.navigate(site.url("/"));
        page.waitForLoadState(LoadState.NETWORKIDLE);
        return page;
    }

    @Test
    @DisplayName("Step 1, BR-001: a first visit asks, and nothing of Google loads before an answer")
    void nothingBeforeConsent() {
        List<String> outside = new CopyOnWriteArrayList<>();
        try (BrowserEvidence.Visit visit = evidence.open(BuiltSiteServer.context(browser, outside, Map.of()))) {
            Page page = home(visit);
            assertThat(page.locator("[data-cookie-banner]").isVisible()).isTrue();
            assertThat(google(outside)).isEmpty();
            assertThat(BuiltSiteServer.violations(page)).isEmpty();
        }
    }

    @Test
    @DisplayName("Steps 2 and 3: accepting loads analytics, within the security policy, and the answer is remembered")
    void acceptLoadsAnalytics() {
        List<String> outside = new CopyOnWriteArrayList<>();
        try (BrowserEvidence.Visit visit = evidence.open(BuiltSiteServer.context(browser, outside, Map.of()))) {
            Page page = home(visit);
            page.locator("[data-cookie-accept-all]").click();
            page.waitForCondition(() -> !google(outside).isEmpty());
            assertThat(google(outside).getFirst()).startsWith("https://www.googletagmanager.com/gtag/js?id=G-ERYD26136F");
            assertThat(page.locator("[data-cookie-banner]").isVisible()).isFalse();
            assertThat(BuiltSiteServer.violations(page)).isEmpty();
            Page next = visit.newPage();
            next.navigate(site.url("/over-mij/"));
            next.waitForLoadState(LoadState.NETWORKIDLE);
            assertThat(next.locator("[data-cookie-banner]").isVisible()).isFalse();
        }
    }

    @Test
    @DisplayName("A1, BR-001: only the necessary cookies keeps Google away, also on the next page")
    void necessaryOnly() {
        List<String> outside = new CopyOnWriteArrayList<>();
        try (BrowserEvidence.Visit visit = evidence.open(BuiltSiteServer.context(browser, outside, Map.of()))) {
            Page page = home(visit);
            page.locator("[data-cookie-accept-necessary]").click();
            Page next = visit.newPage();
            next.navigate(site.url("/over-mij/"));
            next.waitForLoadState(LoadState.NETWORKIDLE);
            assertThat(next.locator("[data-cookie-banner]").isVisible()).isFalse();
            assertThat(google(outside)).isEmpty();
        }
    }

    @Test
    @DisplayName("A3, BR-002: with Do Not Track, accepting still loads nothing of Google")
    void doNotTrack() {
        List<String> outside = new CopyOnWriteArrayList<>();
        BrowserContext context = BuiltSiteServer.context(browser, outside, Map.of());
        context.addInitScript("Object.defineProperty(navigator, 'doNotTrack', { get: () => '1' });");
        try (BrowserEvidence.Visit visit = evidence.open(context)) {
            Page page = home(visit);
            page.locator("[data-cookie-accept-all]").click();
            page.waitForTimeout(500);
            assertThat(google(outside)).isEmpty();
        }
    }

    @Test
    @DisplayName("BR-003: the security policy the site is served with is the one of the live site")
    void securityPolicyUnchanged() throws Exception {
        // infra/cloudfront.tf builds the header from lists; joined they must give the live header, word for word.
        String terraform = Files.readString(Path.of("infra/cloudfront.tf"));
        StringBuilder csp = new StringBuilder();
        for (String directive : List.of("default-src", "script-src", "script-src-elem", "style-src", "font-src",
                "img-src", "frame-src", "connect-src")) {
            String local = "csp_" + directive.replace('-', '_');
            csp.append(directive).append(' ').append(String.join(" ", list(terraform, local))).append("; ");
        }
        assertThat(csp.toString().strip()).isEqualTo(BuiltSiteServer.CSP);
    }

    private static List<String> list(String terraform, String prefix) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("\\b" + prefix + "(?:_allow)?\\s*=\\s*\\[(.*?)]", java.util.regex.Pattern.DOTALL)
                .matcher(terraform);
        assertThat(m.find()).as(prefix).isTrue();
        return java.util.regex.Pattern.compile("\"([^\"]*)\"").matcher(m.group(1)).results().map(r -> r.group(1))
                .toList();
    }
}
