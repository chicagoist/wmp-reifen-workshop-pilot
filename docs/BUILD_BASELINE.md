# WMP Phase 0 — Repository, Environment and Build Baseline

**Date:** 2026-12-11
**Author:** Valerii Dubkoff (chicagoist)
**Scope:** Phase 0 only — inspection, build baseline, minimal justified skeleton, verification, report.
**Non-goals executed:** no Customer, Vehicle, Inspection, Inventory, Warehouse, Collection, Disposal, backend, sync, auth, or SDK features.

> Status words used below: **Done**, **Verified**, **Not verified**, **Blocked**.
> Planned work is never reported as completed.

---

## 1. Starting state of the repository

The working directory contained the documentation handoff package only:

```text
PROJECT_RULES.md
README.md
docs/            ARCHITECTURE.md, DOMAIN_MODEL.md, WAREHOUSE_WORKFLOWS.md,
                 WMP_Documentation_Pack_v1.2.md, DELIVERY_CONTRACT.md
jekyll/          DAILY_REPORTS.md
obsidian/        OBSIDIAN_PROJECT_MEMORY.md, templates/
prompts/         PHASE_0.md, PHASE_1.md
```

Facts found:

- **No Git repository** existed (`git status` → `fatal: not a git repository`), therefore no branch, remote, or commits.
- **No Android/Gradle project** existed: no `settings.gradle(.kts)`, no `build.gradle(.kts)`, no `app/` module, no source files, no tests.
- `README.md` correctly states the package describes intended architecture and does not claim implementation. That matched reality.

Consequence: Phase 0 had to create the first buildable skeleton, because a build baseline cannot be established for a repository with no build.

## 2. Environment facts

| Item | Fact |
|---|---|
| OS | Linux (4 cores, 15 GiB RAM) |
| Default JVM | OpenJDK **25.0.2** (full JDK, has `javac`) |
| Other JVMs present | Debian OpenJDK 17 (**JRE only, no `javac`**), Zulu 8/11/17/21 |
| JDK used for builds | Zulu 17 (full JDK) |
| System Gradle | **4.4.1** (2012) — unusable for Android |
| Gradle used | Wrapper **9.6.0** (`gradle/wrapper/gradle-wrapper.properties`) |
| Android SDK at start | Only `platform-tools` under `/usr/lib/android-sdk` (not writable); no platform, no build-tools, no `sdkmanager`, no `ANDROID_HOME` |
| Android SDK used | Project-local `.android-sdk/` (git-ignored): `cmdline-tools/latest`, `platforms;android-36`, `platforms;android-37.0`, `platforms;android-37.2`, `build-tools;36.0.0`, `build-tools;37.0.0`, `platform-tools` |
| Network | Maven Central, Google Maven, Gradle distributions reachable |

Environment limitations that are **not** source-code problems:

- Debian's `java-17-openjdk-amd64` is a JRE; Gradle fails with
  `Toolchain installation ... does not provide the required capabilities: [JAVA_COMPILER]`.
  A full JDK 17+ must be selected as `JAVA_HOME`.
- Gradle 8.x cannot run on JDK 25, so the wrapper is pinned to Gradle 9.6.0, which supports JDK 25 and JDK 17.

## 3. Selected toolchain (verified, not guessed)

All versions were resolved from Google Maven / Maven Central metadata and the official AGP compatibility table on the day of execution.

| Component | Version | Reason |
|---|---|---|
| Android Gradle Plugin | **9.5.3** | Latest stable 9.x; requires Gradle ≥ 9.6.0 |
| Gradle | **9.6.0** | Minimum for AGP 9.5; runs on JDK 17–26 |
| Kotlin (via built-in Kotlin) | **2.4.20** | Selected through `org.jetbrains.kotlin.plugin.compose`; AGP 9 ≥ 9.6 defaults to 2.4.20 and requires KGP ≥ 2.2.10 |
| `compileSdk` / `compileSdkMinor` | **37.2** | Compose 1.13.1 artifacts require compiling against API 37.1+ |
| `targetSdk` | 37 | Matches compile SDK |
| `minSdk` | 26 | Conservative pilot floor; not a business decision, revisitable |
| Compose BOM | **2026.12.00** | Latest stable BOM |
| activity-compose | 1.13.0 | Latest stable |
| core-ktx | 1.19.1 | Latest stable |
| lifecycle-runtime-ktx | 2.11.1 | Latest stable |
| Java source/target | 17 | AGP 9 minimum |

