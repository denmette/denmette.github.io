# Use Case: Browse Posts

## Overview

**Use Case ID:** UC-001  
**Use Case Name:** Browse Posts  
**Primary Actor:** Reader  
**Goal:** See which posts there are, newest first, and pick one to read  
**Trigger:** Reader opens the home page or the post overview  
**Status:** Tested  
**Scenarios:** [`UC-001-browse-posts.feature`](../../src/test/resources/features/UC-001-browse-posts.feature)  

## Preconditions

- At least one post is published

## Main Success Scenario

1. Reader opens the home page.
2. System shows a short introduction and the published posts, newest first, five per page; the newest post is shown
   larger (BR-001, BR-004).
3. System shows for each post its cover, title, date, summary and tags (BR-002, BR-003).
4. Reader moves to an older page of the list.
5. System shows the next five posts, with links to the previous and next page and to every page number (BR-005).
6. Reader opens a post (UC-002).

## Alternative Flows

### A1: Post Overview

**Trigger:** Reader opens the post overview from a link instead of the home page (step 1)  
**Flow:**

1. System shows the same list without the introduction.
2. Use case continues at step 3.

### A2: Only One Page

**Trigger:** There are five posts or fewer (step 5)  
**Flow:**

1. System shows no page navigation.
2. Use case continues at step 6.

## Postconditions

### Success Postconditions

- Reader has found a post to read

### Failure Postconditions

- _None — the use case changes no data._

## Business Rules

### BR-001: Five Posts Per Page

Every list of posts (the home page, the post overview and a tag page) shows five posts per page, newest first. On the
first page of the home page and the post overview, the newest post is shown larger.

### BR-002: Dates In Dutch

A date is written as the day, the full Dutch name of the month and the year, such as "21 januari 2025".

### BR-003: Summary

A post card shows the post's own summary; a post without one shows the first seventy words of its text.

### BR-004: Only Published Posts

A draft and a post dated in the future are shown nowhere: not in a list, a tag, the search index, the sitemap or as
the neighbour of another post.

### BR-005: Page Navigation

The page navigation shows the previous and next page, the first and last page and the pages around the current one,
with a gap mark for the pages in between; the current page is marked as such.

### BR-006: Every Page Works By Keyboard And Screen Reader

Every page of the site has a skip link as its first focusable element, which leads to the main content; a header,
the main menu, the main content and a footer as landmarks; exactly one first-level heading and no skipped heading
levels; a visible focus mark on every link and button in light and dark mode; no animation when the reader asked
for reduced motion. The main menu marks the page the reader is on. A code block that scrolls sideways can be reached
by keyboard. Every page meets WCAG 2.2 level A and AA in light and dark mode: no page has a violation that
axe-core finds; Tab reaches every control in the order of the page and back; every focused control shows a focus
outline of at least 2 pixels and 3:1 contrast that nothing covers; every page fits a window 320 pixels wide; nothing
moves when the reader asks for less motion; links say where they lead, only real links and buttons are clickable and
images are described. What a tool cannot judge is checked by hand with docs/a11y-checklist.md.
