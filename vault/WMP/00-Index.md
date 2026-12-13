---
type: wmp-index
project: WMP
status: active
updated: 2026-12-13
tags:
  - wmp
  - index
---

# WMP Project Memory — Index

Canonical Obsidian vault: `vault/` in the repository. Remote: `github.com/chicagoist/wmp-reifen-workshop-pilot` (public since 2026-12-12).

Last updated: 2026-12-13

## Notes

- [[01-Project-Overview]]
- [[02-Architecture-Decisions]]
- [[03-Domain-Model]]
- [[04-Implementation-State]]
- [[05-Testing-and-Builds]]
- [[06-Backlog-and-Open-Questions]]
- [[Daily/2026-12-11]]
- [[Daily/2026-12-12]]
- [[Daily/2026-12-13]]

## Status at a glance

| Area | State |
|---|---|
| Phase 0 — build baseline | **Done and verified** |
| Phase 1 — Customer + optional Vehicle | **Accepted 2026-12-12** — domain, repository contracts, Room schema v1, 32 unit tests, one screen with the optional vehicle panel; gate `docs/PHASE_1_ACCEPTANCE.md` P1-01…P1-14 all passing; decision recorded in §6 there and in `docs/PHASE_1_AUTHORIZATION.md` §8; Phase 2 not authorized |
| Repository | Public GitHub repository, `main`, pushed |
| CI | Configured (wrapper validation, build, test, lint, docs, article link check) |
| Release | **Verified** — tag `v0.1.0` published a debug-signed demonstration APK; release signing still absent |
| Articles | Six WMP articles, rewritten in German at B2 on 2026-12-13: first person, `README.md` structure, one closing article per phase. The live site still serves the Russian versions of five of them (last live: site commit `c54122b`); the German files are staged, validated and built locally but **not published** — publication needs explicit authorization |
| Vault | Opened in Obsidian 1.15.1 and verified: daily notes, templates, 8 plugins load; credential-dependent plugins not exercised |

## Status vocabulary

Every note distinguishes **Done**, **Verified**, **Not verified**, **Blocked** and **Next**. Planned work is never recorded as completed work.

## Conventions

- Session notes: `Daily/YYYY-MM-DD.md`, created from `Templates/Daily-Session-Template.md`.
- Decisions: `02-Architecture-Decisions.md` with `ADR-NNNN` identifiers and a status.
- Evidence: exact commands and real outcomes in `05-Testing-and-Builds.md`.
- No secrets, customer data, vehicle registration numbers or absolute local paths.
