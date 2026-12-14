---
type: wmp-implementation-state
project: WMP
phase: 1
status: in-progress
updated: 2026-12-14
tags:
  - wmp
  - implementation-state
---

# WMP — Implementation State

Updated: 2026-12-13

## Done (Phase 0)

- Android project skeleton: Gradle 9.9.3 wrapper, AGP 9.5.3, Kotlin Compose plugin 2.5.0 (built-in Kotlin), Compose BOM 2026.12.00.
- Single `:app` module, namespace `io.github.chicagoist.wmp`, `minSdk 26`, `compileSdk 37.2`, `targetSdk 37`.
- One `MainActivity` showing a static Phase 0 placeholder; no permissions. Backup is disabled by policy: `allowBackup="false"`, `res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml` exclude every storage domain from cloud backup and device transfer.
- `.gitignore` covers build output, `local.properties`, `.android-sdk/`, keystores; CI rejects those files if they become tracked.
- `docs/BUILD_BASELINE.md` records environment, versions, failures, and gate status.
- Repository governance: README, LICENSE (MIT), CONTRIBUTING, CODE_OF_CONDUCT, SECURITY, CHANGELOG, issue forms, pull request template, CODEOWNERS, Dependabot, `.editorconfig`.
- CI: wrapper validation, `assembleDebug`, `test`, `lintDebug`, documentation front-matter validation, article link checking, artifact upload. Release workflow produces a debug-signed demonstration APK for `v*.*.*` tags.
- Demonstration release `v0.1.0` published by the tag-driven workflow: GitHub Release with `wmp-reifen-workshop-pilot-v0.1.0-debug.apk` (13,032,783 bytes), `versionName 0.1.0-phase0-debug`, `versionCode 1`, signed with the standard Android Debug certificate.
- Canonical Obsidian vault at `vault/` with the reference vault's settings and community plugin set; memory notes migrated from the former `project-memory/` mirror.
- The vault was opened in Obsidian 1.15.1: daily notes, templates and all eight community plugins load and behave as configured; credential-dependent features stay unconfigured.
- Adaptive launcher icon (vector tyre/hub/spokes, dark background, monochrome layer) and one launcher label `WMP Reifen Pilot`; the redundant activity label is gone.
- Backup policy implemented explicitly for both API ranges, so the deprecated `android:allowBackup` lint warning is resolved rather than suppressed. Lint: 0 errors, 1 reviewed warning (newer Gradle available).
- `actions/upload-artifact` 4 → 7 on `main`, exercised successfully by CI run `48900266256`.
- `docs/PHASE_1_AUTHORIZATION.md`: the owner checklist. On 2026-12-12 the owner authorized Phase 1 in session and the record was filled in (§6): slice B, no UI, JUnit 4, schema export. Namespace, `minSdk 26` and the schema location are marked in the document as agent defaults pending owner confirmation.

## Done (Phase 1, first increment — 2026-12-12)

- Domain: `Customer` (id, display name, notes, created/updated UTC timestamps) and `Vehicle` (id, optional customer link, description, optional plate, timestamps). Typed `CustomerId`/`VehicleId` value classes over `UUID`.
- Validation: a customer requires a non-blank display name; a vehicle requires a non-blank description. Input is trimmed and blank optional text becomes `null`. No legal or identity rules were invented.
- Repository contracts in Domain (`CustomerRepository`, `VehicleRepository`) speaking only in domain types; `now` is passed in by the caller.
- Room: `customers` and `vehicles` tables, schema version 1 exported to `app/schemas`, `vehicles.customerId` nullable with `ON DELETE SET NULL` plus an index, `OnConflictStrategy.ABORT` on inserts, no `fallbackToDestructiveMigration()`.
- Data: entity/domain mapping, DAOs, `WmpDatabase`, `RoomCustomerRepository`, `RoomVehicleRepository`. Repositories validate before writing, so a rejected draft never reaches SQLite.
- Build: Room 2.8.5, KSP 2.3.15, JUnit 4.13.2.
- Tests: 23 JVM unit tests (validation 9, mapping 5, repository 9) — all green.

