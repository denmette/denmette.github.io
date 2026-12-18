package dev.casteels.site.posts;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import java.time.format.DateTimeFormatter;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;

import io.quarkiverse.roq.frontmatter.runtime.model.Page;
import io.quarkus.qute.TemplateExtension;

/** Author-stated publication and update dates, independent of Git history. */
@TemplateExtension
public final class PostDates {
    /** All publication and update dates use Brussels time. */
    public static final ZoneId ZONE = ZoneId.of("Europe/Brussels");
    private static final DateTimeFormatter DUTCH_DATE = DateTimeFormatter.ofPattern("d MMMM yyyy",
            Locale.forLanguageTag("nl-BE"));
    private static final DateTimeFormatter DAY = DateTimeFormatter.ISO_LOCAL_DATE;
    /** Seconds always, without fractions, in Brussels time. */
    private static final DateTimeFormatter SECONDS = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");

    private PostDates() {
    }

    /** The front matter lastmod, falling back to the publication date. */
    public static ZonedDateTime lastmod(Page page) {
        Object value = page.data().getValue("lastmod");
        if (value != null) {
            try {
                return LocalDate.parse(String.valueOf(value).substring(0, 10)).atStartOfDay(ZONE);
            } catch (DateTimeParseException | StringIndexOutOfBoundsException unreadable) {
                return page.date();
            }
        }
        return page.date();
    }

    /** The last change, when it is more than a day after the date: shown as "bijgewerkt" (UC-002 BR-002). */
    public static ZonedDateTime modified(Page page) {
        ZonedDateTime lastmod = lastmod(page);
        ZonedDateTime date = page.date();
        if (lastmod == null || date == null) {
            return null;
        }
        return lastmod.toEpochSecond() - date.toEpochSecond() > 86400 ? lastmod : null;
    }

    /** An offset date-time with seconds, without fractions, in Brussels time. */
    public static String isoSeconds(ZonedDateTime date) {
        return date == null ? "" : SECONDS.format(date.withZoneSameInstant(ZONE));
    }

    static String isoDay(ZonedDateTime date) {
        return date == null ? "" : DAY.format(date.withZoneSameInstant(ZONE));
    }

    // UC-001 BR-002: a date is the day, the full Dutch month name and the year, such as "21 januari 2025"
    static String nlDate(ZonedDateTime date) {
        return date == null ? "" : DUTCH_DATE.format(date.withZoneSameInstant(ZONE));
    }
}
