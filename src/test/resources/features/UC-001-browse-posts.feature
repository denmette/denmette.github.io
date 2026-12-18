# The scenarios and rules of docs/use_cases/UC-001-browse-posts.md.
# The expected posts are read from the posts under site/content/posts/, not from the site's own code.
# @fixture-site runs on the small test site of src/test/fixture-site/. The accessibility of every page is NFR-001.
@UC-001
Feature: UC-001 Browse Posts
  As a Reader
  I want to browse the published posts
  So that I find a post to read

  Scenario: Main success scenario: the home page lists every published post, newest first, five per page
    When the Reader pages through the list at "/"
    Then the list shows every published post, newest first, at most five per page
    And the page after the last page of the list does not exist

  @built-site
  Scenario: Steps 1 to 6 in a browser: from the home page to the second page and a post
    When the Reader opens "/" in a browser
    And the Reader accepts only the necessary cookies
    Then the browser shows 5 post cards, newest first, each with a cover, a title and a date
    When the Reader goes to the next page of the list
    Then the browser shows page 2 of the list as the current page, with the posts 6 to 10
    When the Reader opens the first post of the list
    Then the browser shows the post that was picked

  Scenario: A1 Post overview: the same list as the home page
    When the Reader pages through the list at "/posts/"
    Then the list shows every published post, newest first, at most five per page
    And the page after the last page of the list does not exist

  @one-post-site
  Scenario: A2 Only one page: a list of five posts or fewer has no page navigation
    Then "/" has no page navigation
    And "/posts/" has no page navigation

  Scenario: Step 2 and A1: only the first page of the home page has the introduction
    Then "/" shows the introduction
    And "/posts/" does not show the introduction
    And "/page/2/" does not show the introduction

  Rule: BR-001 Five posts per page, the tags of the newest post as labels

    Scenario: On the first page the newest post shows its tags as labels, the others as links
      Given the Reader opens "/"
      Then the first card is the newest post, with its tags as labels and not as links
      And the second card shows its tags as links

    Scenario: The post overview does the same on its first page, and a later page shows every tag as a link
      Given the Reader opens "/posts/"
      Then the first card is the newest post, with its tags as labels and not as links
      And the second card shows its tags as links
      When the Reader opens "/page/2/"
      Then the first card shows its tags as links

  Rule: BR-002 and BR-003 Dates in Dutch and the summary of the post

    Scenario: A card shows the title, the date in Dutch, the summary and the tags of its post
      Given the Reader opens "/"
      Then every card shows the cover, the title, the date in Dutch, the summary and the tag titles of its post

  Rule: BR-004 Page navigation

    Scenario: Every page of the list marks itself and links the previous and the next page
      Then the list at "/" spans several pages
      And every page of the list at "/" marks its own number as the current page
      And every page of the list at "/" links the previous page, except the first
      And every page of the list at "/" links the next page, except the last

    Scenario: A page links the first and the last page and the pages around it, with a gap mark between
      Then every page of the list at "/" links the first page, the last page and the pages around it, with a gap mark where pages are left out
