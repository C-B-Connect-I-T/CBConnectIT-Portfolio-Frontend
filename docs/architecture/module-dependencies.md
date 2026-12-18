# Module dependency schema

This diagram shows the **compile-time module dependencies** (Gradle) as they are today, and their visibility.

```mermaid
flowchart LR
  subgraph L1["Composition root"]
    site["site"]
  end

  subgraph L2["Feature modules"]
    landing["landing"]
    backoffice["backoffice"]
  end

  subgraph L3["Shared modules"]
    core["core"]
    data["data"]
  end

  subgraph L4["Contracts"]
    models["models"]
  end

  mk["MaterialKobweb (JitPack)"]

  site -->|implementation| landing
  site -->|implementation| backoffice
  site -->|implementation| core
  site -->|implementation| data

  landing -->|implementation| core
  landing -->|implementation| data
  backoffice -->|implementation| core
  backoffice -->|implementation| data

  core -->|api| models
  core -->|api| mk
  data -->|api| models
```

- `models`: DTOs mirroring the backend and the domain models mapped from them (`cbconnectit.portfolio.web.data.models.*`).
  No HTTP and no UI.
- `data`: HTTP only: `NetworkingConfig`, the repos, `NetworkResponse`, `RepoResult`. It holds no auth state.
- `core`: shared UI, navigation and guards, MVI, and the auth state (`AuthModule`, `AuthGateway`).

## Dependency rules

1. `core` must not depend on `data`, and `data` must not depend on `core`.
2. Features (`landing`, `backoffice`) never depend on each other or on `site`.
3. DTOs and domain models belong in `models`; composables and browser APIs do not.
4. Wiring between a `core` seam and its `data` implementation happens in `site` (ADR-0003).
5. Default to `implementation`; use `api` only when a module intentionally exposes a dependency's types in its
   public surface.

## Auth seam wiring (runtime)

- `core`: `AuthModule` owns the auth state and defines `AuthGateway`.
- `data`: `AuthRepo` makes the HTTP calls to `/api/oauth/*`.
- `site`: `HttpAuthGateway` implements `AuthGateway` with `AuthRepo`; `AppEntry` calls `AuthModule.init(...)` and
  passes `AuthModule.refreshSession` and `AuthModule.setUnauthenticated` to `NetworkingConfig.init`.
