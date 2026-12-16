# The scenarios and rules of docs/use_cases/UC-009-write-content-in-asciidoc.md.
# @fixture-site runs on the small test site of src/test/fixture-site/, which has an AsciiDoc post with a collapsible,
# annotated example.
@UC-009
Feature: UC-009 Write Content In AsciiDoc
  As the Author
  I want to write every post and page in AsciiDoc
  So that I write in one format, with notes, examples and numbered explanations

  Rule: BR-001 One authoring format

    Scenario: AsciiDoc content passes, while HTML templates and repository Markdown remain allowed
      Given a site with one valid post
      And the site has the template "content/dynamic.html" and the repository documentation "README.md"
      When the front matter is checked
      Then the check passes
      And the check reports "0 error(s)"

    Scenario: A1 Markdown content is rejected, including nested draft content
      Given a site with one valid post
      And the site has the Markdown page "content/nested/draft/index.md"
      When the front matter is checked
      Then the check stops the publication
      And the check reports "content/nested/draft/index.md"
      And the check reports "website text must use AsciiDoc (.adoc)"

    Scenario: A1 A post without index.adoc is rejected
      Given a site with one valid post
      And the post has no index.adoc
      When the front matter is checked
      Then the check stops the publication with the error "a post bundle must contain index.adoc"

  Rule: BR-002 Published identity stays

    Scenario: Explicit section addresses of a post survive the AsciiDoc rendering
      Then every section address a published post names explicitly is an anchor on its page

    @fixture-site
    Scenario: An AsciiDoc post keeps its address and its metadata
      Given the Reader opens the fixture post "2026-01-07-bijgewerkt"
      Then the post names its own address as canonical address
      And the post describes itself as a blog post

  Rule: BR-003, BR-004 and BR-005 Readable content, optional disclosure and numbered explanations

    @fixture-site
    Scenario: A collapsible example with annotated code is rendered, and code stays literal
      Given the Reader opens the fixture post "2026-01-07-bijgewerkt"
      Then the post has a closed example titled "Bekijk het JSON-LD-voorbeeld"
      And the code of the example is in a block the keyboard can reach
      And the example has the numbered explanations "(1)" and "(2)" below its code
      And the explanations read "De gedeelde woordenschat." and "Dit beschrijft een persoon."
      And the numbers are not part of the JSON of the example
      And no AsciiDoc markup is left in the page
      And the script in the last code block is shown as code and never run

  Rule: BR-006 Existing publication rules still apply

    Scenario: An AsciiDoc post gets every required-field check
      Given a site with one valid post
      And the post has no author
      When the front matter is checked
      Then the check stops the publication with the error "author"

    Scenario: A changed AsciiDoc post is told to the Search Engine at the address of its slug
      Given a repository with one commit of the post "site/content/posts/2026-01-02-artikel/index.adoc" with the slug "202601-artikel"
      And a new commit changes the text of the AsciiDoc post
      When the Search Engine is told what changed since the previous commit
      Then the check passes
      And the Search Engine is told "https://casteels.dev/posts/202601-artikel/"
