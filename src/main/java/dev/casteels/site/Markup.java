package dev.casteels.site;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import io.quarkiverse.roq.frontmatter.runtime.model.Page;

/**
 * The rendered Markdown of a page, finished as the Hugo render hooks finished it
 * (themes/custom/layouts/_default/_markup):
 * <ul>
 * <li>a link to another site opens in a new tab and carries the external-link icon (UC-002 BR-006);</li>
 * <li>an image is offered in several widths with its size, lazily loaded (UC-002 BR-008); an image without alt text
 * takes the title of the page, so it never reads as an empty image (UC-002 BR-010);</li>
 * <li>the text of a note is shown inline, as Hugo's RenderString gave it for one paragraph.</li>
 * </ul>
 */
public final class Markup {

    private static final Pattern LINK = Pattern.compile("<a href=\"(https?://[^\"]*)\"((?: title=\"[^\"]*\")?)>(.*?)</a>",
            Pattern.DOTALL);
    private static final Pattern IMAGE = Pattern.compile("<img src=\"([^\"]*)\" alt=\"([^\"]*)\"((?: title=\"[^\"]*\")?) ?/?>");
    private static final Pattern NOTE = Pattern.compile(
            "(<div class=\"mt-2 text-sm leading-7\">)\\s*<p>((?:(?!</?p>).)*?)</p>\\s*(</div></aside>)", Pattern.DOTALL);
    static final String IMAGE_CLASS = "my-6 rounded-lg";
    static final String CONTENT_SIZES = "(max-width: 768px) 100vw, 768px";

    private Markup() {
    }

    public static String finish(Page page, String html, Pictures pictures, String externalIcon) {
        if (html == null) {
            return "";
        }
        String done = typographer(html);
        // A code block can scroll sideways; tabindex lets a keyboard user reach and scroll it, as on the Hugo site (UC-001 BR-006).
        done = done.replace("<pre>", "<pre tabindex=\"0\">");
        done = NOTE.matcher(done).replaceAll(m -> Matcher.quoteReplacement(m.group(1) + m.group(2) + m.group(3)));
        done = LINK.matcher(done).replaceAll(m -> Matcher.quoteReplacement("<a href=\"" + m.group(1) + "\""
                + m.group(2) + " class=\"inline-flex items-center gap-1\" target=\"_blank\" rel=\"noopener\">"
                + m.group(3) + externalIcon + "</a>"));
        done = IMAGE.matcher(done).replaceAll(m -> {
            String alt = m.group(2).isEmpty() ? escape(page.title()) : m.group(2);
            String src = Pictures.attached(page, Posts.unescape(m.group(1)));
            Pictures.Picture picture = pictures.of(src);
            return Matcher.quoteReplacement(img(picture, src, alt, IMAGE_CLASS, CONTENT_SIZES, "lazy", null));
        });
        return done;
    }

    /** Elements whose text the typographer leaves alone: code, and what came from a tag parameter rather than Markdown. */
    private static final Pattern VERBATIM_START = Pattern.compile(
            "<(code|pre|kbd|script|style|figcaption)\\b|<p class=\"m-0 text-sm font-semibold");
    private static final Pattern TAG = Pattern.compile("<[^>]*>");

    /**
     * Typographic punctuation in the text, as Goldmark's typographer gave it on the Hugo site (UC-002 BR-007): "x" and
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

    /** An {@code <img>} as themes/custom/layouts/partials/image.html wrote it. */
    public static String img(Pictures.Picture picture, String src, String alt, String cssClass, String sizes,
            String loading, String fetchPriority) {
        StringBuilder img = new StringBuilder("<img src=\"").append(escape(src)).append('"');
        if (picture != null && picture.responsive()) {
            img.append(" srcset=\"").append(escape(picture.srcset())).append('"')
                    .append(" sizes=\"").append(escape(sizes)).append('"')
                    .append(" width=\"").append(picture.width()).append('"')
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
