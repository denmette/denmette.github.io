# The scenarios and rules of docs/use_cases/UC-011-view-a-larger-image.md.
# @fixture-site runs on the small test site of src/test/fixture-site/. With @browser too, it runs in a browser under the
# security policy of the live site (BR-004, NFR-003), next to the @built-site scenarios (FixtureSiteBrowserTest).
@UC-011
Feature: UC-011 View A Larger Image
  As a Reader
  I want to see an image of a post larger, without leaving the post
  So that I can read its details and continue reading where I was

  Rule: BR-001 to BR-003 A link to an image of the post opens it in the pop-over

    Scenario: Every link to a larger image in a published post leads to that image, with its size and a description
      Then every link in a published post to an image of that post is marked to open in the pop-over
      And every image such a link leads to is served, with the width and height the link states, and has a description

    @fixture-site
    Scenario: A link with a title describes the image by its title, a link without one by its text
      Given the Reader opens the fixture post "2025-12-31-met-afbeelding"
      Then the links to a larger image are:
        | text                           | image        | description                                | width | height |
        | Bekijk het volledige vlak.     | volledig.png | Het volledige groene vlak, hoger dan breed | 1200  | 1530   |
        | Het volledige vlak in AsciiDoc | volledig.png | Het volledige vlak in AsciiDoc             | 1200  | 1530   |
      And the page loads the script of the pop-over

    @fixture-site
    Scenario: A link to a page and a link to a file that is not an image stay ordinary links
      Given the Reader opens the fixture post "2025-12-31-met-afbeelding"
      Then the link "Het onderwerp beta" is an ordinary link without the pop-over
      And the link "De bijlage" is an ordinary link without the pop-over

  Rule: A3 An image outside the post stays an ordinary link

    @fixture-site
    Scenario: A3: a link to an image of the site or of another post opens no pop-over, one on another site opens in a new tab
      Given the Reader opens the fixture post "2025-12-31-met-afbeelding"
      Then the link "Een afbeelding van de site" is an ordinary link without the pop-over
      And the link "De cover van een andere post" is an ordinary link without the pop-over
      And the link "Een beeld op een andere site" is an ordinary link that opens in a new tab

  Rule: BR-002 and BR-004 The pop-over in a browser

    @fixture-site @browser
    Scenario: Steps 1 to 3: a click opens the whole image in a modal pop-over, within the security policy (BR-004, NFR-003)
      Given the Reader opens the fixture post "2025-12-31-met-afbeelding" in a browser
      When the Reader clicks the link "Bekijk het volledige vlak."
      Then the pop-over is open and announced as "Het volledige groene vlak, hoger dan breed"
      And it shows "volledig.png" from its top, at its own width, described as "Het volledige groene vlak, hoger dan breed"
      And the focus is on the close button of the pop-over
      And the close button is at least 44 by 44 pixels and says what it does
      And the browser reports no violation of the security policy

    @fixture-site @browser
    Scenario: Steps 3 to 6: with the keyboard the focus stays in the pop-over and returns to the link
      Given the Reader opens the fixture post "2025-12-31-met-afbeelding" in a browser
      When the Reader moves the focus to the link "Het volledige vlak in AsciiDoc"
      And the Reader presses "Enter"
      Then the pop-over is open and announced as "Het volledige vlak in AsciiDoc"
      And the focus is on the close button of the pop-over, which shows where the focus is
      And the next 3 presses of Tab never reach the post behind the pop-over
      When the Reader presses "End"
      Then the bottom of the image is in view, with the close button
      When the Reader presses "Escape"
      Then the pop-over is closed
      And the focus is on the link "Het volledige vlak in AsciiDoc"

    @fixture-site @browser
    Scenario: Step 5: the close button and a click next to the image close the pop-over
      Given the Reader opens the fixture post "2025-12-31-met-afbeelding" in a browser
      When the Reader clicks the link "Bekijk het volledige vlak."
      And the Reader clicks the close button of the pop-over
      Then the pop-over is closed
      And the focus is on the link "Bekijk het volledige vlak."
      When the Reader clicks the link "Bekijk het volledige vlak."
      And the Reader clicks next to the image
      Then the pop-over is closed

    @fixture-site @browser
    Scenario: BR-004: the post behind the open pop-over does not scroll
      Given the Reader opens the fixture post "2025-12-31-met-afbeelding" in a browser
      When the Reader clicks the link "Bekijk het volledige vlak."
      And the Reader scrolls down with the mouse wheel
      Then the post behind the pop-over has kept its place

    @fixture-site @browser
    Scenario: A1: with Ctrl or Cmd the image opens in a new tab, without the pop-over
      Given the Reader opens the fixture post "2025-12-31-met-afbeelding" in a browser
      When the Reader clicks the link "Bekijk het volledige vlak." with Ctrl or Cmd
      Then the image "volledig.png" opens in a new tab
      And the pop-over is closed

  Rule: A2 Without JavaScript

    @fixture-site @browser
    Scenario: A2: without JavaScript the link shows the image itself
      Given the Reader's browser runs no JavaScript
      And the Reader opens the fixture post "2025-12-31-met-afbeelding" in a browser
      When the Reader clicks the link "Bekijk het volledige vlak."
      Then the browser shows the image "volledig.png"
