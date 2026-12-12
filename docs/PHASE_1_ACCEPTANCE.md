# Phase 1 Acceptance Report — Customer + optional Vehicle

**Status: accepted by the owner on 2026-12-12.** All fourteen gate criteria are evaluated as passing; the limitations in §3 and the four unconfirmed defaults in §4 stay on record. The decision itself is recorded in §6.

Before acceptance this document read: *"Phase 1 scope is implemented and the gate below is evaluated. Acceptance is the owner's decision; nothing in this document accepts the phase automatically."* That sentence is kept here only as history — the owner has since accepted the phase.

- Authorized: 2026-12-12, `docs/PHASE_1_AUTHORIZATION.md` §6 (first slice) and §7 (second increment).
- Reported: 2026-12-12.
- Accepted: 2026-12-12, §6 below and `docs/PHASE_1_AUTHORIZATION.md` §8.
- Gate criteria: [`../prompts/PHASE_1.md`](../prompts/PHASE_1.md) P1-01 … P1-14, unchanged.
- Branch `main`, repository `chicagoist/wmp-reifen-workshop-pilot`.

## 1. Gate table

| # | Criterion | Status | Evidence |
|---|---|---|---|
| P1-01 | Customer domain model exists and is tested | **Pass** | [`domain/model/Customer.kt`](../app/src/main/java/io/github/chicagoist/wmp/domain/model/Customer.kt), `CustomerValidatorTest` (5 tests), `RoomCustomerRepositoryTest` (4) |
| P1-02 | Vehicle domain model exists only within the approved scope | **Pass** | [`domain/model/Vehicle.kt`](../app/src/main/java/io/github/chicagoist/wmp/domain/model/Vehicle.kt), `VehicleValidatorTest` (4); no inspection, inventory or warehouse types |
| P1-03 | Optional customer/vehicle relationship is modeled correctly | **Pass** | `vehicles.customerId` nullable with `ON DELETE SET NULL` and an index ([schema](../app/schemas/io.github.chicagoist.wmp.data.local.WmpDatabase/1.json)); one customer has many vehicles; `a vehicle is linked to the selected customer and the fields are cleared` |
| P1-04 | Repository contracts are clear | **Pass** | [`domain/repository/CustomerRepository.kt`](../app/src/main/java/io/github/chicagoist/wmp/domain/repository/CustomerRepository.kt), [`VehicleRepository.kt`](../app/src/main/java/io/github/chicagoist/wmp/domain/repository/VehicleRepository.kt) — domain types only, `now` passed in |
| P1-05 | Room persistence implemented without domain leakage | **Pass** | `grep -rl "androidx.room\|android\." app/src/main/java/io/github/chicagoist/wmp/domain` → no matches; entities, DAOs and mapping live in `data/` |
| P1-06 | Migrations explicit and non-destructive | **Pass (schema v1 only)** | Schema exported to `app/schemas`; no `fallbackToDestructiveMigration()` anywhere; no migration exists yet because version 1 is the initial schema |
| P1-07 | UUID and UTC conventions followed | **Pass** | Typed `CustomerId`/`VehicleId` value classes over `UUID`; `Instant` supplied by the caller; no repository reads the system clock |
| P1-08 | Validation rules explicit and tested | **Pass** | One rule per entity (non-blank display name, non-blank description); normalization trims and blanks optional text to `null`; no invented legal or identity rules |
| P1-09 | UI remains minimal and within approved scope | **Pass** | One screen: customer list, create field, and the optional vehicles of the selected customer with an optional plate. No navigation, editing, archiving, search, theming or localisation |
| P1-10 | Relevant unit/data tests pass | **Pass** | `testDebugUnitTest`: **32 tests, 0 failures, 0 skipped** |
| P1-11 | Debug build succeeds | **Pass** | `assembleDebug`: APK 13,399,198 bytes, `io.github.chicagoist.wmp.debug`, `minSdk 26`, `targetSdk 37` |
| P1-12 | No unrelated business modules added | **Pass** | Single `:app` module; changes touch `domain`, `data`, `ui/customers` and the application shell only |
| P1-13 | Vault memory updated | **Pass** | `vault/WMP/04-Implementation-State.md`, `05-Testing-and-Builds.md`, `Daily/2026-12-12.md` |
| P1-14 | Commit/push status and limitations reported | **Pass** | Section 3 below; commit hashes are recorded in the vault note for the session |

