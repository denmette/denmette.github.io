package dev.casteels.site;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.nodes.Tag;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static io.restassured.RestAssured.when;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * What the use case tests share: the posts read straight from the files under content/ and data/ (the oracle), the
 * frozen live site under src/test/resources/live/, the generated pages as text, and small HTML helpers. Nothing here
 * asks the site's own code what it should do.
 */
final class SiteSupport {

    /** Where a site keeps its content and its data: the released site, or the fixture site of the edge cases. */
    record Root(Path content, Path data) {
    }

    static final Root REAL = new Root(Path.of("site/content"), Path.of("site/data"));
    /** The small second site of src/test/fixture-site/, see {@link FixtureSiteProfile}. */
    static final Root FIXTURE = new Root(Path.of("src/test/fixture-site/content"),
            Path.of("src/test/fixture-site/data"));
    /** What casteels.dev served before the move to Roq, frozen once. */
    static final Path LIVE = Path.of("src/test/resources/live");
    static final String SITE = "https://casteels.dev";
    static final ZoneId BRUSSELS = ZoneId.of("Europe/Brussels");
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String[] DUTCH_MONTHS = {"januari", "februari", "maart", "april", "mei", "juni", "juli",
            "augustus", "september", "oktober", "november", "december"};

    private SiteSupport() {
    }

    /** Reads YAML as a tree; a date such as 2026-11-02 stays the text it is written as. */
    static JsonNode yaml(String text) {
        Yaml yaml = new Yaml(new SafeConstructor(new LoaderOptions()) {
            {
                yamlConstructors.put(Tag.TIMESTAMP, new ConstructYamlStr());
            }
        });
        return JSON.valueToTree(yaml.load(text));
    }

    // ------------------------------------------------------------------ posts

    /** A post as written in content/posts/: front matter and body. */
    record Post(Root root, String folder, JsonNode data, String body) {

        String path() {
            return "/posts/" + data.get("slug").asText() + "/";
        }

        String title() {
            return data.get("title").asText();
        }

        LocalDate date() {
            return LocalDate.parse(data.get("date").asText().substring(0, 10));
        }

        LocalDate lastmod() {
            return data.hasNonNull("lastmod") ? LocalDate.parse(data.get("lastmod").asText().substring(0, 10)) : date();
        }

        String text(String key) {
            JsonNode node = data.get(key);
            return node == null || node.isNull() ? null : node.asText();
        }

        boolean draft() {
            return data.path("draft").asBoolean(false);
        }

        /** Dated today or earlier (Europe/Brussels) and not a draft: the build publishes it. */
        boolean released() {
            return !draft() && !date().isAfter(LocalDate.now(BRUSSELS));
        }

        List<String> tags() {
            List<String> tags = new ArrayList<>();
            data.path("tags").forEach(t -> tags.add(t.asText()));
            return tags;
        }

        List<String> aliases() {
            List<String> aliases = new ArrayList<>();
            data.path("aliases").forEach(a -> aliases.add(a.asText()));
            return aliases;
        }
    }

