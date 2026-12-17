# The scenarios and rules of docs/use_cases/UC-002-read-post.md.
# Every scenario checks every published post under site/content/posts/, against its front matter and text.
# @fixture-site runs on the small test site of src/test/fixture-site/, @one-post-site on a site with one post
# (src/test/one-post-site/); @built-site in a browser on target/roq/.
@UC-002
Feature: UC-002 Read Post
  As a Reader
  I want to read a post with everything around it
  So that I can read it, continue with another post or comment on it

  Rule: BR-001 and BR-002 Reading time and last change date

    Scenario: Step 2, A3: every post shows its title, its dates and a reading time from the words shown
      Then every published post shows its title and its publication date in Dutch
      And every published post shows its last change date only when it is more than a day after its publication date
      And every published post shows the number of words of its text, and a reading time of those words divided by 213, rounded up

    @fixture-site
    Scenario: A post changed more than a day later shows both dates
      Given the Reader opens the fixture post "2026-01-07-bijgewerkt"
      Then the post shows that it was published on its date and updated on its last change date

    Scenario: Step 2: a post whose front matter has a cover caption shows it with the cover, one without shows none
      Then every published post shows its cover caption when its front matter has one, and none otherwise

  Rule: BR-003 and BR-004 Related posts, the newer and the older post

    Scenario: Step 5: every post shows its related posts and its neighbours
      Then every published post shows up to two other posts that share the most tags, the newest first among equals
      And every published post links the newer post, except the newest
      And every published post links the older post, except the oldest

    @one-post-site
    Scenario: A1 Nothing to continue with: the only post of a site shows no section to continue reading
      Given the Reader opens "/posts/202601-alleen/"
      Then the post shows its text "De enige post van deze site."
      And the post shows no related post, no newer and no older post

  Rule: Step 3 Notes and figures in the text

    Scenario: Step 3: every note and every figure caption written in a post is shown in its text
      Then every note title written in a published post is shown in the text of that post
      And every figure caption written in a published post is shown in the text of that post

  Rule: BR-005 Comments follow the title

    Scenario: Every post keeps the og:title it had on the Hugo site, by which utterances finds its comments
      Then every post that was live keeps the og:title it had on the live site, character for character
      And every published post asks utterances for its comments by its og:title

    @built-site
    Scenario: A2 Comment Service unavailable: the post is shown without comments and without an error
      When the Reader opens the newest post in a browser while the Comment Service does not answer
      Then the browser shows the title and the text of that post
      And the browser shows no comment frame
      And the page reported no error

    @built-site
    Scenario: Step 6: utterances loads within the security policy and finds every post by its live og:title
      Then every post that was live asks utterances for its comments by the og:title it had on the live site

  Rule: BR-006 Links to other sites

    Scenario: Step 4: the tags link to their page, share links carry the address, other sites open in a new tab
      Then every published post links each of its tags to the page of that tag
      And every published post offers to share its address on LinkedIn, X and Bluesky
      And every link in the text of a post to another site opens in a new tab and is marked as such

  Rule: BR-007 Typographic punctuation

    Scenario: Quotes in the text are typographic, code keeps what was written
      Then the quote "Agile is not a set of ceremonies." in the text of its post is shown with typographic quotes
      And the code "state_not: \"on\"" in the text of its post keeps its straight quotes

  Rule: BR-008 and BR-010 Image widths and descriptions

    Scenario: Every image of a post has a description and its size, and every width it names is served
      Then every image of every published post has a description
      And every image of every published post states its width and height
      And every width an image offers is served: 320, 480, 768, 1024 and 1280 pixels as far as the original is wider, then the original
      And every published post serves its cover as WebP

    @fixture-site
    Scenario: BR-010 An image in the text without a description takes the title of the post
      Given the Reader opens the fixture post "2025-12-31-met-afbeelding"
      Then the image "cover.webp" in the text has the description "Met afbeelding"

    @fixture-site
    Scenario: BR-010 A decorative image, with an empty description, is hidden from screen readers
      Given the Reader opens the fixture post "2026-01-05-vijf"
      Then the cover of the post is hidden from screen readers

  Rule: BR-009 Earlier image addresses

    Scenario: Every image address of the Hugo site is still served, in the width it had
      Then every image address of the Hugo site is still served, in the width it had
