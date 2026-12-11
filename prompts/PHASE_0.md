# PHASE 0 — Repository and Build Baseline

Phase 0 is authorized. Phase 1 is not.

## Objective

Understand the existing repository and development environment, establish whether the Android project builds, and make only the minimum justified foundation changes needed to prepare a safe first implementation phase.

## Non-goals

Do not implement Customer, Vehicle, Inspection, Tire Inventory, Warehouse, Collection, Disposal, backend, cloud sync, Module SDK, authentication, or company-specific workflows. Do not generate the whole platform.

## Step 1 — Resume safely

- Read `PROJECT_RULES.md`, the WMP documentation pack, and the current vault notes in `vault/WMP/`.
- Inspect Git branch, status, remotes, and recent commits.
- Preserve pre-existing uncommitted changes.
- Record the session start in the vault.

## Step 2 — Inspect repository

Report:

- actual repository structure;
- Android/Gradle/Kotlin/Compose versions found;
- installed JDK and Android SDK availability;
- build variants and existing tests;
- existing architecture and conventions;
- missing prerequisites and risks.

Do not assume the proposed architecture has already been implemented.

## Step 3 — Establish baseline

Run the most appropriate existing commands, for example:

- `./gradlew --version`
- `./gradlew tasks`
- `./gradlew assembleDebug`
- `./gradlew test`

Use only commands that fit the actual repository. Record exact commands, exit codes, and relevant output. If environment setup prevents a build, distinguish environment failure from source-code failure.

## Step 4 — Minimal changes only

Only make a small change if required to:

- make the repository build reproducibly;
- document the actual setup;
- establish a minimal, non-speculative package/folder convention;
- correct an objectively broken project configuration.

Before editing, list the intended files and explain why each is necessary. Do not add business features. Do not upgrade dependencies just because newer versions exist.

## Step 5 — Verification

Repeat all relevant checks after changes. Inspect the full diff and ensure no unrelated files or secrets are included.

## Step 6 — Git

If the change is verified and the worktree can be safely isolated:

- stage only intended files;
- create a focused commit;
- push to the configured, authorized upstream branch.

Never force-push. If pushing is unavailable, report it honestly.

## Step 7 — Memory and report

Update the vault with:

- repository facts;
- environment versions;
- exact build/test results;
- files changed;
- commit/push status;
- blockers;
- Phase 1 prerequisites.

At day end, create a Jekyll-compatible daily report according to `jekyll/DAILY_REPORTS.md`. Do not publish automatically.

## Phase 0 acceptance gate

P0-01: repository structure inspected and documented.
P0-02: Git branch/status/remotes inspected; existing changes preserved.
P0-03: JDK/Gradle/Android SDK facts recorded.
P0-04: baseline build attempted with exact result.
P0-05: existing tests attempted where available.
P0-06: actual dependency/tool versions recorded.
P0-07: no business features implemented.
P0-08: no speculative backend/cloud/plugin infrastructure added.
P0-09: any changes are minimal and justified.
P0-10: post-change build/checks pass, or environment blocker is precisely documented.
P0-11: diff reviewed; no secrets or unrelated files.
P0-12: vault memory updated, or the blocker is documented.
P0-13: Git commit and push completed where safe and authorized, or the blocker is documented.
P0-14: final Phase 0 report delivered.

STOP after reporting the gate. Do not start Phase 1 automatically.
