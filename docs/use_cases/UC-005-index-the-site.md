# Use Case: Index The Site

## Overview

**Use Case ID:** UC-005  
**Use Case Name:** Index The Site  
**Primary Actor:** Search Engine  
**Goal:** Know every page of the site, what it is about and how to preview it  
**Trigger:** Search Engine visits the site, or another site asks for the preview of a page  
**Status:** Implemented  
**Scenarios:** [`UC-005-index-the-site.feature`](../../src/test/resources/features/UC-005-index-the-site.feature)  

## Preconditions

- The site is live

## Main Success Scenario

1. Search Engine reads which pages it may visit and the sitemap.
2. System lists every page that may be indexed, with its last change date (UC-007 BR-007).
3. Search Engine fetches a page.
4. System offers the title, the description, the keywords, the canonical address, the robots rule, the preview for
   social media and the structured description of the page, its site and its author (BR-001 to BR-007).

## Alternative Flows

### A1: Later Page Of A List

**Trigger:** The page is a later page of a list (step 4)  
**Flow:**

1. System asks not to index the page, and names the first page of the list as its address in the preview.
2. Use case ends.

### A2: Unknown Address

**Trigger:** The Search Engine asks for an address that does not exist (step 3)  
**Flow:**

1. System answers that the address does not exist, with a page that says so, links to the home page and the tag
   overview, and asks not to be indexed (BR-008).
2. Use case ends.

## Postconditions

### Success Postconditions

- The Search Engine can index and preview the page

### Failure Postconditions

- _None — the use case changes no data._

## Business Rules

### BR-001: Page Title

A post's title is its own title. The home page is "Maarten's Blog | Software en samenwerking"; the tag overview
"Onderwerpen | Maarten's Blog"; a tag page "Onderwerp: " with the tag key; any other page its own title followed by
" | Maarten's Blog". A later page of a list is named after the list ("Start" for the home page, "Artikels" for the post overview,
"Onderwerp: " with the tag key for a tag page, else the list's own title) with " - Pagina " and its number, followed by
" | Maarten's Blog".

### BR-002: Description

The description is the description of the page, else its summary. A page with neither shows the description of the
site; the home page shows the long description of the site. A description is at most 220 characters, and the
preview for social media shows the same description.

### BR-003: Structured Description

Every page describes the site, the blog and its author, with the author's profiles; a post describes itself as a blog
post with its dates, words, tags and image, and every list of posts, a tag page included, names the posts it shows.

### BR-004: Pages Not Indexed

A later page of a list and the search page ask not to be indexed, and are not in the sitemap: a later page repeats
what the first page of its list offers, and the search page has no content of its own (UC-004).

### BR-005: One Address Per Page

Every page names its own address as the canonical one. The feed of the blog is no page: it is not in the sitemap
(UC-010 BR-001).

### BR-006: Preview Image

The preview of a post shows its cover; any other page shows the portrait of the author.

### BR-007: Keywords

A post offers its tags as keywords, and the home page the keywords of the site; other pages offer no keywords.

### BR-008: Unknown Address

Every address of the site that has no page is answered as not existing, for a Search Engine and a Reader alike, with
the same page: it says the address does not exist, links to the home page and the tag overview, and asks not to be
indexed.
