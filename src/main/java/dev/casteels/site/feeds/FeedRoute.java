package dev.casteels.site.feeds;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import io.quarkiverse.roq.frontmatter.runtime.model.Site;
import io.quarkus.qute.Engine;
import io.vertx.ext.web.Router;
import dev.casteels.site.posts.Posts;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

/**
 * Serves the feed of each tag at {@code /tags/<tag>/index.xml} (UC-010 BR-001), ahead of Roq's own handler. A tag
 * that no published post has is passed on, and so ends as a 404.
 */
@ApplicationScoped
class FeedRoute {

    // UC-010 BR-001: every tag has its own feed at /tags/<tag>/index.xml.
    private static final Pattern TAG_FEED = Pattern.compile("/tags/([a-z0-9-]+)/index\\.xml");

    @Inject
    Site site;

    @Inject
    Engine engine;

    void register(@Observes Router router) {
        router.getWithRegex(TAG_FEED.pattern()).order(Integer.MIN_VALUE + 100).blockingHandler(context -> {
            Matcher matcher = TAG_FEED.matcher(context.normalizedPath());
            // UC-010 BR-001, UC-007 BR-014: a tag no published post uses has no feed, so the address ends as a 404.
            if (!matcher.matches() || Posts.taggedWith(site, matcher.group(1)).isEmpty()) {
                context.next();
                return;
            }
            Feed feed = Feeds.tagFeed(site, matcher.group(1));
            String xml = engine.getTemplate("partials/feed").data("feed", feed).render();
            context.response().putHeader("Content-Type", "application/rss+xml; charset=utf-8").end(xml);
        });
    }
}
