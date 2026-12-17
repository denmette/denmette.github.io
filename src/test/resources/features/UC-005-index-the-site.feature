# The scenarios and rules of docs/use_cases/UC-005-index-the-site.md.
# Checked against the posts under site/content/posts/ and the frozen live site of src/test/resources/live/: no address
# of the Hugo site is lost, and every page keeps its og:title. @built-site runs on the generated site of target/roq/,
# served as CloudFront serves it.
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

  Scenario: Step 4: every page in the sitemap and every published post may be indexed
    Then every address in the sitemap may be indexed
    And every published post may be indexed

  @built-site
  Scenario: Steps 1 to 4 on the generated site, as the hosting serves it
    When the Search Engine asks the generated site for "/robots.txt"
    Then the answer allows every page
    When the Search Engine asks the generated site for "/sitemap.xml"
    Then the generated site answers every address the sitemap lists with status 200
    And every published post the generated site serves offers its title, its own canonical address, may be indexed and shows its cover in its preview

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
        | /page/2/      | Start - Pagina 2 \| Maarten's Blog        |
        | /tags/java/page/2/ | Onderwerp: java - Pagina 2 \| Maarten's Blog |
        | /over-mij/    | Over mij \| Maarten's Blog                |
        | /privacy/     | Privacy & cookies \| Maarten's Blog       |

    @fixture-site
    Scenario: A later page of any other list is named after the list's own title
      Given the Reader opens "/lijst/page/2/"
      Then the page title is "Lijst - Pagina 2 | Maarten's Blog"

    Scenario: A post has its own title, its description and its own canonical address
      Then every published post has its title as page title
      And every published post has its description, at most 220 characters, as description
      And every published post names its own address as canonical address and in its preview

    Scenario Outline: BR-002: the description of the page, else the description of the site, the long one on the home page
      Given the Reader opens "<page>"
      Then the description of the page is "<description>"

      Examples:
        | page      | description                                                                                          |
        | /privacy/ | Hoe deze site cookies en privacy behandelt.                                                          |
        | /         | Persoonlijke Nederlandstalige blog van Maarten Casteels, met verhalen, reflecties en praktische stukken over software, samenwerking, home automation en tools die onderweg blijven hangen. |
        | /posts/   | Persoonlijke Nederlandstalige blog over software, samenwerking en dingen die het opschrijven waard zijn. |
        | /404.html | Persoonlijke Nederlandstalige blog over software, samenwerking en dingen die het opschrijven waard zijn. |

    @fixture-site
    Scenario: BR-002: a page without a description of its own shows its summary
      Given the Reader opens "/met-samenvatting/"
      Then the description of the page is "Een pagina met een samenvatting en zonder eigen beschrijving."
      And the preview for social media shows the description of the page

    Scenario: BR-002 and BR-005: every page has a short description and names its own address as canonical address
      Then every address in the sitemap, every later page of a list, the search page and the page for an unknown address have a description of at most 220 characters
      And every address in the sitemap, every later page of a list, the search page and the page for an unknown address show that description in their preview for social media
      And every address in the sitemap, every later page of a list, the search page and the page for an unknown address name their own address as canonical address

  Rule: BR-003 and BR-006 Structured description and preview image

    Scenario: The structured description names the site, the author and the post with its cover
      Then every published post describes itself as a blog post with its title, its dates and its cover
      And every published post describes the site, the blog and the author
      And every address in the sitemap, every later page of a list, the search page and the page for an unknown address describe the site, the blog and the author with the profiles the page about the author links
      And every published post states its tags and the number of words it shows
      And the pages "/", "/page/2/", "/posts/", "/posts/page/2/", "/tags/java/", "/tags/java/page/2/" and "/tags/homelab/" each name the posts they show
      And every published post shows its cover in its preview
      And the page about the author shows the portrait of the author in its preview

  Rule: BR-004 Pages not indexed

    Scenario Outline: A1 Later page of a list
      Given the Reader opens "<page>"
      Then the page asks not to be indexed
      And the preview of the page names "<first>" as its address
      And the sitemap does not list "<page>"

      Examples:
        | page           | first    |
        | /page/2/       | /        |
        | /posts/page/2/ | /posts/  |
        | /tags/java/page/2/ | /tags/java/ |

    Scenario: The search page is not indexed
      Given the Reader opens "/zoeken/"
      Then the page asks not to be indexed
      And the sitemap does not list "/zoeken/"

    Scenario: The first page of a list may be indexed
      Given the Reader opens "/"
      Then the page may be indexed

  Rule: A2, BR-008 Unknown address

    Scenario: A2, BR-008: the page for an unknown address says so, links the home page and the tag overview, and asks not to be indexed
      Given the Reader opens "/404.html"
      Then the page says that the address does not exist
      And the main content links the home page and the tag overview
      And the page asks only not to be indexed

    @built-site
    Scenario Outline: A2, BR-008: every address without a page is answered as not existing, with the same page: <address>
      When the Search Engine asks the generated site for "<address>"
      Then the answer is the page for an unknown address, with status 404
      And the answer asks only not to be indexed

      Examples:
        | address                      |
        | /bestaat-niet/               |
        | /posts/bestaat-niet/         |
        | /tags/bestaat-niet/          |
        | /tags/bestaat-niet/index.xml |
        | /page/999/                   |
        | /bestaat-niet.html           |

  Rule: BR-007 Keywords

    Scenario: A post offers its tags as keywords, the home page the keywords of the site, other pages none
      Then every published post offers its tags as keywords
      And the page "/" offers the keywords "Maarten Casteels,home automation,domotica,java,agile,software engineering"
      And the pages "/posts/", "/tags/", "/tags/java/", "/over-mij/", "/privacy/", "/zoeken/" and "/404.html" offer no keywords
