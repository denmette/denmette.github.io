package dev.casteels.site;

import dev.casteels.site.SiteSupport.Post;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import jakarta.inject.Inject;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static dev.casteels.site.SiteSupport.*;
import static io.restassured.RestAssured.when;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The steps of UC-010 (src/test/resources/features/UC-010-follow-the-blog.feature). What the feed should hold is read
 * from the posts under site/content/posts/ and site/data/, never from the site's own code.
 */
public class UC010FollowTheBlogSteps {

    private static final String RSS = "application/rss+xml";
    private static final Pattern FEED_LINK = Pattern.compile("<link rel=\"alternate\" type=\"" + Pattern.quote(RSS)
            + "\" title=\"([^\"]*)\" href=\"([^\"]*)\">");

    @Inject
    Visit visit;
    /** The feeds the page names: title to address. */
    private Map<String, String> named;
    /** The feed fetched last, and its answer. */
    private Response answer;
    private Document feed;
    /** The feed of every tag of a published post, by tag. */
    private final Map<String, Document> tagFeeds = new LinkedHashMap<>();

    // ------------------------------------------------------------------ pages

    @When("the Feed Reader looks for the feed the page names")
    public void looksForFeed() {
        named = new LinkedHashMap<>();
        Matcher m = FEED_LINK.matcher(visit.html());
        while (m.find()) {
            named.put(unescape(m.group(1)), m.group(2));
        }
    }

    @Then("it finds the feed {string} at {string}")
    public void findsFeed(String title, String address) {
        assertThat(named).containsEntry(title, address);
    }

    @Then("the tag overview offers a visible RSS link for every tag with published posts")
    public void visibleTopicSubscriptions() {
        Matcher links = Pattern.compile("<a\\b[^>]*href=\"(/tags/[^\"]+/index.xml)\"[^>]*"
                + "type=\"application/rss\\+xml\"[^>]*>(.*?)</a>", Pattern.DOTALL).matcher(visit.html());
        Map<String, String> actual = new LinkedHashMap<>();
        while (links.find()) {
            actual.put(links.group(1), unescape(links.group(2)).strip());
        }
        Map<String, String> expected = new LinkedHashMap<>();
        for (String tag : releasedTags(SiteSupport.REAL)) {
            expected.put("/tags/" + tag + "/index.xml", "Volg " + tagTitle(tag) + " via RSS");
            assertThat(get("/tags/" + tag + "/"))
                    .contains("href=\"" + SITE + "/tags/" + tag + "/index.xml\" type=\"application/rss+xml\"");
        }
        assertThat(actual).containsExactlyInAnyOrderEntriesOf(expected);
    }

    @Then("the tag overview explains that each tag can be followed separately")
    public void tagOverviewExplains() {
        assertThat(text(visit.html())).contains("apart volgen via RSS");
    }

    @Then("every tag page of a published post offers a visible link to its own feed")
    public void everyTagPageLinksOwnFeed() {
        for (String tag : releasedTags(SiteSupport.REAL)) {
            String path = "/tags/" + tag + "/index.xml";
            assertThat(get("/tags/" + tag + "/")).as(tag)
                    .containsPattern("<a\\b[^>]*href=\"(" + Pattern.quote(SITE) + ")?" + Pattern.quote(path) + "\"");
        }
    }

    @Then("every page offers a visible RSS link to the feed of the blog in its footer")
    public void everyPageFooterRss() {
        List<String> pages = new ArrayList<>(all("<loc>([^<]+)</loc>", get("/sitemap.xml")).stream()
                .map(a -> a.substring(SITE.length())).toList());
        pages.addAll(List.of("/page/2/", "/posts/page/2/", "/tags/java/page/2/", "/zoeken/", "/404.html"));
        Pattern link = Pattern.compile("<a\\b[^>]*href=\"(?:" + Pattern.quote(SITE) + ")?/index\\.xml\"[^>]*>(.*?)</a>",
                Pattern.DOTALL);
        for (String page : pages) {
            String html = get(page);
            Matcher footers = Pattern.compile("<footer\\b.*?</footer>", Pattern.DOTALL).matcher(html);
            assertThat(footers.find()).as(page + " has a footer").isTrue();
            boolean found = false;
            do {
                Matcher m = link.matcher(footers.group());
                while (m.find()) {
                    found |= text(m.group(1)).equals("RSS");
                }
            } while (footers.find());
            assertThat(found).as(page + " footer RSS link").isTrue();
        }
    }

