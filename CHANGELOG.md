# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- Repository governance: `README`, MIT `LICENSE`, `CONTRIBUTING`, `CODE_OF_CONDUCT`, `SECURITY`, issue forms, pull request template, `CODEOWNERS` and Dependabot configuration.
- CI workflow (Gradle wrapper validation, `assembleDebug`, `test`, `lintDebug`, documentation validation, artifact upload) and tag-driven demonstration release workflow.
- Canonical Obsidian vault at `vault/` with versioned settings, templates and the WMP project memory migrated from the former `project-memory/` mirror.
- Adaptive launcher icon (vector tyre, hub and spokes on a dark background, plus a monochrome layer) and the stable launcher label `WMP Reifen Pilot`.
- Explicit backup policy: `res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml` exclude every storage domain from cloud backup and device transfer, matching the local-first rule.
- `docs/PHASE_1_AUTHORIZATION.md`: the checklist the owner completes to authorize the first Phase 1 slice explicitly.
- Phase 1, first increment: `Customer` and `Vehicle` domain models with typed UUID identifiers and UTC timestamps, explicit validation and repository contracts.
- Room persistence: `customers` and `vehicles` tables (schema version 1, schema exported to `app/schemas`), mapping, DAOs and Room-backed repositories. `vehicles.customerId` is nullable and uses `ON DELETE SET NULL`, so a vehicle outlives the customer association as historical provenance.
- 23 JVM unit tests covering validation, normalization, entity/domain mapping and repository behaviour through a fake DAO.
- Minimal customer screen: `CustomersViewModel` holding one `StateFlow` of UI state, a Compose list with a create field, the manual `AppContainer` composition root and `WmpApplication`, hosted by `MainActivity` in place of the Phase 0 placeholder.
- Vehicle panel on the customer screen: selecting a customer shows its vehicles and a form that creates one with an optional registration plate. The customer link is always set from the selection, so the screen records provenance, never ownership.
- 9 JVM unit tests for the view model (customers and vehicles), bringing the suite to 32.
- `docs/PHASE_1_ACCEPTANCE.md`: the Phase 1 gate table (P1-01…P1-14) with evidence and limitations, ready for the owner's decision.
- Vehicle data by VIN (owner-instructed, outside the phase gates): a `Wheels by VIN` tab with the VIN field, the vehicle card and the two values the workshop needs — wheel bolt torque and tyre pressure.
- NHTSA vPIC lookup through `VpicClient` (`DecodeVinValuesExtended`, no key) with the answer cached per VIN in Room; the owner authorized this one remote source.
- The owner's `vin_cut` test database is bundled unmodified in `app/src/main/assets/vin_cut` and seeded into `vin_wmi` once, so a lookup without a network still returns the manufacturer, the plant country and the vehicle type.
- `WheelSpec` with append-only rows per make, model and optional model year, a mandatory source note and nullable numbers: a missing value stays missing. Manual entry types pressures in bar and stores kPa.
- `docs/VIN_LOOKUP.md`: the sources, the units, the reason the app does not call Google/Bing/Yahoo, and the limits of the feature.
- 26 more JVM unit tests (58 in total) for the VIN rules, the bundled CSV parser, the vPIC JSON reader, the repository and the view model.
- Camera VIN reading (owner-instructed): a `Read with the camera` button opens a CameraX preview and reads the number on the device with the bundled ML Kit text model. Nothing is stored or sent. The typed field remains the fallback.
- `VinTextFinder` in the domain: pure Kotlin that finds the VIN in the recognised text, applies the ISO 3779 alphabet (an OCR O is a zero, an I is a one), refuses a cut out of a longer run and uses the check digit only to rank candidates. 10 unit tests.
- The wheel values of a vehicle are shown on the customer's vehicle row: an optional VIN field, and torque plus front and rear pressure for every vehicle whose VIN has stored values. The row updates when a value is added on the VIN screen.
- `VehicleValidator` rejects a typed VIN that breaks the 17-character rule or contains I, O or Q, and `Vehicle` carries the VIN as a value object.
- Room schema 3 with an explicit `MIGRATION_2_3` that adds the nullable `vehicles.vin` column; the exported schema 3 matches it.
- Tests are 78 in total: 20 more for the camera text finder, the VIN field on a vehicle, the mapping and the customer view model.
- Separate wheel data fields (owner-instructed): tyre size, bolt count, body type and fuel type next to the torque and the two pressures. Model year, body type, fuel type and bolt count are closed lists with a `Not specified` entry; make and model stay editable, so a vehicle that vPIC cannot name can still be recorded.
- A `Where to look` hint in the manual form: tyre sidewall, door-frame and fuel-flap label, owner's manual, manufacturer portal, registration document and the workshop journal.
- `docs/DATA_SOURCE_REQUESTS.md`: contact addresses of TecAlliance, Autodata, HaynesPro and Hella Gutmann, their trial terms, and a ready message in German and English that asks for a trial, a price, and an advertising-funded model.
- Room schema 4 with `MIGRATION_3_4`, which adds the nullable `bodyType`, `fuelType`, `tyreSize` and `boltCount` columns to `wheel_specs`; the exported schema 4 matches it.
- `WheelSpecValidator` now needs the make and the model, and accepts a tyre size or a bolt count as a stored value. 7 more unit tests for these rules, plus the view-model and repository cases for the new fields.
- Backup by file (owner-instructed): a `Data` tab exports customers, vehicles, the VIN cache and wheel values to one readable JSON file through the system file picker, and imports a file from another phone. The import merges in one transaction: newer records win, a car with the same VIN stays one car, wheel values are append-only, nothing is deleted, and the second import of the same file changes nothing.
- `BackupMerger` in the domain holds every merge rule; `BackupJson` names the format, the format version and the Room schema version, so a file from a newer app is refused instead of being read with missing fields. 19 unit tests cover the merge and the format.
- `docs/BACKUP.md`: the file content, the merge table, the limits and the privacy note.
- Every field on both screens now carries a hint: a grey example inside the empty field and one line under it that says what to enter and where to find it. The dropdowns show the same line under the button.
- A vehicle row on the customer screen now shows a number, the owner and `VIN: not entered` when the VIN is missing, so three cars with the same description can be told apart.
- A vehicle now needs a VIN or a registration plate: `VehicleValidator` rejects a draft with a description only, and the form marks both fields.
- Customer names and vehicles can be changed in place, and both can be deleted: `update` and `delete` on the two repository contracts, matching DAO methods, `Edit` and `Delete` buttons, and a confirm dialog before anything is removed. A change keeps the identifier, the customer link and the creation time; a deleted customer leaves its vehicles in the app without an owner.
- 21 more JVM unit tests (109 in total) for the identifier rule, the change path and the delete path.
- `scripts/check-authorship.py`: fails on a tool footer, a co-author trailer from software, or a foreign author in a commit message, and on an authorship credit in a note. `PROJECT_RULES.md` §5 names the owner as the only author of every commit, push, pull request and release.
- German and English user interface (owner-instructed): every visible sentence moved out of the Compose code into `res/values/strings.xml` (English, the default) and `res/values-de/strings.xml` (German), so    the app follows the language of the phone. 185 strings and 2 plurals in each language.
- `UiText`: the screens keep a sentence as a resource, a counted resource, or a raw line that came from a data source, so no English wording is left in the view models. Validation messages, the import report and the camera texts follow the same path.
- Body types and fuel types are shown in the phone language; the stored value stays the enum name, so the database does not change. Pressures and counts use the separators and the plural form of the locale.

