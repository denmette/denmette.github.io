package dev.casteels.site.feeds;

import dev.casteels.site.posts.Posts;

import io.quarkiverse.roq.frontmatter.runtime.model.Site;
import io.quarkiverse.roq.generator.runtime.RoqSelection;
import io.quarkiverse.roq.generator.runtime.SelectedPath;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

/** Tells the generator about the feed of every tag of a published post, which {@link FeedRoute} serves (UC-010). */
@ApplicationScoped
class FeedSelection {

    @Inject
    Site site;

    @Produces
    @Singleton
    RoqSelection tagFeeds() {
        // UC-010 BR-001: the feed of every tag of a published post is generated at its address.
        return new RoqSelection(Posts.tagKeysInUse(site).stream()
                .map(tag -> SelectedPath.builder().path(Feeds.tagFeedPath(tag)).build()).toList());
    }
}