    @Then("the feed explains that tags can be followed separately")
    public void topicSubscriptionHint() {
        assertThat(child(channel(feed), "description"))
                .contains("onderwerpen apart volgen via RSS", SITE + "/tags/");
    }

    @Then("the feed names exactly the feeds of tags with published posts as related feeds")
    public void relatedTopicFeeds() {
        Map<String, String> actual = new LinkedHashMap<>();
        NodeList links = channel(feed).getElementsByTagNameNS("http://www.w3.org/2005/Atom", "link");
        for (int i = 0; i < links.getLength(); i++) {
            Element link = (Element) links.item(i);
            if (link.getAttribute("rel").equals("related")) {
                assertThat(link.getAttribute("type")).isEqualTo(RSS);
                actual.put(link.getAttribute("title"), link.getAttribute("href"));
            }
        }
        Map<String, String> expected = new LinkedHashMap<>();
        for (String tag : releasedTags(SiteSupport.REAL)) {
            expected.put(tagTitle(tag), SITE + "/tags/" + tag + "/index.xml");
        }
        assertThat(actual).containsExactlyInAnyOrderEntriesOf(expected);
    }

    // ------------------------------------------------------------------ fetching feeds

    @When("the Feed Reader fetches {string}")
    public void fetches(String path) {
        answer = when().get(path);
        feed = answer.statusCode() == 200 ? parse(answer.asString()) : null;
    }

    @When("the Feed Reader fetches the feed of every tag of a published post")
    public void fetchesEveryTopic() {
        for (String tag : releasedTags(SiteSupport.REAL)) {
            Response response = when().get("/tags/" + tag + "/index.xml");
            assertThat(response.statusCode()).as(tag).isEqualTo(200);
            tagFeeds.put(tag, parse(response.asString()));
        }
        assertThat(tagFeeds).isNotEmpty();
    }

    // ------------------------------------------------------------------ the feed as a whole

    @Then("it gets a valid RSS 2.0 feed")
    public void validFeed() {
        assertThat(answer.statusCode()).isEqualTo(200);
        assertThat(answer.contentType()).containsAnyOf(RSS, "xml");
        assertValid(feed);
    }

    @Then("each is a valid RSS 2.0 feed")
    public void eachValid() {
        tagFeeds.values().forEach(UC010FollowTheBlogSteps::assertValid);
    }

    @Then("it gets the same posts as the feed at {string}")
    public void samePosts(String other) {
        assertThat(links(feed)).isEqualTo(links(parse(get(other))));
    }

    @Then("the site answers that the address does not exist")
    public void notFound() {
        assertThat(answer.statusCode()).isEqualTo(404);
    }

    // ------------------------------------------------------------------ which posts

    @Then("the feed lists every published post, newest first")
    public void everyPublishedPost() {
        assertNewestFirst(feed, released());
    }

    @Then("each lists exactly the published posts with that tag, newest first")
    public void eachTopicItsPosts() {
        tagFeeds.forEach((tag, document) -> assertNewestFirst(document, taggedWith(SiteSupport.REAL, tag)));
    }

    @Then("no draft and no post dated in the future is in the feed")
    public void noUnreleased() {
        List<String> links = links(feed);
        for (Post post : unreleased(SiteSupport.REAL)) {
            assertThat(links).as(post.folder()).doesNotContain(SITE + post.path());
        }
    }

    @Then("the first post in the feed is the newest published fixture post")
    public void newestFixturePostOnTop() {
        assertThat(links(feed)).isNotEmpty();
        assertThat(links(feed).getFirst()).isEqualTo(SITE + released(FIXTURE).getFirst().path());
    }

