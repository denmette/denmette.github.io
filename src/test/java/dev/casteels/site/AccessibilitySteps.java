package dev.casteels.site;

import com.deque.html.axecore.playwright.AxeBuilder;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.ColorScheme;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.ReducedMotion;
import io.cucumber.java.en.Then;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * UC-001 BR-006 on every page of the finished site of target/roq/, in the browser of {@link BrowserSteps}: what the
 * accessibility checklist (docs/a11y-checklist.md) asks and a tool can judge. axe-core for WCAG 2.2 A and AA and for
 * the structure of a page; the keyboard, the focus outline, reflow and reduced motion by walking each page. Each step
 * collects every problem on every page before it fails, so one run shows them all.
 */
public class AccessibilitySteps {

    private static final List<String> WCAG = List.of("wcag2a", "wcag2aa", "wcag21a", "wcag21aa", "wcag22aa");

    /** The rules of axe-core for structure: not WCAG criteria on their own, but what the checklist asks of a page. */
    private static final List<String> STRUCTURE = List.of("page-has-heading-one", "heading-order", "landmark-one-main",
            "region", "landmark-banner-is-top-level", "landmark-contentinfo-is-top-level", "landmark-main-is-top-level",
            "landmark-no-duplicate-banner", "landmark-no-duplicate-contentinfo", "landmark-no-duplicate-main",
            "landmark-unique", "bypass");

    /** Link texts that do not say where a link leads (WCAG 2.4.4). */
    private static final List<String> VAGUE = List.of("hier", "klik hier", "klik", "lees meer", "meer", "link",
            "deze link", "here", "click here", "read more", "more");

    /** What Tab can reach, visible, in the order of the page; each gets its number in data-a11y-index. */
    private static final String FOCUSABLE = """
            (() => {
              const all = [...document.querySelectorAll('a[href], button, input, select, textarea, summary, iframe,'
                + ' [tabindex]')].filter(e => !e.disabled && e.tabIndex >= 0 && e.type !== 'hidden'
                && !e.closest('[inert], [hidden]') && e.checkVisibility({ visibilityProperty: true }));
              all.forEach((e, i) => e.dataset.a11yIndex = i);
              return all.length; })()""";

    /** The element that has the focus: its number, and how it shows the focus (WCAG 2.4.7, 1.4.11, 2.4.11). */
    private static final String FOCUS = """
            (() => {
              const e = document.activeElement;
              if (!e || e === document.body || e === document.documentElement) return { index: -1 };
              // Measure the focus as it ends up, not halfway through a transition.
              document.getAnimations().forEach(a => { try { a.finish(); } catch (ignored) {} });
              const name = e.tagName.toLowerCase() + ' "' + (e.getAttribute('aria-label') || e.textContent || e.getAttribute('href') || '')
                .trim().replace(/\\s+/g, ' ').slice(0, 40) + '"';
              const rgb = c => { const x = document.createElement('canvas').getContext('2d');
                x.fillStyle = '#000'; x.fillStyle = c; x.fillRect(0, 0, 1, 1); return [...x.getImageData(0, 0, 1, 1).data]; };
              const lum = ([r, g, b]) => { const f = v => { v /= 255; return v <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4; };
                return 0.2126 * f(r) + 0.7152 * f(g) + 0.0722 * f(b); };
              const contrast = (a, b) => { const [l1, l2] = [lum(a), lum(b)].sort((x, y) => y - x); return (l1 + 0.05) / (l2 + 0.05); };
              let background = null;
              for (let p = e.parentElement; p && !background; p = p.parentElement) {
                const c = rgb(getComputedStyle(p).backgroundColor); if (c[3] > 200) background = c; }
              background = background || rgb(getComputedStyle(document.body).backgroundColor);
              const s = getComputedStyle(e);
              const over = (c, b) => { const a = c[3] / 255; return [0, 1, 2].map(i => c[i] * a + b[i] * (1 - a)); };
              let color = null, width = 0;
              if (s.outlineStyle !== 'none' && parseFloat(s.outlineWidth) > 0) { color = s.outlineColor; width = parseFloat(s.outlineWidth); }
              if (!color && s.boxShadow !== 'none') {
                const rings = s.boxShadow.split(/,(?![^(]*\\))/).map(part => {
                  const m = part.trim().match(/^((?:[a-z]+\\([^)]*\\))|#[0-9a-f]+|[a-z]+)\\s+(-?[\\d.]+)px\\s+(-?[\\d.]+)px\\s+([\\d.]+)px\\s+([\\d.]+)px/i);
                  return m && +m[2] === 0 && +m[3] === 0 && +m[4] === 0 ? { color: m[1], spread: +m[5] } : null; })
                  .filter(r => r && r.spread > 0 && rgb(r.color)[3] > 0).sort((a, b) => b.spread - a.spread);
                if (rings.length) { color = rings[0].color; width = rings[0].spread - (rings[1] ? rings[1].spread : 0); }
              }
              const r = e.getBoundingClientRect();
              const points = [[0.5, 0.5], [0.1, 0.1], [0.9, 0.1], [0.1, 0.9], [0.9, 0.9]].map(([x, y]) => [r.left + r.width * x, r.top + r.height * y])
                .filter(([x, y]) => x >= 0 && y >= 0 && x < innerWidth && y < innerHeight);
              const seen = points.some(([x, y]) => { const hit = document.elementFromPoint(x, y); return hit && (e.contains(hit) || hit.contains(e)); });
              const problems = [];
              if (!color) problems.push('no focus outline');
              else {
                if (width < 2) problems.push('focus outline of ' + width + 'px');
                const c = contrast(over(rgb(color), background), background);
                if (c < 3) problems.push('focus outline with a contrast of ' + c.toFixed(2) + ':1');
              }
              if (!seen) problems.push('hidden behind something else');
              return { index: e.dataset.a11yIndex === undefined ? -2 : +e.dataset.a11yIndex, name, problems }; })()""";

