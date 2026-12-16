# Use Case: View A Larger Image

## Overview

**Use Case ID:** UC-011  
**Use Case Name:** View A Larger Image  
**Primary Actor:** Reader  
**Goal:** See an image of a post larger, or in full, without leaving the post  
**Trigger:** Reader activates a link in the text of a post to a larger image of that post  
**Status:** Tested  
**Scenarios:** [`UC-011-view-a-larger-image.feature`](../../src/test/resources/features/UC-011-view-a-larger-image.feature)  

## Preconditions

- Reader is reading a published post (UC-002)
- The post links, in its text, to an image file that belongs to the post, for example a full screenshot next to a
  detail of it in a figure

## Main Success Scenario

1. Reader activates the link to the larger image, with the mouse, by touch or with the keyboard (BR-001).
2. System opens the image in a pop-over above the post, from its top and at its own width, with its description
   (BR-002, BR-003).
3. System puts the focus in the pop-over and keeps it there while it is open (BR-004).
4. Reader looks at the image, and scrolls the pop-over to see the rest of a tall image (BR-002).
5. Reader closes the pop-over with its close button, with Escape or by clicking next to the image (BR-004).
6. System returns the focus to the link, and Reader continues reading where they were.

## Alternative Flows

### A1: Open In A New Tab

**Trigger:** Reader opens the link with Ctrl or Cmd, with the middle button or from the context menu (step 1)  
**Flow:**

1. The browser opens the image itself in a new tab; System opens no pop-over.
2. Use case ends.

### A2: No JavaScript

**Trigger:** The browser runs no JavaScript (step 1)  
**Flow:**

1. The link opens the image itself, as an ordinary link (BR-001).
2. Reader returns to the post with the back button.
3. Use case ends.

### A3: Image Of Another Site

**Trigger:** The link points to an image on another site (step 1)  
**Flow:**

1. The link is an ordinary link to another site and opens in a new tab (UC-002 BR-006); System opens no pop-over.
2. Use case ends.

## Postconditions

### Success Postconditions

- Reader has seen the image and is back in the post, at the link, with the focus there

### Failure Postconditions

- When the pop-over cannot open, the link still leads to the image itself

## Business Rules

### BR-001: Which Links Open The Pop-over

A link in the text of a post to an image file of that post (`.webp`, `.png`, `.jpg` or `.jpeg`, next to its
`index.adoc`) opens the pop-over. The link keeps the address of the image, so it works without JavaScript, can be
opened in a new tab and is checked like every other link (UC-007 BR-006). Links to pages, to other files and to other
sites stay ordinary links.

### BR-002: The Whole Image

The pop-over shows the original image, not a smaller variant, at its own width: narrower only when the window is
narrower, never cropped or stretched. The image starts at the top of the pop-over; when it is taller than the window,
the Reader scrolls the pop-over, with the mouse, by touch or with the keyboard, while the close button stays in view.
The image states its width and height, so the pop-over does not jump while it loads.

### BR-003: Description

The image in the pop-over has a description: the title of the link when the Author gives one, otherwise the text of the
link. The pop-over is announced by that description.

### BR-004: Keyboard And Focus

The pop-over is a modal dialog. Opening it moves the focus to its close button; Tab stays within the pop-over while it
is open, and the post behind it does not scroll. Escape, the close button and a click next to the image close it, and
the focus returns to the link that opened it. Everything stays within the security policy of the site (UC-006 BR-003).

## Notes

- AsciiDoc: `link:volledig.webp[Bekijk de volledige pagina,title="De volledige pagina met …"]`. In a figure written as
  HTML, as in the posts with a caption: `<a href="volledig.webp" title="…">Bekijk de volledige pagina</a>`.
- An image shown in the text (`image::`) gets its smaller variants from UC-002 BR-008; the larger image a link names is
  served as it is.
