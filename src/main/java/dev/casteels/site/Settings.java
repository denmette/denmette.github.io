package dev.casteels.site;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import io.quarkiverse.roq.data.runtime.annotations.DataMapping;

/** Site-wide settings from {@code data/blog.yml} (was the [params] and [menus] of hugo.toml). */
@DataMapping("blog")
@JsonIgnoreProperties(ignoreUnknown = true)
public record Settings(String title, String description, String descriptionLong, List<String> keywords,
        String tagline, String author, String avatar, String image, String locale, String tagsTitle,
        String tagsDescription, Person person, Comments comments, List<MenuItem> menu) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Person(String name, String id, String url, String image, Organization worksFor, List<String> sameAs,
            List<Membership> memberOf) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Organization(String name, String url) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Membership(String id, String name, String url, String roleName) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Comments(String repo, String issueTerm, String label) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MenuItem(String name, String url) {
    }

    /** "nl_BE", as Open Graph writes a locale. */
    public String ogLocale() {
        return locale.replace('-', '_');
    }
}