### Fixed

- The `Wheels by VIN` tab could not be tapped on a device or an emulator. The app draws edge to edge, and the tab row sat entirely under the status bar, which took the touches. `MainActivity` now applies `safeDrawingPadding()` to its content column, so the tab row starts below the status bar and the content ends above the navigation bar.

### Changed

- Jekyll article standard: every article is German at B2 or lower, in the owner's first person and in the `README.md` structure, with one closing article per phase. The rule is in `PROJECT_RULES.md` §6 and `jekyll/DAILY_REPORTS.md`, and all six staged posts were rewritten.
- Phase 1 accepted by the owner on 2026-12-12 after the gate report; the decision is recorded in `docs/PHASE_1_ACCEPTANCE.md` §6 and `docs/PHASE_1_AUTHORIZATION.md` §8. Phase 2 is not authorized.
- `actions/upload-artifact` 4 → 7; the Node.js 20 deprecation notice from the artifact steps is gone.
- Removed the redundant launcher activity label in favour of the application label.
- `gradle/actions/wrapper-validation` 4 → 6, so wrapper validation runs on `node24`; the Node.js 20 notice is gone from that step.
- New build dependencies: Room 2.8.5, KSP 2.3.15 (annotation processing), JUnit 4.13.2 and kotlinx-coroutines-test 1.9.0 (unit tests only), plus `androidx.lifecycle:lifecycle-viewmodel-compose` 2.11.1 for the screen's view model, and kotlinx-serialization-json 1.8.1 for the vPIC answer.
- Room schema 2 with an explicit `MIGRATION_1_2` and no destructive fallback; the migration SQL matches the exported schema.
- The manifest now asks for `android.permission.INTERNET`, because the VIN screen calls vPIC; every other screen still works offline.
- The manifest also asks for `android.permission.CAMERA`, with `<uses-feature android:required="false">`, so a device without a camera can still install the app.
- New build dependencies: CameraX 1.7.0 (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`), `com.google.mlkit:text-recognition` 16.0.1 with its model bundled in the APK, and `androidx.lifecycle:lifecycle-runtime-compose` 2.11.1 for the lifecycle owner in the camera preview.
- `describeVin` and the value formatting moved to `ui/vin/VinTexts.kt`, so the VIN screen and the customer screen show the same sentences and the same units.
- `MainActivity` hosts two screens behind a `PrimaryTabRow` instead of one, without adding a navigation library.

## [0.1.0] — 2026-12-11

Phase 0: build baseline.

### Added

- Android application skeleton: Gradle wrapper, AGP 9.5.3, built-in Kotlin (Compose plugin 2.5.0), Compose BOM 2026.12.00.
- Single `:app` module with namespace `io.github.chicagoist.wmp`, `minSdk 26`, `compileSdk 37.2`, `targetSdk 37`.
- Placeholder Compose screen stating the Phase 0 status.
- `docs/BUILD_BASELINE.md`: environment, versions, failed attempts and Phase 0 gate results.
- Version catalog (`gradle/libs.versions.toml`) and repository Git configuration.

### Changed

- Gradle wrapper 9.6.0 → 9.9.3 and Kotlin Compose plugin 2.4.20 → 2.5.0.
- CI actions: `actions/checkout` 4 → 7, `actions/setup-java` 5 → 6, `actions/setup-python` 5 → 7, `android-actions/setup-android` 3 → 4.

### Notes

- No business features. No Room, Hilt, WorkManager, Retrofit or test framework yet.
- Debug APK verified to build; never installed on a device or emulator.

[Unreleased]: https://github.com/chicagoist/wmp-reifen-workshop-pilot/compare/v0.1.0...HEAD
[0.1.0]: https://github.com/chicagoist/wmp-reifen-workshop-pilot/releases/tag/v0.1.0
