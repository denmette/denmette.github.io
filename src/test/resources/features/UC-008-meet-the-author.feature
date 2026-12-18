# The scenarios and rules of docs/use_cases/UC-008-meet-the-author.md.
@UC-008
Feature: UC-008 Meet The Author
  As a Reader
  I want to know who writes the blog and how the site treats my data
  So that I know whom I am reading and what is measured

  Scenario: Step 2, BR-001: the page about the author shows the portrait and the profiles
    Given the Reader opens "/over-mij/"
    Then the page has a first-level heading
    And the portrait states its width, its height and a description
    And the page links at least 4 profiles of the author
    And every profile opens on the other site, in a new tab, with a name a screen reader reads out

  Scenario: Step 2: the page about the author shows the roles and the story of the author
    Given the Reader opens "/over-mij/"
    Then the page shows the roles of the author written in "memberOf" of the site data
    And the page shows the story written in "over-mij/index.adoc", section by section

  Rule: BR-002 Privacy page

    Scenario: Step 4, BR-002: the privacy page names what the site keeps on the device, what the Analytics Provider measures and how to change the choice
      Given the Reader opens "/privacy/"
      Then the page has the title of its front matter in "privacy/index.adoc"
      And the page names what the site keeps on the Reader's device: the colour theme and the choice about cookies
      And the page says that Google Analytics is loaded only after the Reader agreed, and what it measures
      And the page tells how to change the choice at any time through the cookie preferences in the footer

  @built-site
  Scenario: Steps 1 to 4 in a browser: from the author to the privacy page
    When the Reader opens "/over-mij/" in a browser
    And the Reader accepts only the necessary cookies
    Then the browser shows a first-level heading
    And the browser shows at least 4 profile links of the author, each with a name
    When the Reader clicks the menu item "Privacy"
    Then the browser shows the first-level heading of "privacy/index.adoc"
    And the browser shows the privacy page saying what is stored, what is measured only with consent, and how to change the choice

  @built-site
  Scenario: A1 Privacy page first: the Reader opens the privacy page from the menu instead of the page about the author
    When the Reader opens "/" in a browser
    And the Reader accepts only the necessary cookies
    And the Reader clicks the menu item "Privacy"
    Then the browser shows the first-level heading of "privacy/index.adoc"
    And the browser shows the privacy page saying what is stored, what is measured only with consent, and how to change the choice
