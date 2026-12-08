package dev.casteels.site;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import io.quarkiverse.roq.data.runtime.annotations.DataMapping;
import io.quarkus.qute.RawString;

/**
 * The icon catalogue of {@code data/icons.yml} (Tabler Icons, MIT), rendered as inline SVG the way
 * themes/custom/layouts/partials/icon.html did: decorative, so hidden from screen readers, unless it gets a label.
 */
@DataMapping("icons")
@JsonIgnoreProperties(ignoreUnknown = true)
public record Icons(Meta meta, Map<String, Icon> icons) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Meta(String sourceName, Icon defaults) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Icon(Integer size, String viewBox, String fill, String stroke, Double strokeWidth,
            String strokeLineCap, String strokeLineJoin, List<Path> paths) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Path(String d) {
    }

    /** A decorative icon; an unknown name gives nothing, as Hugo only warned about it. */
    public RawString svg(String name, String cssClass, Integer size) {
        return svg(name, cssClass, size, null);
    }

    public RawString svg(String name, String cssClass, Integer size, String ariaLabel) {
        Icon icon = icons.get(name.toLowerCase(java.util.Locale.ROOT));
        if (icon == null) {
            return new RawString("");
        }
        Icon d = meta.defaults();
        StringBuilder svg = new StringBuilder("<svg xmlns=\"http://www.w3.org/2000/svg\" data-icon=\"").append(name)
                .append('"');
        if (meta.sourceName() != null) {
            svg.append(" data-icon-source=\"").append(meta.sourceName()).append('"');
        }
        if (cssClass != null && !cssClass.isEmpty()) {
            svg.append(" class=\"").append(cssClass).append('"');
        }
        int px = size != null ? size : icon.size() != null ? icon.size() : d.size();
        svg.append(" width=\"").append(px).append("\" height=\"").append(px).append('"')
                .append(" viewBox=\"").append(or(icon.viewBox(), d.viewBox())).append('"')
                .append(" fill=\"").append(or(icon.fill(), d.fill())).append('"')
                .append(" stroke=\"").append(or(icon.stroke(), d.stroke())).append('"')
                .append(" stroke-width=\"").append(number(icon.strokeWidth() != null ? icon.strokeWidth() : d.strokeWidth()))
                .append('"')
                .append(" stroke-linecap=\"").append(or(icon.strokeLineCap(), d.strokeLineCap())).append('"')
                .append(" stroke-linejoin=\"").append(or(icon.strokeLineJoin(), d.strokeLineJoin())).append('"');
        if (ariaLabel != null && !ariaLabel.isEmpty()) {
            svg.append(" role=\"img\" aria-label=\"").append(Markup.escape(ariaLabel)).append('"');
        } else {
            svg.append(" aria-hidden=\"true\" focusable=\"false\"");
        }
        svg.append('>');
        for (Path path : icon.paths()) {
            svg.append("<path d=\"").append(path.d()).append("\" />");
        }
        return new RawString(svg.append("</svg>").toString());
    }

    private static String or(String value, String fallback) {
        return value != null ? value : fallback;
    }

    /** 1.25 stays 1.25, 2.0 is written as 2, as YAML had it. */
    private static String number(Double value) {
        return value == value.longValue() ? Long.toString(value.longValue()) : value.toString();
    }
}