    // ------------------------------------------------------------------ axe-core

    @Then("no page of the built site has a WCAG 2.2 A or AA violation that axe-core finds, in light and in dark mode")
    public void wcag() throws IOException {
        List<String> problems = new ArrayList<>();
        for (ColorScheme scheme : List.of(ColorScheme.LIGHT, ColorScheme.DARK)) {
            onEveryPage(new Browser.NewContextOptions().setColorScheme(scheme), (path, page) ->
                    axe(new AxeBuilder(page).withTags(WCAG), path + " (" + scheme.name().toLowerCase() + ")", problems));
        }
        assertThat(problems).as("WCAG violations").isEmpty();
    }

    @Then("every page of the built site has one first-level heading, no skipped heading level, and every part of it in a landmark")
    public void structure() throws IOException {
        List<String> problems = new ArrayList<>();
        onEveryPage(new Browser.NewContextOptions(), (path, page) ->
                axe(new AxeBuilder(page).withRules(STRUCTURE), path, problems));
        assertThat(problems).as("structure").isEmpty();
    }

    private static void axe(AxeBuilder builder, String where, List<String> problems) {
        for (var rule : builder.analyze().getViolations()) {
            for (var node : rule.getNodes()) {
                problems.add(where + ": " + rule.getId() + " " + node.getTarget() + ": " + rule.getHelp());
            }
        }
    }

    // ------------------------------------------------------------------ keyboard and focus

