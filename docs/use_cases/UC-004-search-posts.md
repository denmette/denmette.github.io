# Use Case: Search Posts

## Overview

**Use Case ID:** UC-004  
**Use Case Name:** Search Posts  
**Primary Actor:** Reader  
**Goal:** Find the posts and pages about a word or a subject  
**Trigger:** Reader opens the search page from the menu or with the keyboard shortcut  
**Status:** Implemented  
**Scenarios:** [`UC-004-search-posts.feature`](../../src/test/resources/features/UC-004-search-posts.feature)  

## Preconditions

- The search index of the site is built (UC-007)

## Main Success Scenario

1. Reader opens the search page.
2. Reader types what they are looking for.
3. System shows the matching posts and pages while the reader types, each with its title, date, tags and summary
   (BR-002).
4. Reader opens a result.

## Alternative Flows

### A1: Nothing Found

**Trigger:** No post or page matches (step 3)  
**Flow:**

1. System says that nothing was found.
2. Use case continues at step 2.

## Postconditions

### Success Postconditions

- Reader has found a post or page

### Failure Postconditions

- _None — the use case changes no data._

## Business Rules

### BR-001: What Is Searched

The search covers the main content of every page of the site, except the search page itself.

### BR-002: Search Result

A result shows the title, the date, the tags and a summary: the description of the page, else its summary, at most
240 characters. A page with neither shows the description of the site, as its meta description does (UC-005 BR-002):
the long description on the home page, the short one elsewhere.

### BR-003: Search Works Within The Security Policy

Searching works under the security policy of the live site, without loosening it.

### BR-004: Keyboard Shortcut

Command-K on a Mac, Control-K elsewhere, opens the search page from any page, except while the reader types in a
field.