Approaches that were tried and rejected with evidence (all failures recorded):

1. **AGP 8.13.2 + compileSdk 36** → failed: `androidx.core:core-ktx:1.19.1 requires Android Gradle plugin 9.1.0 or higher`.
2. **AGP 9.5.3 + compileSdk 37.0** → failed: Compose 1.13.1 requires compiling against **API 37.1 or later**.
3. **AGP 9.5.3 + compileSdk 37.2** → succeeded.

AGP 9 has **built-in Kotlin**, so `org.jetbrains.kotlin.android` is not applied; only `com.android.application` and `org.jetbrains.kotlin.plugin.compose` are used.

## 4. Files created (minimal, justified)

| File | Why it is necessary |
|---|---|
| `settings.gradle.kts` | Single-module build, repositories, root project name |
| `build.gradle.kts` | Root plugin declarations (`apply false`) |
| `gradle.properties` | JVM args, AndroidX, non-transitive R classes |
| `gradle/libs.versions.toml` | One place for the verified versions above |
| `gradle/wrapper/*`, `gradlew`, `gradlew.bat` | Reproducible Gradle 9.6.0 |
| `app/build.gradle.kts` | App module, Compose enabled, no business dependencies |
| `app/proguard-rules.pro` | Referenced by the release block; intentionally empty |
| `app/src/main/AndroidManifest.xml` | One launcher activity, no permissions; backup disabled via `allowBackup="false"`, `android:fullBackupContent` and `android:dataExtractionRules` |
| `app/src/main/res/values/strings.xml` | Single `app_name` string |
| `app/src/main/java/io/github/chicagoist/wmp/MainActivity.kt` | Compose shell with a placeholder text only |
| `.gitignore` | Excludes build output, `local.properties`, `.android-sdk/`, keystores, IDE files |

Package convention: `io.github.chicagoist.wmp` — derived from the author's real GitHub identity, not an invented company domain. Intended package layout for later phases (documented, **not** created as empty stubs): `wmp/core`, `wmp/domain`, `wmp/data`, `wmp/platform`, `wmp/ui`.

Deliberately not created: Hilt, Room, WorkManager, Retrofit, navigation, theme system, test infrastructure, Gradle submodules. They are added when a concrete need exists (`PROJECT_RULES.md` §7, `docs/ARCHITECTURE.md`).

## 5. Verification commands and exact results

Run with `JAVA_HOME` pointing to a full JDK 17 and `local.properties` → `sdk.dir=<project>/.android-sdk`.

| # | Command | Result |
|---|---|---|
| 1 | `./gradlew --version` | **PASS** — Gradle 9.6.0, Launcher JVM 17 |
| 2 | `./gradlew assembleDebug` | **PASS** — `BUILD SUCCESSFUL in 1m 11s`; APK produced |
| 3 | `./gradlew test` | **PASS (no tests)** — `testDebugUnitTest NO-SOURCE`, `BUILD SUCCESSFUL` |
| 4 | `./gradlew lintDebug` | **PASS** — `BUILD SUCCESSFUL in 5m 47s`; 0 errors, 5 warnings (`RedundantLabel`, `DataExtractionRules`, `MissingApplicationIcon`, `NewerVersionAvailable`, `AndroidGradlePluginVersion`) |

Artifact: `app/build/outputs/apk/debug/app-debug.apk` (≈13.0 MB), application ID `io.github.chicagoist.wmp.debug` for the debug variant.

Failures encountered and fixed during the same session (kept here for honesty and reproducibility):

