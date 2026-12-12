---
type: wmp-backlog
project: WMP
status: open
updated: 2026-12-12
tags:
  - wmp
  - backlog
---

# WMP — Backlog and Open Questions

## Resolved on 2026-12-11

1. **Canonical repository** — decided: private GitHub repository `chicagoist/wmp-reifen-workshop-pilot`, this directory is the project root, branch `main`.
2. **Obsidian vault** — decided: `vault/` inside the repository is canonical (ADR-0006). The former `project-memory/` mirror was migrated into it.
3. **`upload-artifact` 4→7** — resolved 2026-12-12: re-applied on current `main` as `d1e3638`, merged via PR #8 (`873ef14`), exercised by CI run `48900266256`.
4. **Application icon and launcher label** — resolved 2026-12-12: adaptive vector icon with a monochrome layer and one application label; `MissingApplicationIcon` and `RedundantLabel` are gone.
5. **Phase 1 authorization format** — resolved 2026-12-12: `docs/PHASE_1_AUTHORIZATION.md` collects the six blocking decisions and a fill-in record; it is not an authorization.
6. **Backup configuration** — resolved 2026-12-12: `res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml` exclude every storage domain, so `DataExtractionRules` no longer warns; the decision is recorded in `docs/BUILD_BASELINE.md` §12.
7. **`gradle/actions/wrapper-validation` runtime** — resolved 2026-12-12: bumped 4 → 6 (`node24`).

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
- Tooling: release signing, emulator smoke test in CI, visual check of the launcher icon on a device, `gradle/actions/setup-gradle` v4 → v6 (still `node20`). The tag-driven release workflow itself is verified (`v0.1.0`), only production signing is missing.

## Constraints to keep

- No speculative modules, no backend/cloud, no plugin loading.
- No destructive migrations, no zero-filled measurements, no unversioned PASS/FAIL.
- No customer data or credentials in the vault, the repository, or CI logs.
