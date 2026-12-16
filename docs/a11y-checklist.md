# Accessibility checklist

The site meets WCAG 2.2 level A and AA (UC-001 BR-006). Everything below marked **automated** is checked on every
page of the built site, in light and dark mode, by the `@built-site` scenarios of `UC-001-browse-posts.feature`
(`AccessibilitySteps`). They run in CI on every pull request and before every deploy, and a failure stops both. Run them
locally with:

```sh
./mvnw surefire:test -Dgroups=built-site -Dtests.excluded=
```

What is left for a person is marked **by hand**: a tool can tell that a text is there, not that it is right.

## Keyboard
- **Automated:** Tab reaches every link, button and field in the order of the page; Shift+Tab goes back the same way.
- **Automated:** the first Tab shows the skip link; Enter moves the focus to `#main`.
- **Automated:** the pop-over of a larger image keeps the focus inside, closes with Escape and scrolls with the keys
  (`UC-011-view-a-larger-image.feature`).

## Focus visibility
- **Automated:** everything Tab reaches shows a focus outline of at least 2 pixels with a contrast of at least 3:1, in
  light and dark mode, and nothing hides it (also not the cookie banner).

## Headings and landmarks
- **Automated:** one `h1` per page, no skipped heading levels, all content in a landmark (`header`, `nav`, `main#main`,
  `footer`), no duplicate landmarks.

## Names
- **Automated:** every link, button and field has a name, and its visible text is part of it (axe-core).
- **Automated:** no link says only "hier", "klik hier", "lees meer", "meer" or "link".
- **Automated:** everything clickable is a real link or button.
- **By hand:** a link text says where it leads, also out of context.

## Contrast and colour
- **Automated:** text contrast of 4.5:1 (3:1 for large text), links in text are underlined, in light and dark mode.

## Layout and motion
- **Automated:** every page fits a window 320 pixels wide without scrolling sideways; only code blocks scroll.
- **Automated:** with reduced motion asked for, nothing moves or fades.

## Images
- **Automated:** every image has an alt text that is not its file name and does not repeat its caption, or is hidden as
  decoration; every icon has a name or is hidden.
- **By hand:** the alt text describes what the image shows, as concretely as `cover.alt` in AGENTS.md asks.
