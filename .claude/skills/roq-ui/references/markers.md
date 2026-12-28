# Markers of roq-ui

The rows this skill keeps in the Markers table of `docs/architecture/stack.md`.

| Layer | Skill  | Kind | Marker to grep for |
|-------|--------|------|--------------------|
| UI    | roq-ui | Code | `// UC-XXX BR-YYY:` (Java), `{! UC-XXX BR-YYY: … !}` (Qute), `# UC-XXX BR-YYY:` (YAML and front matter), directly above what enforces the rule |
| UI    | roq-ui | Code | `UC-XXX` in the leading `{! … !}` comment of a layout or partial, and in the Javadoc of a Java class, naming the use cases it serves |
| UI    | roq-ui | Name | `site/templates/layouts/<page type>.html`, `site/templates/partials/*.html`; Java by concern in `src/main/java/<root package>/<feature>/` (`pages`, `posts`, `feeds`, `images`) |
