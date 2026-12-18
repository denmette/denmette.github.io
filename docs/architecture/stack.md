# Stack

**For the agent:** read before writing code. This file is the AI Unified Process record of the technical layers,
independent of how the team documents its architecture. The Layers table says which layer skill builds and tests
each technical layer: `/use-case-implement` runs the Skill column bottom-up, `/use-case-test` runs the Test skill
column from the integration layer up, and `/use-case-coverage` searches for the markers in the last table.

**Last updated:** 2026-12-17

## Layers

| Layer       | Technology                                                                                  | Skill | Test skill | Location |
|-------------|---------------------------------------------------------------------------------------------|-------|------------|----------|
| Migration   | –                                                                                           | –     | –          | –        |
| Persistence | Flat files: AsciiDoc with YAML Front Matter, YAML data, images; read by Quarkus Roq at build time | –     | –          | `site/content/`, `site/data/` |
| Client      | –                                                                                           | –     | –          | –        |
| Service     | –                                                                                           | –     | –          | –        |
| API         | –                                                                                           | –     | –          | –        |
| UI          | Quarkus Roq (static site generator on Quarkus): Qute templates, Tailwind CSS, build-time Java | `roq-ui` | `roq-ui-test` | `site/templates/`, `site/web/`, `site/static/`, `src/main/java/dev/casteels/site` |
| E2E         | Playwright for Java with Cucumber (quarkus-cucumber) and axe-core, on the generated site     | –     | `roq-e2e-test` | `src/test/resources/features/` (`@built-site`, `@browser`), `src/test/java/dev/casteels/site` |

**Integration layer:**

| Use case offered through | Tested in | Test skill |
|--------------------------|-----------|------------|
| UI                       | UI        | `roq-ui-test` |

**E2E scope:** Use cases and test cases

casteels.dev is a static site: Quarkus Roq generates every Page at build time (C-001), and nothing of the site runs on
a server when a Reader visits it. The persistence layer is flat files in the repository: the Posts and Pages in
AsciiDoc with their Front Matter, the tag list and the other YAML data, and the images (see the entity model). There
is no migration, service or API layer: the UI layer reads the flat files directly (footnote ¹ of the layer catalog),
and the publication checks of UC-007 guard what a service would. The project's own layer skills in `.claude/skills/` cover
Quarkus Roq: `roq-ui` builds the UI layer, `roq-ui-test` tests it, and `roq-e2e-test` writes the browser scenarios.
No skill covers the flat files themselves; the content format is guarded by the front matter check
(`scripts/validate/`). The UI's tests run in process on the real files: `@RoqAndRoll` serves the generated site inside
the test JVM and the Gherkin scenarios read it, so the UI is its own integration layer (`roq-ui` declares
`in process, real database`).

The Comment Service and the Analytics Provider are loaded by the Reader's browser, and the deploy workflow, not the
site, notifies the Search Engine (`scripts/submit-indexnow.sh`); the site calls no external system, so it has no
Client layer.

## Module layout

One Maven module, package `dev.casteels.site`:

| Where                                   | What                                                                                     |
|-----------------------------------------|------------------------------------------------------------------------------------------|
| `site/content/`                         | Posts (`posts/<yyyy-mm-dd>-<name>/index.adoc` with `cover.webp`) and the other Pages      |
| `site/data/`                            | The tag list (`tags.yml`), the site's identity (`blog.yml`), icons                       |
| `site/templates/`                       | Qute layouts and partials                                                                |
| `site/web/app/main.css`, `site/static/` | Tailwind styles; scripts and files served from the root                                  |
| `src/main/java/dev/casteels/site/`      | Build-time logic templates cannot do: `posts`, `pages` (JSON-LD, dates), `images`, `feeds` |
| `src/test/resources/features/`          | One Gherkin `.feature` per use case                                                      |
| `src/test/java/dev/casteels/site/`      | Step definitions and runners, one runner per use case with `@Tag("UC-0xx")`              |
| `scripts/`                              | Front matter and built-site checks (JBang), publication scripts                          |
| `infra/`                                | Terraform for S3, CloudFront and the security policy                                     |

## Commands

| Purpose            | Command |
|--------------------|---------|
| Build              | `./mvnw -DskipTests package -Dquarkus.roq.generator.batch=true` then `java -jar target/quarkus-app/quarkus-run.jar` (the site in `target/roq/`) and `npx pagefind --site target/roq` |
| Unit tests         | `./mvnw test` |
| Integration tests  | `./mvnw verify` (the Gherkin scenarios on the generated site) |
| End-to-end tests   | `./mvnw surefire:test -Dgroups=built-site -Dtests.excluded=` (after the build) |

Run every command with `TZ=Europe/Brussels`.

## Markers

Each layer skill keeps its own rows here: on every run it checks that the rows for its layer match its marker
reference and corrects them. Do not edit the rows by hand; rerun the layer skill instead.

| Layer | Skill | Kind | Marker to grep for |
|-------|-------|------|--------------------|
| All   | –     | Code | `// UC-XXX BR-YYY:` directly above the method, query condition, or validator that enforces the rule |
| UI    | roq-ui | Code | `// UC-XXX BR-YYY:` (Java), `{! UC-XXX BR-YYY: … !}` (Qute), `# UC-XXX BR-YYY:` (YAML and front matter), directly above what enforces the rule |
| UI    | roq-ui | Code | `UC-XXX` in the leading `{! … !}` comment of a layout or partial, and in the Javadoc of a Java class, naming the use cases it serves |
| UI    | roq-ui | Code | `// NFR-XXX:` (Java, CSS `/* NFR-XXX: */`), `{! NFR-XXX: … !}` (Qute), directly above what meets a non-functional requirement |
| UI    | roq-ui | Name | `site/templates/layouts/<page type>.html`, `site/templates/partials/*.html`; Java by concern in `src/main/java/<root package>/<feature>/` (`pages`, `posts`, `feeds`, `images`) |
| UI    | roq-ui-test | Test | `@UC-XXX` on the `Feature:` of `features/UC-XXX-*.feature`; `Rule: BR-YYY …` around a rule's scenarios; `Scenario: Step n` / `A<n>` naming the unit |
| UI    | roq-ui-test | Test | `@Tag("UC-XXX")` on the runner, also on the shared fixture runner for `@fixture-site` scenarios and on `OnePostSiteTest` for `@one-post-site` scenarios (a site with a single post) |
| UI    | roq-ui-test | Test | `@NFR-XXX` on the `Feature:` of `features/NFR-XXX-*.feature`; `@Tag("NFR-XXX")` on its runner `NFR<id><Name>Test` and on `BuiltSiteTest` for its `@built-site` scenarios |
| UI    | roq-ui-test | Name | runner `UC<id><Name>Test`, steps `UC<id><Name>Steps` in `src/test/java/<root package>/` |
| E2E   | roq-e2e-test | Test | `@built-site` (or `@fixture-site @browser`) on a scenario in `features/UC-XXX-*.feature`, named after its unit (`A2 …`, `Step 6: …`); `@Tag("UC-XXX")` on `BuiltSiteTest` or `FixtureSiteBrowserTest` |
| E2E   | roq-e2e-test | Test | `features/TC-XXX-*.feature` tagged `@TC-XXX` for a journey, one step per Flow row |
| E2E   | roq-e2e-test | Name | `BuiltSiteTest`, `FixtureSiteBrowserTest`; browser steps in `BrowserSteps`, accessibility in `AccessibilitySteps` |
