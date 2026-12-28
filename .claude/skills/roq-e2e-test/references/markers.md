# Markers of roq-e2e-test

The rows this skill keeps in the Markers table of `docs/architecture/stack.md`.

| Layer | Skill        | Kind | Marker to grep for |
|-------|--------------|------|--------------------|
| E2E   | roq-e2e-test | Test | `@built-site` (or `@fixture-site @browser`) on a scenario in `features/UC-XXX-*.feature`, named after its unit (`A2 …`, `Step 6: …`); `@Tag("UC-XXX")` on `BuiltSiteTest` or `FixtureSiteBrowserTest` |
| E2E   | roq-e2e-test | Test | `features/TC-XXX-*.feature` tagged `@TC-XXX` for a journey, one step per Flow row |
| E2E   | roq-e2e-test | Name | `BuiltSiteTest`, `FixtureSiteBrowserTest`; browser steps in `BrowserSteps`, accessibility in `AccessibilitySteps` |
