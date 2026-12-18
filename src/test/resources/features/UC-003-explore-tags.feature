# The scenarios and rules of docs/use_cases/UC-003-explore-tags.md.
# The expected tags are read from the posts under site/content/posts/ and from site/data/tags.yml.
# @fixture-site runs on the small test site of src/test/fixture-site/.
@UC-003
Feature: UC-003 Explore Tags
  As a Reader
  I want to see the posts about a subject
  So that I read more about what interests me

  Scenario: Step 2, BR-002, UC-007 BR-014: the overview lists every tag of a published post, alphabetically
    Given at least one post is published
    And the Reader opens "/tags/"
    Then the overview lists every tag of a published post, in alphabetical order
    And every tag in the overview shows its title, its description and its number of published posts

  @built-site
  Scenario: Steps 1 to 5 in a browser: from the tag overview to a tag page and a post
    When the Reader opens "/tags/" in a browser
    And the Reader accepts only the necessary cookies
    And the Reader picks the tag "homelab" in the overview
    Then the browser shows the tag page of "homelab" with its title and its posts, newest first
    When the Reader opens the first post of the list
    Then the browser shows the post that was picked

  Scenario: Step 4, BR-001: a tag page shows the tag and its posts, newest first
    Then every tag page shows the title and the description of its tag
    And every tag page shows the first five published posts with its tag, newest first
    And a tag with five posts or fewer has no second page

  Scenario: Step 4, UC-001 BR-001: a tag page of more than five posts shows five per page, newest first
    Then every tag page of more than five published posts shows five per page, newest first

  Scenario: A2 Only one page: a tag page of five posts or fewer shows no page navigation
    Then every tag page of five published posts or fewer shows no page navigation

  @fixture-site
  Scenario: A2 Only one page: a tag with one page on the fixture site has no page navigation
    Then "/tags/beta/" has no page navigation

  Scenario: A1 a tag of a post leads to the tag page that lists the post
    Given the Reader opens the newest post
    Then every tag link of the post leads to a tag page that lists the post

  @fixture-site
  Scenario: Step 4: a tag with more than five posts has a second page
    Then the tag "alpha" has 6 published posts on the fixture site
    And "/tags/alpha/" shows its first five posts and links its second page
    And "/tags/alpha/page/2/" shows its sixth post
    And "/tags/beta/" has no page navigation

  @fixture-site
  Scenario: Step 4, UC-001 BR-004: a tag page of more than one page has the page navigation to the older pages
    Then "/tags/alpha/" marks page 1 as the current page and links "/tags/alpha/page/2/" as the next page
    And "/tags/alpha/page/2/" marks page 2 as the current page and links "/tags/alpha/" as the previous page