## 2. Commands and outcomes

Run locally on 2026-12-12 with `./gradlew --no-daemon testDebugUnitTest assembleDebug lintDebug`:

| Check | Result |
|---|---|
| Build | **BUILD SUCCESSFUL in 4m 31s**, 54 tasks (18 executed, 36 up-to-date) |
| Unit tests | **32 tests, 0 failures** — validation 9, mapping 5, repositories 9, view model 9 |
| Lint | **0 errors, 2 warnings**: Gradle 9.9.4 exists; `kotlinx-coroutines-test` 1.9.0 while 1.11.0 exists |
| Schema | `app/schemas/io.github.chicagoist.wmp.data.local.WmpDatabase/1.json`, tables `customers` and `vehicles` |
| Manifest | packaged `application android:name="io.github.chicagoist.wmp.WmpApplication"` |

The coroutines warning is deliberate: `kotlinx-coroutines-test` is pinned to the `kotlinx-coroutines-core` version the build already resolves, and a newer test artifact than the core would be a mismatch rather than an upgrade.

## 3. What is not verified

- **No device and no emulator.** The screen has never been displayed. Layout, list behaviour, keyboard handling and the selected-customer panel are build-verified only.
- **No real SQLite.** Every test runs on the JVM: mapping is pure, the repositories are exercised through fake DAOs and the view model through an in-memory repository. DAO SQL, the foreign key and the index are proven by generated code and the schema JSON, not by execution.
- **No migration.** Schema version 1 is initial; the non-destructive claim is the absence of a destructive fallback, not a tested migration path.
- **No release signing.** Debug APK only.
- **No localisation.** UI strings are English literals inside the composables; the app has no resource-based translations yet.

## 4. Open decisions not covered by the acceptance

These four were recorded as agent defaults on 2026-12-12 (`docs/PHASE_1_AUTHORIZATION.md` §6) and the acceptance did not confirm them: namespace `io.github.chicagoist.wmp`, `minSdk 26`, JUnit 4.13.2, and Room schemas committed under `app/schemas`.

Accepting the gate was a decision about the phase's scope and evidence, not about these four. They remain agent defaults and are still the owner's call; the namespace is the only one that becomes expensive once a migration exists, and no migration exists yet.

## 5. What comes after the gate

Nothing in Phase 2 or later is authorized, and the acceptance did not change that. Candidate next work, each requiring its own approval: Vehicle editing and customer archiving, an instrumented Room test with an emulator in CI, or the first migration with a migration test.

## 6. Acceptance record

```text
Phase 1 accepted:        yes
Accepted by:             Valerii Dubkoff (owner), session instruction
Date:                    2026-12-12
Basis:                   gate table P1-01 … P1-14 in §1, commands and outcomes in §2
Scope accepted:          Customer and optional Vehicle domain model, repository contracts,
                         Room schema v1 with the exported schema, validation and mapping
                         tests, and one customer screen with the optional vehicle panel
Not covered:             the four agent defaults in §4 — namespace, minSdk, test framework,
                         schema location — were not confirmed and stay defaults
Carried limitations:     §3 in full — no device or emulator, no real SQLite, no migration,
                         no release signing, no localisation
Next phase:              not authorized; Phase 2 requires its own instruction
```

P1-06 is accepted as "schema v1 only": the non-destructive claim rests on the exported schema and the absence of `fallbackToDestructiveMigration()`, not on a tested migration. Acceptance does not upgrade that evidence.
