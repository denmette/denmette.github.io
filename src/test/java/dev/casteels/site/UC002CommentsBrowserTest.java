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

import static dev.casteels.site.SiteSupport.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * UC-002 BR-005 in a browser, on the finished site under the security policy of the live site: the comments of a
 * post load from utterances, and utterances is asked for them by the og:title the post had on the Hugo site. A stand-in
 * for utterances' script records what the real one would read; nothing leaves the machine.
 */
@Tag("UC-002")
@Tag("built-site")
@ExtendWith(BrowserEvidence.KeptOnFailure.class)
@DisplayName("UC-002 Read Post: comments (built site)")
class UC002CommentsBrowserTest {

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
    @DisplayName("Step 6, BR-005: utterances loads within the security policy and finds every post by its live og:title")
    @SuppressWarnings("unchecked")
    void commentsLoadByTheLiveTitle() {
        Map<String, String> live = liveOgTitles();
        int checked = 0;
        for (SiteSupport.Post post : released()) {
            String expected = live.get(SITE + post.path());
            if (expected == null) {
                continue;
            }
            List<String> outside = new CopyOnWriteArrayList<>();
            try (BrowserEvidence.Visit visit = evidence.open(BuiltSiteServer.context(browser, outside,
                    Map.of("https://utteranc.es/client.js", UTTERANCES)))) {
                Page page = visit.newPage();
                page.navigate(site.url(post.path()));
                page.waitForLoadState(LoadState.NETWORKIDLE);
                page.waitForCondition(() -> page.evaluate("window.__utterances") != null);
                Map<String, Object> asked = (Map<String, Object>) page.evaluate("window.__utterances");
                assertThat(asked.get("term")).isEqualTo("og:title");
                assertThat(asked.get("repo")).isEqualTo("denmette/denmette.github.io");
                assertThat(asked.get("title")).as(post.path()).isEqualTo(expected);
                assertThat(outside).contains("https://utteranc.es/client.js");
                assertThat(BuiltSiteServer.violations(page)).as("%s: security policy violations", post.path())
                        .isEmpty();
                checked++;
            }
        }
        assertThat(checked).isGreaterThan(10);
    }
}
