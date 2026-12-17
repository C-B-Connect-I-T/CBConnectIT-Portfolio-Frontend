# ADR-0001: Two-Stage Deployment Strategy (GitHub Actions + Jenkins)

**Date**: 2026-02 (ported from KlantenStop, 2026-12)  
**Status**: Accepted

## Context

Kobweb applications require a heavy toolchain to build (JDK 21, Node.js 20, Gradle, Playwright, Kobweb CLI) and a full build takes ~8–12 minutes, requires 3 GB+ RAM, and is risky to run on the deployment server.
Running builds directly on the server would mean slow deployments, production risk, and ongoing maintenance of build tooling on infrastructure we don't control.

## Decision

Separate build and deploy into two distinct stages:

1. **GitHub Actions** handles all compilation (`kobweb export`). Runs on GitHub's cloud runners with the full toolchain. Produces a pre-built `.kobweb-export/{environment}/` directory and commits it to the repository via an auto-merging PR.
2. **Jenkins** handles deployment only. Detects changes to `.kobweb-export/**`, pulls the pre-built artifact, builds a minimal Docker image, and restarts the container. The full deploy takes ~30 seconds.

CI (pull request validation) uses a "smart skip": if only `.kobweb-export/**` files changed, it skips the lint and build jobs so deployment PRs don't block on re-checking already-validated code.

## Consequences

- Deployments are fast (~30 sec) and require no build tooling on the server.
- Rollback is simple: point Jenkins at a previous commit's export.
- The repository grows by ~10–50 MB per environment per build (accepted trade-off; only the latest export per environment is kept live).
- Deployment depends on GitHub Actions availability for the build phase (acceptable for this use case).
- Jenkins currently polls for changes (a fixed interval); there is no push webhook configured. Staging and production deployments are additionally gated by a version tag (`staging-vX.X.X` / `vX.X.X`).
