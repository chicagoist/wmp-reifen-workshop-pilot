---
type: wmp-decisions
project: WMP
status: active
updated: 2026-12-13
tags:
  - wmp
  - architecture-decision
---

# WMP — Architecture Decisions

## ADR-0001 — Single Gradle module with package-level boundaries (accepted 2026-12-11)

**Context:** docs/ARCHITECTURE.md asks for Presentation/Domain/Data/Platform separation but warns against empty modules.
**Decision:** one `:app` module; layers start as packages (`core`, `domain`, `data`, `platform`, `ui`). Split into Gradle modules only when build isolation or ownership requires it.
**Consequence:** fast builds now; the boundary is enforced by review, not by the build.

## ADR-0002 — AGP 9 built-in Kotlin (accepted 2026-12-11)

**Context:** AGP 8.13.2 cannot consume current androidx (core-ktx 1.19.1 requires AGP ≥ 9.1).
**Decision:** AGP 9.5.3 with built-in Kotlin (no `org.jetbrains.kotlin.android`), Kotlin selected via the Compose compiler plugin (2.4.20).
**Consequence:** fewer plugins, but the build requires AGP 9 semantics (`kotlinOptions` DSL is not used; Java target comes from `compileOptions`).

## ADR-0003 — compileSdk 37.2 via minor SDK level (accepted 2026-12-11)

**Context:** Compose 1.13.1 requires compiling against API 37.1+; the SDK ships minor platforms (`platforms;android-37.2`).
**Decision:** `compileSdk = 37`, `compileSdkMinor = 2`, `targetSdk = 37`.
**Consequence:** SDK installation must include `platforms;android-37.2`.

## ADR-0004 — Gradle 9.6.0 wrapper, JDK 17+ with compiler required (accepted 2026-12-11)

**Context:** the machine's Debian JDK 17 is a JRE; Gradle 8.x cannot run on JDK 25.
**Decision:** pin the wrapper to Gradle 9.6.0 and document that `JAVA_HOME` must point to a full JDK (17 or newer).
**Consequence:** reproducible builds on this machine family; CI must select a JDK explicitly.

## ADR-0005 — No test framework until business logic exists (accepted 2026-12-11)

**Context:** PROJECT_RULES.md and ARCHITECTURE.md forbid speculative infrastructure.
**Decision:** Phase 0 adds no unit-test dependencies; `test` currently reports `NO-SOURCE`.
**Consequence:** Phase 1 must add JUnit and real tests with the first domain code.

## ADR-0006 — Canonical project memory is a vault inside the repository (accepted 2026-12-11)

**Context:** PROJECT_RULES.md §4 requires durable Obsidian memory and refuses guessed absolute vault paths.
**Decision:** the vault lives at `vault/` in the repository, opened directly in Obsidian. Settings, core plugins, community plugins and templates are versioned; `workspace.json` and credential-bearing plugin data are git-ignored.
**Consequence:** memory is versioned with the code and reviewed in pull requests. Sync credentials must be configured per machine, so a fresh clone starts unsynced by design.

## ADR-0007 — CI as the second verification environment (accepted 2026-12-11)

**Context:** the local machine needed a hand-installed SDK, a specific JDK and long build times; a green local build proves little about reproducibility.
**Decision:** GitHub Actions builds, tests and lints every push and pull request, validates Gradle wrapper integrity, rejects tracked `local.properties`/SDK/keystores, and validates front matter of Jekyll posts and vault notes.
**Consequence:** `main` must stay green; platform upgrades arrive through Dependabot pull requests that the pipeline must accept before merge.

## ADR-0008 — Vehicle data by VIN: vPIC plus manual values (accepted 2026-12-13)

**Context:** the owner wants the pilot to give wheel bolt torque and tyre pressure after a VIN is entered, and authorized network access to NHTSA vPIC. The offline-only rule of the pilot still stands for every other source.
**Decision:**
- one remote source, `https://vpic.nhtsa.dot.gov/api/vehicles`, free and without a key; no other remote call exists in the app;
- the vPIC answer is cached in Room (`vehicle_vin_cache`), keyed by VIN;
- the bundled `vin_cut` test database is read from the APK assets and seeded into `vin_wmi` once;
- torque and pressure come from `wheel_specs`, filled by manual entry with a mandatory source note;
- a missing number is `NULL`; nothing is zero-filled and nothing is guessed.
**Consequence:** the app now needs `android.permission.INTERNET` and one new runtime dependency (`kotlinx-serialization-json`, tree parsing, no compiler plugin). Search engines are not used: their APIs are closed or absent, and scraping breaks their terms. Because vPIC has no torque and no pressure, the two requested numbers depend on manual entry until a licensed database is bought.

## Pending decisions

- Package namespace confirmation (`io.github.chicagoist.wmp`) before the first published artifact.
- Release signing strategy (keystore location, CI secrets) — not needed for the pilot demonstration build.
- JUnit 4 vs JUnit 5: JUnit 4.13.2 is in use, 58 tests.
- Licensed source for pressure and torque (TecDoc, Autodata, Hella Gutmann, or the owner's workshop table).
