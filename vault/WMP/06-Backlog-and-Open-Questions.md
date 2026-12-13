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

1. **Canonical repository** — decided: GitHub repository `chicagoist/wmp-reifen-workshop-pilot`, this directory is the project root, branch `main`. It was private until 2026-12-12 and is public since then, so the repository and file links in the published articles open for anonymous readers.
2. **Obsidian vault** — decided: `vault/` inside the repository is canonical (ADR-0006). The former `project-memory/` mirror was migrated into it.
3. **`upload-artifact` 4→7** — resolved 2026-12-12: re-applied on current `main` as `d1e3638`, merged via PR #8 (`873ef14`), exercised by CI run `48900266256`.
4. **Application icon and launcher label** — resolved 2026-12-12: adaptive vector icon with a monochrome layer and one application label; `MissingApplicationIcon` and `RedundantLabel` are gone.
5. **Phase 1 authorization format** — resolved 2026-12-12: `docs/PHASE_1_AUTHORIZATION.md` collects the six blocking decisions and a fill-in record; it is not an authorization.
6. **Backup configuration** — resolved 2026-12-12: `res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml` exclude every storage domain, so `DataExtractionRules` no longer warns; the decision is recorded in `docs/BUILD_BASELINE.md` §12.
7. **`gradle/actions/wrapper-validation` runtime** — resolved 2026-12-12: bumped 4 → 6 (`node24`).

8. **Phase 1 first increment** — resolved 2026-12-12: Customer + optional Vehicle domain, repository contracts, Room schema v1 with exported schema, and 23 unit tests; committed after the owner authorized Phase 1 in session.
9. **Article language and the stale "vault stays private" sentence** — resolved 2026-12-12: the owner asked for the articles in Russian, so all four were rewritten and republished, and the sentence now states that `vault/` is readable in the public repository. Site commit `8d89e43`.
10. **Second Phase 1 increment** — authorized 2026-12-12: a minimal customer screen (list + create) over the existing repository; the record is `docs/PHASE_1_AUTHORIZATION.md` §7. The optional vehicle panel completed the phase's UI scope in the same increment.
11. **Phase 1 acceptance** — accepted by the owner on 2026-12-12 on the basis of the gate report: P1-01 … P1-14 all passing, no criterion reworded. Recorded in `docs/PHASE_1_ACCEPTANCE.md` §6 and `docs/PHASE_1_AUTHORIZATION.md` §8. The acceptance did not confirm the four agent defaults (namespace, `minSdk`, test framework, schema location); they stay open below, and Phase 2 remains unauthorized.

12. **Language and standard of the articles** — resolved 2026-12-13: every article is German at B2 or lower, in the owner's first person, in `README.md` structure, with one closing article per phase. The rule is in `PROJECT_RULES.md` §6 and `jekyll/DAILY_REPORTS.md`; all six staged posts were rewritten and published to the site repository as `c6d2369` on `gh-pages`.

## Open questions

1. **Namespace.** Confirm `io.github.chicagoist.wmp`. Recorded as an agent default: no migration exists yet, so a change is still cheap.
2. **minSdk 26.** Confirm the device floor for the pilot workshops. Recorded as an agent default.
3. **Test framework.** JUnit 4.13.2 is in use because the first tests needed a decision; confirm it, or migrate to JUnit 5 while the suite is 32 tests.
4. **Room schema location.** `app/schemas` is committed as an agent default; confirm it stays in version control.
5. **Release signing.** Where the keystore lives and which CI secrets hold it; not needed for the demonstration build.
6. **Vault sync.** Which sync mechanism (Remotely Save remote, `git`, or other) is authorized per machine.
7. **Room DAO verification.** An instrumented test would need an emulator; decide whether CI should run one.

## Backlog (not authorized)

- Next increments (each needs its own approval): customer editing/archiving, an instrumented Room test with an emulator in CI, or the first migration with a migration test.
- Later: inspection capture, inventory, warehouse transfers, collection, disposal.
- Tooling: release signing, emulator smoke test in CI, visual check of the launcher icon on a device, `gradle/actions/setup-gradle` v4 → v6 (still `node20`).
- Article link checking is in CI (the `Check article links` job); its coverage is the staged posts only, not the built site, and it needs network access to GitHub. The tag-driven release workflow itself is verified (`v0.1.0`), only production signing is missing.

## Constraints to keep

- No speculative modules, no backend/cloud, no plugin loading.
- No destructive migrations, no zero-filled measurements, no unversioned PASS/FAIL.
- No customer data or credentials in the vault, the repository, or CI logs.