    static List<Post> all(Root root) {
        try (Stream<Path> dirs = Files.list(root.content().resolve("posts"))) {
            return dirs.filter(d -> Files.exists(d.resolve("index.md")) || Files.exists(d.resolve("index.adoc"))).sorted().map(d -> read(root, d)).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The posts that are built: dated today or earlier, not a draft; newest first. */
    static List<Post> released(Root root) {
        return all(root).stream().filter(Post::released)
                .sorted(Comparator.comparing(Post::date).reversed()).toList();
    }

    static List<Post> released() {
        return released(REAL);
    }

    /** Posts that are not published yet: dated after today, or draft. */
    static List<Post> unreleased(Root root) {
        return all(root).stream().filter(p -> !p.released()).toList();
    }

    private static Post read(Root root, Path dir) {
        try {
            String[] parts = Files.readString(dir.resolve(Files.exists(dir.resolve("index.md")) ? "index.md" : "index.adoc")).split("(?m)^---\\s*$", 3);
            return new Post(root, dir.getFileName().toString(), yaml(parts[1]), parts[2]);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The tag list, data/tags.yml: key to title and description. */
    static JsonNode tags(Root root) {
        return dataFile(root, "tags.yml").get("tags");
    }

    static JsonNode dataFile(Root root, String name) {
        try {
            return yaml(Files.readString(root.data().resolve(name)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The front matter of a page of content/, such as over-mij/index.md. */
    static JsonNode frontMatter(Root root, String file) {
        try {
            return yaml(Files.readString(root.content().resolve(file)).split("(?m)^---\\s*$", 3)[1]);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Released posts with a tag, newest first. */
    static List<Post> taggedWith(Root root, String tag) {
        return released(root).stream().filter(p -> p.tags().contains(tag)).toList();
    }

    /** Every tag of a released post, in alphabetical order. */
    static List<String> releasedTags(Root root) {
        return released(root).stream().flatMap(p -> p.tags().stream()).distinct().sorted().toList();
    }

    // ------------------------------------------------------------------ the frozen live site

    /** Lines of a file of the frozen live site, without comments and blank lines. */
    static List<String> liveLines(String file) {
        try {
            return Files.readAllLines(LIVE.resolve(file)).stream().map(String::strip)
                    .filter(l -> !l.isEmpty() && !l.startsWith("#")).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The og:title of every live page, by its address. */
    static Map<String, String> liveOgTitles() {
        Map<String, String> titles = new LinkedHashMap<>();
        try {
            for (String line : Files.readAllLines(LIVE.resolve("og-titles.tsv"))) {
                if (!line.isBlank() && !line.startsWith("#")) {
                    String[] parts = line.split("\t", 2);
                    titles.put(parts[0], parts[1]);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return titles;
    }

    // ------------------------------------------------------------------ fetching and reading pages

    static String get(String path) {
        return when().get(path).then().statusCode(200).extract().asString();
    }

    /** "21 januari 2025": day, full Dutch month name, year. */
    static String dutchDate(LocalDate date) {
        return date.getDayOfMonth() + " " + DUTCH_MONTHS[date.getMonthValue() - 1] + " " + date.getYear();
    }

    /** Visible text: tags removed, entities decoded, white space collapsed. */
    static String text(String html) {
        return unescape(html.replaceAll("(?s)<(script|style|svg)\\b.*?</\\1>", " ")
                .replaceAll("</?(a|strong|em|b|i|span|code|small|mark|sup|sub)\\b[^>]*>", "")
                .replaceAll("<[^>]+>", " "))
                .replaceAll("\\s+", " ").trim();
    }

    static String unescape(String s) {
        Matcher numeric = Pattern.compile("&#(x?)([0-9a-fA-F]+);").matcher(s);
        String decoded = numeric.replaceAll(m -> Matcher.quoteReplacement(
                new String(Character.toChars(Integer.parseInt(m.group(2), m.group(1).isEmpty() ? 10 : 16)))));
        return decoded.replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
                .replace("&rsquo;", "’").replace("&lsquo;", "‘").replace("&rdquo;", "”").replace("&ldquo;", "“")
                .replace("&amp;", "&");
    }

    /** The content of a meta tag by its name or property, decoded; null when the page has none. */
    static String meta(String html, String name) {
        String content = firstMatch(html, "<meta (?:name|property)=\"" + Pattern.quote(name)
                + "\" content=\"([^\"]*)\"");
        return content == null ? null : unescape(content);
    }

    /** The first group of the first match (white space and line ends included in {@code .}); fails when there is none. */
    static String first(String regex, String html) {
        Matcher m = Pattern.compile(regex, Pattern.DOTALL).matcher(html);
        assertThat(m.find()).as("%s in %s", regex, html.length() > 300 ? html.substring(0, 300) + "..." : html)
                .isTrue();
        return m.group(m.groupCount() == 0 ? 0 : 1);
    }

    /** The first group of every match (white space and line ends included in {@code .}). */
    static List<String> all(String regex, String html) {
        return allMatches(html, "(?s)" + regex);
    }

    static String firstMatch(String html, String regex) {
        Matcher m = Pattern.compile(regex, Pattern.DOTALL).matcher(html);
        return m.find() ? m.group(m.groupCount() == 0 ? 0 : 1) : null;
    }

    static List<String> allMatches(String html, String regex) {
        Matcher m = Pattern.compile(regex).matcher(html);
        List<String> found = new ArrayList<>();
        while (m.find()) {
            found.add(m.group(m.groupCount() == 0 ? 0 : 1));
        }
        return found;
    }

    /** The post cards of a list page, as the addresses they link to, in order. */
    static List<String> cardLinks(String html) {
        return all("<h2 class=\"text-xl font-semibold[^\"]*\">\\s*<a[^>]*href=\"([^\"]+)\"", html);
    }

    /** The JSON-LD of a page. */
    static JsonNode jsonLd(String html) {
        try {
            return JSON.readTree(first("<script type=\"application/ld\\+json\">(.*?)</script>", html));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // ------------------------------------------------------------------ workflows

    /**
     * A workflow of .github/workflows/ as a tree. YAML 1.1 reads the key {@code on} as the boolean true; it is given
     * back as "on".
     */
    static JsonNode workflow(String file) {
        try {
            Object loaded = new Yaml(new SafeConstructor(new LoaderOptions())).load(
                    Files.readString(Path.of(".github/workflows").resolve(file)));
            Map<Object, Object> renamed = new LinkedHashMap<>();
            ((Map<?, ?>) loaded).forEach((key, value) -> renamed.put(Boolean.TRUE.equals(key) ? "on" : key, value));
            return JSON.valueToTree(renamed);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** A job of a workflow, by its id. */
    static JsonNode job(JsonNode workflow, String id) {
        JsonNode job = workflow.path("jobs").path(id);
        if (job.isMissingNode()) {
            throw new AssertionError("no job '" + id + "'");
        }
        return job;
    }

    /** The steps of a job in order; given a workflow, of its one job. */
    static List<JsonNode> steps(JsonNode workflowOrJob) {
        JsonNode job = workflowOrJob.has("jobs") ? workflowOrJob.get("jobs").elements().next() : workflowOrJob;
        List<JsonNode> steps = new ArrayList<>();
        job.path("steps").forEach(steps::add);
        return steps;
    }

    /** The position of a step of a job (or of the one job of a workflow), found by its name, never by its index. */
    static int stepIndex(JsonNode workflow, String name) {
        List<JsonNode> steps = steps(workflow);
        for (int i = 0; i < steps.size(); i++) {
            if (name.equals(steps.get(i).path("name").asText())) {
                return i;
            }
        }
        throw new AssertionError("no step named '" + name + "'");
    }

    static JsonNode step(JsonNode workflow, String name) {
        return steps(workflow).get(stepIndex(workflow, name));
    }
}
