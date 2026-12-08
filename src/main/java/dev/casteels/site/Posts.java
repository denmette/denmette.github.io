package dev.casteels.site;

import java.text.Collator;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import io.quarkiverse.roq.frontmatter.runtime.model.DocumentPage;
import io.quarkiverse.roq.frontmatter.runtime.model.Page;
import io.quarkiverse.roq.frontmatter.runtime.model.RoqCollection;
import io.quarkiverse.roq.frontmatter.runtime.model.Site;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;

/**
 * What a post, a tag and a list of posts are, independent of any template. The template extensions in
 * {@link SiteExtensions} delegate here, so the rules live (and are tested) in one place. The rules are the ones the
 * Hugo theme had; the use case that states each one is named next to it.
 */
public final class Posts {

    public static final String POSTS = "posts";

    /** The site's time zone, as config/application.properties sets it. */
    public static final ZoneId ZONE = ZoneId.of("Europe/Brussels");

    /** Posts per page on the home page, the post overview and a tag page (UC-001 BR-001). */
    public static final int PAGE_SIZE = 5;
    /** At most two related posts under a post (UC-002 BR-003). */
    static final int RELATED = 2;
    /** Hugo's reading speed: words per minute, rounded up (UC-002 BR-001). */
    static final int WORDS_PER_MINUTE = 213;
    /** The length of the meta description and of the search summary, as Hugo truncated them. */
    static final int DESCRIPTION_CHARS = 220;
    static final int SEARCH_SUMMARY_CHARS = 240;
    /** Hugo's automatic summary: the first seventy words. */
    static final int SUMMARY_WORDS = 70;