- `Toolchain ... does not provide [JAVA_COMPILER]` → switched `JAVA_HOME` from the Debian JRE to a full JDK.
- `checkDebugAarMetadata` failures for core-ktx 1.19.1 / Compose 1.13.1 → toolchain upgrade to AGP 9.5.3 and compileSdk 37.2.
- Kotlin compile error: `Unresolved reference 'Arrangement'` → wrong import (`layout.arrangement`), corrected to `layout.Arrangement`.

## 6. Phase 0 acceptance gate

| Gate | Status | Evidence |
|---|---|---|
| P0-01 repository structure inspected and documented | **Done** | §1 |
| P0-02 Git state inspected; existing changes preserved | **Done** | No repository and no uncommitted work existed; nothing was overwritten |
| P0-03 JDK/Gradle/Android SDK facts recorded | **Done** | §2 |
| P0-04 baseline build attempted with exact result | **Done** | §5 |
| P0-05 existing tests attempted where available | **Done** — none existed, `test` runs `NO-SOURCE` | §5 |
| P0-06 actual dependency/tool versions recorded | **Done** | §3 |
| P0-07 no business features implemented | **Done** | Only a placeholder screen |
| P0-08 no speculative backend/cloud/plugin infrastructure | **Done** | No such dependencies |
| P0-09 changes minimal and justified | **Done** | §4 |
| P0-10 post-change build/checks pass | **Done** | §5 |
| P0-11 diff reviewed; no secrets or unrelated files | **Done** | `local.properties` and `.android-sdk/` are ignored |
| P0-12 project memory updated or blocker documented | **Done** — session notes recorded; the vault now lives in `vault/WMP/` |
| P0-13 commit/push | **Blocked at the time** — no Git repository and no configured remote existed; a local repository was initialized and committed, and the remote was added later the same day (§9) |
| P0-14 final Phase 0 report delivered | **Done** | this document + session report |

## 7. Known limitations

- No application tests exist, so `test` is green only in the `NO-SOURCE` sense. Domain logic tests start with Phase 1.
- No emulator or physical device run was performed; the APK is build-verified, not UI-verified.
- The build depends on machine-local paths (`local.properties`, chosen `JAVA_HOME`); CI was added later the same day (§9).
- `minSdk 26`, `targetSdk 37`, no signing configuration, no app icon — all Phase 0 defaults.
- The package directory is the project root; Gradle files and the `app/` module must move together if the layout ever changes.
- Backup is disabled by policy: `res/xml/backup_rules.xml` (API 26–30) and `res/xml/data_extraction_rules.xml` (API 31+) exclude every storage domain, and `allowBackup="false"` stays (§12). Export is an explicit future decision.

## 8. Phase 1 prerequisites

1. Explicit user authorization for Phase 1 (Customer + Vehicle foundation).
2. A decision on the canonical repository root and remote, so commits can be pushed under `PROJECT_RULES.md` §5.
3. Confirmation of the package namespace (`io.github.chicagoist.wmp`) before domain code exists.
4. Agreed acceptance criteria for the first Phase 1 vertical slice.

## 9. Addendum — 2026-12-11, later the same day

Phase 0 findings were acted on after the gate report:

- **Remote:** private repository `chicagoist/wmp-reifen-workshop-pilot` on branch `main`; commits are pushed there.
- **CI:** `.github/workflows/ci.yml` runs wrapper validation, `assembleDebug`, `test`, `lintDebug`, documentation validation and a tracked-local-file guard; `.github/workflows/release.yml` publishes a debug-signed demonstration APK for `v*.*.*` tags.
- **Memory:** the historical `project-memory/` mirror was migrated to the canonical vault at `vault/WMP/`.
- **Licensing:** the project is released under the MIT License.

This addendum records later facts. The gate table in §6 preserves the status each gate had when Phase 0 was reported.

## 10. Addendum — demonstration release `v0.1.0`

The tag-driven `Release` workflow was untested when Phase 0 closed. An annotated tag `v0.1.0` was created on `1509467` and pushed on 2026-12-11, and the workflow ran successfully (run `48886336834`, 55s): `test`, `lintDebug`, `assembleDebug`, artifact collection, `gh release create`.

The published asset was downloaded and checked independently of the workflow log:

