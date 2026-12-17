# Glossary

| Term               | Definition                                                                                                                       | Avoid |
|--------------------|----------------------------------------------------------------------------------------------------------------------------------|-------|
| Reader             | A person who visits casteels.dev to read, search or follow it.                                                                   | Visitor |
| Author             | The person who writes the Posts and Pages and changes the site's sources: Maarten Casteels.                                     |       |
| Search Engine      | A service that reads the Sitemap and the Pages to index and preview them, and that the site notifies through IndexNow.          |       |
| Feed Reader        | An application of the Reader that fetches a Feed and shows its new Posts.                                                        |       |
| Release Scheduler  | The scheduled workflow that checks every morning whether a Post came due and then starts a Publication.                         |       |
| Comment Service    | utterances: the service that keeps the comments on a Post as GitHub issues and shows them under the Post.                       |       |
| Analytics Provider | Google Analytics: the service that measures visits, only with the Reader's Consent.                                             |       |
| Post               | A dated article of the blog, in its own folder with its text, Cover and Front Matter, served at /posts/ followed by its Slug.   |       |
| Page               | Any HTML document of the site that a Reader can open: a Post, a list, a Tag page, or a page such as "Over mij" or "Privacy".    |       |
| Published Post     | A Post that is not a Draft and whose date has come; only Published Posts appear on the Live Site.                               |       |
| Draft              | A Post whose Front Matter marks it as draft; it stays out of every build until it is no longer a Draft.                          |       |
| Tag                | A subject a Post is about, with a title and a description in `site/data/tags.yml`, shown on the site as "onderwerp".            | Topic |
| Cover              | The image at the top of a Post, also its preview image on other sites.                                                          |       |
| Summary            | The short text of a Post shown in lists, search results and the Feed.                                                            |       |
| Front Matter       | The YAML block at the top of a Post or Page with its title, description, Summary, Slug, dates, Tags and Cover.                   |       |
| Contributor        | A person other than the Author who proposes a Post or Page as a change to the site's sources.                                    |       |
| Collapsible Example | A titled code example in a Post that starts closed and that the Reader opens and closes.                                         |       |
| Numbered Explanation | An explanation below the code of an example, tied by its number to a marked line of that code.                                   |       |
| Content Check      | The check of the authoring format, Front Matter, images, heading order and examples of every Post and Page (UC-009 BR-007).      |       |
| Contribution       | A Post or Page that a Contributor proposes as a change to the site's sources, for the Author to accept or decline.               |       |
| Local Preview      | The site as the Author's own run of it shows it while writing, drafts and future Posts included.                                 |       |
| Slug               | The part of a Post's address after /posts/: a month prefix (YYYYMM-) and words joined by hyphens.                                |       |
| Alias              | An earlier address of a Post that moved, which leads to its current address.                                                    |       |
| Sitemap            | The file /sitemap.xml that lists every Page a Search Engine may index, with its last change date.                               |       |
| Feed               | An RSS 2.0 document with the Published Posts, of the whole blog or of one Tag.                                                   |       |
| Consent            | The Reader's choice whether the visit may be measured, remembered on the Reader's device.                                       |       |
| Main Line          | The `main` branch of the site's repository, which the Live Site is built from.                                                   |       |
| Publication        | One run of the deploy workflow: check, build, replace the Live Site, wait for it, and notify the Search Engine.                 |       |
| Live Site          | The site that https://casteels.dev serves to Readers.                                                                            |       |
| Pop-over           | The modal dialog above a Post that shows a larger image of that Post.                                                            |       |
