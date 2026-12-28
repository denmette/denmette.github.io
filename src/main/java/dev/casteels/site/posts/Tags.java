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

    /**
     * The entry of a tag: every tag has a title and a description (UC-003 BR-002). A tag without an entry never reaches
     * the build, the publication check stops it (UC-007 BR-003); here it stops the build too.
     */
    // UC-003 BR-002: every tag has a title and a description for its page, kept in the tag list.
    public Tag of(String key) {
        Tag tag = tags == null ? null : tags.get(key);
        if (tag == null) {
            throw new IllegalStateException("the tag '" + key + "' is not in data/tags.yml");
        }
        return tag;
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
