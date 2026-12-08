package dev.casteels.site;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import io.quarkiverse.roq.frontmatter.runtime.model.DocumentPage;
import io.quarkiverse.roq.frontmatter.runtime.model.NormalPage;
import io.quarkiverse.roq.frontmatter.runtime.model.Page;
import io.quarkiverse.roq.frontmatter.runtime.model.Paginator;
import io.quarkiverse.roq.frontmatter.runtime.model.RoqUrl;
import io.quarkiverse.roq.frontmatter.runtime.model.Site;
import io.quarkus.arc.Arc;
import io.quarkus.qute.RawString;
import io.quarkus.qute.TemplateExtension;

/**
 * Qute extension methods for the templates. The rules live in {@link Posts}; the head of a page follows
 * themes/custom/layouts/partials/head.html and Hugo's internal Open Graph and Twitter templates (UC-005).
 */
@TemplateExtension
public final class SiteExtensions {

    static final String ROBOTS = "index,follow,max-image-preview:large,max-snippet:-1,max-video-preview:-1";
    static final String NO_INDEX = "noindex,follow,max-image-preview:large,max-snippet:-1,max-video-preview:-1";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ISO_LOCAL_DATE;
    /** Hugo wrote 2006-01-02T15:04:05-07:00: seconds always, no fraction. */
    private static final DateTimeFormatter SECONDS = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");

    private SiteExtensions() {
    }

    // ---------------------------------------------------------------- kinds

    static boolean isPost(Page page) {
        return Posts.isPost(page);
    }

    static boolean isHome(Page page) {
        return Posts.isHome(page);
    }

    /** The overview of all posts, at /posts/ (Hugo's posts section). */
    static boolean isPostList(Page page) {
        return "posts-list".equals(page.data().getString("kind"));
    }

    static boolean isTagPage(Page page) {
        return page.data().getString("tag") != null;
    }

    static boolean isTagDirectory(Page page) {
        return "tags".equals(page.data().getString("kind"));
    }

    /** Hugo's page kind, for the search index (UC-004 BR-002). */
    static String kind(Page page) {
        if ("/404.html".equals(page.url().path())) {
            return "404";
        }
        if (isHome(page)) {
            return "home";
        }
        if (isPostList(page)) {
            return "section";
        }
        if (isTagDirectory(page)) {
            return "taxonomy";
        }
        if (isTagPage(page)) {
            return "term";
        }
        return "page";
    }

    /** Hugo's section, for the search index; empty for a page outside one. */
    static String section(Page page) {
        if (isPost(page) || isPostList(page)) {
            return "posts";
        }
        if (isTagPage(page) || isTagDirectory(page)) {
            return "tags";
        }
        return "";
    }

    // ---------------------------------------------------------------- pagination

    static int pageNumber(Page page) {
        Paginator paginator = paginator(page);
        return paginator == null ? 1 : paginator.currentIndex();
    }

    static Paginator paginator(Page page) {
        return page instanceof NormalPage normal ? normal.paginator() : null;
    }

    /**
     * The page numbers the pagination shows: the first, the last, the current one and its neighbours, with null for
     * a gap (UC-001 BR-005).
     */
    static List<Integer> pageLinks(Paginator paginator) {
        int current = paginator.currentIndex();
        int total = paginator.total();
        java.util.TreeSet<Integer> numbers = new java.util.TreeSet<>(List.of(1, total, current));
        if (current >= 2) {
            numbers.add(current - 1);
        }
        if (current <= total - 1) {
            numbers.add(current + 1);
        }
        List<Integer> links = new ArrayList<>();
        int previous = 0;
        for (int number : numbers) {
            if (previous > 0 && number - previous > 1) {
                links.add(null);
            }
            links.add(number);
            previous = number;
        }
        return links;
    }

    static String pageUrl(Paginator paginator, int number) {
        List<RoqUrl> urls = paginator.pagesUrl();
        return number >= 1 && number <= urls.size() ? urls.get(number - 1).path() : paginator.firstUrl().path();
    }

