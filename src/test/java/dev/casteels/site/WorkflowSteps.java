package dev.casteels.site;

import com.fasterxml.jackson.databind.JsonNode;
import io.cucumber.java.en.Then;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static dev.casteels.site.SiteSupport.*;
import static org.assertj.core.api.Assertions.assertThat;

/** The workflows of .github/workflows/ that build, check, publish and announce the site, read as data (UC-007). */
public class WorkflowSteps {

    /** The workflow the scenario is about, as the last step named it. */
    private JsonNode workflow;

    @Then("the workflows are {string}, {string}, {string} and {string}, and no {string}")
    public void workflows(String a, String b, String c, String d, String absent) throws Exception {
        assertThat(files()).contains(a, b, c, d).doesNotContain(absent);
    }

    private static List<String> files() throws Exception {
        try (Stream<Path> list = Files.list(Path.of(".github/workflows"))) {
            return list.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".yml")).sorted().toList();
        }
    }

    @Then("every action a workflow uses is pinned to a commit, with its version as a comment")
    public void pinned() throws Exception {
        for (String file : files()) {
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

    // ------------------------------------------------------------------ build.yml

    @Then("the workflow {string} can be called by other workflows")
    public void callable(String file) {
        workflow = workflow(file);
        assertThat(workflow.path("on").has("workflow_call")).isTrue();
    }

    @Then("its job {string} is named {string} and runs in the time zone {string} with the whole history")
    public void buildJob(String id, String name, String zone) {
        assertThat(job(workflow, id).path("name").asText()).isEqualTo(name);
        assertThat(job(workflow, id).path("env").path("TZ").asText()).isEqualTo(zone);
        assertThat(step(workflow, "Checkout repository").path("with").path("fetch-depth").asInt(-1)).isZero();
    }

    @Then("its steps run in this order:")
    public void order(List<String> names) {
        List<Integer> positions = new ArrayList<>();
        names.forEach(name -> positions.add(stepIndex(workflow, name)));
        assertThat(positions).isSorted();
    }

    @Then("its step {string} runs {string}")
    public void stepRuns(String name, String command) {
        assertThat(step(workflow, name).path("run").asText()).contains(command);
    }

    @Then("its step {string} runs exactly {string}")
    public void stepRunsExactly(String name, String command) {
        assertThat(step(workflow, name).path("run").asText()).isEqualTo(command);
    }

    @Then("its step {string} runs only on failure")
    public void onFailure(String name) {
        assertThat(step(workflow, name).path("if").asText()).isEqualTo("failure()");
    }

    @Then("its step {string} keeps the test reports, the screenshots and the traces for {int} days")
    public void evidence(String name, int days) {
        JsonNode keep = step(workflow, name).path("with");
        assertThat(keep.path("retention-days").asInt()).isEqualTo(days);
        assertThat(keep.path("path").asText()).contains("target/surefire-reports/").contains("target/browser-evidence/");
    }

    // ------------------------------------------------------------------ check.yml

    @Then("the workflow {string} runs for every pull request to {string}")
    public void pullRequests(String file, String branch) {
        workflow = workflow(file);
        assertThat(workflow.path("on").path("pull_request").path("branches").toString())
                .isEqualTo("[\"" + branch + "\"]");
    }

    @Then("its job {string} is the build of {string}")
    public void usesBuild(String id, String file) {
        assertThat(job(workflow, id).path("uses").asText()).isEqualTo("./.github/workflows/" + file);
    }

    @Then("its job {string} is named {string} and runs after the build")
    public void previewJob(String id, String name) {
        assertThat(job(workflow, id).path("name").asText()).isEqualTo(name);
        assertThat(job(workflow, id).path("needs").asText()).isEqualTo("build");
    }

    @Then("its step {string} is a dry run against the live sitemap")
    public void dryRun(String name) {
        JsonNode submit = step(job(workflow, "preview"), name);
        assertThat(submit.path("env").path("DRY_RUN").asText()).isEqualTo("true");
        assertThat(submit.path("env").path("PREVIOUS_SITEMAP").asText()).isEqualTo("target/live-sitemap.xml");
    }

    // ------------------------------------------------------------------ deploy.yml

    @Then("the workflow {string} runs for every push to {string}, and by hand")
    public void pushes(String file, String branch) {
        workflow = workflow(file);
        assertThat(workflow.path("on").path("push").path("branches").toString()).isEqualTo("[\"" + branch + "\"]");
        assertThat(workflow.path("on").has("workflow_dispatch")).isTrue();
    }

    @Then("a deploy never cancels a running deploy")
    public void noCancel() {
        assertThat(workflow.path("concurrency").path("cancel-in-progress").asBoolean(true)).isFalse();
    }

    @Then("every run of it belongs to the concurrency group {string}")
    public void concurrencyGroup(String group) {
        assertThat(workflow.path("concurrency").path("group").asText()).isEqualTo(group);
    }

    @Then("its jobs run in the order build, deploy, verify, notify, each after the one before")
    public void jobOrder() {
        assertThat(job(workflow, "deploy").path("needs").asText()).isEqualTo("build");
        assertThat(job(workflow, "verify").path("needs").asText()).isEqualTo("deploy");
        assertThat(job(workflow, "notify").path("needs").asText()).isEqualTo("verify");
    }

    @Then("no job of it runs after a failed job")
    public void noJobAfterFailure() {
        workflow.path("jobs").properties().forEach(job -> assertThat(job.getValue().path("if").asText())
                .as(job.getKey()).doesNotContain("always()").doesNotContain("failure()").doesNotContain("cancelled()"));
    }

    @Then("its job {string} syncs target\\/roq\\/ to S3, deleting what the build no longer has")
    public void sync(String id) {
        assertThat(step(job(workflow, id), "Sync to S3").path("run").asText()).contains("aws s3 sync target/roq/")
                .contains("--delete");
    }

    @Then("its job {string} checks out the whole history")
    public void wholeHistory(String id) {
        assertThat(step(job(workflow, id), "Checkout repository").path("with").path("fetch-depth").asInt(-1)).isZero();
    }

    @Then("in {string} only the job {string} gets the AWS keys")
    public void onlyDeployHasKeys(String file, String id) {
        workflow(file).path("jobs").properties().forEach(job -> assertThat(job.getValue().toString()
                .contains("AWS_SECRET_ACCESS_KEY")).as(job.getKey()).isEqualTo(job.getKey().equals(id)));
    }

    @Then("{string}, {string} and {string} get no AWS secret")
    public void noSecrets(String a, String b, String c) {
        for (String file : List.of(a, b, c)) {
            assertThat(workflow(file).toString()).as(file).doesNotContain("secrets.AWS");
        }
    }

    @Then("the workflow {string} has a yes or no input {string} for a run by hand, off unless asked")
    public void manualInput(String file, String input) {
        workflow = workflow(file);
        JsonNode node = workflow.path("on").path("workflow_dispatch").path("inputs").path(input);
        assertThat(node.path("type").asText()).isEqualTo("boolean");
        assertThat(node.path("default").asBoolean(true)).isFalse();
        assertThat(node.path("description").asText()).isNotBlank();
    }

    @Then("its step {string} of the job {string} tells every page of the live sitemap only when the input {string} is on")
    public void notifyAll(String step, String job, String input) {
        String full = step(job(workflow, job), step).path("env").path("INDEXNOW_FULL").asText();
        assertThat(full).isEqualTo("${{ inputs." + input + " && 'true' || 'false' }}");
    }

    @Then("its job {string} reviews the prose of the posts with Vale and reports its remarks without failing")
    public void advisoryProse(String id) {
        JsonNode prose = job(workflow, id);
        assertThat(prose.path("continue-on-error").asBoolean(false)).isTrue();
        assertThat(step(prose, "Review Dutch blog prose").path("run").asText()).contains("vale").contains("--no-exit")
                .contains("site/content/posts");
    }

    @Then("no other job of it waits for the job {string}")
    public void nobodyWaits(String id) {
        workflow.path("jobs").properties().forEach(job -> assertThat(job.getValue().path("needs").toString())
                .as(job.getKey()).doesNotContain("\"" + id + "\"").isNotEqualTo("\"" + id + "\""));
    }

    // ------------------------------------------------------------------ publish-due.yml

    @Then("the workflow {string} runs every day at {string}")
    public void schedule(String file, String cron) {
        workflow = workflow(file);
        assertThat(workflow.path("on").path("schedule").get(0).path("cron").asText()).isEqualTo(cron);
    }

    @Then("its job {string} runs in the time zone {string} on the whole history of {string}")
    public void publishJob(String id, String zone, String branch) {
        JsonNode job = job(workflow, id);
        assertThat(job.path("env").path("TZ").asText()).isEqualTo(zone);
        assertThat(step(job, "Checkout repository").path("with").path("ref").asText()).isEqualTo(branch);
        assertThat(step(job, "Checkout repository").path("with").path("fetch-depth").asInt(-1)).isZero();
    }

    @Then("its job {string} looks for due posts with {string}")
    public void findsDue(String id, String command) {
        assertThat(step(job(workflow, id), "Find due posts that are not live").path("run").asText()).contains(command);
    }

    @Then("its job {string} starts {string} only when a post is due")
    public void startsDeploy(String id, String command) {
        JsonNode start = step(job(workflow, id), "Start the deploy");
        assertThat(start.path("if").asText()).isEqualTo("steps.due.outputs.deploy == 'true'");
        assertThat(start.path("run").asText()).isEqualTo(command);
    }
}
