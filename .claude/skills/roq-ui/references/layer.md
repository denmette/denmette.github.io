# Layer of roq-ui

The row of the layer catalog this skill describes. `/stack` finds this file with a glob for
`**/*/references/layer.md`. The tests of this layer generate the site inside the test process from the real flat
files, so the UI is its own integration layer.

| Plugin | Layer | Skill | Test skill | Tests run | Detect in an existing project |
|--------|-------|-------|------------|-----------|-------------------------------|
| `aiup-quarkus-roq` | UI | `roq-ui` | `roq-ui-test` | in process, real database | `templates/layouts/*.html` with Qute and a `content/` folder of the site; `io.quarkiverse.roq:quarkus-roq` |
