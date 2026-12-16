package dev.casteels.site;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The steps of UC-006 (src/test/resources/features/UC-006-give-analytics-consent.feature) outside the browser; the
 * browser steps are in {@link BrowserSteps}.
 */
public class UC006AnalyticsConsentSteps {

    private static final List<String> DIRECTIVES = List.of("default-src", "script-src", "script-src-elem", "style-src",
            "font-src", "img-src", "frame-src", "connect-src");

    private String csp;

    @When("the security policy is assembled from its lists in infra\\/cloudfront.tf")
    public void assemble() throws Exception {
        // infra/cloudfront.tf builds the header from lists; joined they must give the live header, word for word.
        String terraform = Files.readString(Path.of("infra/cloudfront.tf"));
        StringBuilder header = new StringBuilder();
        for (String directive : DIRECTIVES) {
            String local = "csp_" + directive.replace('-', '_');
            header.append(directive).append(' ').append(String.join(" ", list(terraform, local))).append("; ");
        }
        csp = header.toString().strip();
    }

    @Then("it is the security policy of the live site, word for word")
    public void sameAsLive() {
        assertThat(csp).isEqualTo(BuiltSiteServer.CSP);
    }

    private static List<String> list(String terraform, String prefix) {
        Matcher m = Pattern.compile("\\b" + prefix + "(?:_allow)?\\s*=\\s*\\[(.*?)]", Pattern.DOTALL).matcher(terraform);
        assertThat(m.find()).as(prefix).isTrue();
        return Pattern.compile("\"([^\"]*)\"").matcher(m.group(1)).results().map(r -> r.group(1)).toList();
    }
}
