# Use Case: Read Post

## Overview

**Use Case ID:** UC-002  
**Use Case Name:** Read Post  
**Primary Actor:** Reader  
**Secondary Actors:** Comment Service  
**Goal:** Read a post, see what it is about, and continue with a related post or the comments  
**Trigger:** Reader opens the address of a post  
**Status:** Tested  
**Scenarios:** [`UC-002-read-post.feature`](../../src/test/resources/features/UC-002-read-post.feature)  

## Preconditions

- The post is published

## Main Success Scenario

1. Reader opens a post.
2. System shows the cover with its caption, the title, the publication date, the last change date, the reading time
   and the number of words (BR-001, BR-002).
3. System shows the text of the post, with its headings, notes, figures, images in the width the reader's screen needs,
   and Collapsible Examples with their Numbered Explanations (BR-007 to BR-011).
4. System shows the tags of the post and the links to share it (BR-006).
5. System shows up to two related posts, and the newer and the older post (BR-003, BR-004).
6. System shows the comments on the post from the Comment Service (BR-005).
7. Reader continues with another post, a tag (UC-003) or a comment.

## Alternative Flows

### A1: Nothing To Continue With

**Trigger:** No other post shares a tag, and there is no newer and no older post (step 5)  
**Flow:**

1. System shows no section to continue reading.
2. Use case continues at step 6.

### A2: Comment Service Unavailable

**Trigger:** The Comment Service does not answer (step 6)  
**Flow:**

1. System shows the post without comments.
2. Use case continues at step 7.

### A3: Not Updated Later

**Trigger:** The post was not changed more than a day after its publication (step 2)  
**Flow:**

1. System shows only the publication date.
2. Use case continues at step 3.

## Postconditions

### Success Postconditions

- Reader has read the post

### Failure Postconditions

- _None — the use case changes no data._

## Business Rules

### BR-001: Reading Time

The reading time is the number of words of the text divided by 213, rounded up to whole minutes. The words are those
of the text, the code of every example included, open or closed.

### BR-002: Last Change Date

The last change date is shown only when it is more than a day after the publication date.

### BR-003: Related Posts

Up to two other posts that share the most tags with the post are shown; among posts that share as many tags, the
newest first. A post that shares no tag is not related.

### BR-004: Newer And Older Post

The newer post is the next one by date, the older post the previous one; the newest post has no newer post and the
oldest no older one.

### BR-005: Comments Follow The Title

The Comment Service finds the comments of a post by its exact title in the page preview (UC-005). A post keeps its
comments only as long as that title stays the same, character for character.

### BR-006: Links To Other Sites

A link in the text to another site opens in a new tab and is marked as such. The share links lead to LinkedIn, X and
Bluesky with the address of the post.

### BR-007: Typographic Punctuation

Quotes, apostrophes, dashes and ellipses in the text are shown in their typographic form. Code is shown as written,
with its quotes, indentation and characters such as angle brackets, and is never run as part of the page. The lists,
links and notes of the text are shown as lists, links to the same target and notes.

### BR-008: Image Widths

Every image of a post (the cover and the images in the text) is offered at 320, 480, 768, 1024 and 1280 pixels wide,
as far as the original is that wide, and in its original width; the browser picks the width it needs. A vector image (SVG) is offered
as it is, in one width. Every image states its size, a vector image the size written in it, so the page does not jump
while it loads.

### BR-009: Earlier Image Addresses

Every address of an image that the site served before stays reachable, as the image in the width it had.

### BR-010: Image Descriptions

Every image has a text that describes it; an image in the text without one takes the title of the post. A purely
decorative image is hidden from screen readers.

### BR-011: Collapsible Examples

A Collapsible Example starts closed and shows its title. The Reader opens and closes it with a pointer and with the
keyboard. Its code can be reached with the Tab key and scrolled with the keyboard when it is wider or longer than the
space it has. Its Numbered Explanations follow the code, and each number in the code is shown as a mark of its own,
apart from the code text. An ordinary code block is not collapsible.
