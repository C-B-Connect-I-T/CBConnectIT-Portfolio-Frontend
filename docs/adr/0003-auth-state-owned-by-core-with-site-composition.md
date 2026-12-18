# ADR-0003: Auth state owned by `:core`, composed in `:site`

**Date**: 2026-12 (ported from KlantenStop's ADR-0004, 2026-07)  
**Status**: Accepted

## Context

The auth state lived in `TokenManager` in `:data`, and `:core` depended on `:data` (as `api`) to read it, so
every feature module saw the whole data layer. KlantenStop had already moved its auth state to `:core` behind a
gateway; keeping both sites on the same shape lets code and fixes move between them without translation, and
lets the generic part move to a shared library later (#87).

## Decision

- `:core` owns the auth state in `AuthModule` (`StateFlow<AuthState?>`, `null` until the first check).
- `:core` defines `AuthGateway` (`login`, `checkAuthStatus`, `refreshToken`, `logout`) as the seam for auth
  calls. `AuthModule`, `AuthState` and `AuthGateway` know nothing about Portfolio's DTOs.
- `:data` makes HTTP calls only (`AuthRepo`); it holds no auth state.
- `:site` is the composition root: `HttpAuthGateway` implements `AuthGateway` with `AuthRepo` and maps
  `AuthStatusResponse` to `AuthState`; `AppEntry` calls `AuthModule.init(HttpAuthGateway)` and hands
  `AuthModule.refreshSession` / `AuthModule.setUnauthenticated` to `NetworkingConfig`.
- DTOs and domain models move to a `:models` module that both `:core` and `:data` expose.

## Consequences

- Guards, `AdminPageLayout` and `logout()` read one state source, `AuthModule.authStatus`.
- Auth transitions are explicit (`login`, `refreshAuthStatus`, `refreshSession`, `logout`,
  `setUnauthenticated`) instead of side effects of repo calls.
- `:core` and `:data` no longer depend on each other; features depend on both.
- `AuthRole` keeps KlantenStop's names (`Admin`, `Moderator`, `Consumer`); the backend's `user` role maps to
  `Consumer`.