## Done (Phase 1, second increment — 2026-12-12)

- The owner authorized one more increment, choosing between a minimal screen and a use case. The screen was taken: a use case over the existing repository would only forward calls that already carry the rule.
- Presentation: `ui/customers/CustomersViewModel` with one `StateFlow<CustomersUiState>` (`customers`, `nameInput`, `nameRequired`), `onNameChange` and `createCustomer`. The view model holds no validation rule: it sends the draft to the repository and renders the verdict.
- UI: `CustomersScreen` (title, name field with a required hint, `Add customer` button, list or empty state) and `CustomersRoute`, which builds the view model through `viewModelFactory` from the repositories passed in.
- Vehicle panel: tapping a customer opens its vehicles (`observeVehiclesOf` through `flatMapLatest`), a description field with the required hint, an optional registration-plate field and `Add vehicle`. The customer id always comes from the selection, so the panel records provenance, not ownership; tapping the same customer again closes it.
- Composition: `WmpApplication` + `AppContainer` (lazy `WmpDatabase` and `RoomCustomerRepository`), declared as `android:name` in the manifest; `MainActivity` hosts `CustomersRoute` instead of the Phase 0 placeholder.
- Build: `androidx.lifecycle:lifecycle-viewmodel-compose` 2.11.1; `kotlinx-coroutines-test` 1.9.0 for JVM tests only, pinned to the coroutines version the build already resolves.
- Tests: `CustomersViewModelTest` adds 9, so the suite is 32.
- Gate report `docs/PHASE_1_ACCEPTANCE.md`: P1-01 … P1-14 with evidence and limitations. Phase 1 was accepted by the owner on 2026-12-12 (§6 of that report).

## Done (article standard — 2026-12-13)

- `PROJECT_RULES.md` §6 and `jekyll/DAILY_REPORTS.md` now require German at level B2 or lower, the typical mistakes of a B2 learner, the owner's first person, and the structure of `README.md`.
- Each phase has one closing article: `2026-12-11-wmp-phase-0-build-baseline.md` (Phase 0) and `2026-12-12-wmp-phase-1-gate.md` (Phase 1), both with a `## Phase-Abschluss` table.
- All six staged posts were rewritten in German; filenames, dates, categories and tags are unchanged, so the published URLs keep their paths.
- Checks: front-matter validator 15 files / 0 failures; lychee 62 checks / 49 unique / 0 errors; local site build 2.588 s with all six pages generated; no Cyrillic left in `jekyll/_posts`.
- Published on 2026-12-13 after the owner authorized it: site commit `c6d2369` on `gh-pages` (`chicagoist/chicagoist.github.io`), copied from `jekyll/_posts` into the site root `docs/_posts`; local build with `TZ=UTC` exited 0 and all six live pages answer 200 with German titles. The phase 1 closing article is live for the first time.

## Done (vehicle data by VIN — 2026-12-13, owner-instructed)

Not a phase increment: the owner asked for this feature directly and authorized network access to NHTSA vPIC.

