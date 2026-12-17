package dev.casteels.site.pages;

import dev.casteels.site.images.Pictures;

import dev.casteels.site.posts.Posts;
import dev.casteels.site.posts.PostDates;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import io.quarkiverse.roq.frontmatter.runtime.model.DocumentPage;
import io.quarkiverse.roq.frontmatter.runtime.model.Page;

/**
 * The JSON-LD graph of a page (UC-005 BR-003): the
 * organisation, the website with its search action, the blog, the person, the page itself, and for a list of posts
 * the posts it shows, for a post the article. Keys are sorted alphabetically for deterministic output.
 */
final class JsonLd {

    private static final ObjectMapper JSON = new ObjectMapper()
            .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private JsonLd() {
    }

    /**
     * @param name the title a reader sees on the page, such as the tag title on a tag page
     * @param shown the posts the page lists, for the home page, the post overview and a tag page; empty otherwise
     */
    // UC-005 BR-003: the site, the blog and its author on every page; a post or a list as well.
    static String render(Page page, String name, Settings settings, List<? extends Page> shown, Pictures.Size cover) {
        String siteUrl = siteUrl(page);
        String orgId = siteUrl + "#org";
        String websiteId = siteUrl + "#website";
        String blogId = siteUrl + "#blog";
        Settings.Person person = settings.person();
        String personId = absolute(siteUrl, person.id());

        List<Object> graph = new ArrayList<>();

        Map<String, Object> org = node("Organization", orgId);
        org.put("name", settings.title());
        org.put("url", siteUrl);
        Map<String, Object> logo = node("ImageObject", siteUrl + "#logo");
        logo.put("url", absolute(siteUrl, settings.avatar()));
        org.put("logo", logo);
        org.put("founder", ref(personId));
        graph.add(org);

        Map<String, Object> website = node("WebSite", websiteId);
        website.put("name", settings.title());
        website.put("url", siteUrl);
        website.put("publisher", ref(orgId));
        Map<String, Object> search = node("SearchAction", null);
        search.put("target", siteUrl + "zoeken/?q={search_term_string}");
        search.put("query-input", "required name=search_term_string");
        website.put("potentialAction", search);
        graph.add(website);

        Map<String, Object> blog = node("Blog", blogId);
        blog.put("name", settings.title());
        blog.put("url", siteUrl);
        blog.put("isPartOf", ref(websiteId));
        blog.put("publisher", ref(orgId));
        blog.put("description", settings.descriptionLong());
        blog.put("author", ref(personId));
        blog.put("inLanguage", settings.locale());
        graph.add(blog);

        Map<String, Object> personNode = node("Person", personId);
        personNode.put("name", person.name());
        personNode.put("url", absolute(siteUrl, person.url()));
        personNode.put("image", absolute(siteUrl, person.image()));
        List<String> sameAs = new ArrayList<>();
        for (String link : person.sameAs()) {
            String url = absolute(siteUrl, link);
            // denmette.be redirects here: it is the same person, not another profile
            if (!url.equals("https://denmette.be") && !url.equals("https://denmette.be/")) {
                sameAs.add(url);
            }
        }
        if (!sameAs.isEmpty()) {
            personNode.put("sameAs", sameAs);
        }
        if (person.worksFor() != null) {
            Map<String, Object> worksFor = node("Organization", null);
            worksFor.put("name", person.worksFor().name());
            worksFor.put("url", absolute(siteUrl, person.worksFor().url()));
            personNode.put("worksFor", worksFor);
        }
        List<Object> memberOf = new ArrayList<>();
        for (Settings.Membership membership : person.memberOf()) {
            Map<String, Object> member = node("Organization", membership.id());
            member.put("name", membership.name());
            if (membership.url() != null) {
                member.put("url", absolute(siteUrl, membership.url()));
            }
            if (membership.roleName() != null) {
                Map<String, Object> role = node("Role", null);
                role.put("roleName", membership.roleName());
                member.put("member", role);
            }
            memberOf.add(member);
        }
        if (!memberOf.isEmpty()) {
            personNode.put("memberOf", memberOf);
        }
        graph.add(personNode);

        String pageUrl = page.url().absolute();
        String webpageId = pageUrl + "#webpage";
        boolean list = !shown.isEmpty();
        Map<String, Object> webpage = node(list ? "CollectionPage" : "WebPage", webpageId);
        webpage.put("url", pageUrl);
        webpage.put("name", name == null ? settings.title() : name);
        webpage.put("isPartOf", ref(websiteId));
        webpage.put("inLanguage", settings.locale());

        if (list) {
            String itemListId = pageUrl + "#itemlist";
            List<Object> items = new ArrayList<>();
            int position = 1;
            for (Page post : shown) {
                Map<String, Object> item = node("ListItem", null);
                item.put("position", position++);
                Map<String, Object> target = new TreeMap<>();
                target.put("@id", post.url().absolute());
                target.put("name", post.title());
                item.put("item", target);
                items.add(item);
            }
            Map<String, Object> itemList = node("ItemList", itemListId);
            itemList.put("itemListElement", items);
            itemList.put("numberOfItems", shown.size());
            webpage.put("mainEntity", ref(itemListId));
            graph.add(itemList);
        }

        if (page instanceof DocumentPage post && Posts.isPost(post)) {
            String articleId = pageUrl + "#article";
            Map<String, Object> article = node("BlogPosting", articleId);
            article.put("headline", post.title());
            article.put("datePublished", iso(post.date()));
            article.put("mainEntityOfPage", ref(webpageId));
            article.put("isPartOf", ref(blogId));
            article.put("publisher", ref(orgId));
            String description = Posts.description(post);
            if (!description.isEmpty()) {
                article.put("description", description);
            }
            article.put("timeRequired", "PT" + Posts.readingMinutes(post) + "M");
            article.put("wordCount", Posts.wordCount(post));
            article.put("inLanguage", settings.locale());
            List<String> tags = Posts.tags(post);
            if (!tags.isEmpty()) {
                article.put("keywords", tags);
            }
            article.put("author", ref(personId));
            ZonedDateTime modified = PostDates.modified(post);
            if (modified != null) {
                article.put("dateModified", iso(modified));
            }
            String image = Posts.text(post, "cover", "image");
            if (image != null && !image.isBlank()) {
                Map<String, Object> imageObject = node("ImageObject", null);
                imageObject.put("url", absolute(siteUrl, Pictures.attached(post, image)));
                if (cover != null) {
                    imageObject.put("width", cover.width());
                    imageObject.put("height", cover.height());
                }
                article.put("image", imageObject);
            }
            webpage.put("mainEntity", ref(articleId));
            graph.add(article);
        }
        graph.add(webpage);

        Map<String, Object> root = new TreeMap<>();
        root.put("@context", "https://schema.org");
        root.put("@graph", graph);
        try {
            return JSON.writeValueAsString(root).replace("<", "\\u003c").replace(">", "\\u003e");
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    static String iso(ZonedDateTime date) {
        return date == null ? null : ISO.format(date.withZoneSameInstant(PostDates.ZONE));
    }

    /** The absolute site URL with a trailing slash. */
    private static String siteUrl(Page page) {
        String url = page.site().url().absolute();
        return url.endsWith("/") ? url : url + "/";
    }

    private static String absolute(String siteUrl, String url) {
        if (url == null || url.startsWith("http://") || url.startsWith("https://")) {
            return url;
        }
        return siteUrl + (url.startsWith("/") ? url.substring(1) : url);
    }

    private static Map<String, Object> node(String type, String id) {
        Map<String, Object> node = new TreeMap<>();
        node.put("@type", type);
        if (id != null) {
            node.put("@id", id);
        }
        return node;
    }

    private static Map<String, Object> ref(String id) {
        Map<String, Object> ref = new TreeMap<>();
        ref.put("@id", id);
        return ref;
    }
}
