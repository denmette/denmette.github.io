package dev.casteels.site;

import dev.casteels.site.SiteSupport.Post;
import io.cucumber.java.en.Then;
import jakarta.inject.Inject;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static dev.casteels.site.SiteSupport.*;
import static io.restassured.RestAssured.when;
import static org.assertj.core.api.Assertions.assertThat;

/** The steps of UC-002 (src/test/resources/features/UC-002-read-post.feature) on the pages of the site. */
public class UC002ReadPostSteps {

    private static final String RELATED =
            "<article class=\"rounded-2xl[^\"]*\">\\s*<a\\s+class=\"[^\"]*\"\\s+href=\"([^\"]+)\"";

    @Inject
    Visit visit;

    /** The text of the post as rendered: from the prose block up to the post footer. */
    static String prose(String html) {
        return first("<div class=\"prose [^\"]*\">(.*?)<footer class=\"border-t", html);
    }

    private static String header(String html) {
        return text(first("(<header class=\"space-y-2\">.*?</header>)", html));
    }

    @Then("every published post shows its title and its publication date in Dutch")
    public void titleAndDate() {
        for (Post post : released()) {
            String html = get(post.path());
            assertThat(text(first("<h1 id=\"post-title\"[^>]*>(.*?)</h1>", html))).isEqualTo(post.title());
            assertThat(header(html)).as(post.folder()).contains("Gepubliceerd op " + dutchDate(post.date()));
        }
    }

    @Then("every published post shows its last change date only when it is more than a day after its publication date")
    public void lastChange() {
        for (Post post : released()) {
            String header = header(get(post.path()));
            if (post.lastmod().isAfter(post.date().plusDays(1))) {
                assertThat(header).as(post.folder()).contains("bijgewerkt " + dutchDate(post.lastmod()));
            } else {
                assertThat(header).as(post.folder()).doesNotContain("bijgewerkt");
            }
        }
    }

    @Then("every published post shows the number of words of its text, and a reading time of those words divided by {int}, rounded up")
    public void readingTime(int wordsPerMinute) {
        for (Post post : released()) {
            String html = get(post.path());
            // The external-link icon sits right before the punctuation that follows a link: it is no word break.
            int words = text(prose(html).replaceAll("(?s)<svg\\b.*?</svg>", "")).split(" ").length;
            assertThat(Integer.parseInt(first("<p>(\\d+) woorden</p>", html)))
                    .as("%s: words shown, words of the text", post.folder()).isEqualTo(words);
            assertThat(Integer.parseInt(first("<p>(\\d+) min leestijd</p>", html))).as(post.folder())
                    .isEqualTo((words + wordsPerMinute - 1) / wordsPerMinute);
        }
    }

    @Then("the words shown count the words of the code of the closed example")
    public void codeCounts() {
        String html = visit.html();
        int shown = Integer.parseInt(first("<p>(\\d+) woorden</p>", html));
        Document prose = Jsoup.parse(prose(html));
        int code = prose.select("details pre").text().split(" ").length;
        int all = text(prose(html).replaceAll("(?s)<svg\\b.*?</svg>", "")).split(" ").length;
        assertThat(code).as("words of the code").isPositive();
        assertThat(shown).as("words shown").isEqualTo(all);
        prose.select("details pre").remove();
        assertThat(shown).as("more than the words around the code")
                .isGreaterThan(prose.text().split(" ").length);
    }

    @Then("the post shows that it was published on its date and updated on its last change date")
    public void bothDates() {
        Post post = released(FIXTURE).stream().filter(p -> p.path().equals(visit.path())).findFirst().orElseThrow();
        assertThat(header(visit.html())).contains("Gepubliceerd op " + dutchDate(post.date()))
                .contains("bijgewerkt " + dutchDate(post.lastmod()));
    }

    @Then("every published post shows up to two other posts that share the most tags, the newest first among equals")
    public void related() {
        List<Post> posts = released();
        for (Post post : posts) {
            List<Post> related = new ArrayList<>(posts.stream().filter(o -> o != post)
                    .filter(o -> shared(o, post) > 0).toList());
            related.sort(Comparator.comparingLong((Post o) -> shared(o, post)).reversed()
                    .thenComparing(Post::date, Comparator.reverseOrder()));
            assertThat(all(RELATED, get(post.path()))).as("%s: related", post.folder())
                    .isEqualTo(related.stream().limit(2).map(Post::path).toList());
        }
    }

