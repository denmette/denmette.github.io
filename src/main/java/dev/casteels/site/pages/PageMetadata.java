package dev.casteels.site.pages;

import dev.casteels.site.images.Pictures;

import static dev.casteels.site.posts.PostLists.*;
import static dev.casteels.site.posts.Posts.isPost;

import dev.casteels.site.posts.Posts;
import dev.casteels.site.posts.Tags;
import io.quarkiverse.roq.frontmatter.runtime.model.Page;
import io.quarkiverse.roq.frontmatter.runtime.model.Paginator;
import io.quarkus.arc.Arc;
import io.quarkus.qute.TemplateExtension;

/** Titles, social cards and search snippets of the rendered page. */
@TemplateExtension
final class PageMetadata {
    private static final int DESCRIPTION_CHARS = 220;
    private static final int SEARCH_SUMMARY_CHARS = 240;
    private static final String ROBOTS = "index,follow,max-image-preview:large,max-snippet:-1,max-video-preview:-1";
    private static final String NO_INDEX = "noindex,follow,max-image-preview:large,max-snippet:-1,max-video-preview:-1";

    private PageMetadata() {
    }

    /** The page kind used by the search index (UC-004 BR-002). */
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

    /** The section used by the search index; empty for a page outside one. */
    static String section(Page page) {
        if (isPost(page) || isPostList(page)) {
            return "posts";
        }
        if (isTagPage(page) || isTagDirectory(page)) {
            return "tags";
        }
        return "";
    }

    /** The title shown as a heading and in Open Graph. */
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

    /** The browser and search-result title. */
    // UC-005 BR-001: a post's own title; other pages and later pages as the rule lists.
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
        return isPost(page) ? page.title() : page.title() + " | " + site;
    }

    /** The page description before truncation: explicit description, summary, then site fallback. */
    static String rawDescription(Page page) {
        // UC-005 BR-002: the home page shows the long description of the site.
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

    /** The meta description. */
    // UC-005 BR-002: description, else summary, else the site's; at most 220 characters.
    static String metaDescription(Page page) {
        return Posts.truncate(rawDescription(page), DESCRIPTION_CHARS);
    }

    /** The Open Graph description, with a shorter site description on the home page. */
    static String ogDescription(Page page) {
        if (isHome(page)) {
            return settings().description();
        }
        return rawDescription(page);
    }

    /** The site's keywords on the home page, else the tags of a post; empty when there are none. */
    // UC-005 BR-007: a post offers its tags, the home page the site's keywords, others none.
    static String keywords(Page page) {
        if (isHome(page)) {
            return String.join(",", settings().keywords());
        }
        return String.join(",", Posts.tags(page));
    }

    /** The robots rule of a page; a page can set its own, as the search page does. */
    // UC-005 BR-004: a later page of a list and the search page ask not to be indexed.
    static String robots(Page page) {
        if (pageNumber(page) > 1) {
            return NO_INDEX;
        }
        String own = page.data().getString("robots");
        return own != null && !own.isBlank() ? own : ROBOTS;
    }

    /** "article" for a post or another single page, "website" for a list, for social cards. */
    static String ogType(Page page) {
        return kind(page).equals("page") ? "article" : "website";
    }

    /** The address for Open Graph: the first page of a paginated list. */
    static String ogUrl(Page page) {
        Paginator paginator = paginator(page);
        return paginator != null ? paginator.firstUrl().absolute() : page.url().absolute();
    }

    /** The image for social cards. */
    // UC-005 BR-006: the preview of a post shows its cover, any other page the portrait.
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

    /** The search summary: the description, else the summary, at most 240 characters (UC-004 BR-002). */
    static String searchSummary(Page page) {
        String own = page.data().getString("description");
        String text = own != null && !own.isBlank() ? Posts.plain(own)
                : isTagPage(page) ? rawDescription(page)
                : isTagDirectory(page) ? settings().tagsDescription()
                : isPost(page) ? Posts.summary(page) : "";
        return Posts.truncate(text, SEARCH_SUMMARY_CHARS);
    }

    private static Settings settings() {
        return Arc.container().select(Settings.class).get();
    }

    private static Tags tags() {
        return Arc.container().select(Tags.class).get();
    }
}
