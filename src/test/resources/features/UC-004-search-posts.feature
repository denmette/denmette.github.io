# The scenarios and rules of docs/use_cases/UC-004-search-posts.md.
# Searching runs in the browser, so every scenario runs on the finished site with its search index (target/roq/),
# under the security policy of the live site.
@UC-004 @built-site
Feature: UC-004 Search Posts
  As a Reader
  I want to search the site
  So that I find the posts and pages about a word or a subject

  Scenario: Steps 2 and 3, BR-002, BR-003: a search finds posts within the security policy
    When the Reader searches for "homelab"
    Then the results show posts, each leading to its post
    And the search says how many results it found
    And the browser reports no violation of the security policy

  Scenario: A1 Nothing found
    When the Reader searches for "xqzwvplk"
    Then the search says that nothing was found, and shows no result

  Scenario: BR-004 The keyboard shortcut opens the search page from any page
    When the Reader opens "/over-mij/" in a browser
    And the Reader presses the search shortcut
    Then the search page opens
