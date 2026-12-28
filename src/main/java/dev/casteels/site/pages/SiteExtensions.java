package dev.casteels.site.pages;

import dev.casteels.site.images.Pictures;

import dev.casteels.site.posts.Posts;
import dev.casteels.site.posts.PostDates;

import static dev.casteels.site.posts.PostLists.*;
import static dev.casteels.site.posts.Posts.isPost;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import io.quarkiverse.roq.frontmatter.runtime.model.DocumentPage;
import io.quarkiverse.roq.frontmatter.runtime.model.Page;
import io.quarkiverse.roq.frontmatter.runtime.model.Paginator;
import io.quarkiverse.roq.frontmatter.runtime.model.Site;
import io.quarkus.arc.Arc;
import io.quarkus.qute.RawString;
import io.quarkus.qute.TemplateExtension;

/**
 * Qute composition of rendered article HTML, images and the sitemap.
 */
@TemplateExtension
final class SiteExtensions {

    private SiteExtensions() {
    }

    /** An image of the page or the site, as the {@code <img>} the theme's image partial wrote (UC-002 BR-008). */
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

    /** The rendered page body with typography, external links, responsive images and notes. */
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
        // UC-005 BR-003: every list of posts, a tag page too, names the posts it shows.
        List<DocumentPage> shown = isHome(page) || isPostList(page) || isTagPage(page) ? shownPosts(page) : List.of();
        return new RawString(JsonLd.render(page, PageMetadata.displayTitle(page), Arc.container().select(Settings.class).get(), shown, cover));
    }

    /** The sitemap's lastmod: when a reader last saw the page change, see {@link LastModified}; empty when unknown. */
    static String sitemapLastmod(Page page) {
        ZonedDateTime changed = LastModified.of(page);
        return changed == null ? "" : PostDates.isoSeconds(changed);
    }

    /**
     * The pages of the sitemap (UC-007 BR-007): every HTML page that may be indexed, only the first page of a list,
     * the home page first, then the posts newest first, then the other pages by address.
     */
    static List<Page> sitemapPages(Site site) {
        List<Page> pages = new ArrayList<>();
        List<Page> others = new ArrayList<>();
        for (Page page : site.pages()) {
            Paginator paginator = paginator(page);
            String path = page.url().path();
            // UC-005 BR-005: only pages are in the sitemap, never a feed.
            boolean html = path.endsWith("/") || path.endsWith(".html");
            // UC-005 BR-004: a page that asks not to be indexed, and a later page, stay out.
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

    private static Icons icons() {
        return Arc.container().select(Icons.class).get();
    }

    private static Pictures pictures() {
        return Arc.container().select(Pictures.class).get();
    }
}
