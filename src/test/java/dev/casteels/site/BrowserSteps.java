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
 * hosts are recorded and aborted, or answered by a stand-in, so nothing leaves the machine. Used by UC-001 (keyboard, the list), UC-003 (tags),
 * UC-002 (comments), UC-004 (search), UC-006 (analytics consent), and by UC-011 (the pop-over of a larger image) with
 * {@code @browser} on the fixture site, under the same security policy.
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
    private boolean noJavaScript;
    private Page newTab;
    private Object scrolledTo;

    // ------------------------------------------------------------------ the browser and its evidence

    @Before("@built-site or @browser")
    public void record(Scenario scenario) throws Exception {
        startOnce();
        String uri = URI.create(scenario.getUri().toString()).getSchemeSpecificPart();
        String feature = Path.of(uri).getFileName().toString().replace(".feature", "");
        String name = (scenario.getLine() + "-" + scenario.getName()).replaceAll("[^A-Za-z0-9-]+", "-");
        evidence = new BrowserEvidence(feature, name.length() > 80 ? name.substring(0, 80) : name);
    }

    @After("@built-site or @browser")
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

    /** The browser the scenarios share, started by the hook of a {@code @built-site} or {@code @browser} scenario. */
    static Browser browser() {
        return browser;
    }

    /** The finished site of target/roq/, served as CloudFront serves it. */
    static BuiltSiteServer site() {
        return site;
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
            BrowserContext context = BuiltSiteServer.context(browser,
                    new Browser.NewContextOptions().setJavaScriptEnabled(!noJavaScript), outside, Map.of());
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

    @Given("the Reader's browser runs no JavaScript")
    public void noJavaScript() {
        assertThat(visit).as("set before the browser opens a page").isNull();
        noJavaScript = true;
    }

    @Given("the Reader opens the fixture post {string} in a browser")
    public void opensFixturePost(String folder) {
        // The fixture site of FixtureSiteBrowserTest, as @RoqAndRoll serves it to the tests.
        page = visit().newPage();
        page.navigate("http://127.0.0.1:" + io.restassured.RestAssured.port + SiteSteps.fixturePost(folder).path());
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    private final List<String> pageErrors = new CopyOnWriteArrayList<>();

    @When("the Reader opens the newest post in a browser while the Comment Service does not answer")
    public void opensNewestPostWithoutComments() {
        // Every request to another host is aborted unless a stand-in answers it: utteranc.es is not reachable.
        page = visit().newPage();
        page.onPageError(pageErrors::add);
        page.navigate(site.url(released().getFirst().path()));
        page.waitForLoadState(LoadState.NETWORKIDLE);
        assertThat(outside).as("the page asked for the comments").contains("https://utteranc.es/client.js");
    }

    @Then("the browser shows the title and the text of that post")
    public void showsNewestPost() {
        assertThat(page.locator("article h1").innerText().strip()).isEqualTo(released().getFirst().title());
        assertThat(page.locator("article .prose").innerText().split("\\s+").length).isGreaterThan(50);
    }

    @Then("the browser shows no comment frame")
    public void noCommentFrame() {
        assertThat(page.locator("iframe.utterances-frame").count()).isZero();
        assertThat(page.locator("#utterances-container").locator("iframe").count()).isZero();
    }

    @Then("the page reported no error")
    public void noPageError() {
        assertThat(pageErrors).isEmpty();
    }

    @When("the Reader opens {string} in a browser")
    public void opens(String path) {
        page = visit().newPage();
        page.navigate(site.url(path));
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    // ------------------------------------------------------------------ UC-010 the footer link to the feed

    private String footerHref;
    private java.net.http.HttpResponse<String> feedAnswer;

    @When("the Reader follows the footer link {string}")
    public void readsFooterLink(String text) {
        footerHref = page.locator("footer a").filter(new Locator.FilterOptions().setHasText(text)).first()
                .getAttribute("href");
        assertThat(footerHref).isNotBlank();
    }

    @When("the Feed Reader asks the generated site for the address of that link")
    public void asksSiteForFooterLink() throws java.io.IOException, InterruptedException {
        String path = footerHref.replaceFirst("^https://casteels\\.dev", "");
        try (java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient()) {
            feedAnswer = client.send(java.net.http.HttpRequest.newBuilder(URI.create(site.url(path))).build(),
                    java.net.http.HttpResponse.BodyHandlers.ofString());
        }
    }

    @Then("the generated site answers with status {int}")
    public void generatedStatus(int status) {
        assertThat(feedAnswer.statusCode()).isEqualTo(status);
    }

    @Then("the answer is an RSS 2.0 feed called {string}")
    public void answerIsFeedCalled(String title) throws Exception {
        javax.xml.parsers.DocumentBuilderFactory factory = javax.xml.parsers.DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        org.w3c.dom.Element rss = factory.newDocumentBuilder()
                .parse(new org.xml.sax.InputSource(new java.io.StringReader(feedAnswer.body()))).getDocumentElement();
        assertThat(rss.getTagName()).isEqualTo("rss");
        assertThat(rss.getAttribute("version")).isEqualTo("2.0");
        assertThat(rss.getElementsByTagName("title").item(0).getTextContent().strip()).isEqualTo(title);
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

    @Then("every result shows the title, the date in Dutch, the tags and a summary of at most 240 characters of the post it leads to")
    public void resultsShowDetails() {
        Locator results = page.locator("#search-results li");
        results.first().waitFor();
        int checked = 0;
        for (Locator result : results.all()) {
            String href = result.locator("a").first().getAttribute("href");
            var post = released().stream().filter(p -> p.path().equals(href)).findFirst();
            if (post.isEmpty()) {
                continue; // a page that is not a post has no tags or date to compare with
            }
            String shown = result.innerText();
            assertThat(result.locator("a").first().innerText().strip()).as(href).isEqualTo(post.get().title());
            assertThat(shown).as(href).contains(dutchDate(post.get().date()));
            for (String tag : post.get().tags()) {
                assertThat(shown).as("%s: tag", href).contains(tag);
            }
            String summary = result.locator("p").last().innerText().strip();
            String description = post.get().text("description").strip();
            assertThat(summary.length()).as("%s: summary length", href).isLessThanOrEqualTo(240);
            if (description.length() <= 240) {
                assertThat(summary).as(href).isEqualTo(description);
            }
            checked++;
        }
        assertThat(checked).as("results that are posts").isPositive();
    }

    @Then("the result that leads to {string} shows its title and a summary of at most 240 characters, and no date and no tags")
    public void resultWithoutDateAndTags(String path) {
        page.locator("#search-results li").first().waitFor();
        Locator result = page.locator("#search-results li").filter(new Locator.FilterOptions()
                .setHas(page.locator("a[href='" + path + "']"))).first();
        assertThat(result.locator("a").first().innerText().strip()).as(path).isNotBlank();
        String summary = result.locator("p").last().innerText().strip();
        assertThat(summary).as("%s: summary", path).isNotBlank();
        assertThat(summary.length()).as("%s: summary length", path).isLessThanOrEqualTo(240);
        assertThat(result.locator("div").count()).as("%s: date and tags", path).isZero();
    }

    @Given("the word {string} is written in {string} and in no post")
    public void wordOnlyOnPage(String word, String file) throws Exception {
        assertThat(java.nio.file.Files.readString(REAL.content().resolve(file)).toLowerCase()).contains(word);
        for (var post : all(REAL)) {
            assertThat(post.body().toLowerCase()).as(post.folder()).doesNotContain(word);
        }
    }

    @Then("a result leads to {string}")
    public void resultLeadsTo(String path) {
        page.locator("#search-results li").first().waitFor();
        assertThat(page.locator("#search-results li a").evaluateAll("els => els.map(e => e.getAttribute('href'))"))
                .asList().contains(path);
    }

    @Then("no result leads to {string}")
    public void noResultLeadsTo(String path) {
        page.waitForCondition(() -> {
            String status = page.locator("#search-status").innerText();
            return !status.isBlank() && !status.startsWith("Zoeken");
        });
        assertThat(page.locator("#search-results li a").evaluateAll("els => els.map(e => e.getAttribute('href'))"))
                .asList().doesNotContain(path);
    }

    private String openedResult;

    @When("the Reader opens the first result")
    public void opensFirstResult() {
        Locator first = page.locator("#search-results li a").first();
        first.waitFor();
        openedResult = first.getAttribute("href");
        first.click();
        page.waitForURL("**" + openedResult);
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    @Then("the post of that result is open")
    public void resultPostOpen() {
        var post = released().stream().filter(p -> p.path().equals(openedResult)).findFirst().orElseThrow();
        assertThat(page.locator("article h1").innerText().strip()).isEqualTo(post.title());
    }

    @When("the Reader puts the focus in a field of the page")
    public void focusInField() {
        page.evaluate("() => { const f = document.createElement('input'); f.id = 'test-field'; f.type = 'text';"
                + " document.body.appendChild(f); f.focus();"
                + " window.__prevented = null;"
                + " window.addEventListener('keydown', e => { if (e.key.toLowerCase() === 'k') { window.__prevented = e.defaultPrevented; } }); }");
    }

    @Then("the page is still {string} and the shortcut was left to the field")
    public void shortcutLeftToField(String path) {
        page.waitForCondition(() -> page.evaluate("window.__prevented") != null);
        assertThat(page.evaluate("window.__prevented")).isEqualTo(false);
        assertThat(java.net.URI.create(page.url()).getPath()).isEqualTo(path);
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

    // ------------------------------------------------------------------ UC-002 BR-011 the collapsible example

    @When("the Reader moves the focus to the example {string}")
    public void focusExample(String title) {
        page.locator("details > summary").filter(new Locator.FilterOptions().setHasText(title)).first().focus();
    }

    @Then("the example is open")
    public void exampleOpen() {
        assertThat(page.locator("details").first().evaluate("d => d.open")).isEqualTo(true);
    }

    @Then("the example is closed")
    public void exampleClosed() {
        assertThat(page.locator("details").first().evaluate("d => d.open")).isEqualTo(false);
    }

    @Then("the code of the example can take the focus")
    public void codeFocusable() {
        Locator pre = page.locator("details pre").first();
        pre.focus();
        assertThat(pre.evaluate("p => document.activeElement === p")).isEqualTo(true);
    }

    // ------------------------------------------------------------------ UC-001 and UC-003 the lists

    private String openedTitle;

    @Then("the browser shows {int} post cards, newest first, each with a cover, a title and a date")
    public void showsCards(int count) {
        List<Post> posts = released();
        Locator cards = page.locator("main article");
        assertThat(cards.count()).isEqualTo(count);
        for (int i = 0; i < count; i++) {
            Locator card = cards.nth(i);
            assertThat(card.locator("h2").innerText().strip()).isEqualTo(posts.get(i).title());
            assertThat(card.locator("img").getAttribute("src")).startsWith(posts.get(i).path());
            assertThat(card.locator("p").first().innerText().strip()).contains(dutchDate(posts.get(i).date()));
        }
    }

    @When("the Reader goes to the next page of the list")
    public void nextPage() {
        page.locator("nav[aria-label='Paginering'] a[rel=next]").click();
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    @Then("the browser shows page {int} of the list as the current page, with the posts {int} to {int}")
    public void showsPageOfList(int number, int from, int to) {
        assertThat(page.url()).endsWith("/page/" + number + "/");
        assertThat(page.locator("nav[aria-label='Paginering'] [aria-current=page]").innerText().strip())
                .isEqualTo(String.valueOf(number));
        List<Post> posts = released().subList(from - 1, Math.min(to, released().size()));
        Locator cards = page.locator("main article");
        assertThat(cards.count()).isEqualTo(posts.size());
        for (int i = 0; i < posts.size(); i++) {
            assertThat(cards.nth(i).locator("h2").innerText().strip()).isEqualTo(posts.get(i).title());
        }
    }

    @When("the Reader opens the first post of the list")
    public void opensFirstPostOfList() {
        Locator link = page.locator("main article h2 a").first();
        openedTitle = link.innerText().strip();
        link.click();
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    @Then("the browser shows the post that was picked")
    public void showsPickedPost() {
        assertThat(page.locator("article h1").innerText().strip()).isEqualTo(openedTitle);
        assertThat(page.locator("article .prose").innerText().split("\\s+").length).isGreaterThan(50);
    }

    @When("the Reader picks the tag {string} in the overview")
    public void picksTag(String key) {
        page.locator("main a[href='/tags/" + key + "/']").click();
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    @Then("the browser shows the tag page of {string} with its title and its posts, newest first")
    public void showsTagPage(String key) {
        assertThat(page.url()).endsWith("/tags/" + key + "/");
        assertThat(page.locator("main h1").innerText().strip()).isEqualTo(tags(REAL).path(key).path("title").asText());
        List<Post> posts = taggedWith(REAL, key);
        Locator cards = page.locator("main article");
        assertThat(cards.count()).isEqualTo(Math.min(5, posts.size()));
        for (int i = 0; i < cards.count(); i++) {
            assertThat(cards.nth(i).locator("h2").innerText().strip()).isEqualTo(posts.get(i).title());
        }
    }

    // ------------------------------------------------------------------ UC-008 the author and the privacy page

    @When("the Reader clicks the menu item {string}")
    public void clicksMenuItem(String name) {
        page.locator("nav[aria-label='Hoofdnavigatie'] a").filter(new Locator.FilterOptions().setHasText(name))
                .first().click();
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    @Then("the browser shows a first-level heading")
    public void showsAHeading() {
        assertThat(page.locator("main h1").count()).isEqualTo(1);
        assertThat(page.locator("main h1").innerText()).isNotBlank();
    }

    @Then("the browser shows the first-level heading of {string}")
    public void showsHeading(String file) {
        assertThat(page.locator("main h1").innerText().strip()).isEqualTo(frontMatter(REAL, file).path("title").asText());
    }

    @Then("the browser shows at least {int} profile links of the author, each with a name")
    public void showsProfiles(int count) {
        Locator profiles = page.locator("main a[target=_blank][href*='github.com'], main a[target=_blank][href*='linkedin.com'],"
                + " main a[target=_blank][href*='bsky.app'], main a[target=_blank][href*='x.com/']");
        assertThat(profiles.count()).isGreaterThanOrEqualTo(count);
        for (Locator profile : profiles.all()) {
            assertThat(profile.isVisible()).isTrue();
            assertThat(profile.innerText().strip().isEmpty() ? profile.getAttribute("aria-label") : profile.innerText())
                    .isNotBlank();
        }
    }

    @Then("the browser shows the privacy page saying what is stored, what is measured only with consent, and how to change the choice")
    public void showsPrivacy() {
        String text = page.locator("main").innerText().toLowerCase();
        for (String concept : UC008MeetTheAuthorSteps.PRIVACY_CONCEPTS) {
            assertThat(text).contains(concept.toLowerCase());
        }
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


    @When("the measuring cookie {string} is on the device and the requests so far are forgotten")
    public void measuringCookie(String name) {
        // Google itself is never reached from the test, so the cookie it would set is put there by hand.
        page.evaluate("name => { document.cookie = name + '=GA1.1.1.1; Path=/'; }", name);
        assertThat((String) page.evaluate("document.cookie")).contains(name + "=");
        outside.clear();
    }

    @When("the Reader opens the cookie preferences from the footer")
    public void opensPreferences() {
        page.locator("footer [data-cookie-open-preferences]").click();
        page.locator("[data-cookie-modal]").waitFor();
    }

    @Then("the preferences show that analytics is on")
    public void analyticsOn() {
        assertThat(page.locator("[data-cookie-analytics]").isChecked()).isTrue();
    }

    @When("the Reader switches analytics off and saves")
    public void switchOff() {
        page.locator("[data-cookie-analytics]").uncheck();
        page.locator("[data-cookie-save]").click();
        page.locator("[data-cookie-modal]").waitFor(new Locator.WaitForOptions()
                .setState(com.microsoft.playwright.options.WaitForSelectorState.HIDDEN));
    }

    @Then("the measuring cookie {string} is gone")
    public void measuringCookieGone(String name) {
        assertThat((String) page.evaluate("document.cookie")).doesNotContain(name + "=");
    }

    @Then("the preferences remember that analytics is off")
    public void analyticsOffRemembered() {
        assertThat((String) page.evaluate("localStorage.getItem('cookie-consent')")).contains("\"analytics\":false");
    }

    // ------------------------------------------------------------------ UC-011 the pop-over of a larger image

    private static final String DIALOG = "dialog.image-viewer";
    private static final String CLOSE = DIALOG + " [data-image-viewer-close]";

    private Locator link(String text) {
        return page.locator("main a").filter(new Locator.FilterOptions().setHasText(text)).first();
    }

    @When("the Reader clicks the link {string}")
    public void clicksLink(String text) {
        link(text).click();
    }

    @When("the Reader clicks the link {string} with Ctrl or Cmd")
    public void clicksLinkForNewTab(String text) {
        newTab = page.context().waitForPage(() -> link(text).click(new Locator.ClickOptions()
                .setModifiers(List.of(com.microsoft.playwright.options.KeyboardModifier.CONTROLORMETA))));
    }

    @When("the Reader moves the focus to the link {string}")
    public void focusesLink(String text) {
        link(text).focus();
    }

    @When("the Reader clicks the close button of the pop-over")
    public void clicksClose() {
        page.locator(CLOSE).click();
    }

    @When("the Reader clicks next to the image")
    public void clicksNextToImage() {
        // The bottom left corner of the window: the margin of the pop-over, outside the image.
        int height = page.viewportSize().height;
        page.mouse().click(4, height - 4);
    }

    @When("the Reader scrolls down with the mouse wheel")
    public void scrolls() {
        scrolledTo = page.evaluate("window.scrollY");
        page.mouse().move(page.viewportSize().width / 2.0, page.viewportSize().height / 2.0);
        page.mouse().wheel(0, 1500);
        page.waitForTimeout(400);
    }

    @Then("the post behind the pop-over has kept its place")
    public void keptPlace() {
        assertThat(page.evaluate("window.scrollY")).isEqualTo(scrolledTo);
        assertThat(page.evaluate("document.documentElement.scrollHeight > window.innerHeight + 200"))
                .as("the post is long enough to scroll").isEqualTo(true);
    }

    @Then("the pop-over is open and announced as {string}")
    public void popOverOpen(String name) {
        assertThat(page.evaluate("document.querySelector('" + DIALOG + "').matches(':modal')")).isEqualTo(true);
        assertThat(page.getByRole(com.microsoft.playwright.options.AriaRole.DIALOG,
                new Page.GetByRoleOptions().setName(name).setExact(true)).count()).isEqualTo(1);
    }

    @Then("it shows {string} from its top, at its own width, described as {string}")
    public void showsFromTop(String name, String description) {
        Locator image = page.locator(DIALOG + " img");
        image.evaluate("img => img.decode()");
        @SuppressWarnings("unchecked")
        Map<String, Object> shown = (Map<String, Object>) image.evaluate("""
                img => { const r = img.getBoundingClientRect(), d = img.closest('dialog');
                  const room = d.clientWidth - parseFloat(getComputedStyle(d).paddingLeft)
                    - parseFloat(getComputedStyle(d).paddingRight);
                  return { src: img.currentSrc, alt: img.alt, top: r.top, left: r.left, right: r.right,
                    width: r.width, natural: img.naturalWidth / img.naturalHeight, shown: r.width / r.height,
                    naturalWidth: img.naturalWidth, stated: Number(img.getAttribute('width')),
                    expected: Math.min(img.naturalWidth, room), tall: r.bottom > innerHeight }; }""");
        assertThat((String) shown.get("src")).endsWith("/" + name);
        assertThat(shown.get("alt")).isEqualTo(description);
        assertThat(((Number) shown.get("top")).doubleValue()).as("from the top of the pop-over").isBetween(0.0, 24.0);
        assertThat(((Number) shown.get("left")).doubleValue()).as("within the window").isGreaterThanOrEqualTo(0);
        assertThat(((Number) shown.get("right")).doubleValue()).as("within the window")
                .isLessThanOrEqualTo(page.viewportSize().width);
        assertThat(((Number) shown.get("width")).doubleValue()).as("its own width, or the window's when narrower")
                .isCloseTo(((Number) shown.get("expected")).doubleValue(), org.assertj.core.data.Offset.offset(1.0));
        assertThat(((Number) shown.get("shown")).doubleValue()).as("whole, not cropped or stretched")
                .isCloseTo(((Number) shown.get("natural")).doubleValue(), org.assertj.core.data.Offset.offset(0.02));
        assertThat(((Number) shown.get("naturalWidth")).intValue()).as("the original, not a smaller variant")
                .isEqualTo(((Number) shown.get("stated")).intValue());
        assertThat(shown.get("tall")).as("the fixture image is taller than the window, so the pop-over scrolls")
                .isEqualTo(true);
    }

    @Then("the bottom of the image is in view, with the close button")
    public void bottomInView() {
        String bottomShown = "document.querySelector('" + DIALOG + " img').getBoundingClientRect().bottom <= innerHeight";
        try {
            // Wait for what the Reader sees: the scroll has reached the bottom of the image.
            page.waitForFunction(bottomShown, null, new Page.WaitForFunctionOptions().setTimeout(5000));
        } catch (com.microsoft.playwright.TimeoutError e) {
            // Fall through: the assertion below reports it.
        }
        assertThat(page.evaluate(bottomShown)).as("scrolled to the bottom of the image").isEqualTo(true);
        assertThat(page.locator(CLOSE).isVisible()).isTrue();
        assertThat(page.evaluate("(() => { const r = document.querySelector('" + CLOSE + "').getBoundingClientRect();"
                + " return r.top >= 0 && r.bottom <= innerHeight; })()")).as("the close button in view").isEqualTo(true);
    }

    @Then("the focus is on the close button of the pop-over")
    public void focusOnClose() {
        assertThat(page.evaluate("document.activeElement.matches('" + CLOSE + "')")).isEqualTo(true);
    }

    @Then("the focus is on the close button of the pop-over, which shows where the focus is")
    public void focusOnCloseVisible() {
        focusOnClose();
        assertThat(page.evaluate("(() => { const s = getComputedStyle(document.activeElement);"
                + " return s.outlineStyle !== 'none' && parseFloat(s.outlineWidth) >= 2; })()")).isEqualTo(true);
    }

    @Then("the close button is at least 44 by 44 pixels and says what it does")
    public void closeButton() {
        var box = page.locator(CLOSE).boundingBox();
        assertThat(box.width).isGreaterThanOrEqualTo(44);
        assertThat(box.height).isGreaterThanOrEqualTo(44);
        assertThat(page.locator(DIALOG).getByRole(com.microsoft.playwright.options.AriaRole.BUTTON,
                new Locator.GetByRoleOptions().setName("Sluit de afbeelding").setExact(true)).count()).isEqualTo(1);
    }

    @Then("the next {int} presses of Tab never reach the post behind the pop-over")
    public void tabStaysInside(int presses) {
        for (int i = 1; i <= presses; i++) {
            page.keyboard().press("Tab");
            assertThat(page.evaluate("(() => { const a = document.activeElement;"
                    + " return !a || a === document.body || a.closest('" + DIALOG + "') !== null; })()"))
                    .as("after Tab " + i).isEqualTo(true);
            assertThat(page.evaluate("document.querySelector('" + DIALOG + "').open")).as("after Tab " + i)
                    .isEqualTo(true);
        }
    }

    @Then("the pop-over is closed")
    public void popOverClosed() {
        assertThat(page.evaluate("!(document.querySelector('" + DIALOG + "') || {}).open")).isEqualTo(true);
    }

    @Then("the focus is on the link {string}")
    public void focusOnLink(String text) {
        assertThat(page.evaluate("document.activeElement.textContent.trim()")).isEqualTo(text);
    }

    @Then("the image {string} opens in a new tab")
    public void opensInNewTab(String name) {
        newTab.waitForLoadState();
        assertThat(newTab.url()).endsWith("/" + name);
    }

    @Then("the browser shows the image {string}")
    public void showsImage(String name) {
        page.waitForURL("**/" + name);
        assertThat(page.url()).endsWith("/" + name);
    }
}
