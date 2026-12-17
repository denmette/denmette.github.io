# The scenarios and rules of docs/use_cases/UC-001-browse-posts.md.
# The expected posts are read from the posts under site/content/posts/, not from the site's own code.
# @fixture-site runs on the small test site of src/test/fixture-site/; @built-site in a browser on target/roq/.
@UC-001
Feature: UC-001 Browse Posts
  As a Reader
  I want to browse the published posts
  So that I find a post to read

  Scenario: Main success scenario: the home page lists every published post, newest first, five per page
    When the Reader pages through the list at "/"
    Then the list shows every published post, newest first, at most five per page
    And the page after the last page of the list does not exist

  Scenario: A1 Post overview: the same list as the home page
    When the Reader pages through the list at "/posts/"
    Then the list shows every published post, newest first, at most five per page
    And the page after the last page of the list does not exist

  Scenario: A2 Only one page: a list of five posts or fewer has no page navigation
    Then every tag page of five published posts or fewer shows no page navigation

  @fixture-site
  Scenario: A2 Only one page: a list of one post on the fixture site has no page navigation
    Then "/tags/beta/" has no page navigation

  Scenario: Step 2 and A1: only the first page of the home page has the introduction
    Then "/" shows the introduction
    And "/posts/" does not show the introduction
    And "/page/2/" does not show the introduction

  Rule: BR-001 Five posts per page, the newest one larger

    Scenario: The newest post is featured, with its tags as labels
      Given the Reader opens "/"
      Then the first card is the newest post, with its tags as labels and not as links
      And the second card shows its tags as links

    Scenario: A tag page shows five posts per page, newest first
      Then every tag page of more than five published posts shows five per page, newest first

  Rule: BR-002 and BR-003 Dates in Dutch and the summary

    Scenario: A card shows the title, the date in Dutch, the summary and the tags of its post
      Given the Reader opens "/"
      Then every card shows the title, the date in Dutch, the summary and the tag titles of its post

    @fixture-site
    Scenario: A post without summary shows its first seventy words
      Given the Reader opens "/"
      Then the first card is the fixture post "2026-01-08-zonder-samenvatting"
      And that card shows the first seventy words of its text and not the seventy-first

  Rule: BR-004 Only published posts

    Scenario: Drafts and future posts are nowhere on the site
      Then the released content has a draft or a post dated in the future
      And no draft and no post dated in the future is served, listed or in the sitemap

    @fixture-site
    Scenario: A draft and a future post of the fixture site are not built, not listed and not in the sitemap
      Then the fixture site has 9 published posts
      And the fixture posts "2026-01-09-concept" and "2099-01-01-toekomst" are not served, not listed and not in the sitemap

  Rule: BR-005 Page navigation

    Scenario: Every page of the list marks itself and links the previous and the next page
      Then the list at "/" spans several pages
      And every page of the list at "/" marks its own number as the current page
      And every page of the list at "/" links the previous page, except the first
      And every page of the list at "/" links the next page, except the last

    Scenario: A page links the first and the last page and the pages around it, with a gap mark between
      Then every page of the list at "/" links the first page, the last page and the pages around it, with a gap mark where pages are left out

  Rule: BR-006 Every page works by keyboard and screen reader

    # The checklist of docs/a11y-checklist.md, on every page of the built site, as far as a tool can judge it.
    @built-site
    Scenario: Every page of the built site meets WCAG 2.2 A and AA, as far as a tool can check it
      Then no page of the built site has a WCAG 2.2 A or AA violation that axe-core finds, in light and in dark mode
      And every page of the built site has one first-level heading, no skipped heading level, and every part of it in a landmark

    @built-site
    Scenario: Every page can be used with the keyboard alone, and always shows where the focus is
      Then on every page of the built site, Tab reaches every link, button and field in the order of the page, and Shift+Tab goes back the same way
      And on every page of the built site, in light and in dark mode, everything Tab reaches shows a focus outline of at least 2 pixels with a contrast of at least 3:1, and nothing covers it

    @built-site
    Scenario: Every page fits a narrow window, and stands still for a Reader who asks for less motion
      Then every page of the built site fits a window 320 pixels wide without scrolling sideways; only code blocks scroll
      And with less motion asked for, nothing on any page of the built site moves or fades

    @built-site
    Scenario: Every link, button and image says what it is
      Then no link on any page of the built site says only "hier", "klik hier", "lees meer", "meer" or "link"
      And every page of the built site does all its clicking with real links and buttons
      And every image on every page of the built site is described, not by its file name, or hidden as decoration

    Scenario Outline: Every page has a skip link first, the landmarks and one first-level heading
      Given the Reader opens "<page>"
      Then the first link of the page skips to the main content
      And the page has a header, the main menu, the main content and a footer
      And the page has exactly one first-level heading

      Examples:
        | page      |
        | /         |
        | /posts/   |
        | /page/2/  |
        | /tags/    |
        | /zoeken/  |
        | /over-mij/ |
        | /privacy/ |
        | /404.html |

    Scenario: A post has a skip link first, the landmarks and one first-level heading
      Given the Reader opens the newest post
      Then the first link of the page skips to the main content
      And the page has a header, the main menu, the main content and a footer
      And the page has exactly one first-level heading

    Scenario: The main menu marks the page the Reader is on
      Given the Reader opens "/tags/"
      Then the main menu marks "/tags/" as the current page

    @built-site
    Scenario Outline: The first Tab shows the skip link, and Enter moves the focus to the content
      When the Reader opens "<page>" in a browser
      And the Reader presses "Tab"
      Then the focus is on the skip link, which is visible
      When the Reader presses "Enter"
      Then the focus is on the main content
      And the browser reports no violation of the security policy

      Examples:
        | page       |
        | /          |
        | /posts/    |
        | /tags/     |
        | /over-mij/ |
        | /zoeken/   |

    @built-site
    Scenario: Every link and button can be reached with Tab and shows where the focus is
      When the Reader opens "/" in a browser
      And the Reader accepts only the necessary cookies
      Then the first 25 presses of Tab each show where the focus is
