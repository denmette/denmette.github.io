---
name: jsonld-review
description: Generate, review or update JSON-LD structured data for websites, checking entity identity, factual support, Schema.org relationships and the intended consumer's requirements.
---

# JSON-LD generation and review

Establish whether the user wants a review, proposed markup or implemented changes. Inspect the rendered page and existing structured data. In an application repository, also inspect its renderer, inputs, tests and documented identifier conventions before changing output.

Keep three questions separate: is the data valid JSON-LD/Schema.org, is it supported by the content, and does it satisfy the requested consumer's current eligibility rules? A valid graph is not a promise of a search feature or ranking gain. A Google Rich Results Test omission is not proof of invalid Schema.org.

## Modelling decisions

- Separate the page, website and described subject. Select types from evidence. A personal site does not automatically need an Organization, and every page does not need the same base graph.
- Preserve established identifiers. Reuse an identifier for the same entity; do not rename IDs during unrelated cleanup. Canonical identity URLs should exclude tracking parameters without discarding meaningful query parameters.
- Treat `sameAs` as identity, not association. Use author, publisher, membership and part-of relationships for their actual meanings.
- Express a clear principal subject without imposing exactly one type value. Multiple compatible types and multiple consistent JSON-LD blocks can be valid.
- External references need not be redefined locally. A relationship does not require a reciprocal statement on another website to be valid. Do not promise that crawlers will merge it successfully.
- Use an intermediate Role only when qualification matters. Link the actual participant through the same relationship property, following Schema.org's Role examples; a role name alone does not identify its holder.
- Use publication and modification dates from authoritative content or project conventions. Build time is not a modification date. Include images, affiliations, ratings, prices and other claims only when substantiated.

## Consumer-specific checks

For feature eligibility or recommendations, consult current primary documentation. Do not convert a project's preferred fields into universal Schema.org requirements. For example, Google's Article guidance distinguishes recommended properties; other feature types have their own rules.

Do not prescribe Product, FAQ, Event, Podcast or review markup solely because the type exists. Check the actual content, the type's property definitions and the consumer being targeted. Google retired its sitelinks search box; a SearchAction is not a promise of that feature.

Useful primary sources:
- [Schema.org vocabulary](https://schema.org/docs/schemas.html)
- [Role patterns and examples](https://schema.org/Role)
- [JSON-LD 1.1](https://www.w3.org/TR/json-ld11/)
- [Google structured-data policies](https://developers.google.com/search/docs/appearance/structured-data/sd-policies)
- [Google Article guidance](https://developers.google.com/search/docs/appearance/structured-data/article)
- [Sitelinks search box retirement](https://developers.google.com/search/blog/2024/10/sitelinks-search-box)

## Verify and report

Parse the rendered JSON-LD, inspect entity references and compare claims against the page. Distinguish syntax failures, relationship errors, unsupported facts, consumer eligibility and optional improvements. When embedding JSON in HTML, prevent premature script termination without HTML-encoding the JSON itself.

Use [Schema.org Validator](https://validator.schema.org/) for vocabulary checks and [Google Rich Results Test](https://search.google.com/test/rich-results) for relevant Google features. Never claim these tools were run if they were not. If rendered pages or validation services are unavailable, state that limitation and work from verified inputs.

For implementation, use the host project's existing validation and build commands. Review representative output and preserve unrelated URLs, IDs and behaviour. For review-only requests, findings and proposed corrections are sufficient; do not manufacture a replacement graph or alter the application just to return a snippet.
