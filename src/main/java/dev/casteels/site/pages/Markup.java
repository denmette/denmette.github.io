package dev.casteels.site.pages;

import dev.casteels.site.images.Pictures;

import dev.casteels.site.posts.Posts;

import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import io.quarkiverse.roq.frontmatter.runtime.model.Page;

/**
 * Post-processing of a page's rendered content:
 * <ul>
 * <li>a link to another site opens in a new tab and carries the external-link icon (UC-002 BR-006);</li>
 * <li>an image is offered in several widths with its size, lazily loaded (UC-002 BR-008); an image without alt text
 * takes the title of the page, so it never reads as an empty image (UC-002 BR-010);</li>
 * <li>a link to a larger image of the page opens it in a pop-over: it carries the address, the size and the description
 * of the image, for /js/image-viewer.js (UC-011 BR-001 to BR-003);</li>
 * <li>a note containing a single paragraph is shown without a redundant paragraph wrapper.</li>
 * </ul>
 */
final class Markup {

    private static final Pattern LINK = Pattern.compile("<a href=\"(https?://[^\"]*)\"((?: title=\"[^\"]*\")?)>(.*?)</a>",
            Pattern.DOTALL);
    private static final Pattern IMAGE = Pattern.compile("<img src=\"([^\"]*)\" alt=\"([^\"]*)\"((?: title=\"[^\"]*\")?) ?/?>");
    /** A link to an image file next to the page, with its other attributes and its text. */
    private static final Pattern IMAGE_LINK = Pattern.compile(
            "<a href=\"((?!/|[a-z]+:)[^\"?#]+\\.(?:webp|png|jpe?g))\"([^>]*)>(.*?)</a>", Pattern.DOTALL);
    private static final Pattern TITLE = Pattern.compile("\\s*title=\"([^\"]*)\"");
    private static final Pattern NOTE = Pattern.compile(
            "(<div class=\"mt-2 text-sm leading-7\">)\\s*<p>((?:(?!</?p>).)*?)</p>\\s*(</div></aside>)", Pattern.DOTALL);
    static final String IMAGE_CLASS = "my-6 rounded-lg";
    static final String CONTENT_SIZES = "(max-width: 768px) 100vw, 768px";

    private Markup() {
    }

    static String finish(Page page, String html, Pictures pictures, String externalIcon) {
        if (html == null) {
            return "";
        }
        String done = typographer(html);
        // UC-002 BR-011: a long code block of an example can be reached and scrolled with the keyboard.
        // NFR-001: a code block can scroll sideways; tabindex lets a keyboard user reach and scroll it.
        done = done.replaceAll("<pre(?![^>]*\\btabindex=)(?=[\\s>])", "<pre tabindex=\"0\"");
        done = NOTE.matcher(done).replaceAll(m -> Matcher.quoteReplacement(m.group(1) + m.group(2) + m.group(3)));
        done = LINK.matcher(done).replaceAll(m -> Matcher.quoteReplacement("<a href=\"" + m.group(1) + "\""
                + m.group(2) + " class=\"inline-flex items-center gap-1\" target=\"_blank\" rel=\"noopener\">"
                + m.group(3) + externalIcon + "</a>"));
        done = IMAGE_LINK.matcher(done).replaceAll(m -> Matcher.quoteReplacement(imageLink(page, pictures, m)));
        done = IMAGE.matcher(done).replaceAll(m -> {
            String alt = m.group(2).isEmpty() ? escape(page.title()) : m.group(2);
            String src = Pictures.attached(page, Posts.unescape(m.group(1)));
            Pictures.Picture picture = pictures.of(src);
            return Matcher.quoteReplacement(img(picture, src, alt, IMAGE_CLASS, CONTENT_SIZES, "lazy", null));
        });
        return done;
    }

    /**
     * A link to an image file of the page (UC-011 BR-001). It keeps leading to the image, so it works without JavaScript
     * and in a new tab; the size lets the pop-over keep its place while the image loads (BR-002), and the description is
     * the title of the link or else its text (BR-003). A link to a file the page does not have stays as it is, for the
     * link check to report.
     */
    private static String imageLink(Page page, Pictures pictures, MatchResult link) {
        String src = Pictures.attached(page, Posts.unescape(link.group(1)));
        Pictures.Size size = pictures.sizeOf(src);
        if (size == null) {
            return link.group();
        }
        Matcher title = TITLE.matcher(link.group(2));
        boolean titled = title.find();
        String alt = titled ? title.group(1) : TAG.matcher(link.group(3)).replaceAll("").replaceAll("\\s+", " ").strip()
                .replace("\"", "&quot;");
        String attributes = titled ? title.replaceFirst("") : link.group(2);
        return "<a href=\"" + escape(src) + "\"" + attributes + " data-image-viewer data-image-alt=\"" + alt
                + "\" data-image-width=\"" + size.width() + "\" data-image-height=\"" + size.height() + "\">"
                + link.group(3) + "</a>";
    }

