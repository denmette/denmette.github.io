# Use Case: Write Content in AsciiDoc

## Overview

**Use Case ID:** UC-009  
**Use Case Name:** Write Content in AsciiDoc  
**Primary Actor:** Author  
**Secondary Actors:** Contributor  
**Goal:** Prepare a Post or Page in the one authoring format of the site, with valid Front Matter, headings in order and complete optional examples, so that it can be published  
**Trigger:** Author wants to publish a new or changed Post or Page  
**Status:** Draft  
**Scenarios:** [`UC-009-write-content-in-asciidoc.feature`](../../src/test/resources/features/UC-009-write-content-in-asciidoc.feature)  

## Preconditions

- Author may change the site's sources

## Main Success Scenario

1. Author writes or changes a Post or Page in AsciiDoc, with its Front Matter and images (BR-001, BR-006).
2. Author runs the Content Check (BR-007).
3. System runs the Content Check on every Post and Page and reports all failures at once, each with its file and the
   rule it breaks (BR-001, BR-003, BR-005, BR-006).
4. System shows the content in the Local Preview with its headings, text, lists, links, notes, images and literal
   code (BR-003).
5. Author opens a Collapsible Example and reads its code with the Numbered Explanations (BR-004, BR-005).
6. System opens and closes the Collapsible Example, also with the keyboard (BR-004).
7. Author delivers the content for publication through UC-007, whose Publication runs the Content Check again
   (BR-007).

## Alternative Flows

### A1: Unsupported Authoring Format

**Trigger:** A Post or Page is written in another format than AsciiDoc (step 3)  
**Flow:**

1. System rejects the content, names each such file and states that AsciiDoc is required.
2. Use case ends.

### A2: Invalid Front Matter Or Missing Image

**Trigger:** A Post or Page breaks a rule of BR-006, or an image it shows is missing (step 3)  
**Flow:**

1. System rejects the content and names each file with the rule it breaks or the image that is missing.
2. Use case ends.

### A3: Headings Out Of Order

**Trigger:** A heading in the text skips a level, or is at the level of the title (step 3)  
**Flow:**

1. System rejects the content and names each file with the heading that is out of order.
2. Use case ends.

### A4: Example Incomplete

**Trigger:** A Collapsible Example has no title, or a number in the code of an example has no Numbered Explanation,
or a Numbered Explanation has no number in the code (step 3)  
**Flow:**

1. System rejects the content and names each file with the example and the number or title that is missing.
2. Use case ends.

### A5: No Collapsible Example

**Trigger:** The content has no Collapsible Example (step 5)  
**Flow:**

1. Author reads the content, which shows no empty example control.
2. Use case continues at step 7.

### A6: Content Converted From Another Format

**Trigger:** Author converts an existing Post or Page from another format instead of writing it (step 1)  
**Flow:**

1. Author converts the content and keeps its published identity (BR-002).
2. Use case continues at step 2.

### A7: Content From A Contributor

**Trigger:** A Contributor proposes the Post or Page as a Contribution instead of the Author writing it (step 1)  
**Flow:**

1. System runs the Content Check on the Contribution (BR-007).
2. Use case continues at step 3; the Author accepts the Contribution only after it passes, and delivers it in step 7.

## Postconditions

### Success Postconditions

- The content is in AsciiDoc, with valid Front Matter, its images, its headings in order and complete examples
- The content is ready for publication through UC-007

### Failure Postconditions

- Content that fails the Content Check is not published and, as a Contribution, not accepted; the Live Site stays as
  it was

## Business Rules

### BR-001: One Authoring Format

Every Post and every text Page is written in AsciiDoc, as a .adoc file, drafts and future Posts included. Content in
any other text format is rejected: Markdown (.md, .markdown, .mdown, .mkd), reStructuredText (.rst), and AsciiDoc
under another file extension (.asciidoc, .asc). A Post's folder holds one AsciiDoc text with its Cover and images.
Pages that compose site output (lists, search, feeds, the sitemap) are templates, not content. Repository
documentation, specifications and agent instructions are outside this rule.

### BR-002: Published Identity Stays

Content is normally written in AsciiDoc from the start. A Post converted from another format keeps its title, Slug,
aliases, section addresses, date, last change date and Cover; a Page converted from another format keeps its address,
title and description. A conversion adds no change date of its own (UC-007 BR-007). UC-007 BR-005 (every published
address stays reachable) and UC-002 BR-005 (comments follow the title) apply to a conversion as to any change.

### BR-003: Headings In Order And Literal Code

The title of a Post or Page is its only heading of the first level. The headings in its text start one level below
the title and never go more than one level deeper than the heading before them, so that a screen reader user can
follow the structure (WCAG 2.2 success criterion 1.3.1). Every list, link, note and image written in the AsciiDoc text
is shown on the page as a list, a link to the same target, a note and an image. Code is shown as written, with its
quotes, indentation and characters such as angle brackets, and is never run as part of the page.

### BR-004: Collapsible Example

A Collapsible Example has a title, shown while it is closed, and starts closed. It opens and closes with a pointer and
with the keyboard. Its code can be reached with the Tab key and scrolled with the keyboard when it is wider or longer
than the space it has. An ordinary code block is not collapsible.

### BR-005: Numbered Explanations

Every number in the code of an example has exactly one Numbered Explanation with the same number below the code, and
every Numbered Explanation has its number in that code. The numbers are shown in their own style, apart from the code.

### BR-006: Publication Rules Still Apply

Every Post follows UC-007 BR-001 to BR-005: its texts on one line, its Slug, its Front Matter and Tags, its Cover and
its stable addresses. Every Page follows UC-007 BR-001 and BR-005.

### BR-007: The Content Check Decides

The Content Check checks BR-001, BR-003 (the order of the headings), BR-005 and BR-006. The Author can run it before
delivering; every Publication runs it as part of its check (UC-007 step 3), and every Contribution passes it before
the Author can accept it. Content that fails it is neither published nor accepted. The repository's contribution
guide states these rules for Contributors.
