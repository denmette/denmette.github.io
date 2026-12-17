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

  Scenario: Step 3, BR-002: a result shows the title, the date, the tags and a summary of at most 240 characters
    When the Reader searches for "homelab"
    Then every result shows the title, the date in Dutch, the tags and a summary of at most 240 characters of the post it leads to

  Scenario: BR-001 A page that is not a post is found by a word only it contains
    Given the word "cursusleider" is written in "over-mij/index.adoc" and in no post
    When the Reader searches for "cursusleider"
    Then a result leads to "/over-mij/"

  Scenario: BR-001 The search page itself is not searched
    When the Reader searches for "Resultaten verschijnen zodra je typt"
    Then no result leads to "/zoeken/"

  Scenario: BR-004 The shortcut does nothing while a field has focus
    When the Reader opens "/over-mij/" in a browser
    And the Reader puts the focus in a field of the page
    And the Reader presses the search shortcut
    Then the page is still "/over-mij/" and the shortcut was left to the field

  Scenario: Step 4 The Reader opens a result and that post opens
    When the Reader searches for "homelab"
    And the Reader opens the first result
    Then the post of that result is open