| Fact | Value |
|---|---|
| Asset | `wmp-reifen-workshop-pilot-v0.1.0-debug.apk` |
| Size | 13,032,783 bytes |
| SHA-256 | `2c353ae040b334a46b0cfae89a78a97c0a256018d62ac3d5ff3edce3db0c911b` |
| Package | `io.github.chicagoist.wmp.debug` |
| Versions | `versionCode 1`, `versionName 0.1.0-phase0-debug` |
| SDK | `minSdk 26`, `targetSdk 37`, `compileSdk 37` |
| Signature | V2, `CN=Android Debug` |

Limitation: the APK is debug-signed because no keystore or signing secret exists, and it was not installed on a device or emulator.

## 11. Addendum — 2026-12-12, repository hardening

- `actions/upload-artifact` was bumped 4 → 7 in `ci.yml` after the October 2026 release of the action; this replaces the update that had been closed as PR #5 because its branch predated the SDK setup fix.
- The application gained an adaptive launcher icon and keeps the launcher label defined once, on `<application>`; `MissingApplicationIcon` and `RedundantLabel` are therefore gone.
- `docs/PHASE_1_AUTHORIZATION.md` records the decisions the owner must take before Phase 1 can start. It is a checklist, not an authorization.

The lint warnings that remain are unrelated to these changes: a newer Gradle/Kotlin version notice and the deprecated `android:allowBackup` attribute, each requiring a separate decision. The backup decision was taken later the same day (§12).

## 12. Addendum — backup policy and action runtime

The deprecated `android:allowBackup` warning was resolved by implementing the policy instead of suppressing it:

- `res/xml/backup_rules.xml` (`android:fullBackupContent`, Android 11 and lower) and `res/xml/data_extraction_rules.xml` (`android:dataExtractionRules`, Android 12 and higher) exclude the `root`, `file`, `database`, `sharedpref` and `external` domains, for cloud backup and device transfer alike. `allowBackup="false"` stays: it still governs cloud backup below Android 12 and records the intent next to the rules.
- Rationale: WMP is local-first, so workshop, customer and inventory data must not leave the device through system backup or device-to-device transfer. A future export feature will be explicit product functionality, not OS backup.
- Verified: `lintDebug` and `assembleDebug` pass; lint is **0 errors, 1 warning** (only the newer-Gradle notice). `aapt2 dump xmltree` shows `allowBackup=false`, `fullBackupContent=@xml/backup_rules` and `dataExtractionRules=@xml/data_extraction_rules` in the packaged manifest, and both XML resources are in the APK.
- `gradle/actions/wrapper-validation` 4 → 6 in `ci.yml` (the v6 major runs on `node24` with unchanged inputs). `gradle/actions/setup-gradle` remains at v4 (`node20`); moving it to v6 is a separate change.

## 13. Addendum — 2026-12-12, Phase 1 opened

The owner authorized Phase 1 in session and the record was written into [`PHASE_1_AUTHORIZATION.md`](PHASE_1_AUTHORIZATION.md) §6: slice B (Customer + optional Vehicle), no UI in the first increment, JUnit 4, schema exported to `app/schemas`. The namespace, `minSdk 26` and the schema-export location were not specified by the owner and are recorded there as agent defaults, not as owner decisions.

Added in this increment:

- Domain: `Customer`, `Vehicle`, typed `UUID` value classes, `CustomerValidator`/`VehicleValidator`, and the `CustomerRepository`/`VehicleRepository` contracts.
- Data: `CustomerEntity`/`VehicleEntity`, DAOs, `WmpDatabase` (schema version 1, `exportSchema = true`, no destructive fallback), mapping and Room-backed repositories.
- Tooling: Room 2.8.5 via KSP 2.3.15 (KSP is decoupled from the Kotlin version; KSP 2.3.15 accepts AGP 9 built-in Kotlin). JUnit 4.13.2 for JVM unit tests.

Verification (local, `./gradlew --no-daemon testDebugUnitTest assembleDebug lintDebug`):

