# AGENTS.md - Portfolio Frontend

Instructions for anyone, human or AI coding assistant, working in this repository. This file is the single
source of truth: tool-specific files such as `.github/copilot-instructions.md` only point back here.

## What this is

The website of **C.B. Connect I.T.** (Christiano Bolla's freelance business), live at
[cb-connect-it.com](https://cb-connect-it.com). Repository `C-B-Connect-I-T/CBConnectIT-Portfolio-Frontend`.

- **Public site** (`landing`): a one-page home with sections (about, services, portfolio, experience,
  testimonials, contact), plus the projects and services pages.
- **Back office** (`backoffice`, everything under `/admin`): CRUD screens for the portfolio content (projects,
  services, tags, companies, job positions, experiences, testimonials), behind a login.
- **Static pages** in `site/src/jsMain/resources/public/`: store and privacy pages for the mobile games
  (`/tangled-tails/`, `/unearthed/`) and `app-ads.txt` for AdMob. They are plain HTML, not Kobweb pages.
  Kobweb only serves them at `/<game>/index.html` (the Play Store links there); the folder URLs work through
  `server.redirects` in `site/.kobweb/conf.yaml`, so add a new game there too.

All content comes from the Ktor backend in the sibling repo `C-B-Connect-I-T/CBConnectIT-Portfolio-Backend`
(`../Portfolio-Backend` locally).

## Where the plan lives

- **Issues and milestones on GitHub** hold the work: see the
  [milestones](https://github.com/C-B-Connect-I-T/CBConnectIT-Portfolio-Frontend/milestones) for what is open and
  in what order, then the issue itself. Some issues describe where the code is going (a shared networking
  library #87); where this file and the code
  disagree, the code is what exists today and the issue is the plan.
- [`CONTEXT.md`](CONTEXT.md): the domain glossary. Use its terms; avoid the synonyms it lists.
- [`docs/adr/`](docs/adr/): architectural decisions. Flag it explicitly if a change contradicts one.
- [`docs/architecture/module-dependencies.md`](docs/architecture/module-dependencies.md): the module graph.
- [`README.md`](README.md): what the project is and how to run it.

If an issue and the code disagree in a way that matters, ask before building.

## Tech stack

- **Kotlin/JS** with **[Kobweb](https://kobweb.varabyte.com/)** (Compose HTML + Silk). Versions live in
  `gradle/libs.versions.toml` (today Kotlin 2.4.10, Kobweb 0.25.1,
  Compose HTML 1.11.1); Gradle 9.7.1. Kept in step with KlantenStop.
- **[MaterialKobweb](https://github.com/C-B-Connect-I-T/MaterialKobweb)**: our own Material 3 component library,
  pulled from JitPack by commit hash. Besides widgets it provides `Logger`, `ToastManager`, `MaterialTheme`,
  `ViewModel` and `rememberViewModel`.
- **kotlinx.serialization** for JSON, **kotlinx-datetime**, `marked` (npm) for Markdown rendering.
- **Detekt** 1.23.8, configured in `config/detekt/detekt.yml`, with a baseline per module.
- **JDK 21 for the Gradle daemon.** `gradle/gradle-daemon-jvm.properties` asks for Java 21, so Gradle runs on a
  JDK 21 whatever your `JAVA_HOME` is (Detekt 1.23.x crashes on Java 25). Gradle uses an installed JDK 21 or downloads
  one (CI uses Temurin 21). No `org.gradle.java.home` pin is needed.
- **Colors:** use `ColorMode.toColorScheme` from `cbconnectit.portfolio.web.styles` (MaterialKobweb made its own
  internal). MaterialKobweb prefers its `MaterialColorVars` CSS variables, which avoid a flash of the wrong color
  on exported pages; moving to them is a separate change.

## Project layout

```
site/          Composition root: AppEntry.kt (theme, NetworkingConfig.init, auth check, Logger, toasts),
               Kobweb application config (build.gradle.kts globals, .kobweb/conf.yaml), static resources.
landing/       Public pages: home (pages/sections/*), projects, Project Page, services, Service Page, 404,
               PageLayout and public components (header, cards, contact form).
backoffice/    /admin pages: login, dashboard, and an Index + Manage page per entity, AdminPageLayout.
core/          Shared UI and plumbing: auth/AuthModule.kt (auth state + AuthGateway), Navigation.kt (routes +
               auth guards), MVI.kt (MVI, catchWithCancellation), SiteGlobals, styles (ColorScheme), components
               (DataTable, Dialog, FileChooserWithPreview, H1Heading...H6Heading, ...), Typography tokens, SVG
               icons, Res constants (utils/Constants.kt).
data/          Networking only: NetworkingConfig (HTTP helpers, 401 refresh), repos/ (one object per entity),
               NetworkResponse, RepoResult. No auth state.
models/        DTOs mirroring the backend and the domain models mapped from them. No HTTP, no UI.
config/detekt/ Detekt rules. Each module has its own detekt-baseline.xml.
.kobweb-export/{develop,staging,production}/  Pre-built exports, written by CI only (ADR-0002).
docs/          ADRs, architecture notes, agent configuration (docs/agents/).
```

Module dependencies: `site` → `landing`, `backoffice`, `core`, `data`; `landing`/`backoffice` → `core` and
`data`; `core` → `models` and MaterialKobweb (both `api`); `data` → `models` (`api`). `core` and `data` never
depend on each other: `site` wires them together (ADR-0003). See `docs/architecture/module-dependencies.md`.

## Architecture rules

1. **MVI per page.** A feature is `XContract.kt` (an interface extending `MVI<State, Intent, Effect>` with nested
   `State`, `Intent` and `Effect`), `XViewModel.kt` and `XPage.kt` (the `@Page` composable). The page renders
   `state`, sends `Intent`s and reacts to `Effect`s; logic lives in the ViewModel. Example:
   `backoffice/.../admin/pages/projects/manage/ManageProjects{Contract,ViewModel,Page}.kt`.
2. **ViewModels extend `ViewModel()` and are created with `rememberViewModel { }`**, both from MaterialKobweb
   (`com.materialkobweb.utils`). Use the ViewModel's own `coroutineScope`; never pass in or create a
   `CoroutineScope`. `rememberViewModel` caches across navigation (LRU of 50) and keys on the route **path
   only**, whatever its KDoc says: a page whose content depends on query parameters passes
   `key = ctx.route.pathQueryAndFragment` (see `ServicePage`). Two cached ViewModels on one page need distinct
   keys. Use `cached = false` for forms (create/edit pages, the login page, the contact form).
3. **Wrap suspend calls in `catchWithCancellation`** (`core/utils/MVI.kt`) so `CancellationException` is
   always rethrown. Don't call suspend functions directly from a composable: use the ViewModel or
   `LaunchedEffect`.
4. **All routes go through `core/navigation/Navigation.kt`.** Never hardcode a path. Public links use the
   Canonical Slug (ADR-0005): `/projects/{slug}`, `/services/{slug}`, `/projects?tags=android,kotlin`. The old id
   URLs (`/projects/?projectId=`, `/services/service/?serviceId=`, `/projects/?tag1=<id>`) still work and are
   replaced by their slug form.
5. **Cookie auth, no tokens in the browser.** The backend sets HTTP-only cookies. Every request sends
   `credentials: include`, `X-Client-Type: web` and `X-Auth-Method: cookie` (`NetworkingConfig.getHeadersMap`);
   the backend ignores the `Authorization` header for trusted web origins. Auth state is
   `AuthModule.authStatus` (`core/auth/`); go through `AuthModule` (`login`, `logout`, `refreshAuthStatus`)
   rather than calling `AuthRepo` directly, and keep `AuthModule`/`AuthGateway` free of Portfolio DTOs (ADR-0003).
   Never store credentials client-side.
6. **Auth guards** in `Navigation.kt`: wrap admin pages in `authenticatedGuard { }` (redirects to
   `/admin/login?returnTo=...`) and the login page in `unauthenticatedGuard { }`.
7. **Data access through `data/repos/`.** Repos call `getRequest`/`postRequest`/`putRequest`/`deleteRequest`
   from `NetworkingConfig.kt` and return `RepoResult<T>` (`Success` or `Error` with a message and kind); the
   ViewModel shows errors with `ToastManager`. On a `401`, `NetworkingConfig` runs one mutex-guarded refresh and
   retries once, except for `/api/oauth/*`; when refresh fails, `onAuthFailure` in `AppEntry` calls
   `AuthModule.setUnauthenticated()` and goes home. The data layer never navigates.
8. **DTOs mirror the backend by hand** (`models/src/commonMain/.../models/dto`), with domain models and
   `toX()` mappers next to them (`.../models/domain`). A contract change needs a change in both repos.
9. **`Logger` only.** Use `Logger` from MaterialKobweb (`com.materialkobweb.utils.Logger`) for all output; it is
   initialised with the environment in `AppEntry` and is silent in production. `console.log/warn/error` and
   `println` are not allowed (two old `console` calls remain in `data/`, tracked in #86).
10. **Styling with Modifiers and Silk styles**, no CSS files. Colours come from the M3 schemes in
    `core/styles/ColorScheme.kt` (`colorMode.toColorScheme`). Use `rememberBreakpoint()` for responsive layouts.
    Texts, icon paths and other constants go in the `Res` object in `core/utils/Constants.kt`.
11. **Headings through `core/components/SemanticHeadings.kt`** (ADR-0004). Use `H1Heading`...`H6Heading`, not
    a styled `SpanText` or a new raw `H1`...`H6`. Pick the level from the page outline (one `h1` per page, then
    `h2`, `h3`, never skipping a level) and the look from a `Typography` token (`core/styles/Typography.kt`)
    passed as `typography`. Never pick a level because of its size. A few raw tags remain (the projects page
    title, the dashboard title, the service form's section titles); they have the right level and move over
    when that code is touched.

## Build, test and check

```sh
cd site && kobweb run        # dev server with live reload on http://localhost:8081 (Q to stop)
./gradlew detektJsMain       # lint, what CI runs (plain `./gradlew detekt` finds no sources here)
./gradlew assemble           # build, what CI runs
./gradlew jsTest             # unit tests in headless Chrome (Karma), what CI runs; one module: :core:jsTest
./fix-ksp-cache.sh           # when the build fails with KSP/cache errors
```

- Run `./gradlew detektJsMain`, `./gradlew assemble` and `./gradlew jsTest` before handing work over; CI
  (`.github/workflows/pull-request.yml`) runs exactly those three and skips them when a PR only touches
  `.kobweb-export/`.
- Detekt is strict (`maxIssues: 0`), for example `ReturnCount` (max 2) and `TooManyFunctions` per file. Fix
  findings; don't add them to a baseline or suppress them to get green.
- Tests live in `<module>/src/jsTest` and use `kotlin.test` and `kotlinx-coroutines-test` (`core` has
  `NavigationTest` and `AuthModuleTest`). Add a test with every route or auth change.
- **Karma breaks on a `#` in the checkout path**: in a worktree such as `Portfolio-Frontend-#81`, `jsTest`
  fails with 404s and "did not discover any tests". Run the tests from a copy or worktree whose path has no `#`.
- Set `BASE_URL` (the backend, for example `http://localhost:8080`) before `kobweb run` to talk to a local
  backend; it is read at build time into the Kobweb globals. `ENVIRONMENT` defaults to `development`.
- For UI changes, check the result in light and dark mode and at a narrow and a wide breakpoint.

## Configuration

`site/build.gradle.kts` puts environment variables into Kobweb's `AppGlobals` at build/export time;
`core/utils/SiteGlobals.kt` reads them:

| Variable | Read as | Use |
|---|---|---|
| `BASE_URL` | `SiteGlobals.baseUrl` | Backend base URL for `NetworkingConfig` |
| `ENVIRONMENT` | `SiteGlobals.environment` | `development` (default), `staging` or `production`; controls `Logger` |

Because the globals are baked in at export time, each environment has its own export.

## Deployment

Two stages (ADR-0001, ADR-0002): GitHub Actions runs `kobweb export` and commits the result to
`.kobweb-export/<env>/` through an auto-merging PR; Jenkins only builds a small Docker image from that folder
and runs it. Never build in Docker or Jenkins, and never edit `.kobweb-export/` by hand.

| Environment | URL | How it deploys | Container port |
|---|---|---|---|
| develop | https://dev.cb-connect-it.com | Every push to `main` (outside `.kobweb-export/`) runs `deploy-develop.yml` | 2020 |
| staging | https://stag.cb-connect-it.com | Run `deploy-staging.yml` by hand, then tag the merge commit `staging-vX.Y.Z` | 2021 |
| production | https://cb-connect-it.com | Run `deploy-production.yml` by hand, then tag the merge commit `vX.Y.Z` | 2022 |

The backend runs on the same host names, so `BASE_URL` equals the site URL per environment.

- **What Jenkins deploys:** a push to `main` deploys develop only when the develop export, the `Dockerfile` or
  `ci/deploy.sh` differs from what the running container was made from (its `source-id` label). A tag always deploys.
- **Check and roll back:** `ci/deploy.sh` keeps the previous container, stopped, until the new one serves the home
  page and its script. If it doesn't, the previous version is started again and the build fails.

## Gotchas

- `@Page` paths are set by the annotation, not the file location; the home page is `@Page("/index")`.
- `<html lang>` is `en` (`AppEntry` and `kobweb.app.index`); a few admin toasts are still Dutch. Keep new copy in
  English and in `Res.String`; a Dutch version would get its own `/nl/` pages.
- **SEO** (#55): every public page passes a `PageSeoConfig` (unique description, optional canonical path) to
  `PageLayout`, which calls `UpdatePageSeo` (`core/utils/SeoHead.kt`) for robots, canonical, Open Graph, Twitter and
  the `Person`/`WebSite` JSON-LD. Pages are `noindex` unless `ENVIRONMENT` is `production`; `/admin` and every
  page behind an auth guard always are. `robots.txt`, `sitemap.xml` (index) and `sitemap-static.xml` live in
  `site/src/jsMain/resources/public/`; add a new public page to `sitemap-static.xml`. The backend serves
  `/sitemap-projects.xml` and `/sitemap-services.xml` (Backend #67), proxied by nginx.
- Colour mode is stored in localStorage under `cbconnectit:app:colorMode`; an inline script in `AppEntry`
  applies it before first paint on exported pages.
- Admin write routes on the backend need any logged-in user; only admins can create users, so in practice only
  admins log in.
- `site/build.gradle.kts` overrides the JS module name (`configAsKobwebApplication("cb-connect-it_portfolio",
  false)`); `.kobweb/conf.yaml` depends on that name.

## Git workflow

- **Never push to `main`.** Every change goes through a pull request.
- **One worktree per ticket.** Pick up each issue in its own git worktree on its own branch, created from an
  up-to-date `main` next to the main checkout, for example
  `git worktree add --no-track -b 'feat/#12-short-slug' '../Portfolio-Frontend-#12' origin/main`. `--no-track`
  matters: without it the branch tracks `origin/main`, so a plain `git push` would target `main`. Push a new
  branch the first time with `git push -u origin '<branch>'`. Never work on a ticket in another ticket's
  worktree or on the branch checked out in the main folder. Remove the worktree (`git worktree remove`) once
  its pull request is merged.
- One issue per branch and per pull request by default. Keep pull requests small and focused.
- **Combining tickets.** Small issues, or issues that depend on each other, may share one worktree and branch.
  Name the branch after the main issue, give each issue its own commit, and list every issue in the pull
  request (`Closes #12, closes #13`). Don't combine unrelated work just because it is small.
- Branch names: `<type>/#<issue>-<short-slug>`, for example `fix/#76-cap-401-retry`. Types: `feat`, `fix`,
  `docs`, `chore`, `test`, `refactor`. Quote branch names that contain `#` in the shell.
- Commit subjects: `<type>: [#<issue>] <imperative subject>` (max ~72 characters), for example
  `feat: [#57] Implement the CRUD flow for projects`. The type matches the branch type. Work without an issue
  uses `[#XXX]`. Add a body explaining why when it is not obvious.
- Pull request description: what changed, how it was tested, and `Closes #<issue>`
  (`.github/pull_request_template.md`; add screenshots for UI changes).
- **AI assistants commit locally only.** Never push, open a pull request or file an issue without
  Christiano's explicit go: GitHub Actions minutes are limited.
- Do not commit build output (`build/`, `.gradle/`, `.kotlin/`, `kotlin-js-store/`), `local.properties`,
  IDE files, `.mcp.json`, `.claude/settings.local.json`, secrets, or machine-specific settings such as an
  `org.gradle.java.home` pin.

## Privacy and spending

The site has no analytics, tracking or ads of its own today. It does talk to third parties:

- **Formspree** receives the contact form (name, email, message) from `landing/.../components/ContactForm.kt`.
- **Firebase**: `.firebaserc` points at a Firebase project from the old static hosting; #85 plans Firebase
  Analytics behind Klaro consent, and #84 a privacy page.
- **AdMob / AdSense**: `app-ads.txt` authorises ads in the mobile games, not on this site.

Any change that touches the following needs explicit approval in an issue first:

- Analytics, tracking, cookies beyond the auth cookies, or a new third-party script or service
- Collecting, sending or storing personal data (including changes to the contact form)
- Ads or anything that spends money
- The privacy pages under `public/` or a new privacy page

## Agent skills

### Issue tracker

Issues live in GitHub Issues (`C-B-Connect-I-T/CBConnectIT-Portfolio-Frontend`), used through the `gh` CLI. See
`docs/agents/issue-tracker.md`.

### Triage labels

Default five-label vocabulary (`needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`).
See `docs/agents/triage-labels.md`.

### Domain docs

Single-context repo: `CONTEXT.md` at the root and `docs/adr/` (ADR-0001 two-stage deployment, ADR-0002
pre-built exports, ADR-0003 auth state in `core`, ADR-0004 heading level decoupled from typography, ADR-0005
slug URLs for Project and Service Pages). See
`docs/agents/domain.md`.