    private static long shared(Post a, Post b) {
        return a.tags().stream().filter(b.tags()::contains).count();
    }

    @Then("every published post links the newer post, except the newest")
    public void newer() {
        List<Post> byDate = released().reversed();
        for (int i = 0; i < byDate.size(); i++) {
            String newer = firstMatch(get(byDate.get(i).path()),
                    "href=\"([^\"]+)\"\\s+rel=\"next\"\\s+title=\"");
            assertThat(newer).as("%s: newer", byDate.get(i).folder())
                    .isEqualTo(i + 1 < byDate.size() ? byDate.get(i + 1).path() : null);
        }
    }

    @Then("every published post links the older post, except the oldest")
    public void older() {
        List<Post> byDate = released().reversed();
        for (int i = 0; i < byDate.size(); i++) {
            String older = firstMatch(get(byDate.get(i).path()),
                    "href=\"([^\"]+)\"\\s+rel=\"prev\"\\s+title=\"");
            assertThat(older).as("%s: older", byDate.get(i).folder()).isEqualTo(i > 0 ? byDate.get(i - 1).path() : null);
        }
    }

    @Then("every post that was live keeps the og:title it had on the live site, character for character")
    public void ogTitles() {
        Map<String, String> live = liveOgTitles();
        int checked = 0;
        for (Post post : released()) {
            String expected = live.get(SITE + post.path());
            if (expected != null) {
                assertThat(meta(get(post.path()), "og:title")).as(post.path()).isEqualTo(expected);
                checked++;
            }
        }
        assertThat(checked).as("posts that were live").isGreaterThan(10);
    }

    @Then("every published post asks utterances for its comments by its og:title")
    public void utterancesByTitle() {
        String repo = dataFile(REAL, "blog.yml").at("/comments/repo").asText();
        for (Post post : released()) {
            assertThat(get(post.path())).as(post.folder()).contains("script.src = \"https://utteranc.es/client.js\"")
                    .contains("setAttribute(\"issue-term\", \"og:title\")")
                    .contains("setAttribute(\"repo\", \"" + repo + "\")");
        }
    }

    private static String footer(String html) {
        return first("(<footer class=\"border-t.*?</footer>)", html);
    }

    @Then("every published post links each of its tags to the page of that tag")
    public void tagLinks() {
        for (Post post : released()) {
            String footer = footer(get(post.path()));
            for (String tag : post.tags()) {
                assertThat(footer).as(post.folder()).contains("href=\"/tags/" + tag + "/\"");
            }
        }
    }

    @Then("every published post offers to share its address on LinkedIn, X and Bluesky")
    public void shareLinks() {
        for (Post post : released()) {
            String address = URLEncoder.encode(SITE + post.path(), StandardCharsets.UTF_8);
            assertThat(footer(get(post.path()))).as(post.folder())
                    .contains("https://www.linkedin.com/sharing/share-offsite/?url=" + address)
                    .contains("https://twitter.com/intent/tweet?url=" + address)
                    .contains("https://bsky.app/intent/compose?text=" + address);
        }
    }

    @Then("the post shows its text {string}")
    public void showsText(String sentence) {
        assertThat(plain(text(prose(visit.html())))).as(visit.path()).contains(sentence);
    }

    // UC-002 A1: without a related, a newer and an older post the system shows no section to continue reading.
    @Then("the post shows no related post, no newer and no older post")
    public void showsNothingToContinueWith() {
        assertThat(visit.html()).as(visit.path()).doesNotContain("Verder lezen").doesNotContain("Meer blogposts")
                .doesNotContain("rel=\"next\"").doesNotContain("rel=\"prev\"");
    }

    // UC-002 BR-006: a link to another site opens in a new tab, safely, and is marked with the external-link icon.
    @Then("every link in the text of a post to another site opens in a new tab and is marked as such")
    public void externalLinks() {
        int checked = 0;
        for (Post post : released()) {
            for (String link : all("(<a href=\"https?://[^\"]*\"[^>]*>.*?</a>)", prose(get(post.path())))) {
                String opening = link.substring(0, link.indexOf('>') + 1);
                assertThat(opening).as(post.folder()).contains("target=\"_blank\"").contains("rel=\"noopener\"");
                assertThat(link.substring(opening.length())).as("%s: %s is marked as a link to another site",
                        post.folder(), opening).contains("<svg");
                checked++;
            }
        }
        assertThat(checked).as("links to other sites").isPositive();
    }

