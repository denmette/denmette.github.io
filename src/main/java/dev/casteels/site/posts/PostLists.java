package dev.casteels.site.posts;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import io.quarkiverse.roq.frontmatter.runtime.model.DocumentPage;
import io.quarkiverse.roq.frontmatter.runtime.model.NormalPage;
import io.quarkiverse.roq.frontmatter.runtime.model.Page;
import io.quarkiverse.roq.frontmatter.runtime.model.Paginator;
import io.quarkiverse.roq.frontmatter.runtime.model.RoqUrl;
import io.quarkus.qute.TemplateExtension;

/** Which posts a page lists and how readers navigate its pages. */
@TemplateExtension
public final class PostLists {
    private PostLists() {
    }

    public static boolean isHome(Page page) {
        return "/".equals(page.url().path()) || "home".equals(page.data().getString("kind"));
    }

    /** The overview of all posts, at /posts/. */
    public static boolean isPostList(Page page) {
        return "posts-list".equals(page.data().getString("kind"));
    }

    public static boolean isTagPage(Page page) {
        return page.data().getString("tag") != null;
    }

    public static boolean isTagDirectory(Page page) {
        return "tags".equals(page.data().getString("kind"));
    }

    public static int pageNumber(Page page) {
        Paginator paginator = paginator(page);
        return paginator == null ? 1 : paginator.currentIndex();
    }

    public static Paginator paginator(Page page) {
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
    public static List<DocumentPage> shownPosts(Page page) {
        List<DocumentPage> all = listedPosts(page);
        Paginator paginator = paginator(page);
        if (paginator == null) {
            return all;
        }
        int from = (paginator.currentIndex() - 1) * paginator.limit();
        return all.subList(Math.min(from, all.size()), Math.min(from + paginator.limit(), all.size()));
    }

    /** All posts a list page is about: every post, or the posts with the tag. */
    public static List<DocumentPage> listedPosts(Page page) {
        String tag = page.data().getString("tag");
        if (tag != null) {
            return Posts.taggedWith(page.site(), tag);
        }
        if (isHome(page) || isPostList(page)) {
            return Posts.newestFirst(page.site());
        }
        return List.of();
    }

    /** The date of the newest post in the list, or the post's own date. */
    static ZonedDateTime listDate(Page page) {
        if (isTagDirectory(page)) {
            return Posts.newestFirst(page.site()).stream().findFirst().map(Page::date).orElse(null);
        }
        List<DocumentPage> posts = listedPosts(page);
        if (!posts.isEmpty()) {
            return posts.getFirst().date();
        }
        return Posts.isPost(page) ? page.date() : null;
    }
}
