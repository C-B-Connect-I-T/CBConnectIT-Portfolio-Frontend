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

  mk["MaterialKobweb (JitPack)"]

  site -->|implementation| landing
  site -->|implementation| backoffice
  site -->|implementation| core

  landing -->|implementation| core
  backoffice -->|implementation| core

  core -->|api| data
  core -->|api| mk
```

`landing`, `backoffice` and `site` reach `data` (repos, DTOs, domain models) and MaterialKobweb through
`core`'s `api` dependencies. `data` depends on no other module; DTOs and domain models live in
`data/src/commonMain`.

## Dependency rules

1. Features (`landing`, `backoffice`) never depend on each other or on `site`.
2. `data` must not depend on `core` or on a feature module.
3. Default to `implementation`; use `api` only when a module intentionally exposes a dependency's types in its
   public surface.
4. Wiring that needs both UI and data concerns (for example `NetworkingConfig.init` and the auth-failure
   callback) happens in `site/AppEntry.kt`.

## Planned change

#80 moves the auth state into an `AuthModule` in `core` and splits DTOs and domain models into a `models`
module, as in KlantenStop: features depend on `core` and `data` side by side, `core` and `data` stop depending
on each other, and both expose `models`. Update this file in that pull request.
