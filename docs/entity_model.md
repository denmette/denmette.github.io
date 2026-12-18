# Entity Model

The data of casteels.dev. Posts, Pages, Tags and Aliases are files in the repository (the Front Matter of
`site/content/`, and `site/data/tags.yml`); a Consent is kept in the Reader's browser; a Notification is kept by the
deploy workflow. Comments are kept by the Comment Service and are no part of this model.

## Entity Relationship Diagram

```mermaid
erDiagram
    POST ||--|{ POST_TAG : "is about"
    TAG ||--o{ POST_TAG : "labels"
    POST ||--o{ ALIAS : "was served at"
    PAGE
    SITE ||--|{ SITE_PROFILE : "links to"
    SITE ||--o{ AUTHOR_ROLE : "names"
    EARLIER_IMAGE
    CONSENT
    NOTIFICATION
```

### POST

A dated article of the blog, described by the Front Matter of its `index.adoc`.

| Attribute     | Description                                                                 | Data Type | Length/Precision | Validation Rules     |
|---------------|-----------------------------------------------------------------------------|-----------|------------------|----------------------|
| slug          | The part of the address after /posts/                                       | String    | 100              | Primary Key          |
| title         | Title of the Post; the Comment Service finds its comments by it             | String    | 150              | Not Null             |
| description   | Short description for previews and the Search Engine                        | String    | 300              | Not Null             |
| summary       | Summary shown in lists and the Feed                                         | String    | 500              | Not Null             |
| images        | File name of the preview image of the Post, its Cover                       | String    | 50               | Not Null, Values: cover.webp |
| author        | Name of the Author as the Post shows it                                     | String    | 100              | Not Null             |
| date          | Publication date                                                            | Date      | -                | Not Null             |
| lastmod       | Date of the last change a Reader can see                                    | Date      | -                | Not Null             |
| draft         | Whether the Post is a Draft                                                 | Boolean   | 1                | Not Null             |
| aliases       | Earlier addresses of the Post that lead to its address                      | String    | 500              | Optional             |
| cover_image   | File name of the Cover, next to the Post                                    | String    | 50               | Not Null, Values: cover.webp |
| cover_alt     | Text that describes what the Cover shows                                    | String    | 300              | Not Null             |
| cover_caption | Caption under the Cover                                                     | String    | 300              | Optional             |
| layout        | Name of a layout other than the default one                                 | String    | 50               | Optional             |

#### Constraints

- The slug is lower case letters, digits and single hyphens, and starts with a year and a month 01 to 12 (YYYYMM-).
- The slug of a Published Post never changes.
- The lastmod is not before the date.
- The title, description and summary each fit on one line.
- A Post is a Published Post when draft is false and its date is not after today in Brussels.

### TAG

A subject Posts are about, with its title and description in `site/data/tags.yml`.

| Attribute   | Description                                   | Data Type | Length/Precision | Validation Rules |
|-------------|-----------------------------------------------|-----------|------------------|------------------|
| key         | The key in the Front Matter and the address   | String    | 50               | Primary Key      |
| title       | Title of the Tag page                         | String    | 100              | Not Null         |
| description | Description of the Tag page and its Feed      | String    | 300              | Not Null         |

#### Constraints

- The key is lower case letters, digits and single hyphens.

### POST_TAG

That a Post is about a Tag.

| Attribute | Description   | Data Type | Length/Precision | Validation Rules                  |
|-----------|---------------|-----------|------------------|-----------------------------------|
| post_slug | The Post      | String    | 100              | Primary Key, Foreign Key (POST.slug) |
| tag_key   | The Tag       | String    | 50               | Primary Key, Foreign Key (TAG.key)   |

### ALIAS

An earlier address of a Post that moved, which leads to the Post's current address.

| Attribute | Description                                 | Data Type | Length/Precision | Validation Rules                 |
|-----------|---------------------------------------------|-----------|------------------|----------------------------------|
| path      | The earlier address, from the root          | String    | 200              | Primary Key                      |
| post_slug | The Post it leads to                        | String    | 100              | Not Null, Foreign Key (POST.slug) |

