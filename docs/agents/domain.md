# Domain Docs

How the engineering skills should consume this repo's domain documentation when exploring the codebase.

## Before exploring, read these

- **`CONTEXT.md`** at the repo root, or
- **`CONTEXT-MAP.md`** at the repo root if it exists — it points at one `CONTEXT.md` per context. Read each one relevant to the topic.
- **`docs/adr/`** — read ADRs that touch the area you're about to work in. In multi-context repos, also check `src/<context>/docs/adr/` for context-scoped decisions.

If any of these files don't exist, **proceed silently**. Don't flag their absence; don't suggest creating them upfront. The producer skill (`/grill-with-docs`) creates them lazily when terms or decisions actually get resolved.

## File structure

Single-context repo. `CONTEXT.md` (portfolio entities and media) and `docs/adr/` exist at the repo root.

```
/
├── CONTEXT.md
├── AGENTS.md                ← architecture and conventions for agents
├── docs/
│   ├── adr/
│   │   ├── 0001-two-stage-deployment-strategy.md
│   │   └── 0002-pre-built-exports-committed-to-git.md
│   ├── architecture/
│   │   └── module-dependencies.md
│   └── agents/
└── site/
```

The backend repo (`C-B-Connect-I-T/CBConnectIT-Portfolio-Backend`) has its own `CONTEXT.md` with the API-side
terms (Service Tree, Admin Service View, Banner Removal). Keep shared terms consistent across both.

## Use the glossary's vocabulary

When your output names a domain concept (in an issue title, a refactor proposal, a hypothesis, a test name), use the term as defined in `CONTEXT.md`. Don't drift to synonyms the glossary explicitly avoids.

If the concept you need isn't in the glossary yet, that's a signal — either you're inventing language the project doesn't use (reconsider) or there's a real gap (note it for `/grill-with-docs`).

## Flag ADR conflicts

If your output contradicts an existing ADR, surface it explicitly rather than silently overriding:

> _Contradicts ADR-0007 (event-sourced orders) — but worth reopening because…_
