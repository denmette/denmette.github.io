# The scenarios and rules of docs/use_cases/UC-006-give-analytics-consent.md.
# @built-site runs in a browser on the finished site (target/roq/), under the security policy of the live site. Every
# request to Google is recorded and aborted: the scenarios see whether analytics would load, and nothing leaves the
# machine.
@UC-006
Feature: UC-006 Give Analytics Consent
  As a Reader
  I want to decide whether my visit is measured
  So that nothing is measured without my consent

  @built-site
  Scenario: Steps 1 and 2, BR-001: a first visit asks, and nothing of Google loads before an answer
    When the Reader opens "/" in a browser
    Then the cookie banner asks whether the visit may be measured
    And nothing of Google is requested
    And the browser reports no violation of the security policy

  @built-site
  Scenario: Steps 3 and 4, BR-002: accepting loads analytics within the security policy, and the choice is remembered
    When the Reader opens "/" in a browser
    And the Reader accepts all cookies
    Then Google Analytics loads
    And the cookie banner is not shown
    And the browser reports no violation of the security policy
    When the Reader opens "/over-mij/" in a browser
    Then the cookie banner is not shown

  @built-site
  Scenario: A1 Only what is needed keeps Google away, also on the next page
    When the Reader opens "/" in a browser
    And the Reader accepts only the necessary cookies
    And the Reader opens "/over-mij/" in a browser
    Then the cookie banner is not shown
    And nothing of Google is requested

  @built-site
  Scenario: A2 Change of mind: switching analytics off stops measuring, removes the measuring cookies and is remembered
    When the Reader opens "/" in a browser
    And the Reader accepts all cookies
    Then Google Analytics loads
    When the measuring cookie "_ga" is on the device and the requests so far are forgotten
    And the Reader opens the cookie preferences from the footer
    Then the preferences show that analytics is on
    When the Reader switches analytics off and saves
    Then the measuring cookie "_ga" is gone
    And after a moment, still nothing of Google is requested
    And the browser reports no violation of the security policy
    When the Reader opens "/over-mij/" in a browser
    Then the cookie banner is not shown
    And the preferences remember that analytics is off
    And after a moment, still nothing of Google is requested

  @built-site
  Scenario: A3 Do Not Track: accepting still loads nothing of Google
    Given the Reader's browser asks not to be tracked
    When the Reader opens "/" in a browser
    And the Reader accepts all cookies
    Then after a moment, still nothing of Google is requested

  Scenario: BR-003 The security policy the site is served with is the one of the live site
    When the security policy is assembled from its lists in infra/cloudfront.tf
    Then it is the security policy of the live site, word for word
