# ADR-0005: Slug URLs for Project and Service Pages

**Date**: 2026-12 (#83)  
**Status**: Accepted

## Context

Projects had no page of their own, and a service lived at `/services/service/?serviceId=<uuid>`. Neither gives
a search engine a readable, stable URL per case study or service, so none of them could rank on its own (#83).
The backend now gives every Project, Service and Tag a **Canonical Slug** that never changes and reads them by
slug or id (Backend #66, its ADR-0003). It also lists `/projects/{slug}` and `/services/{slug}` in its sitemaps
and renders Crawler Pages for those paths (Backend #67), which nginx serves to crawlers, because the Kobweb
export cannot prerender dynamic routes. The frontend has to serve the same URLs to people.

## Decision

- **URL model.** The Project Page is `/projects/{slug}` and the Service Page `/services/{slug}`
  (`@Page("/projects/{slug}")`, `@Page("/services/{slug}")`). The projects list filters by tag slug:
  `/projects?tags=android,kotlin`. On the services list, each service's section anchor is its slug
  (`/services#mobile-development`). `Navigation.kt` builds every one of these; nothing else writes them.
- **Slug-First Link Emission.** Every link the site writes uses the Canonical Slug: service cards, the home
  page's portfolio section, the projects list, tag chips and the sub-service buttons. Where an older backend sends
  no `slug`, the domain mappers fall back to the id, which the backend reads too.
- **Legacy ID URLs keep working** and are replaced client-side (`UpdateHistoryMode.REPLACE`) by the slug URL:
  - `/services/service/?serviceId=<id>` is a redirect-only page to `/services/<id>`;
  - `/projects/?projectId=<id>` goes to `/projects/<id>`;
  - the Project and Service Pages load an id like a slug (the backend accepts both) and then swap the URL for
    the slug, the same way KlantenStop's company page does;
  - `/projects/?tag1=<id>&tag2=<id>` is resolved against the loaded tags and replaced by `?tags=<slugs>`
    (`ProjectTagFilter`).
- **Per-page SEO** through `PageSeoConfig` (#55): the canonical is the slug URL, `og:image` the banner,
  `og:type` `article`, and the page adds `CreativeWork` (project) or `Service` JSON-LD plus a `BreadcrumbList`,
  matching the backend's Crawler Pages. A visible breadcrumb trail sits in the banner. Loading, failed and unknown
  pages are `noindex`; an unknown slug (a `404`, `RepoErrorKind.NOT_FOUND`) shows the 404 content.

## Considered Options

- **Keep query parameters** (`/projects/?project=pokedex`): rejected, the sitemaps and Crawler Pages already
  advertise path URLs, and a path segment reads better in search results.
- **Server-side 301s for the Legacy ID URLs in nginx**: rejected for now. nginx cannot map an id to a slug
  without asking the backend, and these links are few and old; a client-side replace keeps them working, and
  their canonical tag already points at the slug URL.
- **Repeated `?tag=` parameters for the tag filter**: rejected, Kobweb's `route.params` is a map and keeps one
  value per key.

## Consequences

- The static route `/services/service` wins over `/services/{slug}`, so a service whose slug is `service` could
  not be opened. The backend only reserves `overview` today; reserving `service` there too is a one-line follow-up
  if it ever matters.
- Dynamic pages are not in the export: in a browser the Kobweb server serves the site shell and the client router
  renders the page, crawlers get the backend's Crawler Page. A change to what a Project or Service Page shows
  may need the same change in the backend's Crawler Pages.
- The Legacy ID URL support can be dropped once nothing links to the old URLs any more; the backend's id reads
  stay for the admin.
