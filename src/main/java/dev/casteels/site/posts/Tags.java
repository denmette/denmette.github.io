package dev.casteels.site.posts;

import java.util.Map;

import io.quarkus.arc.Arc;
import io.quarkus.qute.TemplateExtension;
import io.quarkiverse.roq.frontmatter.runtime.model.Page;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import io.quarkiverse.roq.data.runtime.annotations.DataMapping;

/** Title and description of the tag pages, from {@code data/tags.yml}. */
@DataMapping("tags")
public record Tags(Map<String, Tag> tags) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Tag(String title, String description) {
    }

    /** The entry of a tag, or one with the tag's own name as title (UC-003 BR-004). */
    public Tag of(String key) {
        Tag tag = tags == null ? null : tags.get(key);
        if (tag != null && tag.title() != null && !tag.title().isBlank()) {
            return tag;
        }
        return new Tag(Posts.humanize(key), tag == null ? null : tag.description());
    }

    /** The title of a tag, as its page shows it. */
    @TemplateExtension
    static String tagTitle(String key) {
        return catalogue().of(key).title();
    }

    /** The description of the tag a tag page is about. */
    @TemplateExtension
    static String tagPageDescription(Page page) {
        String tag = page.data().getString("tag");
        return tag == null ? null : catalogue().of(tag).description();
    }

    @TemplateExtension
    static String tagDescription(String key) {
        return catalogue().of(key).description();
    }

    private static Tags catalogue() {
        return Arc.container().select(Tags.class).get();
    }
}