    @Then("every published post shows its cover caption when its front matter has one, and none otherwise")
    public void coverCaptions() {
        int withCaption = 0;
        for (Post post : released()) {
            String cover = first("(<figure class=\"relative.*?</figure>)", get(post.path()));
            String caption = post.data().path("cover").path("caption").asText("");
            if (caption.isBlank()) {
                assertThat(cover).as(post.folder()).doesNotContain("<figcaption");
            } else {
                assertThat(text(first("<figcaption[^>]*>(.*?)</figcaption>", cover))).as(post.folder())
                        .isEqualTo(caption.strip());
                withCaption++;
            }
        }
        assertThat(withCaption).as("published posts with a cover caption").isPositive();
    }

    /** Typographic variants of a quote, ellipsis or apostrophe folded to what the source writes. */
    private static String plain(String text) {
        return text.replace('’', '\'').replace('‘', '\'').replace('”', '"').replace('“', '"').replace("…", "...")
                .replaceAll("\\s+", " ").strip();
    }

    @Then("every note title written in a published post is shown in the text of that post")
    public void noteTitles() {
        int notes = 0;
        for (Post post : released()) {
            String shown = plain(text(prose(get(post.path()))));
            for (String title : allMatches(post.body(), "(?m)^\\[\\.brief\\]\\R\\.(.+)$")) {
                assertThat(shown).as("%s: note %s", post.folder(), title).contains(plain(title.strip()));
                notes++;
            }
        }
        assertThat(notes).as("notes in published posts").isPositive();
    }

    @Then("every figure caption written in a published post is shown in the text of that post")
    public void figureCaptions() {
        int captions = 0;
        for (Post post : released()) {
            String shown = plain(text(prose(get(post.path()))));
            for (String caption : allMatches(post.body(), "(?s)<figcaption>(.*?)</figcaption>")) {
                assertThat(shown).as("%s: caption", post.folder()).contains(plain(text(caption)));
                captions++;
            }
        }
        assertThat(captions).as("figure captions in published posts").isPositive();
    }

    @Then("the image {string} in the text has the description {string}")
    public void imageDescription(String file, String description) {
        List<String> alts = all("<img\\b[^>]*src=\"[^\"]*" + java.util.regex.Pattern.quote(file) + "\"[^>]*alt=\"([^\"]*)\"",
                prose(visit.html()));
        assertThat(alts).contains(description);
    }

    @Then("the image {string} in the text states the size {int} by {int} and offers no resized widths")
    public void vectorImage(String file, int width, int height) {
        String img = first("(<img\\b[^>]*src=\"[^\"]*" + java.util.regex.Pattern.quote(file) + "\"[^>]*>)",
                prose(visit.html()));
        assertThat(img).contains("width=\"" + width + "\"").contains("height=\"" + height + "\"")
                .doesNotContain("srcset=");
    }

    @Then("the address of the image {string} serves the vector image itself")
    public void vectorImageServed(String file) {
        when().get(visit.path() + file).then().statusCode(200).contentType(org.hamcrest.Matchers.containsString("svg"));
        when().get(visit.path() + file.replace(".svg", "-320w.svg")).then().statusCode(404);
    }

    @Then("every vector image written in a post has the size written in it")
    public void everyVectorImage() throws Exception {
        List<java.nio.file.Path> vectors = new ArrayList<>();
        for (Root root : List.of(REAL, FIXTURE)) {
            try (var files = java.nio.file.Files.walk(root.content().resolve("posts"))) {
                files.filter(f -> f.toString().endsWith(".svg")).forEach(vectors::add);
            }
        }
        assertThat(vectors).as("vector images in posts").isNotEmpty();
        for (java.nio.file.Path file : vectors) {
            // The oracle: width and height as written, else the viewBox, read with an XML parser.
            var factory = javax.xml.parsers.DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            org.w3c.dom.Element svg = factory.newDocumentBuilder().parse(file.toFile()).getDocumentElement();
            int[] written = writtenSize(svg);
            var size = dev.casteels.site.images.Pictures.svgSize(file);
            assertThat(size).as(file.toString()).isNotNull();
            assertThat(new int[] {size.width(), size.height()}).as(file.toString()).containsExactly(written);
        }
    }

    private static int[] writtenSize(org.w3c.dom.Element svg) {
        String width = svg.getAttribute("width").replace("px", "").strip();
        String height = svg.getAttribute("height").replace("px", "").strip();
        if (!width.isEmpty() && !height.isEmpty()) {
            return new int[] {(int) Math.round(Double.parseDouble(width)), (int) Math.round(Double.parseDouble(height))};
        }
        String[] box = svg.getAttribute("viewBox").strip().split("[\\s,]+");
        return new int[] {(int) Math.round(Double.parseDouble(box[2])), (int) Math.round(Double.parseDouble(box[3]))};
    }

