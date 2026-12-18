package dev.casteels.site.images;

import dev.casteels.site.posts.Posts;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import com.luciad.imageio.webp.WebPImageReaderSpi;
import com.luciad.imageio.webp.WebPImageWriterSpi;
import com.luciad.imageio.webp.WebPWriteParam;

import io.quarkiverse.roq.frontmatter.runtime.model.Page;
import io.quarkiverse.roq.frontmatter.runtime.model.Site;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

/**
 * Responsive images (UC-002 BR-008): every image of a post is offered at 320, 480, 768,
 * 1024 and 1280 pixels wide, as far as the original is that wide, plus the original itself, in the format of the
 * original. A phone then does not download a 2400 pixel cover to show it 400 pixels wide.
 * <p>
 * Roq has no image processing. A variant has an address next to its original, {@code cover.webp} giving
 * {@code cover-480w.webp}; {@link PictureRoute} serves it, made on the first request and kept in a cache folder, and
 * {@link PictureSelection} hands every variant to the generator. Dev mode and the generated site serve the same files.
 * <p>
 * Hugo named its variants after a hash ({@code cover_hu_6ab7dcc5ce64f58.webp}) that cannot be made again. The ones that
 * were live are listed in {@code legacy-images.tsv} with their width, and stay reachable as a resize of the original
 * (UC-002 BR-009).
 */
@Singleton
public class Pictures {

    /** Supported responsive image widths. */
    private static final List<Integer> WIDTHS = List.of(320, 480, 768, 1024, 1280);

    static final Pattern VARIANT = Pattern.compile("^(/.+)-(\\d+)w\\.(webp|png|jpe?g)$");
    static final Pattern LEGACY = Pattern.compile("^(/.+)_hu_[0-9a-f]+\\.(webp|png|jpe?g)$");
    /** Either kind of address, for the route. */
    static final Pattern ANY = Pattern.compile("^/.+(-\\d+w|_hu_[0-9a-f]+)\\.(webp|png|jpe?g)$");
    private static final Set<String> EXTENSIONS = Set.of("webp", "png", "jpg", "jpeg", "svg");
    private static final float QUALITY = 0.85f;
    /** Bump to throw away the cached variants after a change in how they are made. */
    private static final String RECIPE = "1";

    static {
        System.setProperty("java.awt.headless", "true");
    }

    private final Map<Path, Size> sizes = new ConcurrentHashMap<>();
    private volatile Map<String, Path> folders;
    private volatile Map<String, Integer> legacy;

    @Inject
    Site site;

    @ConfigProperty(name = "casteels.pictures.cache", defaultValue = "target/pictures")
    Path cache;

    public record Size(int width, int height) {
    }

    /**
     * An image ready for an {@code <img>}: {@code srcset} is null when there is nothing to resize (an external address,
     * a file that cannot be read, a vector image, which has a size but one width only), and the template then shows the
     * address as it is.
     */
    public record Picture(String src, String srcset, Integer width, Integer height) {

        public boolean responsive() {
            return srcset != null;
        }
    }

    /** The picture of an address of the site; null when there is no address. */
    public Picture of(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        Path source = source(url);
        Size size = source == null ? null : size(source);
        if (size == null) {
            return new Picture(url, null, null, null);
        }
        if (!isAttached(url)) {
            // a root-level static file, such as the header portrait: keep the original only
            return new Picture(url, url + " " + size.width() + "w", size.width(), size.height());
        }
        String extension = extension(url);
        if (extension.equals("svg")) {
            // UC-002 BR-008: a vector image is offered as it is, in one width, and states the size written in it
            return new Picture(url, null, size.width(), size.height());
        }
        String stem = stem(url);
        List<String> candidates = new ArrayList<>();
        for (int width : WIDTHS) {
            if (size.width() >= width) {
                candidates.add(stem + "-" + width + "w." + extension + " " + width + "w");
            }
        }
        candidates.add(url + " " + size.width() + "w");
        return new Picture(url, String.join(", ", candidates), size.width(), size.height());
    }

    /** The address of a file attached to a page ({@code images/x.png}), or the address as given when it is not one. */
    public static String attached(Page page, String name) {
        if (name == null || name.startsWith("/") || name.contains("://")) {
            return name;
        }
        String clean = name.startsWith("./") ? name.substring(2) : name;
        String base = page.url().path();
        return (base.endsWith("/") ? base : base + "/") + clean;
    }

    /** Every variant address the given picture uses. */
    static List<String> variants(Picture picture) {
        if (picture == null || !picture.responsive()) {
            return List.of();
        }
        List<String> paths = new ArrayList<>();
        for (String candidate : picture.srcset().split(",\\s*")) {
            String path = candidate.split("\\s+")[0];
            if (VARIANT.matcher(path).matches()) {
                paths.add(path);
            }
        }
        return paths;
    }

    /** Every Hugo address that stays reachable (UC-002 BR-009). */
    Set<String> legacyAddresses() {
        return legacy().keySet();
    }

