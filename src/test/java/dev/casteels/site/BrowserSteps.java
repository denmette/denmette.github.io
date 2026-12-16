package dev.casteels.site;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.LoadState;
import io.cucumber.java.After;
import io.cucumber.java.AfterAll;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.net.URI;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static dev.casteels.site.SiteSupport.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The steps of the scenarios tagged {@code @built-site}: the finished site of target/roq/ in a headless Chromium, as
 * CloudFront serves it and under the security policy of the live site (see {@link BuiltSiteServer}). Requests to other
 * hosts are recorded and aborted, or answered by a stand-in, so nothing leaves the machine. Used by UC-001 (keyboard),
 * UC-002 (comments), UC-004 (search) and UC-006 (analytics consent).
 */
public class BrowserSteps {

    /** What utterances' client.js reads from the page that loads it: its attributes and the og:title. */
    private static final String UTTERANCES = """
            (function () {
              var me = document.currentScript;
              var og = document.querySelector('meta[property="og:title"]');
              window.__utterances = { repo: me.getAttribute('repo'), term: me.getAttribute('issue-term'),
                title: og && og.getAttribute('content') };
              var frame = document.createElement('iframe');
              frame.className = 'utterances-frame';
              frame.src = 'https://utteranc.es/utterances.html';
              me.parentNode.insertBefore(frame, me);
            })();
            """;

    private static Playwright playwright;
    private static Browser browser;
    private static BuiltSiteServer site;

    private BrowserEvidence evidence;
    private BrowserEvidence.Visit visit;
    private Page page;
    private final List<String> outside = new CopyOnWriteArrayList<>();
    private boolean doNotTrack;

    // ------------------------------------------------------------------ the browser and its evidence

    @Before("@built-site")
    public void record(Scenario scenario) throws Exception {
        startOnce();
        String uri = URI.create(scenario.getUri().toString()).getSchemeSpecificPart();
        String feature = Path.of(uri).getFileName().toString().replace(".feature", "");
        String name = (scenario.getLine() + "-" + scenario.getName()).replaceAll("[^A-Za-z0-9-]+", "-");
        evidence = new BrowserEvidence(feature, name.length() > 80 ? name.substring(0, 80) : name);
    }

    @After("@built-site")
    public void keepOnFailure(Scenario scenario) {
        if (visit != null) {
            visit.close();
        }
        evidence.finish(scenario.isFailed());
    }

    @AfterAll
    public static void stopOnce() {
        if (playwright != null) {
            playwright.close();
            playwright = null;
        }
        if (site != null) {
            site.close();
            site = null;
        }
    }

    private static synchronized void startOnce() throws Exception {
        if (site == null) {
            site = new BuiltSiteServer();
            playwright = Playwright.create();
            browser = BuiltSiteServer.launch(playwright);
        }
    }

    /** The browser context of this scenario: made on first use, so a step before it can change how it is made. */
    private BrowserEvidence.Visit visit() {
        if (visit == null) {
            BrowserContext context = BuiltSiteServer.context(browser, outside, Map.of());
            if (doNotTrack) {
                context.addInitScript("Object.defineProperty(navigator, 'doNotTrack', { get: () => '1' });");
            }
            visit = evidence.open(context);
        }
        return visit;
    }

    @Given("the Reader's browser asks not to be tracked")
    public void doNotTrack() {
        assertThat(visit).as("set before the browser opens a page").isNull();
        doNotTrack = true;
    }

