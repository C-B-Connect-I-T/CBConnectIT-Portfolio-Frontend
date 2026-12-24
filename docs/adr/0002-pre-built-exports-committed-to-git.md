# ADR-0002: Pre-Built Exports Committed to Git

**Date**: 2026-02 (ported from KlantenStop, 2026-12)  
**Status**: Accepted

## Context

We need a mechanism for Jenkins to obtain the latest pre-built application artifact without requiring build tools on the deployment server. Options considered: artifact storage (S3/GitHub Releases), a dedicated build server, or committing exports directly to the repository.

## Decision

Commit the output of `kobweb export` to `.kobweb-export/{develop,staging,production}/` in the main branch of this repository. GitHub Actions builds and commits these directories via an automated, auto-merging PR after each deployment workflow run.

The critical directory structure that must be preserved inside each environment folder:

```
.kobweb-export/
└── {environment}/
    ├── .kobweb/            ← parent folder is essential
    │   ├── server/
    │   │   ├── start.sh
    │   │   └── server.jar
    │   ├── site/
    │   └── conf.yaml
    └── BUILD_INFO.txt      ← metadata: date, commit, env, triggered-by
```

Jenkins deploys develop only when its export (or how it is deployed) differs from what is running; staging and production deploy on a tag. The `pull-request.yml` workflow skips lint and build jobs when the PR only modifies these directories.

## Consequences

- No artifact storage infrastructure to maintain.
- Git history serves as a full audit trail and rollback mechanism (revert the export PR to roll back).
- Jenkins deployment requires only `git pull` + `docker build/run` — no build tooling.
- Repository size increases with each build. Accepted because only the latest export per environment is actively maintained; older exports are in history but not checked out.
- **Do not modify `.kobweb-export/` manually** — all changes must come from a GitHub Actions workflow run.