    /** Elements whose text the typographer leaves alone: code, and what came from a tag parameter rather than Markdown. */
    // UC-002 BR-007: code keeps what was written; the typographer leaves it alone, so it is shown, never run.
    private static final Pattern VERBATIM_START = Pattern.compile(
            "<(code|pre|kbd|script|style|figcaption)\\b|<p class=\"m-0 text-sm font-semibold");
    private static final Pattern TAG = Pattern.compile("<[^>]*>");

    /**
     * Typographic punctuation in prose (UC-002 BR-007): "x" and
     * 'x' become curly quotes, an apostrophe in a word ’, -- and --- dashes and ... an ellipsis. Code, attributes,
     * figure captions and note titles keep what was written.
     */
    static String typographer(String html) {
        StringBuilder out = new StringBuilder(html.length());
        Matcher tag = TAG.matcher(html);
        int at = 0;
        String verbatim = null;
        char previous = ' ';
        while (tag.find()) {
            String text = html.substring(at, tag.start());
            if (verbatim == null) {
                previous = smarten(text, previous, out);
            } else {
                out.append(text);
                if (!text.isEmpty()) {
                    previous = text.charAt(text.length() - 1);
                }
            }
            String element = tag.group();
            out.append(element);
            if (verbatim == null) {
                Matcher start = VERBATIM_START.matcher(element);
                if (start.lookingAt()) {
                    verbatim = start.group(1) != null ? start.group(1) : "p";
                }
            } else if (element.equals("</" + verbatim + ">")) {
                verbatim = null;
            }
            at = tag.end();
        }
        if (verbatim == null) {
            smarten(html.substring(at), previous, out);
        } else {
            out.append(html.substring(at));
        }
        return out.toString();
    }

    /** One run of text; returns its last character, which decides how a quote right after the next tag opens. */
    private static char smarten(String text, char before, StringBuilder out) {
        String s = text.replace("&quot;", "\"").replace("&#39;", "'");
        char previous = before;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            char next = i + 1 < s.length() ? s.charAt(i + 1) : ' ';
            if (c == '.' && s.startsWith("...", i)) {
                out.append('…');
                i += 2;
                previous = '…';
                continue;
            }
            if (c == '-' && s.startsWith("---", i)) {
                out.append('—');
                i += 2;
                previous = '—';
                continue;
            }
            if (c == '-' && s.startsWith("--", i)) {
                out.append('–');
                i += 1;
                previous = '–';
                continue;
            }
            if (c == '"') {
                out.append(opens(previous, next) ? "&ldquo;" : "&rdquo;");
            } else if (c == '\'') {
                boolean inWord = Character.isLetterOrDigit(previous) && Character.isLetterOrDigit(next);
                out.append(!inWord && opens(previous, next) ? "&lsquo;" : "&rsquo;");
            } else {
                out.append(c);
            }
            previous = c;
        }
        return previous;
    }

    /** A quote opens after white space or an opening bracket, before something that is not white space. */
    private static boolean opens(char previous, char next) {
        boolean afterSpace = Character.isWhitespace(previous) || "([{—–".indexOf(previous) >= 0;
        return afterSpace && !Character.isWhitespace(next);
    }

    /** An accessible {@code <img>} with responsive sources when available, and its size when known (UC-002 BR-008). */
    static String img(Pictures.Picture picture, String src, String alt, String cssClass, String sizes,
            String loading, String fetchPriority) {
        StringBuilder img = new StringBuilder("<img src=\"").append(escape(src)).append('"');
        if (picture != null && picture.responsive()) {
            img.append(" srcset=\"").append(escape(picture.srcset())).append('"')
                    .append(" sizes=\"").append(escape(sizes)).append('"');
        }
        // UC-002 BR-008: every image states its size; a vector image has the size written in it and no srcset
        if (picture != null && picture.width() != null) {
            img.append(" width=\"").append(picture.width()).append('"')
                    .append(" height=\"").append(picture.height()).append('"');
        }
        img.append(" alt=\"").append(alt).append('"');
        if (cssClass != null && !cssClass.isEmpty()) {
            img.append(" class=\"").append(escape(cssClass)).append('"');
        }
        img.append(" loading=\"").append(loading).append("\" decoding=\"async\"");
        if (fetchPriority != null) {
            img.append(" fetchpriority=\"").append(fetchPriority).append('"');
        }
        if (alt.isEmpty()) {
            img.append(" aria-hidden=\"true\"");
        }
        return img.append(" />").toString();
    }

    static String escape(String text) {
        return text == null ? "" : text.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
