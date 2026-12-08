package dev.casteels.site;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import io.quarkiverse.roq.data.runtime.annotations.DataMapping;

/** Title, description and summary of the tag pages, from {@code data/tags.yml} (was content/tags/*&#47;_index.md). */
@DataMapping("tags")
public record Tags(Map<String, Tag> tags) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Tag(String title, String description, String summary) {
    }

    /** The entry of a tag, or one with the tag's own name as title (UC-003 BR-004). */
    public Tag of(String key) {
        Tag tag = tags == null ? null : tags.get(key);
        if (tag != null && tag.title() != null && !tag.title().isBlank()) {
            return tag;
        }
        return new Tag(Posts.humanize(key), tag == null ? null : tag.description(), tag == null ? null : tag.summary());
    }
}