    /** The bytes of a variant address, or null when it names no variant of an image of this site. */
    Variant variant(String path) {
        Matcher variant = VARIANT.matcher(path);
        Matcher hugo = LEGACY.matcher(path);
        String original;
        int width;
        if (legacy().containsKey(path) && hugo.matches()) {
            original = hugo.group(1) + "." + hugo.group(2);
            width = legacy().get(path);
        } else if (variant.matches()) {
            original = variant.group(1) + "." + variant.group(3);
            width = Integer.parseInt(variant.group(2));
            if (!WIDTHS.contains(width)) {
                return null;
            }
        } else {
            return null;
        }
        Path source = source(original);
        if (source == null || !isAttached(original)) {
            return null;
        }
        String format = extension(original);
        return new Variant(contentType(format), cached(source, width, format));
    }

    record Variant(String contentType, byte[] bytes) {
    }

    /** The size of the image behind an address of the site, or null when there is none. */
    public Size sizeOf(String url) {
        Path source = url == null ? null : source(url);
        return source == null ? null : size(source);
    }

    private static String contentType(String format) {
        return switch (format) {
            case "webp" -> "image/webp";
            case "png" -> "image/png";
            default -> "image/jpeg";
        };
    }

    private static String stem(String url) {
        int dot = url.lastIndexOf('.');
        return dot > url.lastIndexOf('/') ? url.substring(0, dot) : url;
    }

    private static String extension(String url) {
        int dot = url.lastIndexOf('.');
        return dot > url.lastIndexOf('/') ? url.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
    }

    private boolean isAttached(String url) {
        return folderOf(url) != null;
    }

    /** The file behind an image address: a file of a page bundle, or else a file of static/. */
    Path source(String url) {
        if (url.startsWith("http://") || url.startsWith("https://") || !url.startsWith("/") || url.contains("..")
                || !EXTENSIONS.contains(extension(url))) {
            return null;
        }
        Map.Entry<String, Path> bundle = folderOf(url);
        Path file = bundle != null ? bundle.getValue().resolve(url.substring(bundle.getKey().length()))
                : siteDir().resolve("static" + url);
        return Files.isRegularFile(file) ? file : null;
    }

    /** The page bundle an address lies in: the longest page address it starts with. */
    private Map.Entry<String, Path> folderOf(String url) {
        Map.Entry<String, Path> best = null;
        for (Map.Entry<String, Path> entry : folders().entrySet()) {
            if (url.startsWith(entry.getKey()) && url.length() > entry.getKey().length()
                    && (best == null || entry.getKey().length() > best.getKey().length())) {
                best = entry;
            }
        }
        return best;
    }

    /** The address of every page that is a folder with an index file, with that folder. */
    private Map<String, Path> folders() {
        if (folders == null) {
            Map<String, Path> found = new LinkedHashMap<>();
            List<Page> pages = new ArrayList<>(site.pages());
            pages.addAll(Posts.newestFirst(site));
            for (Page page : pages) {
                String file = page.source().file().relativePath().replace('\\', '/');
                String name = file.substring(file.lastIndexOf('/') + 1);
                String path = page.url().path();
                if (name.startsWith("index.") && path.endsWith("/") && !path.equals("/")) {
                    found.putIfAbsent(path, Path.of(page.source().file().siteDirPath()).resolve(file).getParent());
                }
            }
            folders = found;
        }
        return folders;
    }

    private Map<String, Integer> legacy() {
        if (legacy == null) {
            Map<String, Integer> read = new LinkedHashMap<>();
            try (InputStream in = Pictures.class.getResourceAsStream("/legacy-images.tsv")) {
                if (in != null) {
                    for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                        String[] fields = line.strip().split("\t");
                        if (fields.length == 2 && !line.startsWith("#")) {
                            read.put(fields[0], Integer.valueOf(fields[1]));
                        }
                    }
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            legacy = read;
        }
        return legacy;
    }

    private Path siteDir() {
        return Path.of(site.index().source().file().siteDirPath());
    }

    private Size size(Path source) {
        return sizes.computeIfAbsent(source, file -> {
            if (file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".svg")) {
                return svgSize(file);
            }
            try (ImageInputStream in = ImageIO.createImageInputStream(file.toFile())) {
                ImageReader reader = reader(file);
                reader.setInput(in);
                try {
                    return new Size(reader.getWidth(0), reader.getHeight(0));
                } finally {
                    reader.dispose();
                }
            } catch (IOException | RuntimeException unreadable) {
                return null;
            }
        });
    }

    private static final Pattern SVG_ROOT = Pattern.compile("<svg\\b[^>]*>", Pattern.DOTALL);
    private static final Pattern NUMBER = Pattern.compile("^\\s*(\\d+(?:\\.\\d+)?)(?:px)?\\s*$");

