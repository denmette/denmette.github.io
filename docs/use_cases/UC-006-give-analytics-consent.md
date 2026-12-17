# Use Case: Give Analytics Consent

## Overview

**Use Case ID:** UC-006  
**Use Case Name:** Give Analytics Consent  
**Primary Actor:** Reader  
**Secondary Actors:** Analytics Provider  
**Goal:** Decide whether the visit may be measured, and have that choice respected  
**Trigger:** Reader opens a page of the site without having made a choice yet, or opens the cookie preferences  
**Status:** Implemented  
**Scenarios:** [`UC-006-give-analytics-consent.feature`](../../src/test/resources/features/UC-006-give-analytics-consent.feature)  

## Preconditions

- _None._

## Main Success Scenario

1. Reader opens a page of the site.
2. System asks whether the visit may be measured, and measures nothing yet (BR-001).
3. Reader accepts measuring.
4. System remembers the choice on the reader's device and from then on lets the Analytics Provider measure the visit
   (BR-002).

## Alternative Flows

### A1: Only What Is Needed

**Trigger:** Reader refuses measuring (step 3)  
**Flow:**

1. System remembers the choice and measures nothing.
2. Use case ends.

### A2: Change Of Mind

**Trigger:** Reader opens the cookie preferences from the footer after having chosen (step 1)  
**Flow:**

1. System shows the current choice.
2. Reader changes it.
3. System remembers the new choice; when measuring is refused, System stops measuring and removes the measuring
   cookies.
4. Use case ends.

### A3: Do Not Track

**Trigger:** The reader's browser asks not to be tracked (step 4)  
**Flow:**

1. System measures nothing, whatever the reader chose.
2. Use case ends.

## Postconditions

### Success Postconditions

- The visit is measured only when the reader agreed

### Failure Postconditions

- Nothing is measured without the reader's consent

## Business Rules

### BR-001: No Measuring Before Consent

No request goes to the Analytics Provider before the reader agreed.

### BR-002: Choice Remembered

The choice is remembered on the reader's device, so it is asked only once.

### BR-003: Within The Security Policy

The cookie banner, the preferences and the measuring work under the security policy of the live site.
