# The scenarios and rules of docs/use_cases/UC-010-follow-the-blog.md.
# The expected posts are read from the posts under site/content/posts/, not from the site's own code.
@UC-010
Feature: UC-010 Follow The Blog
  As a Reader
  I want my Feed Reader to tell me about every new post
  So that I do not have to visit the site to learn what is new

  Scenario: Main success scenario: the Reader follows the blog
    Given the Reader opens "/"
    When the Feed Reader looks for the feed the page names
    Then it finds the feed "Maarten's Blog" at "https://casteels.dev/index.xml"
    When the Feed Reader fetches "/index.xml"
    Then it gets a valid RSS 2.0 feed
    And the feed lists every published post, newest first
    And every post in the feed leads to the post on the site

  Rule: BR-001 Feed addresses

    Scenario: A1 Earlier feed address
      When the Feed Reader fetches "/posts/index.xml"
      Then it gets a valid RSS 2.0 feed
      And it gets the same posts as the feed at "/index.xml"

    @fixture-site
    Scenario: BR-001 The feed of a tag that no published post uses is removed on purpose and answers as not existing
      When the Feed Reader fetches "/tags/alpha/index.xml"
      Then it gets a valid RSS 2.0 feed
      When the Feed Reader fetches "/tags/concept/index.xml"
      Then the site answers that the address does not exist

    Scenario: The feeds are no pages for the search engines
      When the Search Engine reads the sitemap
      Then the sitemap does not list "index.xml"

  Rule: BR-002 Feed discovery

    Scenario: The general feed points to the available tag subscriptions
      When the Feed Reader fetches "/index.xml"
      Then the feed explains that tags can be followed separately
      And the feed names exactly the feeds of tags with published posts as related feeds

    Scenario: The tag overview offers no feed links
      Given the Reader opens "/tags/"
      Then the page links to no feed other than the feed of the blog in its footer

    Scenario: Every tag of a published post has a tag page with a visible link to its own feed
      Then every tag page of a published post offers a visible link to its own feed

    Scenario: Every page offers a visible RSS link to the feed of the blog in its footer
      Then every page offers a visible RSS link to the feed of the blog in its footer

    Scenario Outline: Every page names the feed of the blog
      Given the Reader opens "<page>"
      When the Feed Reader looks for the feed the page names
      Then it finds the feed "Maarten's Blog" at "https://casteels.dev/index.xml"

      Examples:
        | page        |
        | /           |
        | /posts/     |
        | /tags/      |
        | /over-mij/  |
        | /privacy/   |

    Scenario: A post names the feed of the blog
      Given the Reader opens the newest post
      When the Feed Reader looks for the feed the page names
      Then it finds the feed "Maarten's Blog" at "https://casteels.dev/index.xml"

    Scenario: A3 A tag page names the feed of the blog and the feed of its tag
      Given the Reader opens "/tags/java/"
      When the Feed Reader looks for the feed the page names
      Then it finds the feed "Maarten's Blog" at "https://casteels.dev/index.xml"
      And it finds the feed "Java | Maarten's Blog" at "https://casteels.dev/tags/java/index.xml"

  Rule: BR-003 Posts in the feed

    Scenario: BR-003, UC-007 BR-014: a draft or a post dated in the future stays out of the feed
      When the Feed Reader fetches "/index.xml"
      Then no draft and no post dated in the future is in the feed

    Scenario: Every tag has its own feed with exactly its posts
      When the Feed Reader fetches the feed of every tag of a published post
      Then each is a valid RSS 2.0 feed
      And each lists exactly the published posts with that tag, newest first

    Scenario: A4, BR-001: a tag that no published post has, has no feed
      When the Feed Reader fetches "/tags/onbestaand-onderwerp/index.xml"
      Then the site answers that the address does not exist

  Rule: BR-004 One item per post

    Scenario: Each post shows its title, address, date, tags, author, cover and summary
      When the Feed Reader fetches "/index.xml"
      Then every post in the feed has the title, the date, the tags and the summary of its front matter
      And every post in the feed names "Maarten Casteels" as its author
      And every post in the feed shows its cover

    Scenario: A5, BR-004: a post keeps its identity as long as it keeps its slug
      When the Feed Reader fetches "/index.xml"
      Then the identity of every post in the feed is its permanent canonical address

  Rule: BR-005 Feed description

    Scenario: The feed of the blog describes the blog
      When the Feed Reader fetches "/index.xml"
      Then the feed is called "Maarten's Blog"
      And the feed has the description of the site
      And the feed links to "https://casteels.dev/"
      And the feed is in Dutch
      And the feed names "https://casteels.dev/index.xml" as its own address
      And the feed is dated at the newest post it lists

    Scenario: The feed of a tag describes the tag
      When the Feed Reader fetches "/tags/java/index.xml"
      Then the feed is called "Java | Maarten's Blog"
      And the feed is in Dutch
      And the feed has the description of the tag "java"
      And the feed links to "https://casteels.dev/tags/java/"
      And the feed names "https://casteels.dev/tags/java/index.xml" as its own address
      And the feed is dated at the newest post it lists

  Rule: BR-006 Valid feed

    Scenario: Step 4, BR-006, UC-007 step 5: every address in the feed is an address of the site
      When the Feed Reader fetches "/index.xml"
      Then every address in the feed is an absolute address of the site that answers

  Rule: A2 New post published

    @fixture-site
    Scenario: A2 New post published: the newest published post is on top of the feed
      When the Feed Reader fetches "/index.xml"
      Then it gets a valid RSS 2.0 feed
      And the first post in the feed is the newest published fixture post
      And no fixture draft and no fixture post dated in the future is in the feed

  Rule: Steps 2 to 4 on the generated site

    @built-site
    Scenario: Steps 2 to 4 on the generated site: the footer RSS link leads to the feed
      When the Reader opens "/" in a browser
      And the Reader follows the footer link "RSS"
      And the Feed Reader asks the generated site for the address of that link
      Then the generated site answers with status 200
      And the answer is an RSS 2.0 feed called "Maarten's Blog"
