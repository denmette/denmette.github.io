# The scenarios and rules of docs/use_cases/UC-004-search-posts.md.
# Searching runs in the browser, so the scenarios tagged @built-site run on the finished site with its search index
# (target/roq/), under the security policy of the live site. What the search shows is written into the head of each
# page at build time; those scenarios run on the generated site in the test process.
@UC-004
Feature: UC-004 Search Posts
  As a Reader
  I want to search the site
  So that I find the posts and pages about a word or a subject

  @built-site
  Scenario: Steps 2 and 3, BR-002: a search finds posts
    When the Reader searches for "homelab"
    Then the results show posts, each leading to its post
    And the search says how many results it found

  @built-site
  Scenario: A1 Nothing found
    When the Reader searches for "xqzwvplk"
    Then the search says that nothing was found, and shows no result

  @built-site
  Scenario: BR-003 The keyboard shortcut opens the search page from any page
    When the Reader opens "/over-mij/" in a browser
    And the Reader presses the search shortcut
    Then the search page opens

  Scenario Outline: BR-002: a page with neither description nor summary offers the description of the site as search summary
    Given the Reader opens "<page>"
    Then the search summary of the page is the <description> description of the site, at most 240 characters

    Examples:
      | page    | description |
      | /       | long        |
      | /posts/ | short       |

  @fixture-site
  Scenario: BR-002: a page with a summary and no description offers its summary as search summary
    Given the Reader opens "/met-samenvatting/"
    Then the search summary of the page is the summary written in "met-samenvatting.adoc" of the fixture site, at most 240 characters

  @built-site
  Scenario: Step 3, BR-002: a result shows the title, the date, the tags and a summary of at most 240 characters of a post
    When the Reader searches for "homelab"
    Then every result shows the title, the date in Dutch, the tags and a summary of at most 240 characters of the post it leads to

  @built-site
  Scenario: Step 3, BR-002: a page without a date and tags shows its title and its summary only
    When the Reader searches for "cursusleider"
    Then the result that leads to "/over-mij/" shows its title and a summary of at most 240 characters, and no date and no tags

  @built-site
  Scenario: BR-001 A page that is not a post is found by a word only it contains
    Given the word "cursusleider" is written in "over-mij/index.adoc" and in no post
    When the Reader searches for "cursusleider"
    Then a result leads to "/over-mij/"

  @built-site
  Scenario: BR-001 The search page itself is not searched
    When the Reader searches for "Resultaten verschijnen zodra je typt"
    Then no result leads to "/zoeken/"

  @built-site
  Scenario: BR-003 The shortcut does nothing while a field has focus
    When the Reader opens "/over-mij/" in a browser
    And the Reader puts the focus in a field of the page
    And the Reader presses the search shortcut
    Then the page is still "/over-mij/" and the shortcut was left to the field

  @built-site
  Scenario: Step 4 The Reader opens a result and that post opens
    When the Reader searches for "homelab"
    And the Reader opens the first result
    Then the post of that result is open
