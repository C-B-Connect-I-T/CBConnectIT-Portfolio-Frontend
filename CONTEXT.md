# Portfolio Domain

This context defines the portfolio entities managed through the site and backoffice.

## Language

**Job Position**:
The canonical role title attached to a person-facing entity (for example in experiences or testimonials).
_Avoid_: Function, role name, title

**Experience**:
A timeline entry that combines period, company, job position, narrative text, and related tags.
_Avoid_: Work note, role text, timeline row

**Testimonial**:
A personal recommendation entry that includes full name, job position, an optional company, an optional avatar image (a Media File with Alt Text), and review text.
_Avoid_: Quote, review card, endorsement block

**Service**:
A portfolio offering that combines core copy, a required image, an optional banner image that an admin can explicitly remove, and optional hierarchy/tag metadata.
_Avoid_: Capability, package, offering card

**Project**:
A portfolio case study that combines core copy, a required image, a required banner image, and optional tag/link associations.
_Avoid_: Case, work item, portfolio entry

**Project Link**:
A URL association attached to a Project, represented as a plain URL entry in admin input.
_Avoid_: Social handle, CTA button, rich link object

**Project Tag Set**:
The set of tags associated with a Project; it is non-empty in admin-managed data.
_Avoid_: Optional categories, untagged project state

**Project Media Pair**:
The required pair of media assets for a Project: one image and one banner image. Updates may replace either or both, but cannot leave the Project missing one.
_Avoid_: Removable banner, single-media project, optional second image

**Parent Service / Sub-service**:
A hierarchical relation where a Sub-service references exactly one Parent Service, and a Parent Service can group multiple Sub-services.
_Avoid_: Category, child category, service group

**Top-level Service**:
A Service that has no Parent Service and is therefore eligible to act as a Parent Service in admin selection.
_Avoid_: Root node, primary category, standalone bucket

**Service Hierarchy Depth**:
The current portfolio service hierarchy is constrained to one level: Top-level Service → Sub-service.
_Avoid_: Arbitrary nesting, deep tree, multilevel taxonomy

**Media File**:
An uploaded image owned by an entity (a Service or Project image or banner, a Testimonial avatar), served by the backend with a URL and its Alt Text. Admin forms upload Media Files as multipart parts next to the JSON payload.
_Avoid_: image URL, picture, attachment

**Alt Text**:
The human-readable description of a Media File for accessibility; admin forms ask for it next to every upload.
_Avoid_: caption, image title

**Heading Level**:
The HTML tag (`h1`–`h6`) a heading renders as, fixing its place in the page outline for screen readers and search engines. Chosen from how deeply the content is nested on the page (one `h1` per page, no skipped levels), never from the wanted size (ADR-0004).
_Avoid_: Heading size, title size

**Typography Token**:
A Material 3 type-scale style (`Typography.HeadlineLarge`, `Typography.TitleMedium`, ...) fixing font size, line-height and weight, independent of any Heading Level. Passed to an `HxHeading`'s `typography` parameter.
_Avoid_: Title style, font preset

**Canonical Slug**:
The stable, human-readable identifier of a Project, Service or Tag in public URLs (its `slug`). The backend generates it once from the title and never changes it, not even on a rename (Backend ADR-0003); the frontend builds the URLs from it (ADR-0005).
_Avoid_: permalink, URL key, pretty id

**Project Page / Service Page**:
The public page of one Project (`/projects/{slug}`) or one top-level Service (`/services/{slug}`), addressed by its Canonical Slug. Crawlers get the backend's Crawler Page for the same URL.
_Avoid_: detail screen, project dialog, service detail route

**Slug-First Link Emission**:
The rule that every link the site writes to a Project, Service or tag filter uses the Canonical Slug, even though ids are still read.
_Avoid_: mixed link generation, id links

**Legacy ID URL**:
An old public URL that names a Project, Service or Tag by id (`/projects/?projectId=`, `/services/service/?serviceId=`, `/projects/?tag1=<id>`). It still opens the right page, which then replaces the URL with its slug form.
_Avoid_: old slug link, deprecated route

