package dev.casteels.site;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.quarkiverse.roq.generator.runtime.RoqGenerator;
import jakarta.inject.Inject;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The generation step of the publication on a site with a page that does not render (UC-007 A2): the same
 * generator that {@code -Dquarkus.roq.generator.batch=true} runs, which fails when a page does not answer with 200.
 */
public class UC007GenerationSteps {

    @Inject
    RoqGenerator generator;

    private Throwable failure;

    // UC-007 A2: a page that does not render stops the publication.
    @Given("a site with one page that does not render")
    public void brokenSite() {
        // the profile of the scenario adds the page "/kapot/"; nothing else to arrange
    }

    @When("the site is generated")
    public void generate() {
        try {
            generator.generateBlocking();
        } catch (RuntimeException e) {
            failure = e;
        }
    }

    @Then("the generation fails")
    public void fails() {
        assertThat(failure).as("the generation of a site with a page that does not render").isNotNull();
    }

    @Then("the failure is a page answering 500 instead of 200")
    public void serverError() {
        assertThat(String.valueOf(failure)).contains("Response status code 500 is not equal to 200");
    }
}
