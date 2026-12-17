# Use Case: Publish Post

## Overview

**Use Case ID:** UC-007  
**Use Case Name:** Publish Post  
**Primary Actor:** Author, Release Scheduler  
**Secondary Actors:** Search Engine, Contributor  
**Goal:** Put a new or changed post or page live on casteels.dev, and tell the search engines what changed  
**Trigger:** Author delivers a new or changed post or page to the main line of the site, or the Release Scheduler finds a post whose date has come  
**Status:** Tested  
**Scenarios:** [`UC-007-publish-post.feature`](../../src/test/resources/features/UC-007-publish-post.feature)  

## Preconditions

- Author may change the site's sources

## Main Success Scenario

1. Author delivers a new or changed post or page to the main line, written in AsciiDoc; a post in its own folder with
   its text, cover, tags and front matter (BR-010).
2. System starts a publication of the main line as it is (BR-009).
3. System checks the authoring format, the front matter, the order of the headings and the examples of every post and
   page, and the tag list, and reports every error at once (BR-001 to BR-004, BR-010 to BR-012).
4. System builds the whole site without drafts and future posts, checks that every page renders, and checks that every
   image a page shows is there in every width and that every earlier image address still answers (UC-002 BR-009).
5. System builds the search index, and checks that every link, image, script and stylesheet of the built pages, every
   address of the sitemap and every address in a feed point at a file of the build, and that every address of the
   live sitemap, and the feed of every tag page in it, is still in the build (BR-005, BR-006).
6. System replaces the live site with the new build.
7. System waits until the live site serves the new build to readers: every page of its sitemap, the sitemap and the
   files at the root.
8. System tells the Search Engine which pages changed, which pages are new since the live sitemap, and which addresses
   left it because their page moved; a page changed when its date in the sitemap moved (BR-007). System reports every
   address, with the reason it was told or left out, on the summary of the publication.

## Alternative Flows

### A1: Draft Or Future Post

**Trigger:** The post is marked as draft or dated in the future (step 4)  
**Flow:**

1. System leaves the post, and the tags only it uses, out of the build (BR-014).
2. Use case continues at step 5; a post dated in the future goes live on its date (A7).

### A2: Page Not Built Or Image Missing

**Trigger:** A page does not render, or an image a page shows, one of its widths or an earlier image address is
missing from the build (step 4)  
**Flow:**

1. System stops the publication and names each missing image (BR-015).
2. Use case ends.

### A3: Content Invalid

**Trigger:** A post or page breaks a rule of BR-001 to BR-004 or BR-010 to BR-012 that stops the publication (step 3)  
**Flow:**

1. System stops the publication and reports each error with the file it is in and the rule it breaks (BR-015).
2. Use case ends.

### A4: Broken Link Or Lost Address

**Trigger:** A link the site's templates make points at a file that is not in the build, or an address of the live site that BR-005 keeps is not in the build as a page, a feed or a redirect (step 5)  
**Flow:**

1. System stops the publication and names each broken link with its page, and each lost address: the address of a
   post goes into the aliases of the post that replaces it, any other address is restored (BR-005, BR-015).
2. Use case ends.

### A5: Only Layout Changed

**Trigger:** No post or page changed for its readers (step 8)  
**Flow:**

1. System tells the Search Engine nothing.
2. Use case ends.

### A6: Notify Every Page

**Trigger:** The Author starts a publication by hand and asks to notify every page, for example after moving the site
(step 8)  
**Flow:**

1. System tells the Search Engine every address of the live sitemap, without looking at changes or at BR-008.
2. Use case ends.

### A7: Post Came Due

**Trigger:** Every morning, the Release Scheduler finds a post on the main line whose date has come and that the live site does not show yet, instead of an Author delivering a change (step 1)  
**Flow:**

1. Use case continues at step 2.

### A8: Live Site Not Updated

**Trigger:** The live site still serves another version of a page of the new build after five minutes (step 7)  
**Flow:**

1. System names each address that differs and tells the Search Engine nothing.
2. Use case ends.

### A9: Publication Already Running

**Trigger:** Another publication is still running (step 2)  
**Flow:**

1. System waits until the running publication has finished.
2. When an even newer publication arrives while this one waits, System drops this one; the newer one builds the
   newest main line, which holds this change too.
3. Use case continues at step 3 for the publication that waited last.

### A10: Live Sitemap Not Read

**Trigger:** The live sitemap cannot be fetched (step 5)  
**Flow:**

1. System reports that the addresses of the live site were not checked.
2. Use case continues at step 5 with the other checks.

### A11: Page Recently Notified

**Trigger:** A changed page was told to the Search Engine less than five minutes ago (step 8)  
**Flow:**

1. System leaves that page out and reports why.
2. Use case continues at step 8 for the other pages.

### A12: Proposal For Review

**Trigger:** The Author or a Contributor proposes the change for review instead of delivering it to the main line
(step 1)  
**Flow:**