    /** The posts a paginated list shows on this page. */
    static List<DocumentPage> shownPosts(Page page) {
        List<DocumentPage> all = listedPosts(page);
        Paginator paginator = paginator(page);
        if (paginator == null) {
            return all;
        }
        int from = (paginator.currentIndex() - 1) * paginator.limit();
        return all.subList(Math.min(from, all.size()), Math.min(from + paginator.limit(), all.size()));
    }

    /** All posts a list page is about: every post, or the posts with the tag. */
    static List<DocumentPage> listedPosts(Page page) {
        String tag = page.data().getString("tag");
        if (tag != null) {
            return Posts.taggedWith(page.site(), tag);
        }
        if (isHome(page) || isPostList(page)) {
            return Posts.newestFirst(page.site());
        }
        return List.of();
    }

    // ---------------------------------------------------------------- head

    /** The title of the page as a heading and in Open Graph: Hugo's .Title. */
    static String displayTitle(Page page) {
        if (isHome(page)) {
            return settings().title();
        }
        if (isTagPage(page)) {
            return tags().of(page.data().getString("tag")).title();
        }
        if (isTagDirectory(page)) {
            return settings().tagsTitle();
        }
        return page.title();
    }

    /** The {@code <title>}, as themes/custom/layouts/partials/head.html built it (UC-005 BR-001). */
    static String headTitle(Page page) {
        String site = settings().title();
        int number = pageNumber(page);
        String tag = page.data().getString("tag");
        if (number > 1) {
            String base = isHome(page) ? "Start"
                    : isPostList(page) ? "Artikels"
                    : tag != null ? "Onderwerp: " + tag
                    : isTagDirectory(page) ? "Onderwerpen" : page.title();
            return base + " - Pagina " + number + " | " + site;
        }
        if (isHome(page)) {
            return site + " | Software en samenwerking";
        }
        if (isTagDirectory(page)) {
            return "Onderwerpen | " + site;
        }
        if (tag != null) {
            return "Onderwerp: " + tag + " | " + site;
        }
        String seoTitle = page.data().getString("seoTitle");
        String title = seoTitle != null && !seoTitle.isBlank() ? seoTitle : page.title();
        return isPost(page) ? title : title + " | " + site;
    }

    /** The description of the page, in Hugo's order of preference, before it is shortened. */
    static String rawDescription(Page page) {
        if (isHome(page)) {
            return settings().descriptionLong();
        }
        if (isTagPage(page)) {
            String own = tags().of(page.data().getString("tag")).description();
            return own != null ? own : settings().description();
        }
        if (isTagDirectory(page)) {
            return settings().tagsDescription();
        }
        String own = page.data().getString("description");
        if (own != null && !own.isBlank()) {
            return Posts.plain(own);
        }
        String summary = page.data().getString("summary");
        if (summary != null && !summary.isBlank()) {
            return Posts.plain(summary);
        }
        return isPost(page) ? Posts.summary(page) : settings().description();
    }

    /** The meta description: at most 220 characters (UC-005 BR-002). */
    static String metaDescription(Page page) {
        return Posts.truncate(rawDescription(page), Posts.DESCRIPTION_CHARS);
    }

    /** The Open Graph description: Hugo's .Description, else .Summary, else the site's short description. */
    static String ogDescription(Page page) {
        if (isHome(page)) {
            return settings().description();
        }
        return rawDescription(page);
    }

    /** The site's keywords on the home page, else the tags of a post; empty when there are none. */
    static String keywords(Page page) {
        if (isHome(page)) {
            return String.join(",", settings().keywords());
        }
        return String.join(",", Posts.tags(page));
    }

    /** Pages after the first of a list are not indexed (UC-005 BR-004); a page can set its own robots. */
    static String robots(Page page) {
        if (pageNumber(page) > 1) {
            return NO_INDEX;
        }
        String own = page.data().getString("robots");
        return own != null && !own.isBlank() ? own : ROBOTS;
    }

    /** "article" for a post or another single page, "website" for a list, as Hugo's Open Graph template had it. */
    static String ogType(Page page) {
        return kind(page).equals("page") ? "article" : "website";
    }

    /** The address for Open Graph: of a list, its first page, as Hugo's .Permalink gave it. */
    static String ogUrl(Page page) {
        Paginator paginator = paginator(page);
        return paginator != null ? paginator.firstUrl().absolute() : page.url().absolute();
    }

