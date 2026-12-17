# The scenarios and rules of docs/use_cases/UC-007-publish-post.md.
# The checks and the publication scripts of scripts/ run as processes on small sites and repositories of their own;
# stand-ins replace the live site, the live sitemap and IndexNow, so nothing goes over the network.
# The workflows of .github/workflows/ are read as data. @fixture-site runs on the small test site of
# src/test/fixture-site/.
@UC-007
Feature: UC-007 Publish Post
  As the Author
  I want every change to the main line to be checked, published and announced
  So that readers and search engines see it, and a broken change never goes live

  Rule: Steps 3 to 8, BR-009 The workflows

    Scenario: Every action of every workflow is pinned to a commit, with its version as a comment
      Then the workflows are "build.yml", "check.yml", "deploy.yml" and "publish-due.yml", and no "static.yml"
      And every action a workflow uses is pinned to a commit, with its version as a comment

    Scenario: Steps 3 to 5: the build checks the front matter first, then tests, generates, indexes and checks
      Then the workflow "build.yml" can be called by other workflows
      And its job "build" is named "Build and check" and runs in the time zone "Europe/Brussels" with the whole history
      And its steps run in this order:
        | Check the front matter            |
        | Test and generate site with Roq   |
        | Install Pagefind                  |
        | Build the search index            |
        | Test the built site in a browser  |
        | Verify image output               |
        | Keep the live sitemap             |
        | Check the links in the built site |
        | Hand on the built site            |
      And its step "Test and generate site with Roq" runs "verify quarkus:run -Dquarkus.roq.generator.batch=true"
      And its step "Install Pagefind" runs exactly "npm ci"
      And its step "Build the search index" runs exactly "npm run pagefind"
      And its step "Test the built site in a browser" runs "-Dgroups=built-site"
      And its step "Check the links in the built site" runs "target/live-sitemap.xml"
      And its step "Keep the evidence of the failure" runs only on failure

    Scenario: Step 8: every pull request runs the build and previews the IndexNow submission, sending nothing
      Then the workflow "check.yml" runs for every pull request to "main"
      And its job "build" is the build of "build.yml"
      And its job "preview" is named "IndexNow preview" and runs after the build
      And its step "Preview the IndexNow submission" is a dry run against the live sitemap

    Scenario: Steps 6 to 8, BR-009: the deploy builds, publishes, waits for the live site, then tells IndexNow, one at a time
      Then the workflow "deploy.yml" runs for every push to "main", and by hand
      And a deploy never cancels a running deploy
      And its jobs run in the order build, deploy, verify, notify, each after the one before
      And its job "build" is the build of "build.yml"
      And its job "deploy" syncs target/roq/ to S3, deleting what the build no longer has
      And its job "notify" checks out the whole history

    Scenario: A9, BR-009: publications wait for each other in one concurrency group, and a running one is never cancelled
      Then the workflow "deploy.yml" runs for every push to "main", and by hand
      And every run of it belongs to the concurrency group "deploy-site"
      And a deploy never cancels a running deploy

    Scenario: Only the job that publishes to S3 gets the AWS keys
      Then in "deploy.yml" only the job "deploy" gets the AWS keys
      And "build.yml", "check.yml" and "publish-due.yml" get no AWS secret

    Scenario: A7 Every morning, a post that came due starts a deploy of main
      Then the workflow "publish-due.yml" runs every day at "30 5 * * *"
      And its job "publish" runs in the time zone "Europe/Brussels" on the whole history of "main"
      And its job "publish" looks for due posts with "jbang scripts/publish/DuePages.java"
      And its job "publish" starts "gh workflow run deploy.yml --ref main" only when a post is due

  Rule: Step 3, A3, BR-001 to BR-005 The front matter check

    Scenario: Step 3: the released content passes without errors
      When the front matter of the released site is checked
      Then the check passes
      And the check reports "0 error(s)"

    Scenario: BR-004 A cover of another size is a warning, not an error
      Given a site with one valid post
      When the front matter is checked
      Then the check passes
      And the check reports "warning: "
      And the check reports "preferably 2400x1260"
      And the check reports "0 error(s)"

    Scenario: A3, BR-003: a missing summary stops the publication
      Given a site with one valid post
      And the post has no summary
      When the front matter is checked
      Then the check stops the publication with the error "no summary"

    Scenario: A3, BR-003: an unknown key stops the publication
      Given a site with one valid post
      And the post has the unknown key "titel"
      When the front matter is checked
      Then the check stops the publication with the error "unknown key 'titel'"

    Scenario: A3, BR-001: a description over several lines stops the publication
      Given a site with one valid post
      And the description of the post spans two lines
      When the front matter is checked
      Then the check stops the publication with the error "description must stay on one line"

    Scenario: A3, BR-003: a tag that is not in the tag list stops the publication
      Given a site with one valid post
      And the post also has the tag "onbekend"
      When the front matter is checked
      Then the check stops the publication with the error "tag 'onbekend' is not in data/tags.yml"

    Scenario: BR-003 A tag of the tag list that no post uses is a warning, not an error
      Given a site with one valid post
      And the tag list also has the tag "ongebruikt" that no post uses
      When the front matter is checked
      Then the check passes
      And the check reports "warning: data/tags.yml: tag 'ongebruikt' is used by no post"
      And the check reports "0 error(s)"

    Scenario: A3, BR-003: a last change before the date stops the publication
      Given a site with one valid post
      And the post was last changed on "2025-12-31", before its date "2026-01-01"
      When the front matter is checked
      Then the check stops the publication with the error "lastmod 2025-12-31 is before the date 2026-01-01"

    Scenario: A3, BR-004: a post without cover stops the publication
      Given a site with one valid post
      And the post has no cover.webp
      When the front matter is checked
      Then the check stops the publication with the error "the bundle has no cover.webp"

    Scenario: A3, BR-004: a cover without alt text stops the publication
      Given a site with one valid post
      And the cover of the post has an empty alt text
      When the front matter is checked
      Then the check stops the publication with the error "cover.alt is empty"

    Scenario Outline: BR-002 Every slug, drafts included, needs a valid YYYYMM prefix
      Given a site with one draft post with the slug "<slug>"
      When the front matter is checked
      Then the check stops the publication with the error "must start with YYYYMM-"

      Examples:
        | slug              |
        | interviews        |
        | 20261-interviews  |
        | 202600-interviews |
        | 202613-interviews |
        | 202601-           |
        | 202601-two--words |
        | 202601-Upper      |

    Scenario: BR-002 An existing dated address survives a corrected publication date
      Given a site with one valid post with the slug "202612-eerste"
      When the front matter is checked
      Then the check passes

    Scenario: A3, BR-002: two posts with the same slug stop the publication
      Given a site with one valid post
      And a second post "2026-01-02-tweede" with the slug "202601-eerste"
      When the front matter is checked
      Then the check stops the publication with the error "slug '202601-eerste' is also the slug of"

    Scenario: A3, BR-005: an alias that is the address of another post stops the publication
      Given a site with one valid post
      And a second post "2026-01-02-tweede" with the alias "/posts/202601-eerste/"
      When the front matter is checked
      Then the check stops the publication with the error "alias '/posts/202601-eerste/' is the address of"

    Scenario: A3 A Hugo shortcode left in the text stops the publication
      Given a site with one valid post
      And the text of the post holds a Hugo shortcode
      When the front matter is checked
      Then the check stops the publication with the error "holds a Hugo shortcode"

  Rule: Step 4, A2 The image check

    Scenario: Step 4: a build with every image and width passes
      Given a built site with one post whose cover has every width it names, and every Hugo image address
      When the images of the built site are checked
      Then the check passes
      And the check reports "image output verification passed: 1 posts, 136 Hugo image addresses"

    Scenario: A2, UC-002 BR-008: a width a page names but the build lacks stops the publication
      Given a built site with one post whose cover has every width it names, and every Hugo image address
      And the built site lacks "/posts/een/cover-320w.webp"
      When the images of the built site are checked
      Then the check stops the publication
      And the check reports "missing width: /posts/een/cover-320w.webp"

    Scenario: A2, UC-002 BR-009: a Hugo image address the build lacks stops the publication
      Given a built site with one post whose cover has every width it names, and every Hugo image address
      And the built site lacks the first Hugo image address
      When the images of the built site are checked
      Then the check stops the publication
      And the check names the missing Hugo image address

  Rule: Step 5, A4, A10, BR-005, BR-006 The link check

    Scenario: Step 5: a build whose every link points at a file passes
      Given a built site whose every link points at a file
      When the links of the built site are checked
      Then the check passes
      And the check reports "0 error(s), 0 warning(s)"

    Scenario: A4, BR-006: a link of a template that points nowhere stops the publication
      Given a built site whose every link points at a file
      And the home page links "/posts/twee/", which is not in the build
      When the links of the built site are checked
      Then the check stops the publication
      And the check reports "error: /index.html: /posts/twee/ is not in the site"

    Scenario: BR-006 A link in the text of a post that points nowhere is a warning
      Given a built site whose every link points at a file
      And the text of the post links "/oud/", which is not in the build
      When the links of the built site are checked
      Then the check passes
      And the check reports "warning: /posts/een/index.html: /oud/ is not in the site"

    Scenario: A4, BR-005: an address of the live sitemap that the build lost stops the publication
      Given a built site whose every link points at a file
      And the live sitemap also lists "/posts/weg/"
      When the links of the built site are checked against the live sitemap
      Then the check stops the publication
      And the check reports "error: /posts/weg/ is live but not in the build"

    Scenario: A10 Without the live sitemap the other checks still run
      Given a built site whose every link points at a file
      And the live sitemap could not be read
      When the links of the built site are checked against the live sitemap
      Then the check passes
      And the check reports "the addresses of the live site are not checked"

  Rule: Step 7, A8 Waiting for the live site

    Scenario: Step 7: when every page, the sitemap and the files at the root match the build, the live site serves it
      Given a live site that serves the same files as the build
      When the publication waits for the live site
      Then the check passes
      And the check reports "serves this build: 4 addresses match"

    Scenario: A8 A page that still differs after the wait is named, and the publication stops before telling anyone
      Given a live site that serves the same files as the build
      And the build has a new version of "/posts/een/"
      When the publication waits for the live site
      Then the check stops the publication
      And the check reports "/posts/een/ (still the previous version)"

  Rule: A7 Posts that came due

    Scenario: A7: a post dated today that is not live is due; a live post, a future post and a draft are not
      Given the main line has a post that is live, a post dated today, a post dated tomorrow and a draft dated yesterday
      When the Release Scheduler looks for posts that came due
      Then the check passes
      And only "https://casteels.dev/posts/202601-vandaag/" is due

    Scenario: A7: when the live sitemap cannot be read, nothing is decided and the run fails
      Given the main line has a post that is live, a post dated today, a post dated tomorrow and a draft dated yesterday
      And the live sitemap answers with status 503
      When the Release Scheduler looks for posts that came due
      Then the check stops the publication
      And no post is due
      And the check reports "not deciding what is due"

  Rule: Step 8, A5, A6, A11, BR-007, BR-008 Telling the Search Engine what changed

    Background:
      Given a repository with one commit of the post "site/content/posts/2026-01-02-artikel/index.adoc" with the slug "202601-artikel"

    Scenario: Step 8, BR-007: a page whose last change date moved, and a new page, are told; an unchanged one not
      Given the live sitemap lists:
        | address   | lastmod                   |
        | /         | 2026-01-01T00:00:00+01:00 |
        | /posts/a/ | 2026-01-01T00:00:00+01:00 |
      And the sitemap of the build lists:
        | address   | lastmod                   |
        | /         | 2026-01-01T00:00:00+01:00 |
        | /posts/a/ | 2026-02-01T00:00:00+01:00 |
        | /posts/b/ | 2026-02-02T00:00:00+01:00 |
      When the Search Engine is told what changed
      Then the check passes
      And the Search Engine is told "https://casteels.dev/posts/a/"
      And the Search Engine is told "https://casteels.dev/posts/b/"
      And the Search Engine is not told "https://casteels.dev/"
      And the notification names the key "a9396471fd0ec31f789c1992bb07f313" and the host "casteels.dev"

    Scenario: A5 The same day written in another time zone, as Hugo wrote it, is no change
      Given the live sitemap lists:
        | address    | lastmod                        |
        | /posts/a/  | 2025-01-29T00:00:00&#43;00:00  |
        | /over-mij/ |                                |
      And the sitemap of the build lists:
        | address    | lastmod                   |
        | /posts/a/  | 2025-01-29T00:00:00+01:00 |
        | /over-mij/ | 2026-08-06T10:00:00+02:00 |
      When the Search Engine is told what changed
      Then the check passes
      And the Search Engine is told nothing
      And the check reports "nothing to submit"

    Scenario: Step 8: the summary of the publication names every address, with why it was told or left out
      Given the live sitemap lists:
        | address   | lastmod                   |
        | /         | 2026-01-01T00:00:00+01:00 |
        | /posts/a/ | 2026-01-01T00:00:00+01:00 |
      And the sitemap of the build lists:
        | address   | lastmod                   |
        | /         | 2026-01-01T00:00:00+01:00 |
        | /posts/a/ | 2026-02-01T00:00:00+01:00 |
      When the Search Engine is told what changed, with a summary of the publication
      Then the check passes
      And the summary of the publication has the line "| https://casteels.dev/posts/a/ | changed for its readers: lastmod 2026-01-01 -> 2026-02-01 |"
      And the summary of the publication has the line "| https://casteels.dev/ | unchanged: lastmod 2026-01-01 |"

    Scenario: Step 8: a dry run, as every review shows, reports what it would tell and sends nothing
      Given the live sitemap lists:
        | address   | lastmod    |
        | /posts/a/ | 2026-01-01 |
      And the sitemap of the build lists:
        | address   | lastmod    |
        | /posts/a/ | 2026-02-01 |
      When a review previews what the Search Engine would be told
      Then the check passes
      And the Search Engine is told nothing
      And nothing is recorded as told
      And the summary of the publication has the line "dry run: nothing sent"
      And the summary of the publication has the line "Would submit 1 address(es)."

    Scenario: A11, BR-008: a page told less than five minutes ago is left out, the others are still told
      Given "https://casteels.dev/posts/a/" was told to the Search Engine a minute ago
      And the live sitemap lists:
        | address   | lastmod    |
        | /posts/a/ | 2026-01-01 |
        | /posts/b/ | 2026-01-01 |
      And the sitemap of the build lists:
        | address   | lastmod    |
        | /posts/a/ | 2026-02-01 |
        | /posts/b/ | 2026-02-01 |
      When the Search Engine is told what changed
      Then the check passes
      And the Search Engine is told "https://casteels.dev/posts/b/"
      And the Search Engine is not told "https://casteels.dev/posts/a/"

    Scenario: A6 Every address of the live sitemap is told, changed or not, and the debounce does not apply
      Given "https://casteels.dev/posts/a/" was told to the Search Engine a minute ago
      And the live sitemap lists:
        | address   | lastmod    |
        | /         | 2026-01-01 |
        | /posts/a/ | 2026-01-01 |
        | /posts/b/ | 2026-01-01 |
      And the Author asks to notify every page
      When the Search Engine is told what changed, with a summary of the publication
      Then the check passes
      And the Search Engine is told "https://casteels.dev/"
      And the Search Engine is told "https://casteels.dev/posts/a/"
      And the Search Engine is told "https://casteels.dev/posts/b/"
      And the summary of the publication has the line "| https://casteels.dev/posts/a/ | every page (INDEXNOW_FULL) |"

    Scenario: Step 8: without the live sitemap, a changed post is told at the address of its slug; a layout change tells nothing
      Given a new commit changes the title of the post and the layout
      When the Search Engine is told what changed since the previous commit
      Then the check passes
      And the Search Engine is told "https://casteels.dev/posts/202601-artikel/"
      And the Search Engine is not told "2026-01-02-artikel"

    Scenario: A5 Only moving the site sources tells nothing
      Given the previous commit had the content outside site/, and a new commit moves it to "site/content"
      When the Search Engine is told what changed since the previous commit
      Then the check passes
      And the Search Engine is told nothing
      And the check reports "No changes under site/content/"

    Scenario: Step 8: when IndexNow refuses, the publication reports it and records nothing
      Given the live sitemap lists:
        | address   | lastmod    |
        | /posts/a/ | 2026-01-01 |
      And the sitemap of the build lists:
        | address   | lastmod    |
        | /posts/a/ | 2026-02-01 |
      And IndexNow answers with status 403
      When the Search Engine is told what changed
      Then the check stops the publication
      And the check reports "IndexNow response code: 403"
      And "posts/a" is not recorded as told

  Rule: BR-005 and BR-007 The addresses and dates of the built site

    @fixture-site
    Scenario: BR-005 A moved post keeps its earlier address, which leads to the new one; only the new one is in the sitemap
      Then the fixture post "2026-01-06-verhuisd" has the alias "/oude-post/"
      And "/oude-post/" leads to the fixture post "2026-01-06-verhuisd"
      And the sitemap lists the fixture post "2026-01-06-verhuisd" and not "/oude-post/"

    @fixture-site
    Scenario: BR-007 The sitemap dates a post at its stated last change, a list at its newest post
      Then the sitemap dates the fixture post "2026-01-07-bijgewerkt" at its last change date
      And the sitemap dates the home page at the newest last change of a published fixture post
      And the sitemap does not list "/page/2/"
