# Open Questions

Questions about the specification that the specification does not answer yet. A question is `Resolved` only when
the answer is in the specification itself; **Resolved in** names where. Resolved and withdrawn questions stay as
history.

## OQ-001: Which articles of law does the consent constraint rest on?

**Element:** C-006  
**Raised by:** /requirements, 2026-12-17  
**Blocking:** No  
**Status:** Open  
**Assumed:** GDPR Art. 6(1)(a) and 7, and ePrivacy Directive 2002/58/EC Art. 5(3)  

The site asks for consent before Google Analytics loads (UC-006), but no document names the law that requires it.
The assumed articles are the usual basis for analytics cookies in the EU; Belgium transposes Art. 5(3) in Art. 129
of the Wet betreffende de elektronische communicatie, which could be named instead or as well.

## OQ-002: How long may the texts of a Post be?

**Element:** Entity: POST  
**Raised by:** /entity-model, 2026-12-17  
**Blocking:** No  
**Status:** Open  
**Assumed:** slug 100, title 150, description 300, summary 500, author 100, cover_alt 300, cover_caption 300, layout 50 characters  

No requirement sets a length. The assumed limits leave room above the longest values of today's Posts: title 78,
description 200, summary 312, slug 66, cover_alt 142, cover_caption 139. Lists and search results show at most 220
(description) and 240 (summary) characters (UC-005 BR-002, UC-004 BR-002), but that is display, not a limit.

## OQ-003: How long may the key, title and description of a Tag be?

**Element:** Entity: TAG  
**Raised by:** /entity-model, 2026-12-17  
**Blocking:** No  
**Status:** Open  
**Assumed:** key 50, title 100, description 300 characters  

No requirement sets a length. Today the longest key and title have 15 characters, the longest description 118.

## OQ-004: How long may the texts of a Page be?

**Element:** Entity: PAGE  
**Raised by:** /entity-model, 2026-12-17  
**Blocking:** No  
**Status:** Open  
**Assumed:** path 200, title 150, description 300, summary 500, layout 50 characters, as for a Post  

No requirement sets a length; the Page takes the limits assumed for a Post (OQ-002).

## OQ-005: How long may the earlier address of an Alias be?

**Element:** Entity: ALIAS  
**Raised by:** /entity-model, 2026-12-17  
**Blocking:** No  
**Status:** Open  
**Assumed:** path 200 characters  

No requirement sets a length; 200 is the length assumed for the address of a Page (OQ-004).

## OQ-006: How long may an address sent to the Search Engine be?

**Element:** Entity: NOTIFICATION  
**Raised by:** /entity-model, 2026-12-17  
**Blocking:** No  
**Status:** Open  
**Assumed:** url 500 characters  

No requirement sets a length; the url is https://casteels.dev followed by a path of at most 200 characters, with room
to spare.

## OQ-007: Which pages offer keywords, and which keywords?

**Element:** UC-005 step 4  
**Raised by:** /use-case-test, 2026-12-17  
**Blocking:** No  
**Status:** Resolved  

Step 4 says the System offers "the keywords" of a page, but not which pages have them nor which words. Today the home
page offers the site's keywords and a post its tags; the tag overview, tag pages, the post list, "Over mij", privacy,
search and the page for an unknown address offer none. Readings: (a) drop keywords from step 4, search engines ignore
them; (b) a post offers its tags, the home page the site's keywords, other pages none; (c) every page offers keywords.

**Answer:** (b) A post offers its tags as keywords and the home page the keywords of the site; other pages offer none.  
**Answered by:** Maarten Casteels, 2026-12-17  
**Resolved in:** UC-005 BR-007  
