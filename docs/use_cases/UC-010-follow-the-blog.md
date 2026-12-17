# Use Case: Follow The Blog

## Overview

**Use Case ID:** UC-010  
**Use Case Name:** Follow The Blog  
**Primary Actor:** Reader  
**Secondary Actors:** Feed Reader  
**Goal:** Learn about every new post, or every new post about a topic, without visiting the site  
**Trigger:** Reader adds the site or a topic to their Feed Reader, or the Feed Reader checks a feed again  
**Status:** Tested  
**Scenarios:** [`UC-010-follow-the-blog.feature`](../../src/test/resources/features/UC-010-follow-the-blog.feature)  

## Preconditions

- The site is live

## Main Success Scenario

1. Reader gives the Feed Reader the address of the site or of the feed.
2. Feed Reader finds the feed through the link that every page names (BR-002).
3. Feed Reader fetches the feed.
4. System offers the feed of the blog: its title, its description, its address and the published posts, newest first
   (BR-001, BR-003 to BR-005).
5. Feed Reader shows the posts the Reader has not seen yet.
6. Reader opens a post, which leads to the post on the site (UC-002).

## Alternative Flows

### A1: Earlier Feed Address

**Trigger:** The Feed Reader asks for the feed at an address the site used before (step 3)  
**Flow:**

1. System offers the same feed at that address (BR-001).
2. Use case continues at step 5.

### A2: New Post Published

**Trigger:** A post went live since the Feed Reader last checked (step 3, UC-007)  
**Flow:**

1. System offers the feed with the new post on top.
2. Use case continues at step 5.

### A3: Feed Of A Topic

**Trigger:** The Reader follows a topic instead of the whole blog (step 1)  
**Flow:**

1. Reader gives the Feed Reader the address of the topic page, which names the feed of its topic (BR-002).
2. System offers the feed of the topic: the published posts with that topic, newest first (BR-001, BR-003).
3. Use case continues at step 5.

### A4: Unknown Topic

**Trigger:** The Feed Reader asks for the feed of a topic that no published post has (step 3)  
**Flow:**

1. System answers that the address does not exist.
2. Use case ends.

### A5: Post Changed

**Trigger:** A published post changed after the Feed Reader showed it (step 3)  
**Flow:**

1. System offers the post with the same identity, so the Feed Reader does not show it as a new post (BR-004).
2. Use case continues at step 5.

## Postconditions

### Success Postconditions

- Reader learns about new posts in their Feed Reader

### Failure Postconditions

- _None — the use case changes no data._

## Business Rules

### BR-001: Feed Addresses

The feed of the blog is an RSS 2.0 document served at /index.xml, and the same feed is served at /posts/index.xml,
the address the site offered before. Every topic of a published post has its own feed at /tags/ followed by the key
of the topic and /index.xml, the address the site offered before too. These addresses stay: a Feed Reader that
subscribed to one keeps receiving posts. No feed is in the sitemap.

### BR-002: Feed Discovery

Every page names the feed of the blog in its head, as an alternate of type RSS titled "Maarten's Blog", with its
absolute address /index.xml. Every page also offers a visible RSS link in its footer to that same feed.
A topic page also names the feed of its topic, titled with the title of the topic followed
by " | Maarten's Blog".

The topic overview explains that each topic can be followed separately, with a visible RSS link next to each
topic. A topic page also offers a visible link to its own feed. These links only name topics with published posts.
The feed of the blog names those topic feeds as related Atom links, with their titles and absolute addresses.
Whether a Feed Reader displays those related links is up to that reader; the visible links on the site remain
available regardless.

### BR-003: Posts In The Feed

The feed of the blog lists every published post, newest first by date; the feed of a topic lists the published posts
with that topic, in the same order. A draft or a post dated in the future is in no feed until it goes live (UC-007 A1).
Pages that are not posts, such as the topic pages or the page about the author, are in no feed.

### BR-004: One Item Per Post

Each post is one item with its title, its canonical address as link, a permanent identity, its date as publication
date, the titles of its topics as categories, its author, its cover image and its summary as description. The feed
carries the summary, not the whole text: the Reader reads the post on the site, with its images, code and comments.
The identity is the canonical address of the post: it never changes, because the address of a published post never
changes (UC-007 BR-002, BR-005).

### BR-005: Feed Description

The feed of the blog is called "Maarten's Blog", has the description of the site and links to the home page. The feed
description also tells the reader that topics can be followed separately and points to the topic overview. The feed
of a topic is called by the title of the topic followed by " | Maarten's Blog", has the description of the topic (the
description of the site when the topic has none) and links to the topic page. Every feed declares its language as
Dutch, names its own address, and is dated at the newest post it lists.

### BR-006: Valid Feed

The feed is well-formed XML and valid RSS 2.0, served with an RSS or XML content type, and every address in it is an
absolute address of the site that points at a file of the build (UC-007 BR-005).