1. System runs the checks of steps 3 to 5 on the Proposal and shows their result and the report of step 8 on it,
   without replacing the live site or telling the Search Engine (BR-013). An advisory check of the prose of changed
   posts reports its remarks, without stopping anything.
2. Use case ends.

### A13: Live Site Not Replaced

**Trigger:** The live site cannot be replaced completely with the new build (step 6)  
**Flow:**

1. System stops the publication, reports it, and tells the Search Engine nothing; the live site may serve parts of
   both builds until the next publication replaces it completely.
2. Use case ends.

### A14: Search Engine Does Not Accept

**Trigger:** The Search Engine refuses or does not answer the addresses it is told (step 8)  
**Flow:**

1. System reports which addresses the Search Engine did not accept.
2. Use case ends.

## Postconditions

### Success Postconditions

- The live site shows the new or changed post or page
- The Search Engine knows which pages changed

### Failure Postconditions

- The live site never serves a build that failed a check of steps 3 to 5
- The Search Engine is told only addresses that the live site serves from the new build
- A Proposal changes neither the live site nor what the Search Engine knows

## Business Rules

### BR-001: Texts On One Line

The title, description and summary of a post or page stay on one line: they are shown in lists, in search results and
in the previews of other sites.

### BR-002: Address Of A Post

A post is served at /posts/ followed by its slug. The slug is lower case letters, digits and hyphens, belongs to one
post only, and stays once the post is live; a slug that changes anyway keeps the earlier address as an alias (BR-005). It starts with YYYYMM- (four digits for the year and a valid
month 01–12), followed by words separated by single hyphens. This applies to drafts too. The prefix is not required
to match the front matter date: existing published addresses remain stable when dates are corrected.

### BR-003: Front Matter Of A Post

A post carries only known keys, and always a title, description, summary, slug, author, date, last change date (never
before its date), and draft as true or false. It lists at least one tag of the tag list, each once. A tag of the tag
list that no post uses is reported as a warning and never stops the publication.

### BR-004: Cover

Every post has a cover image in its own folder, with a text that describes what it shows, and names that image as its
preview image (UC-005 BR-006). A cover of another size than 2400 by 1260 pixels is reported as a warning.

### BR-005: Addresses Stay

Every address of the live site stays served by the new build, except what is removed on purpose (BR-014). A post whose slug changed keeps its earlier address as
an alias, which leads to its new address; an alias is an address of this site without a file extension, and is no
address of another page.

### BR-006: Links In Post Text

A link typed in the text of a post that points nowhere is reported as a warning; it does not stop the publication. A
link the site's templates make that points nowhere stops it.

### BR-007: Last Change Date

The sitemap dates a post at the last change date its front matter states, never before its date. A list or tag page is dated at the newest post it shows, any other page at
the last change of its source. Of a list that spans several pages, the sitemap lists the first page only.

### BR-008: Notification Debounce

A page is told to the Search Engine at most once every five minutes.

### BR-009: One Publication At A Time

Publications run one after the other, never at the same time. A running publication is never cancelled; of the
publications waiting, only the newest is kept, as it builds the newest main line.

### BR-010: One Authoring Format

Every post and every text page is written in AsciiDoc, as a .adoc file, drafts and future posts included. Content in
any other text format is rejected: Markdown (.md, .markdown, .mdown, .mkd), reStructuredText (.rst), and AsciiDoc
under another file extension (.asciidoc, .asc). A post's folder holds one AsciiDoc text with its cover and images.
Pages that compose site output (lists, search, feeds, the sitemap) are templates, not content; repository
documentation, specifications and agent instructions are outside this rule. Content converted from another format
is a change like any other: its addresses stay (BR-002, BR-005).

### BR-011: Headings In Order

The title of a post or page is its only heading of the first level. The headings in its text start one level below the
title and never go more than one level deeper than the heading before them, so that a screen reader user can follow
the structure (WCAG 2.2 success criterion 1.3.1).

### BR-012: Complete Examples

A Collapsible Example has a title. Every number the Author marks in the code of an example has exactly one Numbered
Explanation with that number below the code, and every Numbered Explanation has its number marked in that code.

### BR-013: Proposals Follow The Same Checks

A Proposal, from the Author or a Contributor, runs the same checks as a publication. The Author takes a Proposal onto
the main line only when its checks pass. The repository's contribution guide states these rules for Contributors.

### BR-014: Only Published Posts Go Live

Only a Published Post is on the Live Site. A draft, a post dated in the future, and a tag only such posts use are in
no list, tag page, tag overview, search index, sitemap or feed, and are no related post and no neighbour of another
post, until the post's date has come (A7). A Published Post set back to draft, and a tag page and tag feed that no
Published Post uses any more, are removed on purpose: their addresses answer as not existing (UC-005 BR-008).

### BR-015: Evidence Of A Failed Check

A check of steps 3 to 5 that fails keeps its test reports, and of each failing browser test a screenshot and a trace,
for five days, so the Author can see why without running it again.