- Domain: `Vin` (17 characters, no I/O/Q; the check digit is a hint, not a rejection), `VehicleData`, `WheelSpec` + `WheelSpecDraft` + `WheelSpecValidator`, `VinDecoder` contract, `VinLookupOutcome`, `VehicleDataRepository`.
- Data: Room schema **2** with `MIGRATION_1_2` (no destructive fallback): `vin_wmi`, `vehicle_vin_cache`, `wheel_specs` (append-only, index on make+model). Schema exported to `app/schemas/…/2.json`; the migration SQL matches it.
- Bundled test database: the owner's `vin_cut` test variant is copied unmodified into `app/src/main/assets/vin_cut` (6 WMIs: WBY, WBS, JM1, JM2, JM3, JC1 — BMW and Mazda). `VinCutParser` reads four of its CSVs; the rows are seeded into `vin_wmi` once, `INSERT OR IGNORE`.
- Remote: `VpicClient` calls `DecodeVinValuesExtended` with `HttpURLConnection`; every failure becomes `Unavailable("…")`. No Retrofit/OkHttp, no key, no other remote source.
- Cache: a cached VIN answers without a network call; only vPIC answers are cached, so a network failure is retried on the next lookup.
- UI: second tab `Wheels by VIN` (`ui/vin`), VIN field, vehicle card, the two requested values with their source and entry date, and a manual-entry form (torque in N·m, pressures typed in bar, stored in kPa, source note required).
- Manifest: `android.permission.INTERNET`. Dependency: `kotlinx-serialization-json` 1.8.1 (tree parsing, no compiler plugin).
- Tests: 58 in total (+26): `VinTest` 4, `VinCutParserTest` 3 (one reads the real bundled CSVs), `VpicParserTest` 3, `RoomVehicleDataRepositoryTest` 9, `VinViewModelTest` 7.

## Done (camera VIN and wheel values on the customer row — 2026-12-13, owner-instructed)

Still not a phase increment: two owner requests on top of the VIN feature.

- Camera: `ui/vin/VinCameraScanner` binds CameraX 1.7.0 (preview + `ImageAnalysis`) and reads the frame text with `com.google.mlkit:text-recognition` 16.0.1, whose model is bundled in the APK. Frames are closed in memory; nothing is stored or sent. A denied permission falls back to the typed field.
- Domain: `VinTextFinder` — ISO 3779 alphabet, an OCR O is a zero and an I is a one, spaces dropped, any other character ends a candidate, at least one digit required, check digit used only to rank. Ten unit tests.
- `Wheels by VIN`: a `Read with the camera` button opens the scanner and fills the VIN field; the field stays editable before the lookup.
- Customer's vehicle: optional `vin` on `Vehicle` (`Vin` value object), `VehicleValidationError.InvalidVin`, a VIN field in the vehicle panel, and one line per vehicle with bolt torque, front and rear pressure.
- Room schema **3** with `MIGRATION_2_3` (`ALTER TABLE vehicles ADD COLUMN vin TEXT`), no destructive fallback, schema exported to `app/schemas/…/3.json`.
- Data: `WheelSpecDao.observeForVins` joins `wheel_specs` with the VIN cache; `VehicleDataRepository.observeWheelSpecs` groups the newest row per VIN, so the customer row follows a new value.
- Adding a vehicle with a VIN also asks vPIC once; a failure is shown in the panel, never hidden.
- Build: CameraX 1.7.0 (4 artifacts), ML Kit text recognition 16.0.1, `androidx.lifecycle:lifecycle-runtime-compose` 2.11.1. Manifest: `CAMERA`, plus `<uses-feature android.required="false">` for the camera.
- Tests: 78 in total (+20): `VinTextFinderTest` 10, `CustomersViewModelTest` +4, `MappingsTest` +2, `RoomVehicleRepositoryTest` +3, plus the fake in `VinViewModelTest` and the DAO in `RoomVehicleDataRepositoryTest`.
- Shared texts: `ui/vin/VinTexts.kt` holds `describeVin`, `torqueText`, `pressureText` and `wheelValuesLine`, so both screens say the same thing.

## Done (separate wheel fields and data-source contacts — 2026-12-13, owner-instructed)