    @Then("no fixture draft and no fixture post dated in the future is in the feed")
    public void noUnreleasedFixturePost() {
        assertThat(unreleased(FIXTURE)).isNotEmpty();
        List<String> links = links(feed);
        for (Post post : unreleased(FIXTURE)) {
            assertThat(links).as(post.folder()).doesNotContain(SITE + post.path());
        }
    }

    // ------------------------------------------------------------------ each post

    @Then("every post in the feed leads to the post on the site")
    public void leadsToPost() {
        for (String link : links(feed)) {
            assertThat(link).startsWith(SITE + "/posts/");
            get(link.substring(SITE.length()));
        }
    }

    @Then("every post in the feed has the title, the date, the tags and the summary of its front matter")
    public void itemsMatchFrontMatter() {
        Map<String, Element> items = itemsByLink(feed);
        for (Post post : released()) {
            Element item = items.get(SITE + post.path());
            assertThat(item).as(post.folder()).isNotNull();
            assertThat(child(item, "title")).isEqualTo(post.title());
            assertThat(ZonedDateTime.parse(child(item, "pubDate"), DateTimeFormatter.RFC_1123_DATE_TIME)
                    .withZoneSameInstant(BRUSSELS).toLocalDate()).as(post.folder()).isEqualTo(post.date());
            assertThat(children(item, "category")).as(post.folder())
                    .containsExactlyElementsOf(post.tags().stream().map(UC010FollowTheBlogSteps::tagTitle).toList());
            assertThat(child(item, "description")).as(post.folder()).isEqualTo(post.text("summary").strip());
        }
    }

    @Then("every post in the feed names {string} as its author")
    public void author(String name) {
        for (Element item : items(feed)) {
            assertThat(childNs(item, "http://purl.org/dc/elements/1.1/", "creator")).isEqualTo(name);
        }
    }

    @Then("every post in the feed shows its cover")
    public void cover() {
        for (Element item : items(feed)) {
            String link = child(item, "link");
            Element media = firstNs(item, "http://search.yahoo.com/mrss/", "content");
            assertThat(media).as(link).isNotNull();
            assertThat(media.getAttribute("url")).isEqualTo(link + "cover.webp");
            assertThat(media.getAttribute("medium")).isEqualTo("image");
        }
    }

    @Then("the identity of every post in the feed is its permanent canonical address")
    public void identity() {
        for (Element item : items(feed)) {
            Element guid = firstChild(item, "guid");
            assertThat(guid.getAttribute("isPermaLink")).isEqualTo("true");
            assertThat(guid.getTextContent()).isEqualTo(child(item, "link"));
            String html = get(child(item, "link").substring(SITE.length()));
            assertThat(first("<link rel=\"canonical\" href=\"([^\"]+)\"", html)).isEqualTo(guid.getTextContent());
        }
    }

    // ------------------------------------------------------------------ the channel

    @Then("the feed is called {string}")
    public void called(String title) {
        assertThat(child(channel(feed), "title")).isEqualTo(title);
    }

    @Then("the feed has the description of the site")
    public void siteDescription() {
        assertThat(child(channel(feed), "description"))
                .startsWith(dataFile(SiteSupport.REAL, "blog.yml").get("description").asText());
    }

    @Then("the feed has the description of the tag {string}")
    public void topicDescription(String tag) {
        assertThat(child(channel(feed), "description"))
                .isEqualTo(tags(SiteSupport.REAL).get(tag).get("description").asText());
    }

    @Then("the feed links to {string}")
    public void linksTo(String address) {
        assertThat(child(channel(feed), "link")).isEqualTo(address);
    }

    @Then("the feed is in Dutch")
    public void dutch() {
        assertThat(child(channel(feed), "language")).startsWith("nl");
    }

    @Then("the feed names {string} as its own address")
    public void self(String address) {
        Element self = firstNs(channel(feed), "http://www.w3.org/2005/Atom", "link");
        assertThat(self).isNotNull();
        assertThat(self.getAttribute("rel")).isEqualTo("self");
        assertThat(self.getAttribute("href")).isEqualTo(address);
    }

    @Then("the feed is dated at the newest post it lists")
    public void dated() {
        Element channel = channel(feed);
        assertThat(child(channel, "lastBuildDate")).isEqualTo(child(items(feed).getFirst(), "pubDate"));
    }

