# Use Case: Explore Tags

## Overview

**Use Case ID:** UC-003  
**Use Case Name:** Explore Tags  
**Primary Actor:** Reader  
**Goal:** Find every post about a subject  
**Trigger:** Reader opens the tag overview, or a tag of a post  
**Status:** Tested  
**Scenarios:** [`UC-003-explore-tags.feature`](../../src/test/resources/features/UC-003-explore-tags.feature)  

## Preconditions

- At least one post is published

## Main Success Scenario

1. Reader opens the tag overview.
2. System shows every tag of a published post, in alphabetical order, with its title, its description and its number
   of posts; a tag only drafts or future posts use is not there (BR-002, UC-007 BR-014).
3. Reader picks a tag.
4. System shows, at the address of the tag, its title and description, and its posts, newest first, five per page,
   with the page navigation to the older pages (BR-001, UC-001 BR-001, UC-001 BR-004).
5. Reader opens a post (UC-002).

## Alternative Flows

### A1: Tag Of A Post

**Trigger:** Reader picks a tag shown with a post, instead of the overview (step 1)  
**Flow:**

1. Use case continues at step 4.

### A2: Only One Page

**Trigger:** The tag has five published posts or fewer (step 4)  
**Flow:**

1. System shows no page navigation.
2. Use case continues at step 5.

## Postconditions

### Success Postconditions

- Reader can reach every published post with the tag, page by page

### Failure Postconditions

- _None — the use case changes no data._

## Business Rules

### BR-001: Tag Address

A tag is served at /tags/ followed by its key, such as /tags/homelab/.

### BR-002: Tag Title And Description

Every tag has a title and a description for its page, kept in the tag list.
