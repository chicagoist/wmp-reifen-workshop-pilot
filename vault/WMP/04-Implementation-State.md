---
type: wmp-implementation-state
project: WMP
phase: 0
status: complete
updated: 2026-12-11
tags:
  - wmp
  - implementation-state
---

# WMP — Implementation State

Updated: 2026-12-11

## Done (Phase 0)

- Android project skeleton: Gradle 9.9.3 wrapper, AGP 9.5.3, Kotlin Compose plugin 2.5.0 (built-in Kotlin), Compose BOM 2026.12.00.
- Single `:app` module, namespace `io.github.chicagoist.wmp`, `minSdk 26`, `compileSdk 37.2`, `targetSdk 37`.
- One `MainActivity` showing a static Phase 0 placeholder; no permissions, `allowBackup="false"`.
- `.gitignore` covers build output, `local.properties`, `.android-sdk/`, keystores; CI rejects those files if they become tracked.
- `docs/BUILD_BASELINE.md` records environment, versions, failures, and gate status.
- Repository governance: README, LICENSE (MIT), CONTRIBUTING, CODE_OF_CONDUCT, SECURITY, CHANGELOG, issue forms, pull request template, CODEOWNERS, Dependabot, `.editorconfig`.
- CI: wrapper validation, `assembleDebug`, `test`, `lintDebug`, documentation front-matter validation, artifact upload. Release workflow produces a debug-signed demonstration APK for `v*.*.*` tags.
- Demonstration release `v0.1.0` published by the tag-driven workflow: GitHub Release with `wmp-reifen-workshop-pilot-v0.1.0-debug.apk` (13,032,783 bytes), `versionName 0.1.0-phase0-debug`, `versionCode 1`, signed with the standard Android Debug certificate.
- Canonical Obsidian vault at `vault/` with the reference vault's settings and community plugin set; memory notes migrated from the former `project-memory/` mirror.
- The vault was opened in Obsidian 1.15.1: daily notes, templates and all eight community plugins load and behave as configured; credential-dependent features stay unconfigured.

## Not started

- Customer, Vehicle, Inspection, Inventory, Warehouse, Collection, Disposal.
- Room, Hilt, WorkManager, Retrofit, navigation, theming, localisation, test framework.
- Release signing, application icon, emulator/device verification.

## Git

- Branch `main`; repository `github.com/chicagoist/wmp-reifen-workshop-pilot` (private), remote `origin`.
- History was rebuilt before the first push so the initial record carries only project information; the repository was never public, so no published history changed.
- Initial published commits: `c3bef4c` (docs and rules), `a08f87e` (build baseline), `2b7175a` (governance, license, CI), `12101f6` (vault).
- Release tag `v0.1.0` points at `1509467` (annotated tag, pushed to `origin`).
- Follow-up: `4b22276` (CI SDK setup fix), `cce6901` (setup-java v5), `3611850` (memory), `4f2ec13` (daily report), `d82da96` (memory correction).
- Dependabot triage: PR #1–#4, #6, #7 merged; PR #5 (`upload-artifact` 4→7) closed because its branch predated the SDK fix; `upload-artifact` stays at v4.

## Blocked

- Release signing: no keystore and no signing secrets exist. Demonstration builds stay debug-signed.
- Device/emulator run: no device is attached and no emulator image is installed.

## Next

- Await explicit Phase 1 authorization and confirm the first vertical slice (Customer only vs Customer + optional Vehicle).