#### Constraints

- The path is an address of this site without a file extension.
- The path is no address of another Post or Page.

### PAGE

A Page of the site that is no Post, such as "Over mij", "Privacy" or the search page.

| Attribute   | Description                                        | Data Type | Length/Precision | Validation Rules |
|-------------|----------------------------------------------------|-----------|------------------|------------------|
| path        | The address of the Page, from the root             | String    | 200              | Primary Key      |
| title       | Title of the Page                                  | String    | 150              | Not Null         |
| description | Short description for previews and the Search Engine | String  | 300              | Optional         |
| summary     | Summary used when the Page has no description      | String    | 500              | Optional         |
| layout      | Name of the layout the Page uses                   | String    | 50               | Optional         |

#### Constraints

- The title, description and summary each fit on one line.

### CONSENT

The Reader's choice whether the visit may be measured, kept on the Reader's device.

| Attribute  | Description                                  | Data Type | Length/Precision | Validation Rules      |
|------------|----------------------------------------------|-----------|------------------|-----------------------|
| id         | The one Consent of a Reader's browser        | Long      | 19               | Primary Key, Sequence |
| necessary  | Consent to what the site needs to work       | Boolean   | 1                | Not Null              |
| analytics  | Consent to measuring by the Analytics Provider | Boolean | 1                | Not Null              |
| updated_at | When the Reader made or changed the choice   | DateTime  | -                | Not Null              |

#### Constraints

- necessary is always true.

### NOTIFICATION

When an address was last sent to the Search Engine, kept between Publications for the five-minute rule.

| Attribute    | Description                                  | Data Type | Length/Precision | Validation Rules |
|--------------|----------------------------------------------|-----------|------------------|------------------|
| url          | The absolute address that was sent           | String    | 500              | Primary Key      |
| submitted_at | When it was last sent                        | DateTime  | -                | Not Null         |

### SITE

The settings of the whole site, kept in `site/data/blog.yml`.

| Attribute        | Description                                                    | Data Type | Length/Precision | Validation Rules |
|------------------|----------------------------------------------------------------|-----------|------------------|------------------|
| title            | Name of the site                                               | String    | 100              | Primary Key      |
| description      | Short description of the site                                  | String    | 300              | Not Null         |
| description_long | Long description of the site, for the home page                | String    | 500              | Not Null         |
| keywords         | Keywords of the site, for the home page                        | String    | 500              | Not Null         |
| author           | Name of the Author                                             | String    | 100              | Not Null         |
| portrait         | Address of the Author's portrait, also the preview of a Page   | String    | 200              | Not Null         |

### SITE_PROFILE

A profile of the Author on another site.

| Attribute  | Description                          | Data Type | Length/Precision | Validation Rules                       |
|------------|--------------------------------------|-----------|------------------|----------------------------------------|
| url        | Address of the profile               | String    | 200              | Primary Key                            |
| site_title | The site the profile belongs to      | String    | 100              | Not Null, Foreign Key (SITE.title)     |

### AUTHOR_ROLE

A role the Author has at an organisation, shown on the page about the Author.

| Attribute    | Description                          | Data Type | Length/Precision | Validation Rules                   |
|--------------|--------------------------------------|-----------|------------------|------------------------------------|
| organisation | Name of the organisation             | String    | 100              | Primary Key                        |
| url          | Address of the organisation          | String    | 200              | Optional, Format: URL              |
| role         | The Author's role there              | String    | 100              | Optional                           |
| site_title   | The site that names the role         | String    | 100              | Not Null, Foreign Key (SITE.title) |

### EARLIER_IMAGE

An address of a resized image that the site served before, kept in `src/main/resources/legacy-images.tsv`.

| Attribute | Description                                   | Data Type | Length/Precision | Validation Rules        |
|-----------|-----------------------------------------------|-----------|------------------|-------------------------|
| path      | The earlier address of the image, from the root | String  | 300              | Primary Key             |
| width     | Width in pixels the image had at that address | Integer   | 10               | Not Null, Min: 1, Max: 10000 |
