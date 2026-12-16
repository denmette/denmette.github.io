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
   of posts (BR-002, BR-003).
3. Reader picks a tag.
4. System shows the title and description of the tag, and its posts, newest first, five per page (UC-001 BR-001).
5. Reader opens a post (UC-002).

## Alternative Flows

### A1: Tag Of A Post

**Trigger:** Reader picks a tag shown with a post, instead of the overview (step 1)  
**Flow:**

1. Use case continues at step 4.

## Postconditions

### Success Postconditions

- Reader sees every published post with the tag

### Failure Postconditions

- _None — the use case changes no data._

## Business Rules

### BR-001: Tag Address

A tag is served at /tags/ followed by its key, such as /tags/homelab/.

### BR-002: Tag Title And Description

Every tag has a title and a description for its page, kept in the tag list.

### BR-003: Only Tags With Published Posts

A tag that only drafts or future posts use has no page and is not in the overview.

### BR-004: Tag Without Entry

A tag that is missing from the tag list is shown with its key as title, its words capitalized; the publication check
stops such a tag before it goes live (UC-007 BR-003).