    @Then("the cover of the post is hidden from screen readers")
    public void decorativeCover() {
        String img = first("(<img\\b[^>]*>)", first("<article[^>]*>(.*?)</article>", visit.html()));
        assertThat(img).contains("alt=\"\"").contains("aria-hidden=\"true\"");
    }

    private static Post postContaining(String text) {
        return released().stream().filter(p -> p.body().contains(text)).findFirst()
                .orElseThrow(() -> new AssertionError("no published post contains " + text));
    }

    @Then("the quote {string} in the text of its post is shown with typographic quotes")
    public void typographicQuote(String quote) {
        String text = prose(get(postContaining("\"" + quote).path()));
        assertThat(text).contains("&ldquo;" + quote).doesNotContain("\"" + quote);
    }

    @Then("the code {string} in the text of its post keeps its straight quotes")
    public void codeQuotes(String code) {
        assertThat(prose(get(postContaining(code).path()))).contains(code.replace("\"", "&quot;"));
    }

    /** Every image in the article of every published post. */
    private static List<String[]> images() {
        List<String[]> images = new ArrayList<>();
        for (Post post : released()) {
            for (String img : all("(<img\\b[^>]*>)", first("<article[^>]*>(.*)</article>", get(post.path())))) {
                images.add(new String[] {post.folder(), img});
            }
        }
        assertThat(images.size()).as("images").isGreaterThan(released().size());
        return images;
    }

    @Then("every image of every published post has a description")
    public void imageDescriptions() {
        for (String[] image : images()) {
            assertThat(first("alt=\"([^\"]*)\"", image[1])).as("%s: %s", image[0], image[1]).isNotBlank();
        }
    }

    @Then("every image of every published post states its width and height")
    public void imageSizes() {
        for (String[] image : images()) {
            assertThat(image[1]).as(image[0]).containsPattern("width=\"\\d+\"").containsPattern("height=\"\\d+\"");
        }
    }

    @Then("every width an image offers is served: {int}, {int}, {int}, {int} and {int} pixels as far as the original is wider, then the original")
    public void imageWidths(int a, int b, int c, int d, int e) {
        List<Integer> standard = List.of(a, b, c, d, e);
        for (String[] image : images()) {
            String img = image[1];
            String srcset = firstMatch(img, "srcset=\"([^\"]*)\"");
            if (srcset == null) {
                continue;
            }
            List<Integer> widths = new ArrayList<>();
            for (String candidate : srcset.split(",")) {
                String[] parts = candidate.strip().split(" ");
                widths.add(Integer.parseInt(parts[1].replace("w", "")));
                when().get(parts[0]).then().statusCode(200);
            }
            int original = widths.getLast();
            assertThat(srcset).as(img).endsWith(first("src=\"([^\"]+)\"", img) + " " + original + "w");
            assertThat(widths.subList(0, widths.size() - 1)).as(img)
                    .isEqualTo(standard.stream().filter(w -> w < original).toList());
        }
    }

    @Then("every published post serves its cover as WebP")
    public void coverWebp() {
        for (Post post : released()) {
            when().get(post.path() + "cover.webp").then().statusCode(200).contentType("image/webp");
        }
    }

