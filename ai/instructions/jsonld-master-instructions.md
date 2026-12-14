# JSON-LD generation and review instructions

Use this as a reusable prompt for creating, reviewing or updating JSON-LD. It describes modelling and validation decisions, not a fixed graph to paste onto every website.

Reviewed: 2026-12-14. Recheck consumer-specific requirements when using these instructions.

## Establish the task and evidence

Determine whether the request is to review, propose markup, or implement a change. For an existing application, inspect its renderer, data sources and tests before replacing its output. Return a review when a review was requested; a new snippet is not always necessary.

Use the rendered page, its canonical URL, relevant site-wide information and any existing structured data. Distinguish facts verified from content or supplied records from assumptions. Ask for missing information only when it affects the requested result; otherwise omit unsupported claims and explain omissions.

Describe what users can actually find on the page. A relevant author profile or site-wide publisher record may substantiate a shared entity, but do not use that as permission to add unrelated affiliations, products or ratings.

## Keep three kinds of correctness separate

1. **JSON-LD and Schema.org:** syntax, vocabulary, relationships and identity.
2. **The intended consumer:** supported features, eligibility conditions and any required or recommended properties.
3. **The application's contract:** established identifiers, canonical URLs, generator behaviour and tested conventions.

These are related, not interchangeable. Schema.org does not impose one universal set of mandatory Article properties. Google currently lists recommended Article properties without required properties. Other features or consumers can have different requirements. Use their current documentation rather than treating the lists below as a standard.

Valid markup does not guarantee a rich result, ranking improvement or successful merging of entities by a search engine. A consumer ignoring a type does not by itself make that type invalid.

## Model the actual entities

Separate the page (`WebPage` or an appropriate subtype), the website (`WebSite`), and the subject or creative work described on that page.

Choose entities based on evidence:

- A personal publisher may be a `Person`; do not invent an `Organization` merely to complete a template.
- Use `BlogPosting` for a blog article, `CollectionPage` for a listing, and other types when they describe the content accurately.
- A podcast series, season and episode are different entities. Include seasons only when they have meaning in the source material.
- Products, offers, events, FAQs and reviews belong only on pages that substantiate those claims. Check their current consumer-specific eligibility before suggesting a search feature.

There is no mandatory `Organization + WebSite + WebPage` graph. An `@graph` is useful for related entities, but is not a requirement. Multiple existing blocks can contribute consistent information about the same entity.

Identify the main subject clearly. This does not require exactly one `@type` value: multiple compatible types are valid when they describe the same entity.

## Preserve identity and link intentionally

Preserve established `@id` values during maintenance. Do not silently rename an entity because a different fragment looks neater. A change to an externally referenced identifier is a migration decision.

Use stable absolute identifiers based on authoritative URLs. The same entity should reuse the same identifier across pages; different entities must not accidentally share one. Remove tracking parameters from identity URLs, while preserving meaningful query parameters that are part of the actual canonical identity.

Use `isPartOf`, `publisher`, `author`, `mainEntity` and `mainEntityOfPage` according to the relationship being expressed. `mainEntity` links a page to its principal subject; `mainEntityOfPage` expresses the opposite direction. Both may be present if consistent; neither replaces the other on every kind of entity.

External identifiers do not have to be defined again in the local graph. A relationship may be stated on one website without a reciprocal statement elsewhere. Reciprocal information can provide corroboration, but is not a JSON-LD validity requirement and does not guarantee consumer reconciliation.

`sameAs` identifies the same entity. It is not a list of related projects, employers, memberships or websites on which someone appeared.

## Qualify relationships when the role matters

Use a direct relationship when that is sufficient. Introduce `Role`, `OrganizationRole` or another suitable subtype only when it adds information such as a role name or a time interval.

An intermediate role must identify its participant, not just carry a disconnected `roleName`. Follow the relevant Schema.org Role pattern: the relationship property connects the source to the role and is repeated from the role to the participant.

For example, the following fictional membership qualifies who holds the role:

```json
{
  "@context": "https://schema.org",
  "@type": "Organization",
  "@id": "https://example.org/#group",
  "name": "Example Group",
  "member": {
    "@type": "OrganizationRole",
    "roleName": "Co-host",
    "member": { "@id": "https://example.net/#person" }
  }
}
```

This example demonstrates a relationship pattern, not facts or identifiers to copy into a real site.

## Select properties from verified information

For an article, consider its title, author, publication date, modification date, representative image, description, language and page relationship. Include what is supported and useful; distinguish a project convention from a consumer requirement.

For other types, inspect the relevant Schema.org definitions and the documentation of the requested consumer. Do not apply a generic Product, Event or FAQ checklist without checking the actual page and feature.

Keep titles, descriptions, URLs and author identity consistent with the rendered page. Use real modification dates, not the current build time. Do not infer publication times or time zones without an authoritative convention or source.

Images must represent the described content and have usable URLs. Image dimensions, prices, currencies, availability, ratings and counts must come from evidence, not plausible defaults.

As a concrete example of changing consumer support: Google retired the sitelinks search box in November 2024. Existing `SearchAction` markup can remain valid Schema.org; do not promise that Google will display a search box because it is present.

## Validate the delivered output

- Parse every relevant rendered `application/ld+json` block as JSON; checking source templates alone is insufficient.
- Check Schema.org types, properties and relationship patterns, including conflicts between blocks or entities sharing an identifier.
- Compare claims with visible content and authoritative site data. A syntactic validator cannot establish their truth.
- Where Google search features are part of the task, use the relevant documentation and Rich Results Test. It is not a universal Schema.org validator.
- When implementing a change, run the application's existing checks and inspect representative generated pages: an article, a listing and an ordinary page where applicable.

Use strict JSON without comments, trailing commas or undefined values. When embedding it in HTML, preserve valid JSON and ensure text cannot terminate the script element. Do not HTML-encode the whole JSON payload into unusable markup.

Do not claim that a validator, live fetch or search-engine result was checked unless it was actually checked. State limitations, including unavailable rendered pages or consumer validation.

## Deliver what the request needs

For a review, report concrete findings with their evidence and impact. Separate invalid markup, unsupported claims, consumer eligibility and optional modelling improvements.

For generation or implementation, provide the relevant complete markup or source change, explain material modelling choices, and report checks and unresolved assumptions. Avoid adding a second competing graph or rewriting established identifiers unnecessarily.

## Authoritative references

- Schema.org vocabulary: https://schema.org/docs/schemas.html
- Qualified relationship examples: https://schema.org/Role
- JSON-LD specification: https://www.w3.org/TR/json-ld11/
- Google's general structured-data policies: https://developers.google.com/search/docs/appearance/structured-data/sd-policies
- Google's Article guidance: https://developers.google.com/search/docs/appearance/structured-data/article
- Retirement of Google's sitelinks search box: https://developers.google.com/search/blog/2024/10/sitelinks-search-box
- Schema.org validator: https://validator.schema.org/
- Google Rich Results Test: https://search.google.com/test/rich-results