- The manual form shows one field per value: make, model, model year, body type, fuel type, tyre size, wheel bolts, bolt torque, front and rear pressure, source note.
- Model year (1980–2028), body type, fuel type and bolt count (1, 3, 4, 5, 6, 8, 10) are closed lists with a `Not specified` entry. Make and model stay free text, filled from the VIN answer and editable, so a European car that vPIC cannot name is still recordable.
- `Where to look` block in the form: tyre sidewall, door-frame and fuel-flap label, owner's manual, manufacturer portal, registration document (Zulassungsbescheinigung Teil I) and the workshop journal.
- Room schema **4** with `MIGRATION_3_4`: nullable `bodyType`, `fuelType`, `tyreSize`, `boltCount` on `wheel_specs`; schema exported to `app/schemas/…/4.json` and compared with the migration.
- `WheelSpecValidator`: make and model required; `MakeOrModelRequired`; a tyre size or a bolt count alone is a value; `Bolt count` checked greater than zero.
- The customer's vehicle row now shows the tyre size and the bolt count when they are stored.
- `docs/DATA_SOURCE_REQUESTS.md`: contacts for TecAlliance, Autodata, HaynesPro and Hella Gutmann, their trial terms, the answer on free use with advertising, and a ready request in German and English. Nothing was sent.
- Tests: 88 in total (+10): `WheelSpecValidatorTest` 7, two view-model cases (separate fields, a lookup that must not overwrite the form) and a repository case (tyre size alone accepted, blank make refused).

## Done (field hints and vehicle identity — 2026-12-13, after the owner tested the APK)

- Every text field on both screens has a grey example inside it and one line under it that says what to enter and where to find it: name, description, plate, VIN, make, model, tyre size, torque, both pressures, source note.
- The four dropdowns show their hint under the button as well.
- The VIN screen says in one line that a correction is a new row: the older row stays as history.
- A vehicle row shows `Vehicle N`, `Owner: <customer>` and `VIN: not entered` when the VIN is empty, so three cars with the same description can be told apart. The VIN stays optional at intake.
- The owner reported that the debug APK runs on his phone. No screen was reviewed by the agent.

## Not started

- Customer editing, archiving, search, navigation, theming and localisation; the customer screen with its vehicle panel is the only UI.
- Localisation status on 2026-12-14: German and English are implemented (see the section at the end); Russian is not. A phone in a third language sees English.
- Inspection, Inventory, Warehouse, Collection, Disposal.
- Hilt, WorkManager, Retrofit, navigation, theming, localisation, instrumented/UI tests.
- Release signing, emulator/device verification, visual icon check.

## Git

