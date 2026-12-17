# The scenarios of NFR-003 Security Policy (docs/requirements.md): every page is served with the security policy of
# infra/cloudfront.tf and works under it; the browser reports zero violations on any page.
# The @built-site scenarios run in a browser on the finished site (target/roq/, BuiltSiteTest), served with the policy
# of the live site (src/test/resources/live/csp.txt); the other one reads infra/cloudfront.tf (NFR003SecurityPolicyTest).
@NFR-003
Feature: NFR-003 Security Policy
  As the Author
  I want every page to work under the security policy of the live site
  So that the policy is never loosened for a page to work

  Scenario: NFR-003 The security policy the site is served with is the one of the live site
    When the security policy is assembled from its lists in infra/cloudfront.tf
    Then it is the security policy of the live site, word for word

  @built-site
  Scenario Outline: NFR-003 A page opens without a violation of the security policy: <page>
    When the Reader opens "<page>" in a browser
    Then the browser reports no violation of the security policy

    Examples:
      | page       |
      | /          |
      | /posts/    |
      | /tags/     |
      | /over-mij/ |
      | /zoeken/   |
      | /privacy/  |

  @built-site
  Scenario: NFR-003 Searching works within the security policy
    When the Reader searches for "homelab"
    Then the results show posts, each leading to its post
    And the browser reports no violation of the security policy

  @built-site
  Scenario: NFR-003 The cookie banner, the measuring and the cookie preferences work within the security policy
    When the Reader opens "/" in a browser
    Then the cookie banner asks whether the visit may be measured
    And the browser reports no violation of the security policy
    When the Reader accepts all cookies
    Then Google Analytics loads
    And the browser reports no violation of the security policy
    When the Reader opens the cookie preferences from the footer
    And the Reader switches analytics off and saves
    Then the browser reports no violation of the security policy
