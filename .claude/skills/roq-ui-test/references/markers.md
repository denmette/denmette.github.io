# Markers of roq-ui-test

The rows this skill keeps in the Markers table of `docs/architecture/stack.md`.

| Layer | Skill       | Kind | Marker to grep for |
|-------|-------------|------|--------------------|
| UI    | roq-ui-test | Test | `@UC-XXX` on the `Feature:` of `features/UC-XXX-*.feature`; `Rule: BR-YYY …` around a rule's scenarios; `Scenario: Step n` / `A<n>` naming the unit |
| UI    | roq-ui-test | Test | `@Tag("UC-XXX")` on the runner, also on the shared fixture runner for `@fixture-site` scenarios and on `OnePostSiteTest` for `@one-post-site` scenarios (a site with a single post) |
| UI    | roq-ui-test | Name | runner `UC<id><Name>Test`, steps `UC<id><Name>Steps` in `src/test/java/<root package>/` |
