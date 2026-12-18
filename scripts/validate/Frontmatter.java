///usr/bin/env jbang "$0" "$@" ; exit $?
//DEPS org.yaml:snakeyaml:2.5
//JAVA 25+

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Checks the front matter of every post and page before Roq builds the site. Roq renders a page with a typo in a key,
 * a tag without a description or a missing cover without complaint, so these mistakes would only show on the live
 * site; this script turns them into a failed check.
 *
 * <p>This is step 3 of UC-007 Publish Post; its rules are UC-007 BR-001 to BR-004 and BR-010 to BR-012. They follow the "definitie van
 * klaar" for a post: title, description, summary and slug; author and lastmod; draft true or false; a cover.webp in
 * the bundle with alt text, also listed under images. The tags are read from {@code data/tags.yml}, never kept here.
 *
 * <p>Errors break a page, its address or its preview and fail the run. Warnings never fail the run, so an old post
 * cannot block a new one: they point at what is better fixed when the post is touched anyway.
 *
 * <p>Usage, from the root of the repository: {@code jbang scripts/validate/Frontmatter.java [root]}
 */
public class Frontmatter {

    static final Pattern CLEAN_SLUG = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");
    static final Pattern DATED_SLUG = Pattern.compile("[0-9]{4}(?:0[1-9]|1[0-2])-[a-z0-9]+(?:-[a-z0-9]+)*");
    static final Pattern DATED_FOLDER = Pattern.compile("(\\d{4}-\\d{2}-\\d{2})-.+");
    static final Pattern FRONT_MATTER = Pattern.compile("\\A---\\R(.*?)\\R---(?:\\R|\\z)", Pattern.DOTALL);
    /** A Hugo shortcode left in a text: Roq shows it as it is written. */
    static final Pattern HUGO_SHORTCODE = Pattern.compile("\\{\\{[<%]");
    static final int COVER_WIDTH = 2400;
    static final int COVER_HEIGHT = 1260;

    /** Every key a post may carry: the keys the layouts and the build read. */
    static final Set<String> POST_KEYS = Set.of("title", "description", "summary", "author", "date", "lastmod", "slug",
            "draft", "tags", "cover", "images", "aliases", "layout");
    static final Set<String> COVER_KEYS = Set.of("image", "alt", "title", "caption");
    /** The keys that must stay on one line: the description and summary are meta tags and search results. */
    static final Set<String> ONE_LINE = Set.of("title", "description", "summary");

    private final Path root;
    private final Report report = new Report();
    private Set<String> tags = Set.of();
    private final Map<String, Integer> tagUse = new TreeMap<>();
    /** The address of every post, and the file it comes from. */
    private final Map<String, String> addresses = new TreeMap<>();
    /** Every alias, with the file it is in: checked once every address is known. */
    private final List<String[]> aliases = new ArrayList<>();

    Frontmatter(Path root) {
        this.root = root;
    }

    public static void main(String[] args) throws IOException {
        Frontmatter check = new Frontmatter(Path.of(args.length > 0 ? args[0] : "site"));
        check.run();
        System.exit(check.report.print());
    }

    void run() throws IOException {
        checkContentFormat();
        tags = checkTagList();
        checkPosts();
        checkPages();
        checkAliases();
        // UC-007 BR-003: a tag no post uses is reported as a warning, never as an error.
        tags.stream().filter(tag -> !tagUse.containsKey(tag))
                .forEach(tag -> report.warning("data/tags.yml", "tag '" + tag + "' is used by no post"));
    }

    // ------------------------------------------------------------------------------------------- data