- Branch `main`; repository `github.com/chicagoist/wmp-reifen-workshop-pilot`, remote `origin`. Visibility was changed from private to public on 2026-12-12 so the file links inside the published diary articles resolve for anonymous readers.
- History was rebuilt before the first push so the initial record carries only project information; the repository was never public, so no published history changed.
- Initial published commits: `c3bef4c` (docs and rules), `a08f87e` (build baseline), `2b7175a` (governance, license, CI), `12101f6` (vault).
- Release tag `v0.1.0` points at `1509467` (annotated tag, pushed to `origin`).
- Follow-up: `4b22276` (CI SDK setup fix), `cce6901` (setup-java v5), `3611850` (memory), `4f2ec13` (daily report), `d82da96` (memory correction).
- Dependabot triage: PR #1–#4, #6, #7 merged; PR #5 (`upload-artifact` 4→7) closed because its branch predated the SDK fix.
- 2026-12-12: `d1e3638` (upload-artifact 4→7 re-applied on current `main`), `ae1e4d9` (launcher icon, single label, Phase 1 checklist, docs). PR #8 merged as `873ef14`; the branch was deleted.
- 2026-12-12: `26838ae` (explicit backup rules; `gradle/actions/wrapper-validation` 4 → 6) pushed directly to `main`; `71d0ecd` (memory and daily report) and `f0d098b` (session close).
- 2026-12-12: the three diary posts were published to the separate site repository `chicagoist/chicagoist.github.io` (`gh-pages`, site source in `docs/`), commit `94c2851`; a fourth article for this increment followed as `e17c272`, corrected to `60c5787` after a future-dated post was skipped by Jekyll.
- 2026-12-12: `8a94040` — Phase 1 first increment (Customer + Vehicle domain, repository contracts, Room schema v1, 23 tests). Pushed to `origin/main`; CI run `48974370216` green.
- 2026-12-12: `c1007e8` — memory records the repository becoming public, the local Jekyll build, the 61-link audit and the `TZ=UTC` caveat. Pushed to `origin/main`; CI run `48984142564` green (wrapper validation, build/test/lint, documentation).
- 2026-12-12: `56679af` — link checking for the staged articles in CI (`lycheeverse/lychee-action@v2.9.0`, `.lychee.toml`); `31fd8b5` — the four diary posts rewritten in Russian, with the vault sentence corrected. Both on `main`.
- 2026-12-12: the site repository received the Russian articles as `8d89e43` on `gh-pages` (site source in `docs/`); the four URLs are unchanged because the filenames and categories stayed.
- 2026-12-12: `bb0b6e3` — minimal customer screen, manual composition root and 4 view-model tests; `e3b548d` — the diary entry about the Russian switch and the link checks; `89a2da5` — memory for both. Pushed to `origin/main`; CI run `48990311351` green (wrapper validation, build/test/lint, article link check, documentation).
- 2026-12-12: `19b70be` — optional vehicle panel, 5 more view-model tests (32 in total) and the Phase 1 gate report. Pushed to `origin/main`; CI run `48991635089` green in all four jobs.
- 2026-12-12: the site repository received the fifth diary post, the entry on the Russian rewrite and the link check, as `4d27af6` on `gh-pages` (site source in `docs/`); the Pages build for that commit finished as `built` and the page is live.
- 2026-12-12: `b67352f` corrected the post's closing sentence, which still read as "not yet published" on the live page; the site repository received it as `c54122b` on `gh-pages`, the Pages build finished as `built`, and the live page serves the corrected text. CI run `48996789680` green.
- 2026-12-12: **Phase 1 accepted by the owner** on the gate report — all fourteen criteria P1-01…P1-14 passing, none reworded. The decision is recorded in `docs/PHASE_1_ACCEPTANCE.md` §6 and `docs/PHASE_1_AUTHORIZATION.md` §8; README, CHANGELOG and the vault index were updated to say accepted instead of awaiting acceptance. The four agent defaults were not part of the acceptance and remain open. Phase 2 is not authorized. Committed as `50522bb`, pushed to `origin/main`; CI run `48997735809` green.
- 2026-12-12: `jekyll/_posts/2026-12-12-wmp-phase-1-gate.md` — a diary entry on the closed gate: the fourteen criteria, the numbers, and the limitations the acceptance did not remove. Validated (`15 files, 0 failures`; lychee `65 checks / 48 unique / 0 errors`), **not published**. Committed as `04462b9`, pushed to `origin/main`; CI run `48998307769` green.
- 2026-12-12: `a08a93e` closed the session — the daily note records the state, the blockers and the next step; pushed to `origin/main`; CI run `49012397909` green.
- 2026-12-13: `d7437fd` — the article standard (German B2, first person, README structure, one closing article per phase) and all six posts rewritten; `a812e3c` — the vault notes. Pushed to `origin/main`; CI run `49093146311` green.
- 2026-12-13: `78a01b4` — the owner's VIN goal and its limits in the backlog. `5a0d918` — vehicle data by VIN: vPIC client, vPIC cache, bundled `vin_cut` seed, `wheel_specs`, the second screen, 26 new tests and `docs/VIN_LOOKUP.md`. `1756c40` — the vault record of that increment.
- 2026-12-13: the owner authorized the push, so `78a01b4`, `5a0d918` and `1756c40` went to `origin/main` (`009ad12..1756c40`).
- 2026-12-13: `f2580e3` — camera VIN reading and the wheel values on the customer's vehicle row: CameraX and the bundled ML Kit model, `VinTextFinder`, schema 3 with `MIGRATION_2_3`, the VIN field and the value lines, 20 more tests (78 in total).
- 2026-12-14: `86adeaf` — backup export and import with merge (20 tests, `docs/BACKUP.md`, CHANGELOG); `04ddd21` — the redesign proposal and five mockups; `d7ec794` — memory, including the emulator language check. Pushed to `origin/main` (`163a828..d7ec794`) after `scripts/check-authorship.py` passed.
- 2026-12-14: `9c33a4c` — German and English resources, `UiText`, the rewritten screens; `21d3d76` — memory. Pushed to `origin/main` (`b6d1752..21d3d76`).
- Repository visibility: private until 2026-12-12, public afterwards at the owner's request.

