package dev.casteels.site;

import io.quarkiverse.cucumber.ScenarioScope;

/**
 * What the Reader has open in a scenario: the address and the page as the site served it. Shared by the step classes
 * of one scenario, and gone after it. A scenario-scoped bean is reached through a proxy: use the methods, not fields.
 */
@ScenarioScope
public class Visit {

    private String path;
    private String html;

    public void open(String path) {
        this.path = path;
        this.html = SiteSupport.get(path);
    }

    public String path() {
        if (path == null) {
            throw new IllegalStateException("the scenario opened no page yet");
        }
        return path;
    }

    public String html() {
        if (html == null) {
            throw new IllegalStateException("the scenario opened no page yet");
        }
        return html;
    }
}
