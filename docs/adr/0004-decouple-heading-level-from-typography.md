# ADR-0004: Heading level decoupled from typography

**Date**: 2026-12 (ported from KlantenStop's ADR-0005)  
**Status**: Accepted

## Context

Page and section titles were `SpanText`s with an ad-hoc font size, or the `TitleLarge` / `TitleMedium` components,
which also render a `<span>`. Only a few raw `H1`/`H2`/`H3` tags existed, styled by the browser defaults. The
document outline was therefore missing or wrong: the home page had no headings at all, and the dashboard jumped
from `h1` to `h3`. Screen readers navigate by headings and search engines read them as the page structure (#82),
and the SEO work in #55 needs one real `h1` per page.

The usual trap is picking a heading tag for how big it looks. KlantenStop hit it and fixed it in its ADR-0005;
this ports that fix.

## Decision

- `core/styles/Typography.kt` holds the 15 Material 3 type-scale tokens (`Display`, `Headline`, `Title`, `Body`,
  `Label` × `Large`, `Medium`, `Small`) as plain `CssStyle` values with the official M3 sizes, line-heights and
  weights. `Display` and `Headline` grow at the `MD` and `LG` breakpoints (best-guess values; the M3 spec has
  no breakpoints); the others stay fixed.
- `core/components/SemanticHeadings.kt` has `H1Heading` ... `H6Heading`. Each renders the real `<hN>` tag with
  its margins reset, and takes an optional `typography` token (defaults `H1`→`HeadlineLarge`,
  `H2`→`HeadlineMedium`, `H3`→`HeadlineSmall`, `H4`→`TitleLarge`, `H5`→`TitleMedium`, `H6`→`TitleSmall`), a
  `modifier` applied after the token, and a `color`.
- The heading level follows the page outline (one `h1` per page, `h2` for its sections, `h3` inside those, no
  skipped levels); the token follows the wanted visual weight. The two are chosen independently at each call
  site.
- `TitleLarge` / `TitleMedium` and their styles are removed.

Plain `CssStyle` values were used instead of Silk variants: the 15 tokens are independent rule sets with no
shared base to vary.

## Differences from KlantenStop

- `color` defaults to `null`, which inherits the parent's text color, instead of `OnBackground`. Many of
  Portfolio's headings sit on coloured surfaces (the primary banners, secondary-container sections and
  alternating rows) that already set the matching "on" color, so a fixed default would have recoloured them.
- No `VisuallyHiddenH1` yet: every page that needs an `h1` has a visible title. #55 can add one if a page
  calls for it.

## Consequences

- Existing call sites keep their old font size (and weight) as a modifier on top of the closest token, so the
  look stays the same; the line-height now comes from the token rather than the body's `1.4`, which changes
  multi-line headings by a few pixels. Moving them fully onto the tokens is a later design pass.
- Admin page titles were `TitleLarge` (26/32/36 px, weight 500); they now use `HeadlineMedium` with weight 500
  (28/32/36 px).
- New headings use the `HxHeading` components rather than raw `H1`...`H6` or styled `SpanText`s.