## Done (owner identity, vehicle identity, change and delete — 2026-12-13)

- Authorship rule: `PROJECT_RULES.md` §5 "The author is always the owner" names Valerii Dubkoff aka chicagoist as the only author of every commit, push, pull request, tag and release. No tool footer, no co-author trailer from software, no generated-by line. `scripts/check-authorship.py` checks the unpushed commits and the notes; it exits 1 on a match.
- The five local commits `a783335`, `64690a8`, `388404b`, `9002b79`, `89ae30d` carried a tool footer. The footer was removed from their messages before the push (they were not published yet); the rewritten range `99dac55..359ed8c` went to `origin/main`.
- `VehicleValidator` needs a VIN or a registration plate (`VehicleValidationError.IdentifierRequired`).
- `CustomerRepository.update/delete` and `VehicleRepository.update/delete`, with DAO `update`/`deleteById`; a change keeps the identifier, the customer link and the creation time.
- Customer screen: `Edit name`, `Delete`, `Save name`, `Cancel`, and per vehicle `Edit` and `Delete`, each delete behind a confirm dialog. A deleted customer leaves its vehicles without an owner; a deleted vehicle leaves the wheel values stored by VIN.

## Done (tab row under the status bar — 2026-12-13, emulator)

- The owner deleted large files and asked for the emulator again. The earlier attempt (`emulator` 37.3.10, AOSP image `system-images;android-36;default;x86_64`, AVD `wmp_pilot_api36`, `-memory 1024 -cores 1 -feature -Vulkan`) was still running after 45 minutes with 8.2 GiB RAM available, so it was reused.
- Bug found on the emulator: the `Wheels by VIN` tab did not react to a tap. Cause: `targetSdk 37` draws edge to edge, the status bar occupies `[0,0][1080,128]`, and the tab row was laid out at `[0,0][1080,126]`, so the system window took every touch.
- Fix: `MainActivity` applies `safeDrawingPadding()` to the content column. The tab row now starts at y=128 and the content ends above the navigation bar. No other layout change.
- Seen on the emulator after the fix: tab switching in both directions; customer rename (`Nord Garage`); the delete dialog (`Delete this customer? … Its vehicles stay in the app, without an owner.`) and the empty list afterwards.
- Seen on the emulator, `Wheels by VIN`: vPIC lookup of `1HGCM82633A004352` returned `HONDA Accord 2003`, `Type: PASSENGER CAR`, `Plant country: UNITED STATES (USA)`; make and model were prefilled.
- Manual entry saved and rendered: `Tyre size: 205/60 R16 92H`, `Wheel bolts: 5`, `Wheel bolt torque: 120 N·m`, `Tyre pressure front: 2,30 bar (230 kPa)`, `Tyre pressure rear: 2,10 bar (210 kPa)`, `Source: Door label checked 13.12.2026`, `Entered 2026-12-13`; the button became `Add a newer value`.
- After a force-stop and a new lookup the value came back with `This answer comes from the local cache.` and the same six lines, so the write and the read path work against real SQLite.
- 109 tests, 0 failures; `lintDebug` clean.

## Done (camera and migrations checked on the emulator — 2026-12-13)

- Migrations `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4` ran on a real SQLite file: an APK per schema, each installed over the previous one. `user_version` went 1 → 2 → 3 → 4, the customer and the vehicle kept their ids, values and timestamps, and every new table and column appeared as the exported schemas describe. Details in `05-Testing-and-Builds.md`.
- Camera screen seen on the emulator: the button opens the scanner, the system permission dialog appears, a denial shows the fallback screen, `Type the VIN by hand` returns to the field, and a grant shows the preview area and the fallback link. No frame was ever delivered, so the preview stayed black.
- **Defect found:** on a device with no camera (`Number of camera devices: 0`) the app crashes when `Read with the camera` is pressed after the permission is granted — `CameraUnavailableException: … Available cameras: 0` at `VinCameraScanner.kt:141`, where the failed `ProcessCameraProvider` future is read without a catch. Not fixed: no fix was authorized.