    /** UC-007 BR-010: narrative content has one supported authoring format. */
    private void checkContentFormat() throws IOException {
        Path content = root.resolve("content");
        if (!Files.isDirectory(content)) {
            return;
        }
        try (Stream<Path> files = Files.walk(content)) {
            for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                String name = file.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
                if (name.matches(".*\\.(md|markdown|mdown|mkd|asciidoc|asc|rst)$")) {
                    report.error(relative(file), "website text must use AsciiDoc (.adoc)");
                }
            }
        }
        for (Path folder : list(content.resolve("posts"), Files::isDirectory)) {
            if (!Files.isRegularFile(folder.resolve("index.adoc"))) {
                report.error(relative(folder), "a post bundle must contain index.adoc");
            }
        }
    }

    /** UC-003 BR-002: every tag has a title and a description for its page. */
    private Set<String> checkTagList() throws IOException {
        Path file = root.resolve("data/tags.yml");
        if (!Files.exists(file)) {
            report.error("data/tags.yml", "the tag list is missing");
            return Set.of();
        }
        Map<String, Object> data = yamlMap(file);
        if (!(data.get("tags") instanceof Map<?, ?> list)) {
            report.error("data/tags.yml", "has no 'tags:' with a title and description per tag");
            return Set.of();
        }
        Set<String> keys = new HashSet<>();
        list.forEach((key, value) -> {
            String tag = String.valueOf(key);
            keys.add(tag);
            if (!CLEAN_SLUG.matcher(tag).matches()) {
                report.error("data/tags.yml", "tag '" + tag + "' is not a slug (lower case, digits, hyphens)");
            }
            if (!(value instanceof Map<?, ?> entry)) {
                report.error("data/tags.yml", "tag '" + tag + "' has no title and description");
                return;
            }
            if (blank(entry.get("title"))) {
                report.error("data/tags.yml", "tag '" + tag + "' has no title");
            }
            if (blank(entry.get("description"))) {
                report.error("data/tags.yml", "tag '" + tag + "' has no description for its page");
            }
        });
        return keys;
    }

    // ------------------------------------------------------------------------------------------- posts

    private void checkPosts() throws IOException {
        Map<String, String> slugs = new HashMap<>();
        for (Path page : bundles(root.resolve("content/posts"))) {
            String folder = page.getParent().getFileName().toString();
            String where = relative(page);
            String text = Files.readString(page);
            Map<String, Object> fm = frontMatter(text, where);
            if (fm == null) {
                continue;
            }
            closedKeys(where, fm, POST_KEYS, "");
            oneLine(where, text);
            requireText(where, fm, "title");
            requireText(where, fm, "description");
            requireText(where, fm, "summary");
            requireText(where, fm, "author");
            LocalDate date = date(where, fm, "date", true);
            LocalDate lastmod = date(where, fm, "lastmod", true);
            if (date != null && lastmod != null && lastmod.isBefore(date)) {
                report.error(where, "lastmod " + lastmod + " is before the date " + date);
            }
            if (!(fm.get("draft") instanceof Boolean)) {
                report.error(where, "draft must be true or false, is " + fm.get("draft"));
            }
            checkSlug(where, fm, slugs);
            checkTags(where, fm);
            checkCover(where, page.getParent(), fm);
            if (HUGO_SHORTCODE.matcher(text).find()) {
                report.error(where, "holds a Hugo shortcode {{< ... >}}; use {#note} or {#figure} instead");
            }
            checkText(where, text);
            Matcher dated = DATED_FOLDER.matcher(folder);
            if (dated.matches() && date != null && !dated.group(1).equals(date.toString())) {
                report.warning(where, "folder date " + dated.group(1) + " is not the date " + date);
            }
        }
    }

    /**
     * UC-007 BR-002: the slug is the address, /posts/{slug}/. It is a clean slug, used once; changing it moves the
     * post, which the link check of the build catches for a published post.
     */
    private void checkSlug(String where, Map<String, Object> fm, Map<String, String> slugs) {
        Object slug = fm.get("slug");
        if (blank(slug)) {
            report.error(where, "no slug; the address of the post is /posts/{slug}/");
            return;
        }
        String value = slug.toString();
        if (!CLEAN_SLUG.matcher(value).matches()) {
            report.error(where, "slug '" + value + "' is not lower case letters, digits and hyphens");
        }
        if (!DATED_SLUG.matcher(value).matches()) {
            report.error(where, "slug '" + value + "' must start with YYYYMM- (a valid month), followed by lower case words separated by hyphens");
        }
        String earlier = slugs.putIfAbsent(value, where);
        if (earlier != null) {
            report.error(where, "slug '" + value + "' is also the slug of " + earlier);
        }
        page(where, "/posts/" + value + "/", fm);
    }

    /** UC-007 BR-003: at least one tag, each once, each in data/tags.yml. */
    private void checkTags(String where, Map<String, Object> fm) {
        if (!(fm.get("tags") instanceof List<?> list) || list.isEmpty()) {
            report.error(where, "tags must list at least one tag of data/tags.yml");
            return;
        }
        Set<String> seen = new HashSet<>();
        for (Object tag : list) {
            String key = String.valueOf(tag);
            if (!seen.add(key)) {
                report.error(where, "tag '" + key + "' is listed twice");
            }
            if (!tags.contains(key)) {
                report.error(where, "tag '" + key + "' is not in data/tags.yml");
            }
            tagUse.merge(key, 1, Integer::sum);
        }
    }

    /**
     * UC-007 BR-004 and UC-005 BR-006: the cover is cover.webp in the bundle, with alt text, and is the image for
     * social cards ({@code images}). A cover that is not 2400 x 1260 is cropped differently on social cards.
     */
    private void checkCover(String where, Path bundle, Map<String, Object> fm) {
        if (!(fm.get("cover") instanceof Map<?, ?> raw)) {
            report.error(where, "no cover with image: \"cover.webp\" and alt");
            return;
        }
        Map<String, Object> cover = new LinkedHashMap<>();
        raw.forEach((key, value) -> cover.put(String.valueOf(key), value));
        closedKeys(where, cover, COVER_KEYS, "cover.");
        if (!"cover.webp".equals(String.valueOf(cover.get("image")))) {
            report.error(where, "cover.image must be cover.webp, is " + cover.get("image"));
        }
        if (blank(cover.get("alt"))) {
            report.error(where, "cover.alt is empty: describe what the image shows");
        }
        if (!(fm.get("images") instanceof List<?> images) || !images.contains("cover.webp")) {
            report.error(where, "images must list cover.webp, the image of social cards");
        }
        Path file = bundle.resolve("cover.webp");
        if (!Files.exists(file)) {
            report.error(where, "the bundle has no cover.webp");
            return;
        }
        int[] size = webpSize(file);
        if (size == null) {
            report.error(where, "cover.webp is not a WebP image");
        } else if (size[0] != COVER_WIDTH || size[1] != COVER_HEIGHT) {
            report.warning(where, "cover.webp is " + size[0] + "x" + size[1] + ", preferably "
                    + COVER_WIDTH + "x" + COVER_HEIGHT);
        }
    }

    // ------------------------------------------------------------------------------------------- pages

    /** A page outside the posts (Over mij, Privacy, Zoeken) has front matter with a title. */
    private void checkPages() throws IOException {
        List<Path> pages = new ArrayList<>();
        for (Path file : list(root.resolve("content"), path ->
                path.toString().endsWith(".adoc"))) {
            pages.add(file);
        }
        for (Path folder : list(root.resolve("content"), Files::isDirectory)) {
            Path page = folder.resolve("index.adoc");
            if (!folder.getFileName().toString().equals("posts") && Files.exists(page)) {
                pages.add(page);
            }
        }
        for (Path page : pages) {
            String where = relative(page);
            String text = Files.readString(page);
            Map<String, Object> fm = frontMatter(text, where);
            if (fm == null) {
                continue;
            }
            requireText(where, fm, "title");
            oneLine(where, text);
            if (fm.containsKey("sitemap") && !(fm.get("sitemap") instanceof Boolean)) {
                report.error(where, "sitemap must be true or false, is " + fm.get("sitemap"));
            }
            if (HUGO_SHORTCODE.matcher(text).find()) {
                report.error(where, "holds a Hugo shortcode {{< ... >}}; use {#note} or {#figure} instead");
            }
            checkText(where, text);
        }
    }

    // ------------------------------------------------------------------------------------------- text

    static final Pattern HEADING = Pattern.compile("^(={1,6}|#{1,6})\\s+\\S.*$");
    static final Pattern FENCE = Pattern.compile("^(-{4,}|\\.{4,}|\\+{4,}|/{4,}|\\|={3,}|`{3,})\\s*$");
    static final Pattern CALLOUT_IN_CODE = Pattern.compile("<(\\d+)>\\s*$");
    static final Pattern CALLOUT_ITEM = Pattern.compile("^<(\\d+)>\\s+\\S.*$");
    static final Pattern COLLAPSIBLE = Pattern.compile("^\\[[^\\]]*%collapsible[^\\]]*]\\s*$");

    /**
     * UC-007 BR-011 and BR-012, for the text of a post or page: the headings in order, and every example complete. Both
     * stop the publication (A3).
     */
    private void checkText(String where, String text) {
        Matcher fm = FRONT_MATTER.matcher(text);
        int offset = fm.find() ? (int) text.substring(0, fm.end()).lines().count() : 0;
        List<String> lines = text.lines().skip(offset).toList();
        headings(where, lines, offset);
        examples(where, lines, offset);
    }

    /** UC-007 BR-011: the title is the only first-level heading; the text starts at the second level and skips none. */
    private void headings(String where, List<String> lines, int offset) {
        int level = 1;
        String fence = null;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            Matcher f = FENCE.matcher(line);
            if (f.matches()) {
                String kind = f.group(1).substring(0, 1);
                if (fence == null && !"=".equals(kind)) {
                    fence = kind;
                } else if (kind.equals(fence)) {
                    fence = null;
                }
                continue;
            }
            Matcher h = HEADING.matcher(line);
            if (fence != null || !h.matches()) {
                continue;
            }
            int found = h.group(1).length();
            String at = where + ":" + (offset + i + 1);
            if (found == 1) {
                report.error(at, "heading '" + line.strip() + "' is of the first level: the title is the only"
                        + " first-level heading, the headings of the text start at ==");
            } else if (found > level + 1) {
                report.error(at, "heading '" + line.strip() + "' skips a level: it is of level " + found
                        + " after level " + level);
            }
            level = found;
        }
    }

    /**
     * UC-007 BR-012: a Collapsible Example has a title; every callout number in the code of an example has exactly
     * one explanation with that number below it, and every explanation has its number in that code.
     */
    private void examples(String where, List<String> lines, int offset) {
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (COLLAPSIBLE.matcher(line).matches() && !line.contains("title=")) {
                int before = i - 1;
                while (before >= 0 && lines.get(before).isBlank()) {
                    before--;
                }
                if (before < 0 || !lines.get(before).matches("^\\.[^.\\s].*")) {
                    report.error(where + ":" + (offset + i + 1), "a collapsible example has no title");
                }
            }
            Matcher open = FENCE.matcher(line);
            if (!open.matches() || !line.startsWith("----")) {
                continue;
            }
            int close = i + 1;
            while (close < lines.size() && !lines.get(close).equals(line.strip())) {
                close++;
            }
            List<Integer> marked = new ArrayList<>();
            for (int j = i + 1; j < Math.min(close, lines.size()); j++) {
                Matcher callout = CALLOUT_IN_CODE.matcher(lines.get(j));
                if (callout.find()) {
                    marked.add(Integer.valueOf(callout.group(1)));
                }
            }
            List<Integer> explained = new ArrayList<>();
            int k = close + 1;
            while (k < lines.size()) {
                if (lines.get(k).isBlank()) {
                    k++;
                    continue;
                }
                Matcher item = CALLOUT_ITEM.matcher(lines.get(k));
                if (!item.matches()) {
                    break;
                }
                explained.add(Integer.valueOf(item.group(1)));
                k++;
                while (k < lines.size() && !lines.get(k).isBlank() && !CALLOUT_ITEM.matcher(lines.get(k)).matches()) {
                    k++;
                }
            }
            String at = where + ":" + (offset + i + 1);
            for (Integer number : new java.util.TreeSet<>(marked)) {
                long count = explained.stream().filter(number::equals).count();
                if (count == 0) {
                    report.error(at, "the code marks <" + number + "> but no explanation has that number");
                } else if (count > 1) {
                    report.error(at, "the code marks <" + number + "> but " + count + " explanations have that number");
                }
            }
            for (Integer number : new java.util.TreeSet<>(explained)) {
                if (!marked.contains(number)) {
                    report.error(at, "an explanation has the number <" + number + "> but the code does not mark it");
                }
            }
            i = Math.max(i, close);
        }
    }

    // ------------------------------------------------------------------------------------------- aliases

    private void page(String where, String address, Map<String, Object> fm) {
        addresses.put(address, where);
        if (!fm.containsKey("aliases")) {
            return;
        }
        if (!(fm.get("aliases") instanceof List<?> list) || list.isEmpty()) {
            report.error(where, "aliases must list the earlier addresses of the post, such as - \"/old/address/\"");
            return;
        }
        list.forEach(alias -> aliases.add(new String[] {where, String.valueOf(alias)}));
    }

    /**
     * UC-007 BR-005: an alias is an earlier address of this site that now leads to the post. It is a path CloudFront
     * can serve as a folder (no file extension), not the address of a page, and used once.
     */
    private void checkAliases() {
        Set<String> taken = new HashSet<>(addresses.keySet());
        taken.addAll(List.of("/", "/posts/", "/tags/", "/zoeken/", "/over-mij/", "/privacy/"));
        tags.forEach(tag -> taken.add("/tags/" + tag + "/"));
        Map<String, String> seen = new HashMap<>();
        for (String[] entry : aliases) {
            String where = entry[0];
            String alias = entry[1].trim();
            if (!alias.startsWith("/") || alias.startsWith("//") || alias.equals("/")) {
                report.error(where, "alias '" + alias + "' is not a path of this site, such as /old/address/");
                continue;
            }
            if (!alias.matches("[A-Za-z0-9/._~-]+")) {
                report.error(where, "alias '" + alias + "' holds characters other than letters, digits, / . _ ~ -");
                continue;
            }
            String last = alias.replaceFirst("/$", "");
            if (last.substring(last.lastIndexOf('/') + 1).contains(".")) {
                report.error(where, "alias '" + alias + "' has a file extension: the live site only redirects"
                        + " addresses without one");
                continue;
            }
            String address = last + "/";
            String owner = addresses.get(address);
            if (where.equals(owner)) {
                report.error(where, "alias '" + alias + "' is the post's own address");
            } else if (owner != null) {
                report.error(where, "alias '" + alias + "' is the address of " + owner);
            } else if (taken.contains(address)) {
                report.error(where, "alias '" + alias + "' is the address of a page of the site");
            } else {
                String earlier = seen.putIfAbsent(address, where);
                if (earlier != null) {
                    report.error(where, "alias '" + alias + "' is also an alias of " + earlier);
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------- shared rules

    private void closedKeys(String where, Map<String, Object> fm, Set<String> allowed, String prefix) {
        fm.keySet().stream().filter(key -> !allowed.contains(key)).sorted()
                .forEach(key -> report.error(where, "unknown key '" + prefix + key
                        + "' (a typo, or a key no layout reads)"));
    }

    /** UC-007 BR-001: title, description and summary on one line, never a YAML block that adds line breaks. */
    private void oneLine(String where, String text) {
        Matcher fm = FRONT_MATTER.matcher(text);
        if (!fm.find()) {
            return;
        }
        String[] lines = fm.group(1).split("\\R");
        for (int i = 0; i < lines.length; i++) {
            Matcher key = Pattern.compile("^(\\w+)\\s*:\\s*(.*)$").matcher(lines[i]);
            if (!key.matches() || !ONE_LINE.contains(key.group(1))) {
                continue;
            }
            String value = key.group(2).trim();
            boolean block = value.matches("[|>][-+]?");
            boolean continued = value.isEmpty() && i + 1 < lines.length && lines[i + 1].matches("^\\s+\\S.*");
            if (block || continued) {
                report.error(where + ":" + (i + 2), key.group(1) + " must stay on one line");
            }
        }
    }

    private void requireText(String where, Map<String, Object> fm, String key) {
        if (blank(fm.get(key))) {
            report.error(where, "no " + key);
        }
    }

    private LocalDate date(String where, Map<String, Object> fm, String key, boolean required) {
        Object value = fm.get(key);
        if (value instanceof Date date) {
            return date.toInstant().atZone(ZoneOffset.UTC).toLocalDate();
        }
        if (blank(value)) {
            if (required) {
                report.error(where, "no " + key);
            }
            return null;
        }
        try {
            return LocalDate.parse(value.toString().length() > 10 ? value.toString().substring(0, 10)
                    : value.toString());
        } catch (DateTimeParseException e) {
            report.error(where, key + " is not yyyy-mm-dd: " + value);
            return null;
        }
    }

    // ------------------------------------------------------------------------------------------- files

    /** The width and height of a WebP image from its header, or null when it is not one. */
    static int[] webpSize(Path file) {
        try (InputStream in = Files.newInputStream(file)) {
            ByteBuffer b = ByteBuffer.wrap(in.readNBytes(30)).order(ByteOrder.LITTLE_ENDIAN);
            if (b.limit() < 30 || b.getInt(0) != 0x46464952 || b.getInt(8) != 0x50424557) {
                return null;
            }
            String chunk = new String(new byte[] {b.get(12), b.get(13), b.get(14), b.get(15)});
            return switch (chunk) {
                case "VP8 " -> new int[] {b.getShort(26) & 0x3fff, b.getShort(28) & 0x3fff};
                case "VP8L" -> {
                    int bits = b.getInt(21);
                    yield new int[] {(bits & 0x3fff) + 1, ((bits >> 14) & 0x3fff) + 1};
                }
                case "VP8X" -> new int[] {(b.getInt(24) & 0xffffff) + 1, ((b.getInt(27) & 0xffffff)) + 1};
                default -> null;
            };
        } catch (IOException e) {
            return null;
        }
    }

    private Map<String, Object> frontMatter(String text, String where) {
        Matcher matcher = FRONT_MATTER.matcher(text);
        if (!matcher.find()) {
            report.error(where, "no front matter between --- lines");
            return null;
        }
        try {
            Object parsed = yaml().load(matcher.group(1));
            if (parsed instanceof Map<?, ?> map) {
                Map<String, Object> fm = new LinkedHashMap<>();
                map.forEach((key, value) -> fm.put(String.valueOf(key), value));
                return fm;
            }
            report.error(where, "front matter is not a set of keys");
        } catch (RuntimeException e) {
            report.error(where, "front matter is not valid YAML: " + e.getMessage().lines().findFirst().orElse(""));
        }
        return null;
    }

    private Map<String, Object> yamlMap(Path file) throws IOException {
        try {
            Object parsed = yaml().load(Files.readString(file));
            Map<String, Object> map = new LinkedHashMap<>();
            if (parsed instanceof Map<?, ?> raw) {
                raw.forEach((key, value) -> map.put(String.valueOf(key), value));
            } else {
                report.error(relative(file), "is not a set of keys");
            }
            return map;
        } catch (RuntimeException e) {
            report.error(relative(file), "is not valid YAML: " + e.getMessage().lines().findFirst().orElse(""));
            return Map.of();
        }
    }

    private static Yaml yaml() {
        return new Yaml(new SafeConstructor(new LoaderOptions()));
    }

    private static List<Path> bundles(Path section) throws IOException {
        if (!Files.isDirectory(section)) {
            return List.of();
        }
        try (Stream<Path> folders = Files.list(section)) {
            return folders.filter(Files::isDirectory)
                    .map(folder -> folder.resolve("index.adoc"))
                    .filter(Files::exists).sorted().toList();
        }
    }

    private static List<Path> list(Path folder, java.util.function.Predicate<Path> filter) throws IOException {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(filter).sorted().toList();
        }
    }

    private String relative(Path path) {
        return root.relativize(path).toString();
    }

    private static boolean blank(Object value) {
        return value == null || value.toString().isBlank();
    }

    // ------------------------------------------------------------------------------------------- report

    /** The problems found, printed per file; in GitHub Actions also as annotations on the file. */
    static final class Report {

        private final List<String[]> errors = new ArrayList<>();
        private final List<String[]> warnings = new ArrayList<>();

        void error(String file, String message) {
            errors.add(new String[] {file, message});
        }

        void warning(String file, String message) {
            warnings.add(new String[] {file, message});
        }

        int print() {
            boolean actions = System.getenv("GITHUB_ACTIONS") != null;
            warnings.forEach(w -> System.out.println(actions
                    ? "::warning file=" + w[0] + "::" + w[1] : "warning: " + w[0] + ": " + w[1]));
            errors.forEach(e -> System.out.println(actions
                    ? "::error file=" + e[0] + "::" + e[1] : "error: " + e[0] + ": " + e[1]));
            System.out.println(errors.size() + " error(s), " + warnings.size() + " warning(s)");
            return errors.isEmpty() ? 0 : 1;
        }
    }
}