    /**
     * The size written in a vector image (UC-002 BR-008): the width and height attributes of its svg element, else its
     * viewBox; null when it has neither (or is no SVG).
     */
    public static Size svgSize(Path file) {
        try {
            Matcher root = SVG_ROOT.matcher(Files.readString(file));
            if (!root.find()) {
                return null;
            }
            String tag = root.group();
            Integer width = pixels(attribute(tag, "width"));
            Integer height = pixels(attribute(tag, "height"));
            if (width != null && height != null) {
                return new Size(width, height);
            }
            String viewBox = attribute(tag, "viewBox");
            if (viewBox != null) {
                String[] box = viewBox.strip().split("[\\s,]+");
                if (box.length == 4) {
                    Integer boxWidth = pixels(box[2]);
                    Integer boxHeight = pixels(box[3]);
                    if (boxWidth != null && boxHeight != null) {
                        return new Size(boxWidth, boxHeight);
                    }
                }
            }
            return null;
        } catch (IOException | RuntimeException unreadable) {
            return null;
        }
    }

    private static String attribute(String tag, String name) {
        Matcher m = Pattern.compile("\\s" + name + "\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')").matcher(tag);
        return m.find() ? (m.group(1) != null ? m.group(1) : m.group(2)) : null;
    }

    /** A positive length in pixels (a plain number or a number with px), rounded; null for any other unit. */
    private static Integer pixels(String length) {
        if (length == null) {
            return null;
        }
        Matcher m = NUMBER.matcher(length);
        if (!m.matches()) {
            return null;
        }
        int value = (int) Math.round(Double.parseDouble(m.group(1)));
        return value > 0 ? value : null;
    }

    /** A variant from the cache, made first when it is not there. The key covers the source's size and date. */
    private byte[] cached(Path source, int width, String format) {
        try {
            String key = source.toAbsolutePath() + "|" + Files.size(source) + "|" + Files.getLastModifiedTime(source)
                    + "|" + width + "|" + format + "|" + RECIPE;
            Path file = cache.resolve(sha1(key) + "." + format);
            if (Files.isRegularFile(file)) {
                return Files.readAllBytes(file);
            }
            byte[] bytes = encode(resize(read(source), width), format);
            Files.createDirectories(cache);
            Path partial = Files.createTempFile(cache, "variant", ".part");
            Files.write(partial, bytes);
            Files.move(partial, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            return bytes;
        } catch (IOException e) {
            throw new UncheckedIOException("cannot make the " + width + "w " + format + " of " + source, e);
        }
    }

    private static BufferedImage read(Path source) throws IOException {
        try (ImageInputStream in = ImageIO.createImageInputStream(source.toFile())) {
            ImageReader reader = reader(source);
            reader.setInput(in);
            try {
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        }
    }

    /** WebP through its own reader, so it works whatever class loader ImageIO's registry saw first. */
    private static ImageReader reader(Path file) throws IOException {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".webp")) {
            return new WebPImageReaderSpi().createReaderInstance(null);
        }
        Iterator<ImageReader> readers = ImageIO.getImageReadersBySuffix(name.substring(name.lastIndexOf('.') + 1));
        if (!readers.hasNext()) {
            throw new IOException("no reader for " + file);
        }
        return readers.next();
    }

    /**
     * Scaled to the width, keeping the proportions. Halving step by step before the last, smaller step keeps the
     * detail a single jump from 2400 to 320 pixels would lose. Legacy variants wider than their original are scaled up to preserve their published dimensions.
     */
    static BufferedImage resize(BufferedImage image, int width) {
        int height = Math.max(1, Math.round((float) image.getHeight() * width / image.getWidth()));
        BufferedImage current = image;
        while (current.getWidth() / 2 >= width) {
            current = draw(current, current.getWidth() / 2, Math.max(1, current.getHeight() / 2));
        }
        return draw(current, width, height);
    }

    private static BufferedImage draw(BufferedImage image, int width, int height) {
        BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = target.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.drawImage(image, 0, 0, width, height, null);
        } finally {
            g.dispose();
        }
        return target;
    }

    static byte[] encode(BufferedImage image, String format) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        if (!format.equals("webp")) {
            BufferedImage pixels = format.equals("png") ? image : opaque(image);
            ImageIO.write(pixels, format.equals("png") ? "png" : "jpeg", out);
            return out.toByteArray();
        }
        ImageWriter writer = new WebPImageWriterSpi().createWriterInstance(null);
        WebPWriteParam webp = new WebPWriteParam(Locale.ROOT);
        webp.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        webp.setCompressionType(webp.getCompressionTypes()[WebPWriteParam.LOSSY_COMPRESSION]);
        webp.setCompressionQuality(QUALITY);
        try (ImageOutputStream stream = ImageIO.createImageOutputStream(out)) {
            writer.setOutput(stream);
            writer.write(null, new IIOImage(image, null, null), webp);
        } finally {
            writer.dispose();
        }
        return out.toByteArray();
    }

    /** JPEG has no transparency: transparent pixels are laid on white. */
    private static BufferedImage opaque(BufferedImage image) {
        BufferedImage rgb = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        try {
            g.setColor(java.awt.Color.WHITE);
            g.fillRect(0, 0, image.getWidth(), image.getHeight());
            g.drawImage(image, 0, 0, null);
        } finally {
            g.dispose();
        }
        return rgb;
    }

    private static String sha1(String text) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Every variant address the given pictures use, for the generator. */
    Set<String> used(List<Picture> pictures) {
        Set<String> paths = new LinkedHashSet<>();
        pictures.forEach(picture -> paths.addAll(variants(picture)));
        return paths;
    }
}