    @Then("every address in the feed is an absolute address of the site that answers")
    public void addressesAnswer() {
        List<String> addresses = new ArrayList<>();
        addresses.add(child(channel(feed), "link"));
        addresses.add(firstNs(channel(feed), "http://www.w3.org/2005/Atom", "link").getAttribute("href"));
        for (Element item : items(feed)) {
            addresses.add(child(item, "link"));
            addresses.add(firstNs(item, "http://search.yahoo.com/mrss/", "content").getAttribute("url"));
        }
        for (String address : addresses) {
            assertThat(address).startsWith(SITE + "/");
            when().get(address.substring(SITE.length())).then().statusCode(200);
        }
    }

    // ------------------------------------------------------------------ reading RSS

    private static Document parse(String xml) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            return factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
        } catch (Exception e) {
            throw new AssertionError("the feed is not well-formed XML: " + e.getMessage(), e);
        }
    }

    /** What RSS 2.0 requires: a channel with title, link and description; items with a title or description. */
    private static void assertValid(Document document) {
        Element rss = document.getDocumentElement();
        assertThat(rss.getTagName()).isEqualTo("rss");
        assertThat(rss.getAttribute("version")).isEqualTo("2.0");
        Element channel = channel(document);
        for (String required : List.of("title", "link", "description")) {
            assertThat(child(channel, required)).as(required).isNotBlank();
        }
        for (Element item : items(document)) {
            assertThat(child(item, "title")).isNotBlank();
            ZonedDateTime.parse(child(item, "pubDate"), DateTimeFormatter.RFC_1123_DATE_TIME);
        }
    }

    private static void assertNewestFirst(Document document, List<Post> expected) {
        assertThat(links(document)).containsExactlyInAnyOrderElementsOf(
                expected.stream().map(post -> SITE + post.path()).toList());
        List<LocalDate> dates = items(document).stream()
                .map(item -> ZonedDateTime.parse(child(item, "pubDate"), DateTimeFormatter.RFC_1123_DATE_TIME)
                        .toLocalDate())
                .toList();
        for (int i = 1; i < dates.size(); i++) {
            assertThat(dates.get(i)).isBeforeOrEqualTo(dates.get(i - 1));
        }
    }

    private static String tagTitle(String key) {
        return tags(SiteSupport.REAL).path(key).path("title").asText(key);
    }

    private static Element channel(Document document) {
        return firstChild(document.getDocumentElement(), "channel");
    }

    private static List<Element> items(Document document) {
        List<Element> items = new ArrayList<>();
        for (Node node = channel(document).getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element && "item".equals(element.getLocalName())
                    && element.getNamespaceURI() == null) {
                items.add(element);
            }
        }
        return items;
    }

    private static List<String> links(Document document) {
        return items(document).stream().map(item -> child(item, "link")).toList();
    }

    private static Map<String, Element> itemsByLink(Document document) {
        Map<String, Element> byLink = new LinkedHashMap<>();
        items(document).forEach(item -> byLink.put(child(item, "link"), item));
        return byLink;
    }

    /** The first child element without a namespace by that name. */
    private static Element firstChild(Element parent, String name) {
        return firstNs(parent, null, name);
    }

    private static Element firstNs(Element parent, String namespace, String name) {
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element && name.equals(element.getLocalName())
                    && java.util.Objects.equals(namespace, element.getNamespaceURI())) {
                return element;
            }
        }
        return null;
    }

    private static String child(Element parent, String name) {
        Element element = firstChild(parent, name);
        return element == null ? null : element.getTextContent().strip();
    }

    private static String childNs(Element parent, String namespace, String name) {
        Element element = firstNs(parent, namespace, name);
        return element == null ? null : element.getTextContent().strip();
    }

    private static List<String> children(Element parent, String name) {
        List<String> values = new ArrayList<>();
        NodeList nodes = parent.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            if (nodes.item(i) instanceof Element element && name.equals(element.getLocalName())
                    && element.getNamespaceURI() == null) {
                values.add(element.getTextContent().strip());
            }
        }
        return values;
    }
}
