package dev.casteels.site;

import dev.casteels.site.SiteSupport.Post;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import jakarta.inject.Inject;

import static dev.casteels.site.SiteSupport.*;
import static io.restassured.RestAssured.when;

/** Steps every use case about the pages of the site shares: opening a page, and an address that does not exist. */
public class SiteSteps {

    @Inject
    Visit visit;

    @Given("the Reader opens {string}")
    public void opens(String path) {
        visit.open(path);
    }

    @Given("the Reader opens the newest post")
    public void opensNewestPost() {
        visit.open(released().getFirst().path());
    }

    @Given("the Reader opens the fixture post {string}")
    public void opensFixturePost(String folder) {
        visit.open(fixturePost(folder).path());
    }

    @Then("the address {string} does not exist")
    public void doesNotExist(String path) {
        when().get(path).then().statusCode(404);
    }

    /** A post of the fixture site by its folder, published or not. */
    static Post fixturePost(String folder) {
        return all(FIXTURE).stream().filter(p -> p.folder().equals(folder)).findFirst().orElseThrow();
    }
}