## Done (backup by file — 2026-12-14)

- Third tab `Data`: export to one JSON file and import a file from another phone, both through the system document picker. No storage permission is requested.
- `BackupMerger` (domain) holds every rule: newer `updatedAt` wins for customers and vehicles; a car is matched by id or by VIN, so two phones do not store it twice; an unknown owner link becomes `null`; a VIN cache row is keyed by VIN and the newer decode wins; wheel values are append-only; nothing is deleted. The report counts added, updated and skipped rows.
- `RoomBackupRepository` reads the snapshot and applies an import inside one `withTransaction` block, customers before vehicles. The transaction runner is injected, so the repository can be tested without Android.
- `BackupJson` writes `format: wmp-backup`, `formatVersion: 1`, `schemaVersion: 4` and refuses a newer schema, another format, an invalid VIN, a duplicate id and broken JSON. The file is readable JSON, not a SQLite copy, because a database file cannot be merged.
- `BackupFileStore` reads and writes the picked document and caps the file at 20 MB.
- 20 new unit tests: 11 merge cases and 9 format cases, including the second import of the same file producing no changes and two cars that share a VIN.
- `docs/BACKUP.md` documents the content, the merge table, the limits and the privacy note.
- Room schema version unchanged at 4: the feature adds DAO read queries only.

## Done (German and English UI — 2026-12-14)

- All visible text is in the resources: `res/values/strings.xml` (English,
  default) and `res/values-de/strings.xml` (German), 185 strings and 2 plurals
  each. The screens call `stringResource`, so the wording follows the phone
  language.
- `ui/text/UiText.kt` holds `Res`, `Plural`, `Raw` and `Joined`: the view models
  keep a sentence as a resource instead of an English string, and only `Raw`
  shows the words of a data source. `res()`, `amount()` and `joined()` are the
  shorthands.
- The domain enums `BodyType` and `FuelType` lost their English `label`; the UI
  maps them to a string resource. The stored value is still the enum name.
- German and English were both seen on the emulator, on the three tabs and on a
  vPIC answer. The long manual form was not seen in German.

## Blocked

- Release signing: no keystore and no signing secrets exist. Demonstration builds stay debug-signed.
- No physical device is attached. The emulator is API 36 (AOSP), while the APK targets 37, so a device-specific layout problem on the owner's phone is still possible. The migrations did run on the emulator from an older database (2026-12-13), but not on a database that already held wheel values.
- Wheel bolt torque and tyre pressure have no verified open source: vPIC contains neither. The values exist only through manual entry with a source note, until a licensed database is bought.
- The camera path was executed without a frame: the preview stays black on the emulator, so the ML Kit text call never read a VIN. Only `VinTextFinder` is unit-tested.
- A device without a camera crashes the app when the camera button is pressed (see the section above). Until a fix is authorized, that is the known behaviour behind the manifest's `required="false"`.
- The new form was never opened: no device and no emulator. The dropdowns, the hint block and the prefilled vehicle fields are compiled, linted and covered by view-model tests, not seen on a screen.

## Next

- Phase 1 stops at the gate: read `docs/PHASE_1_ACCEPTANCE.md` and decide whether to accept it.
- Confirm or change the four agent-default decisions (namespace, `minSdk`, test framework, schema location).
- Nothing after Phase 1 is authorized; candidates are customer editing/archiving, an instrumented Room test in CI, or the first migration with a test.
- Answer question 14 (APK size of the bundled text model) and question 15 (hyphen groups in a VIN) in `06-Backlog-and-Open-Questions.md`.
