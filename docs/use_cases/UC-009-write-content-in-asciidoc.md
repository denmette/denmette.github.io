# Use Case: Write Content in AsciiDoc

## Overview

**Use Case ID:** UC-009  
**Use Case Name:** Write Content in AsciiDoc  
**Primary Actor:** Author  
**Goal:** Prepare readable website content with optional annotated examples, using one authoring format  
**Trigger:** Author submits new or changed website content for validation and preview  
**Status:** Draft  
**Scenarios:** [`UC-009-write-content-in-asciidoc.feature`](../../src/test/resources/features/UC-009-write-content-in-asciidoc.feature)  

## Preconditions

- Author may change the site's sources

## Main Success Scenario

1. Author writes or changes a post or ordinary text page in AsciiDoc, with its metadata and any images (BR-001, BR-002).
2. System checks the authoring format and the metadata, and identifies errors by source file (BR-001, BR-006).
3. System shows a preview with the headings, text, links, images and literal code examples (BR-003).
4. Author opens a named example and reads the code with its numbered explanations (BR-004, BR-005).
5. System reveals the selected example and lets Author close it again, including when using the keyboard (BR-004).
6. Author has content ready for review and publication through UC-007.

## Alternative Flows

### A1: Unsupported Authoring Format

**Trigger:** A post or ordinary text page uses another format (step 2)  
**Flow:**

1. System rejects the content, names the file and explains that AsciiDoc is required.
2. Use case ends.

### A2: Invalid Metadata Or Missing Image

**Trigger:** The content fails the metadata or image rules of UC-007 (step 2)  
**Flow:**

1. System rejects the content and names the file and the failed rule.
2. Use case ends.

### A3: No Collapsible Example

**Trigger:** The page has no collapsible example (step 4)  
**Flow:**

1. Author reads the ordinary content without an empty example control.
2. Use case continues at step 6.

## Postconditions

### Success Postconditions

- Author can review the content with its intended structure and optional annotated examples
- Content ready for publication satisfies the format, metadata and image rules

### Failure Postconditions

- Rejected content is not published; the currently published site stays available

## Business Rules

### BR-001: One Authoring Format

All posts and ordinary text pages under site/content use .adoc, including drafts and future content. Content in any
other text format is rejected: Markdown (.md, .markdown, .mdown, .mkd), reStructuredText (.rst), and AsciiDoc under another file
extension (.asciidoc, .asc), even when it is nested outside a post bundle. HTML pages that compose dynamic lists, search results or
other site output remain templates. Repository documentation, use case specifications and agent instructions are
outside this rule. A post bundle has one index.adoc and its assets.

### BR-002: Published Identity Stays

A format conversion preserves published titles, slugs, aliases, section-fragment addresses, stated publication and modification dates, other
metadata and image assets. It preserves the readable text, links and literal code. Sitemap dates derived from source
history continue to follow UC-007 BR-007; a format conversion does not invent an author-stated modification date.

### BR-003: Readable Content And Literal Code

Headings, paragraphs, lists, links, notes and images retain their meaning. Code examples are displayed as code,
including quotes, indentation and characters such as angle brackets. They are never executed as page content.

### BR-004: Optional Disclosure

An example marked as collapsible has a descriptive title and starts closed. It opens and closes with pointer or
keyboard input. Long code blocks can be reached and scrolled with the keyboard. The main explanation remains
understandable without opening the examples. Ordinary code blocks need not be collapsible.

### BR-005: Numbered Explanations

Each annotation number in an example identifies its corresponding explanation below the code. Annotation markers
are visually distinct from code and do not become part of the described JSON payload.

### BR-006: Existing Publication Rules Still Apply

The front matter, cover, draft, scheduling, stable-address and publication checks of UC-007 apply to AsciiDoc content.
