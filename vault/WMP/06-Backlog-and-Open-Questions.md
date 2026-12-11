---
type: wmp-backlog
project: WMP
status: open
updated: 2026-12-11
tags:
  - wmp
  - backlog
---

# WMP — Backlog and Open Questions

## Resolved on 2026-12-11

1. **Canonical repository** — decided: private GitHub repository `chicagoist/wmp-reifen-workshop-pilot`, this directory is the project root, branch `main`.
2. **Obsidian vault** — decided: `vault/` inside the repository is canonical (ADR-0006). The former `project-memory/` mirror was migrated into it.

## Open questions

1. **Namespace.** Confirm `io.github.chicagoist.wmp`, or select the final application ID before the first published artifact.
2. **Phase 1 slice.** Which first vertical slice: Customer CRUD only, or Customer + optional Vehicle linking?
3. **minSdk 26.** Confirm the device floor for the pilot workshops.
4. **Test framework choice.** JUnit 4 vs JUnit 5 — decide when Phase 1 writes the first domain tests.
5. **Release signing.** Where the keystore lives and which CI secrets hold it; not needed for the demonstration build.
6. **Vault sync.** Which sync mechanism (Remotely Save remote, `git`, or other) is authorized per machine.

## Backlog (not authorized)

- Phase 1: Customer + optional Vehicle domain, repository contracts, Room persistence, explicit migrations, validation tests.
- Later: inspection capture, inventory, warehouse transfers, collection, disposal.
- Tooling: application icon, release signing, emulator smoke test in CI. The tag-driven release workflow itself is verified (`v0.1.0`), only production signing is missing.

## Constraints to keep

- No speculative modules, no backend/cloud, no plugin loading.
- No destructive migrations, no zero-filled measurements, no unversioned PASS/FAIL.
- No customer data or credentials in the vault, the repository, or CI logs.