    @When("the Reader opens {string} in a browser")
    public void opens(String path) {
        page = visit().newPage();
        page.navigate(site.url(path));
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    @When("the Reader presses {string}")
    public void presses(String key) {
        page.keyboard().press(key);
    }

    @Then("the browser reports no violation of the security policy")
    public void noViolations() {
        assertThat(BuiltSiteServer.violations(page)).as("security policy violations").isEmpty();
    }

    // ------------------------------------------------------------------ UC-001 keyboard

    @Then("the focus is on the skip link, which is visible")
    public void focusOnSkipLink() {
        assertThat(page.evaluate("document.activeElement.getAttribute('href')")).isEqualTo("#main");
        assertThat(page.evaluate("document.activeElement.getBoundingClientRect().width > 1")).isEqualTo(true);
    }

    @Then("the focus is on the main content")
    public void focusOnMain() {
        assertThat(page.evaluate("document.activeElement.id")).isEqualTo("main");
    }

    @When("the Reader accepts only the necessary cookies")
    public void acceptNecessary() {
        page.locator("[data-cookie-accept-necessary]").click();
    }

    @Then("the first {int} presses of Tab each show where the focus is")
    public void focusVisible(int presses) {
        page.evaluate("document.activeElement && document.activeElement.blur()");
        for (int i = 0; i < presses; i++) {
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

    // ------------------------------------------------------------------ UC-002 comments

    @Then("every post that was live asks utterances for its comments by the og:title it had on the live site")
    @SuppressWarnings("unchecked")
    public void commentsByLiveTitle() {
        Map<String, String> live = liveOgTitles();
        int checked = 0;
        for (SiteSupport.Post post : released()) {
            String expected = live.get(SITE + post.path());
            if (expected == null) {
                continue;
            }
            List<String> requested = new CopyOnWriteArrayList<>();
            try (BrowserEvidence.Visit postVisit = evidence.open(BuiltSiteServer.context(browser, requested,
                    new HashMap<>(Map.of("https://utteranc.es/client.js", UTTERANCES))))) {
                Page postPage = postVisit.newPage();
                postPage.navigate(site.url(post.path()));
                postPage.waitForLoadState(LoadState.NETWORKIDLE);
                postPage.waitForCondition(() -> postPage.evaluate("window.__utterances") != null);
                Map<String, Object> asked = (Map<String, Object>) postPage.evaluate("window.__utterances");
                assertThat(asked.get("term")).isEqualTo("og:title");
                assertThat(asked.get("repo")).isEqualTo("denmette/denmette.github.io");
                assertThat(asked.get("title")).as(post.path()).isEqualTo(expected);
                assertThat(requested).contains("https://utteranc.es/client.js");
                assertThat(BuiltSiteServer.violations(postPage)).as("%s: security policy violations", post.path())
                        .isEmpty();
                checked++;
            }
        }
        assertThat(checked).as("posts that were live").isGreaterThan(10);
    }

    // ------------------------------------------------------------------ UC-004 search

    @When("the Reader searches for {string}")
    public void search(String query) {
        opens("/zoeken/");
        page.locator("#search-input").fill(query);
    }

    @Then("the results show posts, each leading to its post")
    public void resultsShowPosts() {
        Locator results = page.locator("#search-results li");
        results.first().waitFor();
        assertThat(results.count()).isGreaterThan(0);
        assertThat(results.first().innerText()).isNotBlank();
        assertThat(results.first().locator("a").first().getAttribute("href")).startsWith("/posts/");
    }

    @Then("the search says how many results it found")
    public void countsResults() {
        assertThat(page.locator("#search-status").innerText()).containsPattern("\\d+ resulta");
    }

    @Then("the search says that nothing was found, and shows no result")
    public void nothingFound() {
        page.waitForCondition(() -> page.locator("#search-status").innerText().contains("Geen resultaten"));
        assertThat(page.locator("#search-results li").count()).isZero();
    }

    @When("the Reader presses the search shortcut")
    public void searchShortcut() {
        boolean mac = (Boolean) page.evaluate("/Mac/.test(navigator.platform || '')");
        page.keyboard().press(mac ? "Meta+k" : "Control+k");
    }

    @Then("the search page opens")
    public void searchPageOpens() {
        page.waitForURL("**/zoeken/**");
        assertThat(page.url()).contains("/zoeken/");
    }

    // ------------------------------------------------------------------ UC-006 analytics consent

    private List<String> google() {
        return outside.stream().filter(u -> u.contains("googletagmanager") || u.contains("google-analytics")).toList();
    }

    @Then("the cookie banner asks whether the visit may be measured")
    public void bannerAsks() {
        assertThat(page.locator("[data-cookie-banner]").isVisible()).isTrue();
    }

    @Then("nothing of Google is requested")
    public void nothingOfGoogle() {
        assertThat(google()).isEmpty();
    }

    @Then("after a moment, still nothing of Google is requested")
    public void stillNothingOfGoogle() {
        page.waitForTimeout(500);
        assertThat(google()).isEmpty();
    }

    @When("the Reader accepts all cookies")
    public void acceptAll() {
        page.locator("[data-cookie-accept-all]").click();
    }

    @Then("Google Analytics loads")
    public void analyticsLoads() {
        page.waitForCondition(() -> !google().isEmpty());
        assertThat(google().getFirst()).startsWith("https://www.googletagmanager.com/gtag/js?id=G-ERYD26136F");
    }

    @Then("the cookie banner is not shown")
    public void bannerGone() {
        assertThat(page.locator("[data-cookie-banner]").isVisible()).isFalse();
    }

}
