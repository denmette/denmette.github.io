package dev.casteels.site;

import io.cucumber.java.After;
import io.cucumber.java.en.Then;
import jakarta.inject.Inject;

import static org.assertj.core.api.Assertions.assertThat;

/** What every check and publication script of scripts/ answers: passed or stopped, and what it reported. */
public class ScriptSteps {

    @Inject
    ScriptRun run;

    @After
    public void clean() {
        run.clean();
    }

    private String output() {
        return run.result().out() + run.result().err();
    }

    @Then("the check passes")
    public void passes() {
        assertThat(run.result().exitCode()).as(output()).isZero();
    }

    @Then("the check stops the publication")
    public void stops() {
        assertThat(run.result().exitCode()).as(output()).isEqualTo(1);
    }

    @Then("the check reports {string}")
    public void reports(String text) {
        assertThat(output()).contains(text);
    }

    @Then("the check stops the publication with the error {string}")
    public void stopsWithError(String error) {
        assertThat(run.result().out()).contains("error: ").contains(error);
        stops();
    }
}