    /** The image for social cards: the cover of a post, else the site's portrait. */
    static String socialImage(Page page) {
        String site = page.site().url().absolute().replaceAll("/$", "");
        if (isPost(page)) {
            String cover = Posts.text(page, "cover", "image");
            if (cover != null && !cover.isBlank()) {
                return site + Pictures.attached(page, cover);
            }
        }
        return site + settings().image();
    }

    /** A date as Hugo wrote it, 2006-01-02T15:04:05-07:00, in Brussels time. */
    static String isoSeconds(ZonedDateTime date) {
        return date == null ? "" : SECONDS.format(date.withZoneSameInstant(Posts.ZONE));
    }

    static String isoDay(ZonedDateTime date) {
        return date == null ? "" : DAY.format(date.withZoneSameInstant(Posts.ZONE));
    }

    static String nlDate(ZonedDateTime date) {
        return Posts.dutchDate(date);
    }

    /** The front matter lastmod, or the date when there is none (Hugo's .Lastmod without git info). */
    static ZonedDateTime lastmod(Page page) {
        Object value = page.data().getValue("lastmod");
        if (value != null) {
            try {
                return LocalDate.parse(String.valueOf(value).substring(0, 10)).atStartOfDay(Posts.ZONE);
            } catch (DateTimeParseException | StringIndexOutOfBoundsException unreadable) {
                return page.date();
            }
        }
        return page.date();
    }

    /** The last change, when it is more than a day after the date: shown as "bijgewerkt" (UC-002 BR-002). */
    static ZonedDateTime modified(Page page) {
        ZonedDateTime lastmod = lastmod(page);
        ZonedDateTime date = page.date();
        if (lastmod == null || date == null) {
            return null;
        }
        return lastmod.toEpochSecond() - date.toEpochSecond() > 86400 ? lastmod : null;
    }

    /** The date of the newest post a list shows, or the page's own date (Hugo's .Date of a list page). */
    static ZonedDateTime listDate(Page page) {
        if (isTagDirectory(page)) {
            return Posts.newestFirst(page.site()).stream().findFirst().map(Page::date).orElse(null);
        }
        List<DocumentPage> posts = listedPosts(page);
        if (!posts.isEmpty()) {
            return posts.getFirst().date();
        }
        return isPost(page) ? page.date() : null;
    }

    /** The search summary: the description, else the summary, at most 240 characters (UC-004 BR-002). */
    static String searchSummary(Page page) {
        String own = page.data().getString("description");
        String text = own != null && !own.isBlank() ? Posts.plain(own)
                : isTagPage(page) ? rawDescription(page)
                : isTagDirectory(page) ? settings().tagsDescription()
                : isPost(page) ? Posts.summary(page) : "";
        return Posts.truncate(text, Posts.SEARCH_SUMMARY_CHARS);
    }

    static int wordCount(Page page) {
        return Posts.wordCount(page);
    }

    static int readingMinutes(Page page) {
        return Posts.readingMinutes(page);
    }

    static String summary(Page page) {
        return Posts.summary(page);
    }

    // ---------------------------------------------------------------- posts

    /** The tags as written in the front matter. */
    static List<String> tags(Page page) {
        return Posts.tags(page);
    }

    /** The tags for the search index: "homelab, monitoring" (UC-004 BR-002). */
    static String searchTags(Page page) {
        return String.join(", ", Posts.tags(page));
    }

    static List<String> tagKeys(Page page) {
        return Posts.tags(page).stream().map(Posts::tagKey).distinct().toList();
    }

    /** The title of a tag, as its page shows it. */
    static String tagTitle(String key) {
        return tags().of(key).title();
    }

    /** The description of the tag a tag page is about. */
    static String tagPageDescription(Page page) {
        String tag = page.data().getString("tag");
        return tag == null ? null : tags().of(tag).description();
    }

    static String tagDescription(String key) {
        return tags().of(key).description();
    }

    static List<DocumentPage> related(Page page) {
        return Posts.related(page);
    }

    static DocumentPage newer(Page page) {
        return Posts.newer(page);
    }

