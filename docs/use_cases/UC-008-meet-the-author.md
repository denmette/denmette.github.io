# Use Case: Meet The Author

## Overview

**Use Case ID:** UC-008  
**Use Case Name:** Meet The Author  
**Primary Actor:** Reader  
**Goal:** Know who writes the blog and how the site treats the reader's data  
**Trigger:** Reader opens "Over mij" or "Privacy" from the menu  
**Status:** Tested  
**Scenarios:** [`UC-008-meet-the-author.feature`](../../src/test/resources/features/UC-008-meet-the-author.feature)  

## Preconditions

- _None._

## Main Success Scenario

1. Reader opens the page about the author.
2. System shows the portrait, the roles and the story of the author, with links to the author's profiles (BR-001).
3. Reader opens the privacy page.
4. System shows what the site stores and measures, and why (BR-002).

## Alternative Flows

### A1: Privacy Page First

**Trigger:** Reader opens the privacy page from the menu instead of the page about the author (step 1)  
**Flow:**

1. System shows what the site stores and measures, and why (BR-002).
2. Use case ends.

## Postconditions

### Success Postconditions

- Reader knows who writes the blog and how the site treats the reader's data

### Failure Postconditions

- _None — the use case changes no data._

## Business Rules

### BR-001: Profiles

The links to the author's profiles open the profile on the other site, and each has a name a screen reader reads out.

### BR-002: Privacy Page

The privacy page names what the site keeps on the reader's device (the chosen colour theme and the Consent), says that
the Analytics Provider is loaded only after the reader agreed and what it measures, and tells how to change the choice
at any time through the cookie preferences in the footer.