    @Then("on every page of the built site, Tab reaches every link, button and field in the order of the page, and Shift+Tab goes back the same way")
    public void tabOrder() throws IOException {
        List<String> problems = new ArrayList<>();
        onEveryPage(new Browser.NewContextOptions(), (path, page) -> {
            int count = ((Number) page.evaluate(FOCUSABLE)).intValue();
            List<Integer> forward = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                page.keyboard().press("Tab");
                forward.add(index(page));
            }
            List<Integer> back = new ArrayList<>();
            for (int i = 1; i < count; i++) {
                page.keyboard().press("Shift+Tab");
                back.add(index(page));
            }
            List<Integer> order = java.util.stream.IntStream.range(0, count).boxed().toList();
            if (!forward.equals(order)) {
                problems.add(path + ": Tab reaches " + forward + " instead of " + order + " (-1 the page, -2 not counted)");
            } else if (!back.equals(order.reversed().subList(1, count))) {
                problems.add(path + ": Shift+Tab reaches " + back);
            }
        });
        assertThat(problems).as("keyboard").isEmpty();
    }

    @Then("on every page of the built site, in light and in dark mode, everything Tab reaches shows a focus outline of at least 2 pixels with a contrast of at least 3:1, and nothing covers it")
    @SuppressWarnings("unchecked")
    public void focusOutline() throws IOException {
        List<String> problems = new ArrayList<>();
        for (ColorScheme scheme : List.of(ColorScheme.LIGHT, ColorScheme.DARK)) {
            onEveryPage(new Browser.NewContextOptions().setColorScheme(scheme), (path, page) -> {
                int count = ((Number) page.evaluate(FOCUSABLE)).intValue();
                for (int i = 0; i < count; i++) {
                    page.keyboard().press("Tab");
                    Map<String, Object> focus = (Map<String, Object>) page.evaluate(FOCUS);
                    List<String> found = (List<String>) focus.getOrDefault("problems", List.of());
                    if (!found.isEmpty()) {
                        problems.add(path + " (" + scheme.name().toLowerCase() + ") " + focus.get("name") + ": "
                                + String.join(", ", found));
                    }
                }
            });
        }
        assertThat(problems).as("focus outlines").isEmpty();
    }

    private static int index(Page page) {
        return ((Number) ((Map<?, ?>) page.evaluate(FOCUS)).get("index")).intValue();
    }

    // ------------------------------------------------------------------ reflow and motion

    @Then("every page of the built site fits a window 320 pixels wide without scrolling sideways; only code blocks scroll")
    @SuppressWarnings("unchecked")
    public void reflow() throws IOException {
        List<String> problems = new ArrayList<>();
        onEveryPage(new Browser.NewContextOptions().setViewportSize(320, 640), (path, page) -> {
            List<String> wide = (List<String>) page.evaluate("""
                    (() => {
                      if (document.documentElement.scrollWidth <= innerWidth + 1) return [];
                      const scrolls = e => { for (let p = e; p; p = p.parentElement) {
                        if (/auto|scroll|hidden|clip/.test(getComputedStyle(p).overflowX) && p !== document.documentElement
                          && p !== document.body) return true; } return false; };
                      return [...document.body.querySelectorAll('*')].filter(e => e.getBoundingClientRect().right > innerWidth + 1
                        && !scrolls(e.parentElement)).slice(0, 5)
                        .map(e => e.tagName.toLowerCase() + '.' + [...e.classList].slice(0, 3).join('.')); })()""");
            if (!wide.isEmpty()) {
                problems.add(path + ": scrolls sideways at 320 pixels, because of " + wide);
            }
        });
        assertThat(problems).as("reflow (WCAG 1.4.10)").isEmpty();
    }

    @Then("with less motion asked for, nothing on any page of the built site moves or fades")
    @SuppressWarnings("unchecked")
    public void reducedMotion() throws IOException {
        List<String> problems = new ArrayList<>();
        onEveryPage(new Browser.NewContextOptions().setReducedMotion(ReducedMotion.REDUCE), (path, page) -> {
            List<String> moving = (List<String>) page.evaluate("""
                    (() => { const seconds = v => Math.max(...v.split(',').map(t => t.trim().endsWith('ms')
                        ? parseFloat(t) / 1000 : parseFloat(t)));
                      return [...document.querySelectorAll('*')].filter(e => { const s = getComputedStyle(e);
                        return (s.transitionProperty !== 'none' && seconds(s.transitionDuration) > 0.01)
                          || (s.animationName !== 'none' && seconds(s.animationDuration) > 0.01); }).slice(0, 5)
                        .map(e => e.tagName.toLowerCase() + '.' + [...e.classList].slice(0, 3).join('.')); })()""");
            if (!moving.isEmpty()) {
                problems.add(path + ": still moves with reduced motion: " + moving);
            }
        });
        assertThat(problems).as("reduced motion").isEmpty();
    }

    // ------------------------------------------------------------------ names, controls and images

    @Then("no link on any page of the built site says only \"hier\", \"klik hier\", \"lees meer\", \"meer\" or \"link\"")
    @SuppressWarnings("unchecked")
    public void linkTexts() throws IOException {
        List<String> problems = new ArrayList<>();
        onEveryPage(new Browser.NewContextOptions(), (path, page) -> {
            List<String> names = (List<String>) page.evaluate("""
                    [...document.querySelectorAll('a[href]')].map(a => (a.getAttribute('aria-label') || a.textContent)
                      .toLowerCase().replace(/[^\\p{L}\\p{N} ]/gu, ' ').replace(/\\s+/g, ' ').trim())""");
            names.stream().filter(VAGUE::contains).distinct().forEach(name -> problems.add(path + ": a link says \"" + name + "\""));
        });
        assertThat(problems).as("link texts (WCAG 2.4.4)").isEmpty();
    }

    @Then("every page of the built site does all its clicking with real links and buttons")
    @SuppressWarnings("unchecked")
    public void realControls() throws IOException {
        List<String> problems = new ArrayList<>();
        onEveryPage(new Browser.NewContextOptions(), (path, page) -> {
            List<String> fake = (List<String>) page.evaluate("""
                    [...document.querySelectorAll('body *')].filter(e => !e.closest('a, button, label, summary, input, select,'
                      + ' textarea, iframe, [contenteditable]') && (e.hasAttribute('onclick') || /^(button|link)$/.test(e.getAttribute('role'))
                      || getComputedStyle(e).cursor === 'pointer')).slice(0, 5)
                      .map(e => e.tagName.toLowerCase() + '.' + [...e.classList].slice(0, 3).join('.'))""");
            if (!fake.isEmpty()) {
                problems.add(path + ": clickable without being a link or button: " + fake);
            }
        });
        assertThat(problems).as("real links and buttons").isEmpty();
    }

    @Then("every image on every page of the built site is described, not by its file name, or hidden as decoration")
    @SuppressWarnings("unchecked")
    public void images() throws IOException {
        List<String> problems = new ArrayList<>();
        onEveryPage(new Browser.NewContextOptions(), (path, page) -> {
            List<String> found = (List<String>) page.evaluate("""
                    (() => { const problems = [];
                      for (const img of document.querySelectorAll('img')) {
                        const alt = img.getAttribute('alt'), file = (img.getAttribute('src') || '').split('/').pop();
                        const hidden = img.closest('[aria-hidden="true"]') || img.getAttribute('role') === 'presentation';
                        const caption = img.closest('figure')?.querySelector('figcaption')?.textContent.trim();
                        if (alt === null) problems.push(file + ' has no alt');
                        else if (alt === '' && !hidden) problems.push(file + ' has an empty alt without being hidden');
                        else if (alt !== '' && (/\\.(png|jpe?g|webp|gif|svg)$/i.test(alt) || alt === file.replace(/\\.[^.]+$/, '')
                          || /^(afbeelding|foto|beeld|image|img|picture|screenshot|cover)$/i.test(alt.trim()) || alt.trim().length < 4))
                          problems.push(file + ' is described as "' + alt + '"');
                        else if (caption && alt.trim() === caption) problems.push(file + ' repeats its caption as its alt');
                      }
                      for (const svg of document.querySelectorAll('svg:not([aria-hidden="true"])')) {
                        if (!svg.closest('[aria-hidden="true"]') && !svg.getAttribute('aria-label') && !svg.querySelector('title')
                          && svg.getAttribute('role') !== 'presentation')
                          problems.push('an svg in ' + svg.parentElement.tagName.toLowerCase() + ' without a name or aria-hidden');
                      }
                      return problems; })()""");
            found.forEach(problem -> problems.add(path + ": " + problem));
        });
        assertThat(problems).as("images").isEmpty();
    }

    // ------------------------------------------------------------------ every page

    /** Every page of target/roq/ but the search index; the cookie choice is made once, so the banner is out of the way. */
    static List<String> pages() throws IOException {
        try (var files = Files.walk(BuiltSiteServer.SITE)) {
            List<String> pages = files.map(BuiltSiteServer.SITE::relativize).map(Path::toString)
                    .filter(f -> f.endsWith(".html") && !f.startsWith("pagefind/"))
                    .map(f -> "/" + f.replaceFirst("index\\.html$", "")).sorted().toList();
            assertThat(pages).as("the pages of the built site").hasSizeGreaterThan(20);
            return pages;
        }
    }

    private static void onEveryPage(Browser.NewContextOptions options, BiConsumer<String, Page> check) throws IOException {
        List<String> outside = new CopyOnWriteArrayList<>();
        BrowserContext context = BuiltSiteServer.context(BrowserSteps.browser(), options, outside, Map.of());
        try {
            boolean first = true;
            for (String path : pages()) {
                Page page = context.newPage();
                page.navigate(BrowserSteps.site().url(path));
                page.waitForLoadState(LoadState.NETWORKIDLE);
                if (first && page.locator("[data-cookie-accept-necessary]").isVisible()) {
                    // The banner itself is part of the first page; then it is out of the way, as for a returning Reader.
                    check.accept(path, page);
                    page.locator("[data-cookie-accept-necessary]").click();
                    first = false;
                    page.close();
                    continue;
                }
                first = false;
                check.accept(path, page);
                page.close();
            }
        } finally {
            context.close();
        }
    }
}
