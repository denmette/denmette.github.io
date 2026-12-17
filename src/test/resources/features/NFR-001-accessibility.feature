# The scenarios of NFR-001 Accessibility (docs/requirements.md): every page meets WCAG 2.2 level A and AA in light and
# dark mode, and the checklist of docs/a11y-checklist.md as far as a tool can judge it.
# The @built-site scenarios run in a browser on the finished site of target/roq/ (BuiltSiteTest, with axe-core);
# the others read the pages Roq generates inside the test (NFR001AccessibilityTest).
@NFR-001
Feature: NFR-001 Accessibility
  As a Reader
  I want every page to work by keyboard and screen reader
  So that I can use the site however I read it

  # The checklist of docs/a11y-checklist.md, on every page of the built site, as far as a tool can judge it.
  @built-site
  Scenario: NFR-001 Every page of the built site meets WCAG 2.2 A and AA, as far as a tool can check it
    Then no page of the built site has a WCAG 2.2 A or AA violation that axe-core finds, in light and in dark mode
    And every page of the built site has one first-level heading, no skipped heading level, and every part of it in a landmark

  @built-site
  Scenario: NFR-001 Every page can be used with the keyboard alone, and always shows where the focus is
    Then on every page of the built site, Tab reaches every link, button and field in the order of the page, and Shift+Tab goes back the same way
    And on every page of the built site, in light and in dark mode, everything Tab reaches shows a focus outline of at least 2 pixels with a contrast of at least 3:1, and nothing covers it

  @built-site
  Scenario: NFR-001 Every page fits a narrow window, and stands still for a Reader who asks for less motion
    Then every page of the built site fits a window 320 pixels wide without scrolling sideways; only code blocks scroll
    And with less motion asked for, nothing on any page of the built site moves or fades

  @built-site
  Scenario: NFR-001 Every link, button and image says what it is
    Then no link on any page of the built site says only "hier", "klik hier", "lees meer", "meer" or "link"
    And every page of the built site does all its clicking with real links and buttons
    And every image on every page of the built site is described, not by its file name, or hidden as decoration

  Scenario Outline: NFR-001 Every page has a skip link first, the landmarks and one first-level heading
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

  Scenario: NFR-001 A post has a skip link first, the landmarks and one first-level heading
    Given the Reader opens the newest post
    Then the first link of the page skips to the main content
    And the page has a header, the main menu, the main content and a footer
    And the page has exactly one first-level heading

  Scenario: NFR-001 The main menu marks the page the Reader is on
    Given the Reader opens "/tags/"
    Then the main menu marks "/tags/" as the current page

  @built-site
  Scenario Outline: NFR-001 The first Tab shows the skip link, and Enter moves the focus to the content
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
  Scenario: NFR-001 Every link and button can be reached with Tab and shows where the focus is
    When the Reader opens "/" in a browser
    And the Reader accepts only the necessary cookies
    Then the first 25 presses of Tab each show where the focus is
