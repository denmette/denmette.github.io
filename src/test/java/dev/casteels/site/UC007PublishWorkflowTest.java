package dev.casteels.site;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static dev.casteels.site.SiteSupport.*;
import static org.assertj.core.api.Assertions.assertThat;

/** UC-007: the workflows that build, check, publish and announce the site, read as data. */
@Tag("UC-007")
@DisplayName("UC-007 Publish Post: the workflows")
class UC007PublishWorkflowTest {

    private static final List<String> OURS = List.of("build.yml", "check.yml", "deploy.yml", "publish-due.yml");

    @Test
    @DisplayName("Every action of every workflow is pinned to a commit, with its version as a comment")
    void actionsArePinned() throws IOException {
        List<String> files;
        try (Stream<Path> list = Files.list(Path.of(".github/workflows"))) {
            files = list.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".yml")).sorted().toList();
        }
        assertThat(files).contains(OURS.toArray(String[]::new)).doesNotContain("static.yml");
        for (String file : files) {
            for (String line : Files.readAllLines(Path.of(".github/workflows", file))) {
                if (line.strip().startsWith("uses:") || line.strip().startsWith("- uses:")) {
                    String uses = line.substring(line.indexOf("uses:") + 5).strip();
                    if (!uses.startsWith("./")) {
                        assertThat(uses).as("%s: %s", file, uses).matches("[\\w.-]+/[\\w./-]+@[0-9a-f]{40} # v\\d.*");
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("Steps 3 to 5: the build checks the front matter first, tests and generates, indexes, tests in a browser, then checks images and links")
    void buildOrder() {
        JsonNode build = workflow("build.yml");
        assertThat(build.path("on").has("workflow_call")).isTrue();
        assertThat(job(build, "build").path("name").asText()).isEqualTo("Build and check");
        assertThat(job(build, "build").path("env").path("TZ").asText()).isEqualTo("Europe/Brussels");
        assertThat(step(build, "Checkout repository").path("with").path("fetch-depth").asInt(-1)).isZero();
        List<String> order = List.of("Check the front matter", "Test and generate site with Roq", "Install Pagefind",
                "Build the search index", "Test the built site in a browser", "Verify image output",
                "Keep the live sitemap", "Check the links in the built site", "Hand on the built site");
        List<Integer> positions = new ArrayList<>();
        order.forEach(name -> positions.add(stepIndex(build, name)));
        assertThat(positions).isSorted();
        assertThat(step(build, "Test and generate site with Roq").path("run").asText())
                .contains("verify quarkus:run -Dquarkus.roq.generator.batch=true");
        assertThat(step(build, "Install Pagefind").path("run").asText()).isEqualTo("npm ci");
        assertThat(step(build, "Build the search index").path("run").asText()).isEqualTo("npm run pagefind");
        assertThat(step(build, "Test the built site in a browser").path("run").asText())
                .contains("-Dgroups=built-site");
        assertThat(step(build, "Check the links in the built site").path("run").asText())
                .contains("target/live-sitemap.xml");
        assertThat(step(build, "Keep the evidence of the failure").path("if").asText()).isEqualTo("failure()");
    }

    @Test
    @DisplayName("Step 8: every pull request to main runs the build and shows what its deploy would tell IndexNow, sending nothing")
    void pullRequestCheck() {
        JsonNode check = workflow("check.yml");
        assertThat(check.path("on").path("pull_request").path("branches").toString()).isEqualTo("[\"main\"]");
        assertThat(job(check, "build").path("uses").asText()).isEqualTo("./.github/workflows/build.yml");
        JsonNode preview = job(check, "preview");
        assertThat(preview.path("name").asText()).isEqualTo("IndexNow preview");
        assertThat(preview.path("needs").asText()).isEqualTo("build");
        JsonNode submit = step(preview, "Preview the IndexNow submission");
        assertThat(submit.path("env").path("DRY_RUN").asText()).isEqualTo("true");
        assertThat(submit.path("env").path("PREVIOUS_SITEMAP").asText()).isEqualTo("target/live-sitemap.xml");
    }

    @Test
    @DisplayName("Steps 6 to 8, BR-009: the deploy builds, publishes, waits for the live site and only then tells IndexNow, one at a time")
    void deployJobs() {
        JsonNode deploy = workflow("deploy.yml");
        assertThat(deploy.path("on").path("push").path("branches").toString()).isEqualTo("[\"main\"]");
        assertThat(deploy.path("on").has("workflow_dispatch")).isTrue();
        assertThat(deploy.path("concurrency").path("cancel-in-progress").asBoolean(true)).isFalse();
        assertThat(job(deploy, "build").path("uses").asText()).isEqualTo("./.github/workflows/build.yml");
        assertThat(job(deploy, "deploy").path("needs").asText()).isEqualTo("build");
        assertThat(job(deploy, "verify").path("needs").asText()).isEqualTo("deploy");
        assertThat(job(deploy, "notify").path("needs").asText()).isEqualTo("verify");
        assertThat(step(job(deploy, "deploy"), "Sync to S3").path("run").asText())
                .contains("aws s3 sync target/roq/").contains("--delete");
        assertThat(step(job(deploy, "notify"), "Checkout repository").path("with").path("fetch-depth").asInt(-1))
                .isZero();
    }

    @Test
    @DisplayName("Only the job that publishes to S3 gets the AWS keys")
    void onlyDeployJobHasTheKeys() {
        JsonNode jobs = workflow("deploy.yml").path("jobs");
        jobs.properties().forEach(job -> assertThat(job.getValue().toString().contains("AWS_SECRET_ACCESS_KEY"))
                .as(job.getKey()).isEqualTo(job.getKey().equals("deploy")));
        for (String file : List.of("build.yml", "check.yml", "publish-due.yml")) {
            assertThat(workflow(file).toString()).as(file).doesNotContain("secrets.AWS");
        }
    }

    @Test
    @DisplayName("A7: every morning, a post that came due starts a deploy of main")
    void duePostsStartADeploy() {
        JsonNode due = workflow("publish-due.yml");
        assertThat(due.path("on").path("schedule").get(0).path("cron").asText()).isEqualTo("30 5 * * *");
        JsonNode job = job(due, "publish");
        assertThat(job.path("env").path("TZ").asText()).isEqualTo("Europe/Brussels");
        assertThat(step(job, "Checkout repository").path("with").path("ref").asText()).isEqualTo("main");
        assertThat(step(job, "Checkout repository").path("with").path("fetch-depth").asInt(-1)).isZero();
        assertThat(step(job, "Find due posts that are not live").path("run").asText())
                .contains("jbang scripts/publish/DuePages.java");
        JsonNode start = step(job, "Start the deploy");
        assertThat(start.path("if").asText()).isEqualTo("steps.due.outputs.deploy == 'true'");
        assertThat(start.path("run").asText()).isEqualTo("gh workflow run deploy.yml --ref main");
    }
}
