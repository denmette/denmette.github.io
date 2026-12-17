# Use Case: Write Content in AsciiDoc

## Overview

**Use Case ID:** UC-009  
**Use Case Name:** Write Content in AsciiDoc  
**Primary Actor:** Author  
**Goal:** Prepare a Post or Page in the one authoring format of the site, with well-formed Front Matter, headings in order and optional annotated examples, so that it can be published  
**Trigger:** Author has written or changed a Post or Page and runs the content check before delivering it  
**Status:** Draft  
**Scenarios:** [`UC-009-write-content-in-asciidoc.feature`](../../src/test/resources/features/UC-009-write-content-in-asciidoc.feature)  

## Preconditions

- Author may change the site's sources

## Main Success Scenario

1. Author writes or changes a Post or Page in AsciiDoc, with its Front Matter and images (BR-001, BR-006).
2. Author runs the content check.
3. System checks the authoring format, the Front Matter, the images and the order of the headings, and reports
   every failure with its file and the rule it breaks (BR-001, BR-003, BR-006).
4. System shows the content in the preview with its headings, text, lists, links, images and literal code (BR-003).
5. Author opens a Collapsible Example and reads its code with the Numbered Explanations (BR-004, BR-005).
6. System opens and closes the Collapsible Example, also with the keyboard (BR-004).
7. Author delivers the content for publication through UC-007, whose check decides whether it is published (BR-007).

## Alternative Flows

### A1: Unsupported Authoring Format

**Trigger:** A Post or Page is written in another format than AsciiDoc (step 3)  
**Flow:**

1. System rejects the content, names the file and states that AsciiDoc is required.
2. Use case ends.

### A2: Invalid Front Matter Or Missing Image

**Trigger:** The content breaks a Front Matter or image rule of UC-007 (step 3)  
**Flow:**

1. System rejects the content and names the file and the rule it breaks.
2. Use case ends.

### A3: Headings Out Of Order

**Trigger:** A heading skips a level, or the text has a heading at the level of the page title (step 3)  
**Flow:**

1. System rejects the content and names the file and the heading that is out of order.
2. Use case ends.

### A4: No Collapsible Example

**Trigger:** The content has no Collapsible Example (step 5)  
**Flow:**

1. Author reads the content, which shows no empty example control.
2. Use case continues at step 7.

### A5: Content Converted From Another Format

**Trigger:** Author converts an existing Post or Page from another format instead of writing it (step 1)  
**Flow:**

1. Author converts the content and keeps its published identity (BR-002).
2. Use case continues at step 2.

### A6: Content From A Contributor

**Trigger:** A Contributor proposes a Post or Page instead of the Author (step 1)  
**Flow:**

1. System checks the proposal with the same rules before the Author can accept it (BR-007).
2. Use case continues at step 7.

## Postconditions

### Success Postconditions

- The content is in AsciiDoc, with valid Front Matter, its images and its headings in order
- The content is ready for publication through UC-007

### Failure Postconditions

- Content that fails the check is not published, and the Live Site stays as it was

## Business Rules

### BR-001: One Authoring Format

Every Post and every text Page is written in AsciiDoc, as a .adoc file, drafts and future Posts included. Content in
any other text format is rejected: Markdown (.md, .markdown, .mdown, .mkd), reStructuredText (.rst), and AsciiDoc
under another file extension (.asciidoc, .asc). A Post's folder holds one AsciiDoc text with its Cover and images.
Pages that compose site output (lists, search, feeds, the sitemap) are templates, not content. Repository
documentation, specifications and agent instructions are outside this rule.

### BR-002: Published Identity Stays

Content is normally written in AsciiDoc from the start. When an existing Post or Page is converted from another
format, its title, Slug, aliases, section addresses, stated dates, other Front Matter and images stay the same. A
conversion adds no change date of its own: the last change date follows UC-007 BR-007. The checks of UC-007 BR-005
(every published address stays reachable) and UC-002 BR-005 (comments follow the title) apply to it as to any change.

### BR-003: Headings In Order And Literal Code

The title of a Post or Page is its only heading of the first level. The headings in its text start one level below
the title and never go more than one level deeper than the heading before them, so that a screen reader user can
follow the structure (WCAG 2.2 success criterion 1.3.1). Lists stay lists, links stay links to the same target, and
images keep their description. Code is shown as written, with its quotes, indentation and characters such as angle
brackets, and is never run as part of the page.

### BR-004: Collapsible Example

A Collapsible Example has a title that names what it shows and starts closed. It opens and closes with a pointer and
with the keyboard. Its code can be reached with the Tab key and scrolled with the keyboard when it is wider or longer
than the space it has. An ordinary code block is not collapsible.

### BR-005: Numbered Explanations

Every number in the code of an example has an explanation with the same number below the code. The numbers are shown
in their own style, apart from the code.

### BR-006: Publication Rules Still Apply

The Front Matter, Cover, draft, scheduling and stable-address rules of UC-007 apply to every Post and Page in
AsciiDoc.

### BR-007: Where The Check Decides

The Author can run the content check before delivering. The check that decides is the one of the Publication (UC-007
step 3) and of every proposal to change the site's sources: content that fails it is neither published nor accepted.
A Contributor follows the same rules, which the repository's contribution guide states.
