---
type: wmp-implementation-state
project: WMP
phase: 0
status: complete
updated: 2026-12-12
tags:
  - wmp
  - implementation-state
---

# WMP — Implementation State

Updated: 2026-12-12

## Done (Phase 0)

- Android project skeleton: Gradle 9.9.3 wrapper, AGP 9.5.3, Kotlin Compose plugin 2.5.0 (built-in Kotlin), Compose BOM 2026.12.00.
- Single `:app` module, namespace `io.github.chicagoist.wmp`, `minSdk 26`, `compileSdk 37.2`, `targetSdk 37`.
- One `MainActivity` showing a static Phase 0 placeholder; no permissions. Backup is disabled by policy: `allowBackup="false"`, `res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml` exclude every storage domain from cloud backup and device transfer.
- `.gitignore` covers build output, `local.properties`, `.android-sdk/`, keystores; CI rejects those files if they become tracked.
- `docs/BUILD_BASELINE.md` records environment, versions, failures, and gate status.
- Repository governance: README, LICENSE (MIT), CONTRIBUTING, CODE_OF_CONDUCT, SECURITY, CHANGELOG, issue forms, pull request template, CODEOWNERS, Dependabot, `.editorconfig`.
- CI: wrapper validation, `assembleDebug`, `test`, `lintDebug`, documentation front-matter validation, artifact upload. Release workflow produces a debug-signed demonstration APK for `v*.*.*` tags.
- Demonstration release `v0.1.0` published by the tag-driven workflow: GitHub Release with `wmp-reifen-workshop-pilot-v0.1.0-debug.apk` (13,032,783 bytes), `versionName 0.1.0-phase0-debug`, `versionCode 1`, signed with the standard Android Debug certificate.
- Canonical Obsidian vault at `vault/` with the reference vault's settings and community plugin set; memory notes migrated from the former `project-memory/` mirror.
- The vault was opened in Obsidian 1.15.1: daily notes, templates and all eight community plugins load and behave as configured; credential-dependent features stay unconfigured.
- Adaptive launcher icon (vector tyre/hub/spokes, dark background, monochrome layer) and one launcher label `WMP Reifen Pilot`; the redundant activity label is gone.
- Backup policy implemented explicitly for both API ranges, so the deprecated `android:allowBackup` lint warning is resolved rather than suppressed. Lint: 0 errors, 1 reviewed warning (newer Gradle available).
- `actions/upload-artifact` 4 → 7 on `main`, exercised successfully by CI run `48900266256`.
- `docs/PHASE_1_AUTHORIZATION.md`: the owner checklist that must be completed before Phase 1 can start. It authorizes nothing by itself.

## Not started

- Customer, Vehicle, Inspection, Inventory, Warehouse, Collection, Disposal.
- Room, Hilt, WorkManager, Retrofit, navigation, theming, localisation, test framework.
- Release signing, emulator/device verification, visual icon check.

## Git

- Branch `main`; repository `github.com/chicagoist/wmp-reifen-workshop-pilot` (private), remote `origin`.
- History was rebuilt before the first push so the initial record carries only project information; the repository was never public, so no published history changed.
- Initial published commits: `c3bef4c` (docs and rules), `a08f87e` (build baseline), `2b7175a` (governance, license, CI), `12101f6` (vault).
- Release tag `v0.1.0` points at `1509467` (annotated tag, pushed to `origin`).
- Follow-up: `4b22276` (CI SDK setup fix), `cce6901` (setup-java v5), `3611850` (memory), `4f2ec13` (daily report), `d82da96` (memory correction).
- Dependabot triage: PR #1–#4, #6, #7 merged; PR #5 (`upload-artifact` 4→7) closed because its branch predated the SDK fix.
- 2026-12-12: `d1e3638` (upload-artifact 4→7 re-applied on current `main`), `ae1e4d9` (launcher icon, single label, Phase 1 checklist, docs). PR #8 merged as `873ef14`; the branch was deleted.
- 2026-12-12: `26838ae` (explicit backup rules; `gradle/actions/wrapper-validation` 4 → 6) pushed directly to `main`.

## Blocked

- Release signing: no keystore and no signing secrets exist. Demonstration builds stay debug-signed.
- Device/emulator run: no device is attached and no emulator image is installed.

## Next

- Await explicit Phase 1 authorization and confirm the first vertical slice (Customer only vs Customer + optional Vehicle).
