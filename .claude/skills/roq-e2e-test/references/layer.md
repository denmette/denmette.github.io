# Layer of roq-e2e-test

The row of the layer catalog this skill describes. An E2E skill has no build skill, so its row lives here.

| Plugin | Layer | Skill | Test skill | Tests run | Detect in an existing project |
|--------|-------|-------|------------|-----------|-------------------------------|
| `aiup-quarkus-roq` | E2E | – | `roq-e2e-test` | running application | Gherkin scenarios tagged `@built-site` on the generated site; `com.microsoft.playwright:playwright` with `io.quarkiverse.roq:quarkus-roq` |
