package dev.casteels.site.images;

import dev.casteels.site.posts.Posts;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import io.quarkiverse.roq.frontmatter.runtime.model.DocumentPage;
import io.quarkiverse.roq.frontmatter.runtime.model.Site;
import io.quarkiverse.roq.generator.runtime.RoqSelection;
import io.quarkiverse.roq.generator.runtime.SelectedPath;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

/**
 * Tells the generator about every resized image, which no page links to with an {@code href} the generator could
 * follow: the cover of every post, the images in its text, and the addresses Hugo gave its resized images (UC-002
 * BR-008, BR-009).
 */
@ApplicationScoped
class PictureSelection {

    @Inject
    Site site;

    @Inject
    Pictures pictures;

    /** An image in the text of a post: an AsciiDoc image macro or the Roq figure tag. */
    private static final Pattern IMAGE_IN_TEXT = Pattern.compile("image::?([^\\s\\[]+)\\[|\\{#figure\\b[^}]*?\\bsrc=\"([^\"]+)\"");

    @Produces
    @Singleton
    RoqSelection pictures() {
        List<Pictures.Picture> used = new ArrayList<>();
        List<String> postPaths = new ArrayList<>();
        for (DocumentPage post : Posts.newestFirst(site)) {
            postPaths.add(post.url().path());
            String cover = Posts.text(post, "cover", "image");
            if (cover != null) {
                used.add(pictures.of(Pictures.attached(post, cover)));
            }
            inText(post).forEach(name -> used.add(pictures.of(Pictures.attached(post, name))));
        }
        Set<String> paths = new LinkedHashSet<>(pictures.used(used));
        // Only the Hugo addresses of a post this build has: a draft, or another site such as the test fixture, has none.
        pictures.legacyAddresses().stream().filter(address -> postPaths.stream().anyMatch(address::startsWith))
                .forEach(paths::add);
        return new RoqSelection(paths.stream().map(path -> SelectedPath.builder().path(path).build()).toList());
    }

    private static List<String> inText(DocumentPage page) {
        try {
            Path source = Path.of(page.source().file().siteDirPath()).resolve(page.source().file().relativePath());
            return IMAGE_IN_TEXT.matcher(Files.readString(source)).results()
                    .map(m -> m.group(1) != null ? m.group(1) : m.group(2)).toList();
        } catch (IOException | RuntimeException unreadable) {
            return List.of();
        }
    }
}
