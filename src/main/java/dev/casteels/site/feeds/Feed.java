package dev.casteels.site.feeds;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import io.quarkiverse.roq.frontmatter.runtime.model.DocumentPage;

/**
 * One RSS feed (UC-010), as {@code partials/feed.html} renders it: the feed of every post or the feed of one tag.
 *
 * @param title the name of the feed
 * @param description what the feed is about
 * @param home the absolute address of the page the feed belongs to: the home page or the tag page
 * @param self the absolute address of the feed itself
 * @param posts the published posts of the feed, newest first
 * @param relatedFeeds the topic feeds a reader can follow instead of the whole blog
 */
public record Feed(String title, String description, String home, String self, List<DocumentPage> posts,
        List<RelatedFeed> relatedFeeds) {

    public record RelatedFeed(String title, String url) {
    }

    /** RSS dates as RFC 822 writes them, with English day and month names whatever the site's locale. */
    private static final DateTimeFormatter RFC_822 = DateTimeFormatter.RFC_1123_DATE_TIME;

    /** The date of the feed (UC-010 BR-005): that of the newest post it lists. */
    public String date() {
        return posts.isEmpty() ? "" : rfc822(posts.getFirst().date());
    }

    static String rfc822(ZonedDateTime date) {
        return date == null ? "" : RFC_822.format(date);
    }
}
