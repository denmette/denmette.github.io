package dev.casteels.site.feeds;

import dev.casteels.site.pages.Settings;
import dev.casteels.site.posts.Posts;
import dev.casteels.site.posts.Tags;

import java.time.ZonedDateTime;
import java.util.List;

import io.quarkiverse.roq.frontmatter.runtime.model.Page;
import io.quarkiverse.roq.frontmatter.runtime.model.Site;
import io.quarkus.arc.Arc;
import io.quarkus.qute.TemplateExtension;

/**
 * The feeds of the blog (UC-010) and the links every page makes to them. The feed of every post is a page of its own
 * ({@code content/index.xml}, and {@code content/posts-index.xml} at the address Hugo used); the feed of a tag comes
 * from {@link FeedRoute}, because Roq makes only one page per tag.
 */
public final class Feeds {

    /** Where the feed of every post lives; every page names it (UC-010 BR-001, BR-002). */
    static final String BLOG_FEED = "/index.xml";

    private Feeds() {
    }

    /** The feed of every published post, served at {@code path} (UC-010 BR-001, BR-003, BR-005). */
    @TemplateExtension
    static Feed blogFeed(Site site, String path) {
        Settings settings = Arc.container().select(Settings.class).get();
        String root = root(site);
        Tags tags = Arc.container().select(Tags.class).get();
        String description = settings.description()
                + " Je kunt ook onderwerpen apart volgen via RSS. Kies een onderwerp op " + root + "/tags/.";
        List<Feed.RelatedFeed> topics = Posts.tagKeysInUse(site).stream()
                .map(tag -> new Feed.RelatedFeed(tags.of(tag).title(), root + tagFeedPath(tag))).toList();
        return new Feed(settings.title(), description, root + "/", root + path, Posts.newestFirst(site), topics);
    }

    /** The feed of the published posts with a tag (UC-010 BR-001, BR-003, BR-005). */
    public static Feed tagFeed(Site site, String tag) {
        Settings settings = Arc.container().select(Settings.class).get();
        Tags.Tag entry = Arc.container().select(Tags.class).get().of(tag);
        String description = entry.description() == null ? settings.description() : entry.description();
        String root = root(site);
        return new Feed(entry.title() + " | " + settings.title(), description, root + "/tags/" + tag + "/",
                root + tagFeedPath(tag), Posts.taggedWith(site, tag), List.of());
    }

    /** The address of the feed of a tag, where Hugo served it too. */
    static String tagFeedPath(String tag) {
        return "/tags/" + tag + "/index.xml";
    }

    /** The absolute address of the feed of every post (UC-010 BR-002). */
    @TemplateExtension
    static String feedUrl(Page page) {
        return root(page.site()) + BLOG_FEED;
    }

    /** The absolute address of the feed of the tag a tag page is about; null on any other page (UC-010 BR-002). */
    @TemplateExtension
    static String tagFeedUrl(Page page) {
        String tag = page.data().getString("tag");
        return tag == null ? null : root(page.site()) + tagFeedPath(tag);
    }

    @TemplateExtension
    static String rssDate(ZonedDateTime date) {
        return Feed.rfc822(date);
    }

    private static String root(Site site) {
        return site.url().absolute().replaceAll("/$", "");
    }
}