    static DocumentPage older(Page page) {
        return Posts.older(page);
    }

    static List<Posts.TagCount> tagDirectory(Site site) {
        return Posts.tagDirectory(site);
    }

    static String coverAlt(Page page) {
        String alt = Posts.text(page, "cover", "alt");
        return alt != null && !alt.isBlank() ? alt : page.title();
    }

    static String coverCaption(Page page) {
        return Posts.text(page, "cover", "caption");
    }

    // ---------------------------------------------------------------- images and markup

    /** An image of the page or the site, as the {@code <img>} the theme's image partial wrote (UC-006 BR-002). */
    static RawString img(Page page, String src, String alt, String cssClass, String sizes, String loading,
            String fetchPriority) {
        String url = Pictures.attached(page, src);
        Pictures.Picture picture = pictures().of(url);
        return new RawString(Markup.img(picture, url, Markup.escape(alt), cssClass, sizes, loading,
                fetchPriority == null || fetchPriority.isEmpty() ? null : fetchPriority));
    }

    static RawString img(Page page, String src, String alt, String cssClass, String sizes) {
        return img(page, src, alt, cssClass, sizes, "lazy", null);
    }

    static Pictures.Size imageSize(Page page, String src) {
        return pictures().sizeOf(Pictures.attached(page, src));
    }

    /** The text of the page, with links, images and notes finished as the Hugo render hooks did. */
    static RawString body(Page page) {
        String icon = icons().svg("external-link", "h-4 w-4 stroke-current", 16).getValue();
        return new RawString(Markup.finish(page, page.content(), pictures(), icon));
    }

    static RawString jsonLd(Page page) {
        Pictures.Size cover = null;
        String image = Posts.text(page, "cover", "image");
        if (isPost(page) && image != null) {
            cover = pictures().sizeOf(Pictures.attached(page, image));
        }
        List<DocumentPage> shown = isHome(page) || isPostList(page) ? shownPosts(page) : List.of();
        return new RawString(JsonLd.render(page, displayTitle(page), settings(), shown, cover));
    }

    /** The sitemap's lastmod: when a reader last saw the page change, see {@link LastModified}; empty when unknown. */
    static String sitemapLastmod(Page page) {
        ZonedDateTime changed = LastModified.of(page);
        return changed == null ? "" : isoSeconds(changed);
    }

    /**
     * The pages of the sitemap (UC-007 BR-005): every HTML page that may be indexed, only the first page of a list,
     * the home page first, then the posts newest first, then the other pages by address.
     */
    static List<Page> sitemapPages(Site site) {
        List<Page> pages = new ArrayList<>();
        List<Page> others = new ArrayList<>();
        for (Page page : site.pages()) {
            Paginator paginator = paginator(page);
            String path = page.url().path();
            boolean html = path.endsWith("/") || path.endsWith(".html");
            boolean excluded = Boolean.FALSE.equals(page.data().getValue("sitemap"))
                    || String.valueOf(page.data().getValue("robots")).startsWith("noindex");
            if (!html || excluded || (paginator != null && !paginator.isFirst())) {
                continue;
            }
            if (isHome(page)) {
                pages.add(page);
            } else {
                others.add(page);
            }
        }
        pages.addAll(Posts.newestFirst(site));
        others.sort(java.util.Comparator.comparing(page -> page.url().path()));
        pages.addAll(others);
        return pages;
    }

    /** Whether a menu item points at this page: "Start" also on the next pages of the home page. */
    static boolean isCurrent(Page page, String url) {
        String path = page.url().path();
        return path.equals(url) || ("/".equals(url) && path.startsWith("/page/"));
    }

    static String urlQuery(String text) {
        return java.net.URLEncoder.encode(text, java.nio.charset.StandardCharsets.UTF_8);
    }

    // ---------------------------------------------------------------- beans

    private static Settings settings() {
        return Arc.container().select(Settings.class).get();
    }

    private static Tags tags() {
        return Arc.container().select(Tags.class).get();
    }

    private static Icons icons() {
        return Arc.container().select(Icons.class).get();
    }

    private static Pictures pictures() {
        return Arc.container().select(Pictures.class).get();
    }
}
