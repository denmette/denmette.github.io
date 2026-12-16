# The scenarios and rules of docs/use_cases/UC-005-index-the-site.md.
# Checked against the posts under site/content/posts/ and the frozen live site of src/test/resources/live/: no address
# of the Hugo site is lost, and every page keeps its og:title.
@UC-005
Feature: UC-005 Index The Site
  As a Search Engine
  I want to know every page of the site, what it is about and how to preview it
  So that people find the site and see a good preview

  Scenario: Steps 1 and 2: the sitemap lists every page the live site listed, and every published post
    When the Search Engine reads the sitemap
    Then the frozen live sitemap had 31 addresses
    And the sitemap lists exactly the addresses of the live sitemap and every published post
    And every address in the sitemap is served

  Scenario: Steps 1 and 3: every other address and file of the live site is still served
    Then every other address and file of the frozen live site is served
    And the robots rule allows every page
    And the IndexNow key is served at the root of the site

  Scenario: UC-002 BR-005: every page keeps the og:title it had on the live site
    Then every page of the frozen live site keeps its og:title, character for character

  Rule: BR-001, BR-002 and BR-005 Title, description and one address per page

    Scenario Outline: A page has its own title
      Given the Reader opens "<page>"
      Then the page title is "<title>"

      Examples:
        | page          | title                                    |
        | /             | Maarten's Blog \| Software en samenwerking |
        | /tags/        | Onderwerpen \| Maarten's Blog             |
        | /tags/homelab/ | Onderwerp: homelab \| Maarten's Blog     |
        | /posts/page/2/ | Artikels - Pagina 2 \| Maarten's Blog    |
        | /over-mij/    | Over mij \| Maarten's Blog                |

    Scenario: A post has its own title, its description and its own canonical address
      Then every published post has its title as page title
      And every published post has its description, at most 220 characters, as description
      And every published post names its own address as canonical address and in its preview

  Rule: BR-003 and BR-006 Structured description and preview image

    Scenario: The structured description names the site, the author and the post with its cover
      Then every published post describes itself as a blog post with its title, its dates and its cover
      And every published post describes the site, the blog and the author
      And every published post shows its cover in its preview
      And the page about the author shows the portrait of the author in its preview

  Rule: BR-004 Later pages not indexed

    Scenario Outline: A1 Later page of a list
      Given the Reader opens "<page>"
      Then the page asks not to be indexed
      And the preview of the page names "<first>" as its address
      And the sitemap does not list "<page>"

      Examples:
        | page           | first    |
        | /page/2/       | /        |
        | /posts/page/2/ | /posts/  |

    Scenario: The first page of a list may be indexed
      Given the Reader opens "/"
      Then the page may be indexed

  Scenario: A2 Unknown address
    Given the Reader opens "/404.html"
    Then the page asks only not to be indexed