| Check | Result |
|---|---|
| Build | **BUILD SUCCESSFUL in 5m 52s**, 54 tasks |
| Unit tests | 23 tests, **0 failures, 0 errors, 0 skipped** |
| Lint | **0 errors, 1 warning** (`AndroidGradlePluginVersion`, Gradle 9.9.4) |
| Schema export | `app/schemas/io.github.chicagoist.wmp.data.local.WmpDatabase/1.json`, tables `customers` and `vehicles`, nullable `customerId` with `ON DELETE SET NULL` and an index on it |
| APK | 13,334,987 bytes; `io.github.chicagoist.wmp.debug`, `minSdk 26`, `targetSdk 37` |

Not verified: no DAO test runs against a real SQLite database — the tests use a fake DAO and pure mapping, and an instrumented test would need an emulator this machine does not have. No screen reads or writes the new tables, because the increment ships no UI.

## 14. Addendum — 2026-12-12, Phase 1 second increment: one customer screen

The owner authorized a further increment and left the choice between a minimal screen and a use case. The screen was taken: a use case over the current repository would only forward calls that already carry the validation rule.

Added:

- Presentation: `ui/customers/CustomersViewModel` (one `StateFlow<CustomersUiState>`, `onNameChange`, `createCustomer`; the view model holds no domain rule, it renders the repository's verdict) and `ui/customers/CustomersScreen` with `CustomersRoute`.
- Composition: `WmpApplication` with a lazily built `AppContainer` (database and `customerRepository`), declared in the manifest; `MainActivity` hosts `CustomersRoute` instead of the Phase 0 placeholder.
- Tooling: `androidx.lifecycle:lifecycle-viewmodel-compose` 2.11.1 and `kotlinx-coroutines-test` 1.9.0 (tests only).

Verification (local, `./gradlew --no-daemon testDebugUnitTest assembleDebug lintDebug`):

| Check | Result |
|---|---|
| Build | **BUILD SUCCESSFUL in 3m 2s**, 54 tasks (8 executed, 46 up-to-date) |
| Unit tests | **27 tests, 0 failures**; `CustomersViewModelTest` adds 4 |
| Lint | **0 errors, 2 warnings**: newer Gradle 9.9.4, and `kotlinx-coroutines-test` 1.9.0 while 1.11.0 exists |
| APK | 13,368,037 bytes; packaged manifest declares `application android:name="io.github.chicagoist.wmp.WmpApplication"` |

`kotlinx-coroutines-test` is pinned to 1.9.0 on purpose: that is the `kotlinx-coroutines-core` version the existing dependencies already resolve to, and a test artifact newer than the core would be a mismatch rather than an upgrade. The warning is the price of the pin, not an oversight.

Not verified: the screen has not been seen on a device or emulator — no device is attached and no emulator image is installed — so layout, keyboard behaviour and the empty state are build-verified only. The view model is tested on the JVM with `StandardTestDispatcher` and an in-memory repository, not against Room.

## 15. Addendum — 2026-12-12, Phase 1 closed at the gate

The optional vehicle half of the phase was added to the same screen: selecting a customer opens its vehicles and a form that creates one with an optional registration plate. The customer id always comes from the selection, so the screen records provenance rather than ownership, and a vehicle can still exist without a customer in the domain.

Verification (local, `./gradlew --no-daemon testDebugUnitTest assembleDebug lintDebug`):

| Check | Result |
|---|---|
| Build | **BUILD SUCCESSFUL in 4m 31s**, 54 tasks (18 executed, 36 up-to-date) |
| Unit tests | **32 tests, 0 failures**; `CustomersViewModelTest` now holds 9 |
| Lint | **0 errors, 2 warnings** (newer Gradle; pinned `kotlinx-coroutines-test`) |
| APK | 13,399,198 bytes |
| Layer check | `grep -rl "androidx.room\|android\." app/src/main/java/io/github/chicagoist/wmp/domain` → no matches |

The gate table with evidence for P1-01 … P1-14 is [`PHASE_1_ACCEPTANCE.md`](PHASE_1_ACCEPTANCE.md). Phase 1 acceptance itself is the owner's decision.