    private static final Locale DUTCH = Locale.forLanguageTag("nl-BE");
    private static final DateTimeFormatter DUTCH_DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", DUTCH);
    private static final Pattern BLOCK_TAGS = Pattern.compile(
            "</?(p|div|br|li|ul|ol|h[1-6]|blockquote|pre|table|tr|td|th|figure|figcaption|section|article|aside|hr)\\b[^>]*>",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TAGS = Pattern.compile("<[^>]+>");
    private static final Pattern SPACES = Pattern.compile("\\s+");
    private static final Pattern ENTITY = Pattern.compile("&(#x?[0-9a-fA-F]+|[a-zA-Z]+);");
    private static final Map<String, String> NAMED = Map.ofEntries(Map.entry("amp", "&"), Map.entry("lt", "<"),
            Map.entry("gt", ">"), Map.entry("quot", "\""), Map.entry("apos", "'"), Map.entry("nbsp", " "),
            Map.entry("rsquo", "’"), Map.entry("lsquo", "‘"), Map.entry("ldquo", "“"), Map.entry("rdquo", "”"),
            Map.entry("hellip", "…"), Map.entry("ndash", "–"), Map.entry("mdash", "—"), Map.entry("bull", "•"),
            Map.entry("middot", "·"), Map.entry("rarr", "→"), Map.entry("larr", "←"));
    /** Tag names in Dutch alphabetical order. */
    private static final Collator TAG_ORDER = Collator.getInstance(DUTCH);

    private Posts() {
    }

    // ---------------------------------------------------------------- kinds and lists

    public static boolean isPost(Page page) {
        return page instanceof DocumentPage d && POSTS.equals(d.collectionId());
    }

    /** The home page and its next pages (/page/2/...). */
    public static boolean isHome(Page page) {
        return "/".equals(page.url().path()) || "home".equals(page.data().getString("kind"));
    }

    /** Published posts, newest first (UC-001 Step 2); drafts and future posts are not in the collection at all. */
    public static List<DocumentPage> newestFirst(Site site) {
        RoqCollection posts = site.collections().get(POSTS);
        if (posts == null) {
            return List.of();
        }
        List<DocumentPage> list = new ArrayList<>(posts);
        list.sort(Comparator.comparing(Page::date, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(Page::title, Comparator.nullsLast(Comparator.naturalOrder())));
        return list;
    }

    /** Published posts, oldest first: the order of "previous" and "next" (UC-002 BR-004). */
    public static List<DocumentPage> oldestFirst(Site site) {
        List<DocumentPage> list = new ArrayList<>(newestFirst(site));
        java.util.Collections.reverse(list);
        return list;
    }

    // ---------------------------------------------------------------- text

    /** "21 januari 2025" (UC-001 BR-002). */
    public static String dutchDate(ZonedDateTime date) {
        return date == null ? "" : DUTCH_DATE.format(date.withZoneSameInstant(ZONE));
    }

    /** HTML as plain text: tags out, entities decoded, white space collapsed (Hugo's plainify | htmlUnescape). */
    public static String plain(String html) {
        if (html == null) {
            return "";
        }
        String text = BLOCK_TAGS.matcher(html).replaceAll(" ");
        text = TAGS.matcher(text).replaceAll("");
        text = unescape(text);
        return SPACES.matcher(text).replaceAll(" ").strip();
    }

    static String unescape(String text) {
        return ENTITY.matcher(text).replaceAll(entity -> {
            String name = entity.group(1);
            String decoded;
            if (name.startsWith("#x") || name.startsWith("#X")) {
                decoded = Character.toString(Integer.parseInt(name.substring(2), 16));
            } else if (name.startsWith("#")) {
                decoded = Character.toString(Integer.parseInt(name.substring(1)));
            } else {
                decoded = NAMED.getOrDefault(name, entity.group());
            }
            return java.util.regex.Matcher.quoteReplacement(decoded);
        });
    }

    /** Cut at a word boundary with "…" when something was cut, as Hugo's truncate did. */
    public static String truncate(String text, int maxChars) {
        if (text == null) {
            return "";
        }
        if (text.codePointCount(0, text.length()) <= maxChars) {
            return text;
        }
        String cut = text.substring(0, text.offsetByCodePoints(0, maxChars));
        int lastSpace = cut.lastIndexOf(' ');
        if (lastSpace > 0) {
            cut = cut.substring(0, lastSpace);
        }
        return cut.strip() + "…";
    }

    /** The words of the text a reader sees, as Hugo counted them (UC-002 BR-001). */
    public static int wordCount(Page page) {
        String text = plain(page.content());
        return text.isEmpty() ? 0 : SPACES.split(text).length;
    }

    /** Word count divided by 213, rounded up (UC-002 BR-001). */
    public static int readingMinutes(Page page) {
        return (wordCount(page) + WORDS_PER_MINUTE - 1) / WORDS_PER_MINUTE;
    }

    /** The post's own summary, else the first seventy words of its text (UC-001 BR-003). */
    public static String summary(Page page) {
        String own = page.data().getString("summary");
        if (own != null && !own.isBlank()) {
            return plain(own);
        }
        String text = plain(page.content());
        String[] words = text.isEmpty() ? new String[0] : SPACES.split(text);
        if (words.length <= SUMMARY_WORDS) {
            return text;
        }
        return String.join(" ", List.of(words).subList(0, SUMMARY_WORDS)) + "…";
    }

    /** The description in the front matter, else the summary; plain text (UC-005 BR-002). */
    public static String description(Page page) {
        String own = page.data().getString("description");
        if (own != null && !own.isBlank()) {
            return plain(own);
        }
        return summary(page);
    }

    // ---------------------------------------------------------------- tags

    /** The tags of a page as written in its front matter, in that order. */
    public static List<String> tags(Page page) {
        Object value = page.data().getValue("tags");
        List<String> tags = new ArrayList<>();
        if (value instanceof JsonArray array) {
            array.forEach(tag -> {
                if (tag != null && !String.valueOf(tag).isBlank()) {
                    tags.add(String.valueOf(tag).strip());
                }
            });
        } else if (value instanceof String text && !text.isBlank()) {
            for (String tag : text.split("[,\\s]+")) {
                if (!tag.isBlank()) {
                    tags.add(tag);
                }
            }
        }
        return tags;
    }

    /** "Clean Code" → "clean-code": the tag in an address, as Hugo's urlize made it (UC-003 BR-001). */
    public static String tagKey(String tag) {
        String key = java.text.Normalizer.normalize(tag.strip().toLowerCase(Locale.ROOT), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return key.replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }

    /** "home-automation" → "Home Automation": the title of a tag without entry in data/tags.yml (UC-003 BR-004). */
    public static String humanize(String key) {
        StringBuilder title = new StringBuilder();
        for (String word : key.replace('-', ' ').split(" ")) {
            if (word.isEmpty()) {
                continue;
            }
            if (!title.isEmpty()) {
                title.append(' ');
            }
            title.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return title.toString();
    }

    /** Published posts with a tag, newest first (UC-003 Step 2). */
    public static List<DocumentPage> taggedWith(Site site, String key) {
        return newestFirst(site).stream().filter(post -> tags(post).stream().map(Posts::tagKey).anyMatch(key::equals))
                .toList();
    }

    /** Every tag of a published post with its number of posts, in alphabetical order of the key (UC-003 Step 1). */
    public static List<TagCount> tagDirectory(Site site) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (DocumentPage post : newestFirst(site)) {
            tags(post).stream().map(Posts::tagKey).distinct().forEach(key -> counts.merge(key, 1, Integer::sum));
        }
        return counts.entrySet().stream().map(e -> new TagCount(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(TagCount::key, TAG_ORDER)).toList();
    }

    public record TagCount(String key, int count) {
    }

    // ---------------------------------------------------------------- related posts

    /**
     * Up to two other posts that share the most tags, the newest first among posts that share as many (UC-002
     * BR-003). A post without tags has none.
     */
    public static List<DocumentPage> related(Page page) {
        List<String> own = tags(page).stream().map(Posts::tagKey).toList();
        if (own.isEmpty()) {
            return List.of();
        }
        String self = page.url().path();
        record Match(DocumentPage post, long score) {
        }
        List<Match> matches = new ArrayList<>();
        for (DocumentPage candidate : newestFirst(page.site())) {
            if (candidate.url().path().equals(self)) {
                continue;
            }
            long score = tags(candidate).stream().map(Posts::tagKey).distinct().filter(own::contains).count();
            if (score > 0) {
                matches.add(new Match(candidate, score));
            }
        }
        // newestFirst already holds the newer post first; a stable sort on the score keeps that within a score
        matches.sort(Comparator.comparingLong(Match::score).reversed());
        return matches.stream().limit(RELATED).map(Match::post).toList();
    }

    /** The next newer published post, or null for the newest (UC-002 BR-004). */
    public static DocumentPage newer(Page page) {
        return neighbour(page, 1);
    }

    /** The next older published post, or null for the oldest (UC-002 BR-004). */
    public static DocumentPage older(Page page) {
        return neighbour(page, -1);
    }

    private static DocumentPage neighbour(Page page, int step) {
        List<DocumentPage> posts = oldestFirst(page.site());
        for (int i = 0; i < posts.size(); i++) {
            if (posts.get(i).url().path().equals(page.url().path())) {
                int other = i + step;
                return other >= 0 && other < posts.size() ? posts.get(other) : null;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- front matter

    /** A text value of the front matter, or of an object in it: {@code text(page, "cover", "alt")}. */
    public static String text(Page page, String... path) {
        Object value = page.data();
        for (String key : path) {
            if (!(value instanceof JsonObject object)) {
                return null;
            }
            value = object.getValue(key);
        }
        return value == null ? null : Objects.toString(value).strip();
    }
}
