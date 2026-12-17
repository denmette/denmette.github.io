# The scenarios and rules of docs/use_cases/UC-003-explore-tags.md.
# The expected tags are read from the posts under site/content/posts/ and from site/data/tags.yml.
# @fixture-site runs on the small test site of src/test/fixture-site/.
@UC-003
Feature: UC-003 Explore Tags
  As a Reader
  I want to see the posts about a subject
  So that I read more about what interests me

  Scenario: Step 2, BR-002, BR-003: the overview lists every tag of a published post, alphabetically
    Given at least one post is published
    And the Reader opens "/tags/"
    Then the overview lists every tag of a published post, in alphabetical order
    And every tag in the overview shows its title, its description and its number of published posts

  Scenario: Step 4, BR-001: a tag page shows the tag and its posts, newest first
    Then every tag page shows the title and the description of its tag
    And every tag page shows the first five published posts with its tag, newest first
    And a tag with five posts or fewer has no second page

  Scenario: A1 a tag of a post leads to the tag page that lists the post
    Given the Reader opens the newest post
    Then every tag link of the post leads to a tag page that lists the post

  @fixture-site
  Scenario: Step 4: a tag with more than five posts has a second page
    Then the tag "alpha" has 6 published posts on the fixture site
    And "/tags/alpha/" shows its first five posts and links its second page
    And "/tags/alpha/page/2/" shows its sixth post
    And "/tags/beta/" has no page navigation

  Rule: BR-003 Only tags with published posts

    Scenario: A tag that only unpublished posts use has no page
      Then no tag that only drafts or future posts use has a page or is in the overview

    @fixture-site
    Scenario: A tag that only a draft uses has no page on the fixture site
      Then the address "/tags/concept/" does not exist
      And the overview does not list the tag "concept"

  Rule: BR-004 Tag without entry

    @fixture-site
    Scenario: A tag without entry in the tag list takes its key as title
      Given the Reader opens "/tags/zonder-entry/"
      Then the page is titled "Zonder Entry"
