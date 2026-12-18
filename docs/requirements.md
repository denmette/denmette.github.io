# Requirements Catalog: casteels.dev

The personal blog of Maarten Casteels at https://casteels.dev: posts about software and working together, in Dutch,
for Readers, Search Engines and Feed Readers. This catalog describes what the site does today; the use cases in
`docs/use_cases/` realize it. Terms follow [the glossary](glossary.md).

## Functional Requirements

| ID     | Title                     | User Story                                                                                                                                          | Priority | Status   |
|--------|---------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------|----------|----------|
| FR-001 | Browse Posts              | As a Reader, I want to see the Published Posts newest first, a few at a time, so that I can pick one to read.                                       | High     | Verified |
| FR-002 | Read Post                 | As a Reader, I want to read a Post with its Cover, dates, reading time and images so that I get the whole story in a form that fits my screen.      | High     | Verified |
| FR-003 | Continue Reading          | As a Reader, I want to see related Posts and the newer and the older Post under a Post so that I can keep reading on the same subject.              | Medium   | Verified |
| FR-004 | Comment On Post           | As a Reader, I want to read and write comments under a Post so that I can discuss it with the Author and other Readers.                             | Medium   | Verified |
| FR-005 | Share Post                | As a Reader, I want to share a Post on LinkedIn, X or Bluesky so that others can read it.                                                           | Low      | Verified |
| FR-006 | Explore Tags              | As a Reader, I want to see every Tag with its Posts so that I can find everything the site has on one subject.                                      | High     | Verified |
| FR-007 | Search Posts              | As a Reader, I want to search the Posts and Pages while I type so that I find what the site says about a word.                                     | High     | Verified |
| FR-008 | Search Shortcut           | As a Reader, I want to open the search from any Page with Cmd-K or Ctrl-K so that I can search without the mouse.                                   | Low      | Verified |
| FR-009 | Index The Site            | As a Search Engine, I want a Sitemap and a title, description and preview of every Page so that I can index and preview the site correctly.        | High     | Verified |
| FR-010 | Give Analytics Consent    | As a Reader, I want to decide whether my visit is measured so that nothing is measured without my agreement.                                       | High     | Verified |
| FR-011 | Change Consent            | As a Reader, I want to change my Consent later from any Page so that a choice I regret is not final.                                               | Medium   | Verified |
| FR-012 | Publish Post              | As an Author, I want a change on the Main Line to go live after its checks so that publishing takes no manual steps.                               | High     | Verified |
| FR-013 | Schedule Post             | As an Author, I want a Post dated in the future to go live on its date so that I can prepare Posts ahead.                                          | Medium   | Verified |
| FR-014 | Stop A Broken Publication | As an Author, I want a Publication with invalid Front Matter, a missing image or a broken link of the site's own templates stopped so that the Live Site never shows a broken Page. | High     | Verified |
| FR-015 | Keep Every Address        | As a Reader, I want every address the site ever served to keep working so that my links and bookmarks never break.                                | High     | Verified |
| FR-016 | Notify Search Engines     | As an Author, I want the Search Engine told which Pages changed after a Publication so that new and changed Posts are found soon.                  | Medium   | Verified |
| FR-017 | Meet The Author           | As a Reader, I want to read who writes the blog, with links to the Author's profiles, so that I know whose experience I am reading.                | Medium   | Verified |
| FR-018 | Read The Privacy Page     | As a Reader, I want to read what the site stores and measures, and why, so that I can decide to trust it.                                          | Medium   | Verified |
| FR-019 | Follow The Blog           | As a Reader, I want to follow the blog in my Feed Reader so that I learn about new Posts without visiting the site.                                | Medium   | Verified |
| FR-020 | Follow A Tag              | As a Reader, I want to follow one Tag in my Feed Reader so that I only learn about the Posts on the subjects I care about.                          | Low      | Verified |
| FR-021 | View A Larger Image       | As a Reader, I want to open a larger image of a Post above the Post so that I can see its details without losing my place.                         | Medium   | Verified |
| FR-022 | Write Content In AsciiDoc | As an Author, I want to write every Post and Page in AsciiDoc, with optional collapsible examples and numbered explanations, so that all content follows one format. | Medium   | Open     |

## Non-Functional Requirements

| ID      | Title                 | Requirement                                                                                                                                                                                         | Category    | Priority | Status   |
|---------|-----------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|-------------|----------|----------|
| NFR-001 | Accessibility         | Every Page meets WCAG 2.2 level A and AA in light and dark mode: axe-core reports zero violations; a skip link to the main content is the first focusable element; header, main menu, main content and footer are landmarks; there is exactly one first-level heading and no skipped heading level; Tab reaches every control, a scrollable code block included, in page order and back; every focused control shows an outline of at least 2 CSS pixels with at least 3:1 contrast that nothing covers; the main menu marks the current Page; every link says where it leads, only links and buttons are clickable, and every image is described; nothing moves when the Reader asks for reduced motion; and every Page fits a window 320 CSS pixels wide. What a tool cannot judge is checked by hand with docs/a11y-checklist.md. | Usability   | High     | Verified |
| NFR-002 | Core Web Vitals       | Every Page, measured with Lighthouse in its mobile setting, has a Largest Contentful Paint of at most 2.5 seconds and a Cumulative Layout Shift of at most 0.1.                                    | Performance | High     | Open     |
| NFR-003 | Security Policy       | Every Page is served with the Content Security Policy of `infra/cloudfront.tf` and works under it: the browser reports zero violations of that policy on any Page.                                 | Security    | High     | Verified |
| NFR-004 | Encrypted Connections | The site answers only over HTTPS with TLS 1.2 or newer; a request over HTTP gets a permanent redirect (301) to HTTPS, and every response carries HSTS for at least 31,536,000 seconds.            | Security    | High     | Verified |

## Constraints

| ID    | Title                | Constraint                                                                                                                              | Category    | Source                                                                 | Priority | Status   |
|-------|----------------------|-----------------------------------------------------------------------------------------------------------------------------------------|-------------|------------------------------------------------------------------------|----------|----------|
| C-001 | Static Site          | The site is generated as static files with Quarkus Roq on Quarkus, compiled for Java 25; no code of the site runs on a server at request time. | Technical   |                                                                        | High     | Verified |
| C-002 | Hosting              | The Live Site is served from Amazon S3 behind Amazon CloudFront, both described in Terraform in `infra/`.                               | Operational |                                                                        | High     | Verified |
| C-003 | Language             | Every Post and Page is written in Dutch, and every Page declares Dutch as its language.                                                 | Business    |                                                                        | High     | Verified |
| C-004 | Content Format       | Posts and Pages are written in AsciiDoc with YAML Front Matter; templates are Qute HTML.                                                | Technical   |                                                                        | Medium   | Open     |
| C-005 | Comment Service      | Comments are kept by utterances, as issues of a GitHub repository, and found by the exact title of the Post.                            | Technical   |                                                                        | Medium   | Verified |
| C-006 | Consent Before Measuring | No cookie of the Analytics Provider is set and no request goes to it before the Reader gave Consent; a browser that sends Do Not Track is never measured. | Regulatory  | GDPR Art. 6(1)(a) and 7; ePrivacy Directive 2002/58/EC Art. 5(3)      | High     | Verified |
| C-007 | Delivery             | A change reaches the Live Site only through the Main Line and the deploy workflow of GitHub Actions, one Publication at a time.         | Operational |                                                                        | High     | Verified |
