package dev.casteels.site.pages;

import dev.casteels.site.posts.Posts;
import dev.casteels.site.posts.PostLists;
import dev.casteels.site.posts.PostDates;

import java.nio.file.Path;
import java.time.ZonedDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import io.quarkiverse.roq.frontmatter.runtime.model.DocumentPage;
import io.quarkiverse.roq.frontmatter.runtime.model.Page;
import io.quarkiverse.roq.frontmatter.runtime.model.SourceFile;

/**
 * When a page last changed, for the sitemap's {@code lastmod} (UC-007 BR-007).
 * <p>
 * Roq takes the page date, or the time of the build for a page without one, and on a fresh checkout every file is as
 * new as the checkout. A sitemap where every page changed at every deploy tells search engines nothing. Here the date
 * is the last change a reader can see:
 * <ul>
 * <li>a post: its {@code lastmod} front matter, the date the author states and the page itself shows as
 * {@code dateModified}, never before its own date; the front matter check requires it, so there is no fallback;</li>
 * <li>the home page, the post overview, the tag overview and a tag page: the newest post they show;</li>
 * <li>any other page: the last source change, ignoring pure renames.</li>
 * </ul>
 * A change of a layout, the CSS or the build moves no date. Without git history (no repository, or a file not
 * committed yet) a page falls back to its own date, or has no {@code lastmod} at all, which the sitemap protocol
 * allows. A shallow clone dates everything at its one commit, so every workflow that builds checks out the full
 * history.
 */
final class LastModified {

    private static final Map<Path, Map<String, ZonedDateTime>> HISTORY = new ConcurrentHashMap<>();

    private LastModified() {
    }

    /** The date for the sitemap, or null when there is none worth stating. */
    static ZonedDateTime of(Page page) {
        if (Posts.isPost(page)) {
            return document(page);
        }
        if (PostLists.isTagDirectory(page)) {
            return newest(Posts.newestFirst(page.site()));
        }
        List<DocumentPage> listed = PostLists.listedPosts(page);
        if (!listed.isEmpty()) {
            return newest(listed);
        }
        SourceFile source = page.source().file();
        if (source == null) {
            return null;
        }
        return lastCommit(Path.of(source.siteDirPath()), source.relativePath().replace('\\', '/'));
    }

    private static ZonedDateTime document(Page page) {
        ZonedDateTime stated = PostDates.lastmod(page);
        ZonedDateTime date = page.date();
        return date != null && (stated == null || date.isAfter(stated)) ? date : stated;
    }

    private static ZonedDateTime newest(Collection<? extends DocumentPage> pages) {
        return pages.stream().map(LastModified::document).filter(Objects::nonNull)
                .max(ZonedDateTime::compareTo).orElse(null);
    }

    /** The last file change, ignoring pure renames; include a whole folder when its path ends with a slash. */
    static ZonedDateTime lastCommit(Path siteDir, String path) {
        Map<String, ZonedDateTime> history = HISTORY.computeIfAbsent(siteDir, GitHistory::lastChanges);
        if (!path.endsWith("/")) {
            return history.get(path);
        }
        return history.entrySet().stream().filter(e -> e.getKey().startsWith(path)).map(Map.Entry::getValue)
                .max(ZonedDateTime::compareTo).orElse(null);
    }

}