    @Then("every image address of the Hugo site is still served, in the width it had")
    public void hugoImages() throws IOException {
        List<String> legacy = liveLines("asset-addresses.txt").stream().filter(a -> a.contains("_hu_")).toList();
        assertThat(legacy).hasSizeGreaterThan(100);
        // The widths Hugo published, recorded from the live Hugo site at the migration.
        Map<String, Integer> widths = new java.util.HashMap<>();
        try (var in = getClass().getResourceAsStream("/legacy-images.tsv")) {
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] cells = line.split("\t");
                if (!line.startsWith("#") && cells.length == 2) {
                    widths.put(cells[0], Integer.parseInt(cells[1].trim()));
                }
            }
        }
        for (String address : legacy) {
            byte[] bytes = when().get(address).then().statusCode(200).extract().asByteArray();
            assertThat(widths).as(address + " has a recorded width").containsKey(address);
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            assertThat(image).as(address + " is an image").isNotNull();
            assertThat(image.getWidth()).as(address + " width").isEqualTo(widths.get(address));
        }
    }

    private Document page() {
        return Jsoup.parse(visit.html());
    }

    @Then("the post has no collapsible example and no empty example control")
    public void noExample() {
        assertThat(page().select("details, summary, [data-collapsible]")).isEmpty();
        assertThat(visit.html()).doesNotContain("Bekijk het");
    }

    @Then("the post shows the ordinary code block {string} outside any collapsible example")
    public void ordinaryCodeBlock(String code) {
        var block = page().select("pre").stream().filter(pre -> pre.text().contains(code)).findFirst();
        assertThat(block).as("the code block with " + code).isPresent();
        assertThat(block.get().parents().stream().map(Element::tagName)).doesNotContain("details");
    }

    @Then("the headings, list items, links and images written in every published post are in its page")
    public void contentKept() {
        int headings = 0, items = 0, links = 0, images = 0;
        for (Post post : released()) {
            Document page = Jsoup.parse(get(post.path()));
            String prose = page.select(".prose").text().replace('’', '\'').replace('“', '"').replace('”', '"')
                    .replace("…", "...");
            for (String heading : all("(?m)^={2,4} ([^*_`+<\\[]+?)\\s*$", post.body())) {
                assertThat(page.select(".prose h2, .prose h3, .prose h4").eachText().stream()
                        .map(t -> t.replace('’', '\'')).toList()).as("%s: heading", post.folder())
                        .contains(heading.strip().replace('’', '\''));
                headings++;
            }
            int bullets = allMatches(post.body(), "(?m)^\\*{1,3} \\S").size();
            assertThat(page.select(".prose li").size()).as("%s: list items", post.folder())
                    .isGreaterThanOrEqualTo(bullets);
            items += bullets;
            for (String url : all("(?<![\\w:\"])(https?://[^\\s\\[\"]+)\\[[^\\]]+]", post.body())) {
                assertThat(page.select(".prose a[href]").eachAttr("href")).as("%s: link", post.folder())
                        .contains(unescape(url));
                links++;
            }
            for (String image : all("image::([^\\[]+)\\[\"", post.body())) {
                assertThat(page.select(".prose img").eachAttr("src").stream().anyMatch(s -> s.contains(
                        image.substring(image.lastIndexOf('/') + 1).replaceAll("\\.\\w+$", ""))))
                        .as("%s: image %s", post.folder(), image).isTrue();
                images++;
            }
        }
        assertThat(headings).as("headings").isPositive();
        assertThat(items).as("list items").isPositive();
        assertThat(links).as("links").isPositive();
        assertThat(images).as("images").isPositive();
    }

    @Then("the post has a closed example titled {string}")
    public void closedExample(String title) {
        Element details = page().selectFirst("details");
        assertThat(details).isNotNull();
        assertThat(details.hasAttr("open")).isFalse();
        assertThat(details.selectFirst("summary").text()).contains(title);
    }

    @Then("the code of the example is in a block the keyboard can reach")
    public void reachable() {
        assertThat(visit.html()).contains("<pre tabindex=\"0\"", "<code");
    }

    @Then("the example has the numbered explanations {string} and {string} below its code")
    public void numbers(String one, String two) {
        assertThat(visit.html()).contains("<b class=\"conum\">" + one + "</b>", "<b class=\"conum\">" + two + "</b>");
    }

    @Then("the explanations read {string} and {string}")
    public void explanations(String one, String two) {
        assertThat(text(visit.html())).contains(one, two);
    }

    @Then("the numbers are not part of the JSON of the example")
    public void literalJson() {
        Element json = page().select("details pre code").first().clone();
        json.select(".conum").remove();
        String literal = json.wholeText().lines().map(String::stripTrailing).collect(Collectors.joining("\n"))
                .stripTrailing();
        assertThat(literal).isEqualTo("""
                {
                  "@context": "https://schema.org",
                  "@type": "Person",
                  "name": "Voorbeeldpersoon"
                }
                """.stripTrailing());
    }

    @Then("no AsciiDoc markup is left in the page")
    public void noMarkup() {
        assertThat(visit.html()).doesNotContain("[%collapsible]", "&lt;1&gt;");
    }

    @Then("the script in the last code block is shown as code and never run")
    public void literalScript() {
        Document page = page();
        assertThat(page.select(".prose script")).isEmpty();
        assertThat(page.select(".prose pre code").last().wholeText().strip())
                .isEqualTo("<script>alert(\"voorbeeld\")</script>");
    }
}
