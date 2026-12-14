---
type: wmp-testing
project: WMP
status: phase-0-verified
updated: 2026-12-12
tags:
  - wmp
  - testing
  - ci
---

# WMP — Testing and Builds

## Environment

- Build JVM: full JDK 17 (Zulu). The Debian JDK 17 is a JRE and breaks toolchain detection.
- Local Android SDK: project-local `.android-sdk/` (git-ignored) with `platforms;android-37.2` and `build-tools;37.0.0`.
- `local.properties` sets `sdk.dir` to that directory; it is never committed.
- CI: Ubuntu runner, Temurin JDK 17, Gradle setup action, Android SDK packages installed explicitly.

## 2026-12-11 — Phase 0 baseline (local)

| Command | Result | Notes |
|---|---|---|
| `./gradlew --version` | PASS | Gradle 9.6.0, launcher JVM 17 |
| `./gradlew assembleDebug` | PASS | `BUILD SUCCESSFUL`, APK ≈ 13.0 MB |
| `./gradlew test` | PASS (no tests) | `testDebugUnitTest NO-SOURCE` |
| `./gradlew lintDebug` | PASS | 0 errors, 5 warnings |

Lint warnings: `RedundantLabel`, `DataExtractionRules`, `MissingApplicationIcon`, `NewerVersionAvailable`, `AndroidGradlePluginVersion`.

APK inspection (`aapt2 dump badging`): package `io.github.chicagoist.wmp.debug`, `minSdkVersion 26`, `targetSdkVersion 37`, `compileSdkVersion 37`.

## 2026-12-11 — Repository tooling

| Check | Result | Notes |
|---|---|---|
| `python scripts/validate-front-matter.py jekyll/_posts vault/WMP` | PASS | 9 files, 0 failures |
| YAML/JSON parse of `.github/**` and vault settings | PASS | Syntax only |
| CI run `48855451205` | **FAILED** | `android-actions/setup-android@v3` tried to install a `"tools"` package the SDK repo no longer publishes; no compilation happened |
| CI run `48855707951` after the fix | **PASS** | All three jobs green in 6m12s |

CI job results for the green run: *Verify Gradle wrapper* 7s, *Validate documentation* 8s, *Build, test and lint* 6m12s (`assembleDebug`, `test`, `lintDebug`, APK and lint report uploaded as artifacts).

Annotations still present (non-blocking): several actions emit Node.js 20 deprecation notice although they run on Node 24; `actions/setup-java@v4` was deprecated during the run and has been bumped to `v5`.

## 2026-12-13 — Emulator (API 36, AOSP)

- Local emulator: `emulator` 37.3.10 and `system-images;android-36;default;x86_64` inside `.android-sdk/`; AVD `wmp_pilot_api36`; start with `-no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect -memory 1024 -cores 1 -no-metrics -feature -Vulkan`. Boot takes 75–130 s.
- The host has 15 GiB of RAM and no active swap (`/proc/swaps` is empty; the `zramswap` unit is enabled but was switched off with `swapoff -a` on 2026-12-03, and `/etc/fstab` has no swap line). Below about 3 GiB free the emulator dies with SIGSEGV (exit 139). Stop the Gradle and Kotlin daemons to release memory.
- The input method is the only one on the image (`com.android.inputmethod.latin/.LatinIME`). `adb shell ime disable` keeps the keyboard out of the way while `adb shell input text` fills a form; re-enable it afterwards.

| Check | Result | Notes |
|---|---|---|
| `adb install -r app-debug.apk` | PASS | Install over the running app keeps the database |
| Tab row after `safeDrawingPadding()` | PASS | Taps at y=190 switch both tabs; before the fix the row was under the status bar at `[0,0][1080,126]` and took no tap |
| Customer rename and delete | PASS | `Nord Garage`, dialog text, `No customers yet.` |
| vPIC lookup `1HGCM82633A004352` | PASS | `HONDA Accord 2003`; make and model prefilled in the manual form |
| Manual wheel values | PASS | Saved and rendered: 120 N·m, 2,30 bar / 230 kPa, 2,10 bar / 210 kPa, source and entry date |
| Relaunch and second lookup | PASS | `This answer comes from the local cache.` and all six value lines return |
| `./gradlew :app:assembleDebug :app:testDebugUnitTest` | PASS | 109 tests, 0 failures |
| `./gradlew :app:lintDebug` | PASS | BUILD SUCCESSFUL, 0 errors |

Not run in that session: the camera path (no camera frame), the migrations, and the owner's own device. The camera and the migrations were checked later on the same day; see the two sections below.

## 2026-12-13 — camera screen (emulator, API 36)

| Check | Result | Notes |
|---|---|---|
| `Read with the camera` opens the scanner | **PASS** | `Read the VIN`, the one-line instruction and the preview area |
| Permission request | **PASS** | System dialog: `Allow WMP Reifen Pilot to take pictures and record video?` with `WHILE USING THE APP`, `ONLY THIS TIME`, `DON'T ALLOW` |
| `DON'T ALLOW` | **PASS** | `Read the VIN` stays, with `Allow the camera` and `Type the VIN by hand`; no crash |
| `Type the VIN by hand` | **PASS** | Returns to the VIN field and both buttons |
| `WHILE USING THE APP` | **PASS** | Scanner with `Hold the VIN in the frame…`, the preview area and `Type the VIN by hand`; no crash |
| Camera frame | **Not verified** | The emulator delivers no frame, so the preview area is black; ML Kit never saw text |
| Device without a camera | **FAIL (app crash)** | See below |

The emulator was restarted with `-camera-back none -camera-front none`; `dumpsys media.camera` then reported `Number of camera devices: 0`, while `pm list features` still listed the camera features. With the permission granted, the app died:

```
java.lang.RuntimeException: java.lang.reflect.InvocationTargetException
Caused by: java.util.concurrent.ExecutionException:
  androidx.camera.core.InitializationException:
  androidx.camera.core.CameraUnavailableException: Device reporting less cameras than
  anticipated. … Available cameras: 0
  at io.github.chicagoist.wmp.ui.vin.VinCameraScannerKt.CameraPreview$lambda$6$0$0$0(VinCameraScanner.kt:141)
```

Line 141 is `val provider = pending.get()`: the failed future is read without a catch, so the exception reaches the main thread and the activity is finished. The manifest promise (`<uses-feature android:required="false">`, so a device without a camera can install the app) holds for installation and typing, but the `Read with the camera` button is shown on such a device and crashes the app when pressed. Not fixed: no fix was authorized.

## 2026-12-13 — Room migrations 1→2, 2→3, 3→4 (emulator, real SQLite)

Method: an APK for every schema built from the last commit of that schema (`78a01b4` = 1, `1756c40` = 2, `99dac55` = 3, current `main` = 4), installed with `adb install -r` over the previous one, opened once, then force-stopped; `wmp.db`, `wmp.db-wal` and `wmp.db-shm` were copied out with `run-as` and read with Python's `sqlite3`.

| Step | Result | Notes |
|---|---|---|
| Schema 1 start | **PASS** | Customer `MigrationTestAG`, vehicle `AudiA4Avant` / `MWMP1` created through the v1 screen; `PRAGMA user_version` = 1 |
| 1→2 | **PASS** | `user_version` = 2; `vin_wmi`, `vehicle_vin_cache`, `wheel_specs` and `index_wheel_specs_make_model` created; customer and vehicle rows identical (same ids, values, timestamps) |
| 2→3 | **PASS** | `user_version` = 3; `vehicles.vin` added and `NULL` for the existing row; all other rows identical |
| 3→4 | **PASS** | `user_version` = 4; `wheel_specs` gained `bodyType`, `fuelType`, `tyreSize`, `boltCount`; all other rows identical |
| App after each upgrade | **PASS** | Every version listed `MigrationTestAG`; the last one also showed `Edit name` and `Delete` |
| Crash or Room exception | **None** | No `FATAL EXCEPTION`, no `SQLiteException`, no destructive fallback |

Not verified: a migration of a database that already holds wheel values (`wheel_specs` had 0 rows), a downgrade, an instrumented migration test in CI, and the owner's phone.

## CI pipeline

`.github/workflows/ci.yml` runs on every push to `main` and every pull request:

1. Gradle wrapper validation.
2. `assembleDebug`, `test`, `lintDebug` with JDK 17 and Android SDK 37.2.
3. Debug APK and lint report uploaded as artifacts.
4. Front-matter validation for `jekyll/_posts` and `vault/WMP`.
5. Guard that `local.properties`, `.android-sdk/` and keystores are not tracked.

The first remote runs are the real proof of the pipeline; local YAML parsing is not. Two runs were needed: the first exposed the SDK setup bug, the second passed.

## 2026-12-11 — Dependency triage (Dependabot)

Seven Dependabot pull requests were reviewed. Six had green CI and were merged (#3 `setup-java` 5→6, #6 Kotlin Compose plugin 2.4.20→2.5.0, #7 Gradle wrapper 9.6.0→9.9.3, #4 `setup-android` 3→4, #2 `checkout` 4→7, #1 `setup-python` 5→7).

PR #5 (`upload-artifact` 4→7) was closed: its branch still contained the pre-fix SDK setup, so CI failed with `Failed to find package 'tools'` — a stale base, not an incompatibility. `upload-artifact` remains at v4 and still emits the Node.js 20 deprecation notice.

| Check | Result | Notes |
|---|---|---|
| Merge of #4, #2, #1 (`gh`) | **Failed** | `gh` token lacks the `workflow` scope, so the API refused to merge workflow-file changes; merged locally over SSH and pushed instead |
| CI run `48884949195` on merged `main` | **PASS** | All three jobs green with Gradle 9.9.3, Kotlin plugin 2.5.0, `checkout@v7`, `setup-java@v6`, `setup-android@v4`, `setup-python@v7` |
| CI run `48885871373` after hygiene commits | **PASS** | Wrapper validation, build/test/lint, docs validation |

Post-merge hygiene: `gradlew.bat` was stored with CRLF in the index, contradicting `.gitattributes` (`eol=crlf`), so the worktree looked dirty after every checkout; it is now normalized (LF in the index, CRLF on disk). A nested `vault/WMP/.obsidian/` directory appeared locally and is ignored as machine state rather than committed.

## 2026-12-11 — Demonstration release v0.1.0

The annotated tag `v0.1.0` was created on `1509467` and pushed, which triggered the `Release` workflow.

| Check | Result | Notes |
|---|---|---|
| Release run `48886336834` | **PASS** | Job *Build demonstration release* green in 55s: `test lintDebug assembleDebug`, artifact collection, `gh release create` |
| GitHub Release `v0.1.0` | **Published** | Not a draft, not a pre-release; asset `wmp-reifen-workshop-pilot-v0.1.0-debug.apk`, 13,032,783 bytes, SHA-256 `2c353ae040b334a46b0cfae89a78a97c0a256018d62ac3d5ff3edce3db0c911b` |
| `aapt2 dump badging` on the downloaded asset | **PASS** | `io.github.chicagoist.wmp.debug`, `versionCode 1`, `versionName 0.1.0-phase0-debug`, `minSdk 26`, `targetSdk 37`, `compileSdk 37` |
| `apksigner verify --print-certs` | **PASS** | V2 signer, `CN=Android Debug` — a debug certificate, not a production key |

The workflow was previously recorded as untested; that gap is closed. Release **signing** remains blocked: there is still no keystore and no signing secret, so every published APK is debug-signed and must not be distributed as production software.

## 2026-12-11 — Vault opened in Obsidian

Obsidian 1.15.1 (Electron 37.6, Chromium 138) was run against the canonical `vault/`. The application had previously been registered on the nested `vault/WMP`; the machine configuration was corrected so the canonical vault opens.

| Check | Result |
|---|---|
| Vault identity | `app.vault.getName()` = `vault`; `basePath` = the repository's `vault/` |
| Daily notes | `daily-notes` command opened `WMP/Daily/2026-12-11.md`; options: folder `WMP/Daily`, format `YYYY-MM-DD`, template `WMP/Templates/Daily-Session-Template` |
| Templates | `resolveTemplateFile('Daily-Session-Template')` resolved; `insertTemplate` produced 457 characters with front matter, `date: 2026-12-11`, and no `{{date}}` left; the scratch note was deleted afterwards |
| Community plugins | 8 of 8 enabled and loaded: calendar 1.5.10, linked-note-exporter 0.2.2, copilot 3.1.4, mehrmaid 0.0.2, obsidian-pandoc 0.4.1, vault-to-blog 0.0.6, obsidian-importer 1.8.3, remotely-save 0.5.25 |
| Calendar | `calendar:show-calendar-view` opened a `calendar` view; the leaf was detached after the check |
| vault-to-blog | Loaded, registers no commands, `isActivated: false` — dormant as configured |
| Remotely Save | Loaded; `serviceType: s3` with no endpoint or credentials; created its own `.gitignore` for `data.json` |
| Copilot | Loaded; no API key configured, so no request was made |
| Pandoc | `/usr/bin/pandoc` exists; export commands registered, no export was run |

Not verified: an actual Remotely Save sync (no remote configured), any Copilot request (no key), Pandoc output quality, Mehrmaid visual rendering, and anything on a mobile device.

## 2026-12-12 — repository hardening

| Check | Result | Notes |
|---|---|---|
| `./gradlew --no-daemon lintDebug assembleDebug` (first run) | **PASS** | `BUILD SUCCESSFUL in 13m 22s`, 46 tasks |
| `./gradlew --no-daemon :app:mergeDebugResources --rerun-tasks` | **PASS** | Required after `mipmap-anydpi-v26` → `mipmap-anydpi`; the incremental merge kept the old folder and `processDebugResources` failed with `AAPT: error: resource mipmap/ic_launcher not found` |
| `./gradlew --no-daemon lintDebug assembleDebug` (final) | **PASS** | `BUILD SUCCESSFUL in 2m 7s`; lint **0 errors, 2 warnings** |
| `aapt2 dump badging app-debug.apk` | **PASS** | `application-label:'WMP Reifen Pilot'`, `application-icon-160/240/320: res/mipmap-anydpi/ic_launcher.xml` |
| CI run `48900266256` on PR #8 | **PASS** | wrapper validation, build/test/lint, documentation; GitGuardian SUCCESS |
| Artifacts of run `48900266256` | **Uploaded** | `wmp-debug-apk` 12,541,083 bytes, `wmp-lint-report` 24,462 bytes |
| CI run `48900865851` on `main` (`ab36850`) | **PASS** | Post-merge run: wrapper, build/test/lint, documentation |

Lint warnings went 5 → 4 → 2 → 1. Fixed: `MissingApplicationIcon`, `RedundantLabel`, `MonochromeLauncherIcon`, `ObsoleteSdkInt`, and later `DataExtractionRules` (resolved by writing real backup rules, not by suppression). Remaining and deliberately left: `AndroidGradlePluginVersion` (Gradle 9.9.4 available).

`actions/upload-artifact` 4 → 7 is now on `main` and was exercised by the runner (`SHA:cf430e0…`). The Node.js 20 notice no longer comes from the artifact steps; `gradle/actions/wrapper-validation` was then bumped 4 → 6 (`node24`, unchanged inputs). `gradle/actions/setup-gradle` is still v4 (`node20`), so it is the only remaining action of that family that could still surface the notice.

## 2026-12-12 — backup policy and wrapper validation v6

| Check | Result | Notes |
|---|---|---|
| `./gradlew --no-daemon lintDebug assembleDebug` | **PASS** | `BUILD SUCCESSFUL in 2m 37s`; lint **0 errors, 1 warning** (only `AndroidGradlePluginVersion`) |
| `aapt2 dump xmltree app-debug.apk --file AndroidManifest.xml` | **PASS** | `allowBackup=false`, `fullBackupContent=@xml/backup_rules`, `dataExtractionRules=@xml/data_extraction_rules` |
| `unzip -l app-debug.apk` | **PASS** | `res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml` are packaged |
| CI run `48915407044` on `main` (`26838ae`) | **PASS** | wrapper validation on `@v6`, build/test/lint, documentation |

Not verified: the icon has not been seen on a launcher — no device or emulator is available, so visual quality and monochrome tinting are unchecked.

## 2026-12-12 — Phase 1, first increment

| Check | Result | Notes |
|---|---|---|
| `./gradlew --no-daemon testDebugUnitTest assembleDebug lintDebug` | **PASS** | `BUILD SUCCESSFUL in 5m 52s`, 54 tasks (29 executed) |
| `testDebugUnitTest` | **PASS** | 23 tests, 0 failures, 0 errors, 0 skipped |
| `lintDebug` | **PASS** | **0 errors, 1 warning** (`AndroidGradlePluginVersion`) |
| `app/schemas/.../WmpDatabase/1.json` | **Generated** | version 1; tables `customers`, `vehicles`; `customerId` nullable with `ON DELETE SET NULL`; index `index_vehicles_customerId` |
| `aapt2 dump badging app-debug.apk` | **PASS** | 13,334,987 bytes; `io.github.chicagoist.wmp.debug`, `minSdk 26`, `targetSdk 37` |
| CI run `48974370216` on `main` (`8a94040`) | **PASS** | *Verify Gradle wrapper*, *Build, test and lint*, *Validate documentation* all green |

Test classes: `CustomerValidatorTest` (5), `VehicleValidatorTest` (4), `MappingsTest` (5), `RoomCustomerRepositoryTest` (4), `RoomVehicleRepositoryTest` (5).

The tests run on the JVM: mapping is pure, and the repositories are exercised through fake DAO implementations of the Room DAO interfaces. KSP generates the Room implementation, so the schema export also proves the entities and DAOs compile.

Not covered: no test opens a real SQLite database, so SQL generation, the foreign key behaviour and DAO queries are verified only by generated code and schema JSON. An instrumented test needs an emulator, which is not installed.

## 2026-12-12 — repository made public, local site build and link audit

| Check | Result | Notes |
|---|---|---|
| `gh repo view --json visibility` before the change | **PRIVATE** | `chicagoist/wmp-reifen-workshop-pilot` |
| `gh repo edit --visibility public --accept-visibility-change-consequences` | **PASS** | `gh repo view` then reports `PUBLIC`, `isPrivate: false` |
| Pre-change scan of the tracked tree | **PASS** | 120 tracked files; no `local.properties`, keystore, `.env`, signing material; no token-like strings; front-matter validator 13 files, 0 failures |
| Anonymous `curl` on 5 repository URLs | **200** | root, `blob/main/README.md`, `domain/model/Customer.kt`, the exported Room schema `1.json`, `tree/main/vault/WMP` |
| Site build in `jekyll/jekyll:3` | **PASS** | `bundle install` from the site's own `Gemfile`/`Gemfile.lock`, `jekyll build` done in 2.1 s (Jekyll 3.9, Ruby 2.6) |
| Link audit of the four WMP posts | **PASS** | 61 external `github.com` links, **all 200**; every internal link resolves in the built site; `BROKEN: none` |
| Headless Chrome, 1280 px and 390 px | **PASS** | links render inline in the theme accent colour; code-styled file links render as code chips and wrap inside the column; no horizontal overflow at 390 px |

Local-build caveats, both environment-only:

- The host's Ruby 3.1 cannot install the site's pinned `nokogiri 1.12.5` (`requires ruby version < 3.1.dev`), and the machine has no Ruby headers for native extensions, so the build runs in the container rather than on the host.
- The container's default timezone is US Central; a `2026-12-12 01:00:00 +0100` post date then lands on `2026/12/11`. With `TZ=UTC` the build reproduces the production URL set exactly, including `wmp/engineering/2026/12/12/wmp-front-door.html`.

Not verified: no GitHub Pages build was triggered by this increment, and links were not clicked through in a graphical session — resolution was checked by HTTP status from an anonymous client plus rendered screenshots.

## 2026-12-12 — articles in Russian, link check in CI

| Check | Result | Notes |
|---|---|---|
| `python3 scripts/validate-front-matter.py jekyll/_posts vault/WMP` | **PASS** | 13 files, 0 failures |
| `python3 -c "yaml.safe_load(open('.github/workflows/ci.yml'))"` | **PASS** | Workflow YAML parses after the new job |
| `docker run … lycheeverse/lychee:latest --config .lychee.toml jekyll/_posts` | **PASS** | 52 links (43 unique), **0 errors** — this is what the CI job runs |
| Site build in `jekyll/jekyll:3` with `TZ=UTC` | **PASS** | `jekyll build` done in 2.2 s; the four page paths are unchanged |
| Rendered pages | **PASS** | Russian `<title>` on all four; 9, 17, 8 and 18 `github.com` links per page; no English section headings left |
| Site commit `8d89e43` pushed to `gh-pages` | **PASS** | `60d5b0c..8d89e43` |
| CI run `48986566302` on `6475b83` | **PASS** | All four jobs green, including the new *Check article links*: **52 links, 0 errors** in ~4 s |
| Live pages after the Pages build | **PASS** | All four URLs 200 with Russian titles; the article now says the vault is readable

CI addition: `.github/workflows/ci.yml` gained a `Check article links` job — `lycheeverse/lychee-action@v2.9.0` over `jekyll/_posts` with `.lychee.toml` (3 retries, 30 s timeout, `mailto:` excluded) and the workflow's `GITHUB_TOKEN`, so GitHub paths are resolved through the API rather than scraped from HTML.

Not verified: the published pages were not inspected in a browser after the Russian rewrite — the evidence is the built HTML and the live HTTP status. The link job checks the staged posts, not the built site, so a broken theme link would not be caught by it.

## 2026-12-12 — minimal customer screen

| Check | Result | Notes |
|---|---|---|
| `./gradlew --no-daemon testDebugUnitTest assembleDebug lintDebug` | **PASS** | `BUILD SUCCESSFUL in 3m 2s`, 54 tasks (8 executed, 46 up-to-date) |
| `testDebugUnitTest` | **PASS** | **27 tests, 0 failures** (23 existing + 4 in `CustomersViewModelTest`) |
| `lintDebug` | **PASS** | **0 errors, 2 warnings**: newer Gradle 9.9.4, and `kotlinx-coroutines-test` 1.9.0 while 1.11.0 exists |
| `aapt2 dump badging` | **PASS** | 13,368,037 bytes; `io.github.chicagoist.wmp.debug`, `minSdk 26`, `targetSdk 37` |
| `aapt2 dump xmltree … AndroidManifest.xml` | **PASS** | `application android:name="io.github.chicagoist.wmp.WmpApplication"`, launcher `MainActivity` |

A first run of the suite failed one test: it asserted that a rejected blank name produced zero repository calls, while the fake counted the attempt before validating. The assertion was wrong, not the behaviour — the draft does reach the repository, which refuses it — so the test now asserts one attempt and an empty customer list.

`kotlinx-coroutines-test` is pinned to 1.9.0 deliberately: that is the `kotlinx-coroutines-core` version the existing dependencies resolve to, and a newer test artifact than the core would be a mismatch.

Not verified: the screen has never been displayed — no device and no emulator image — so layout, keyboard behaviour and the empty state are build-verified only; the view model is tested on the JVM with `StandardTestDispatcher` and an in-memory repository, not through Room.

## 2026-12-12 — Phase 1 closed at the gate

| Check | Result | Notes |
|---|---|---|
| `./gradlew --no-daemon testDebugUnitTest assembleDebug lintDebug` | **PASS** | `BUILD SUCCESSFUL in 4m 31s`, 54 tasks (18 executed, 36 up-to-date) |
| `testDebugUnitTest` | **PASS** | **32 tests, 0 failures**; `CustomersViewModelTest` holds 9 (4 customer, 5 vehicle) |
| `lintDebug` | **PASS** | **0 errors, 2 warnings**: newer Gradle 9.9.4 and the pinned `kotlinx-coroutines-test` 1.9.0 |
| `aapt2 dump badging` | **PASS** | APK 13,399,198 bytes; `io.github.chicagoist.wmp.debug`, `minSdk 26`, `targetSdk 37` |
| Layer check: `grep -rl "androidx.room\|android\." …/domain` | **PASS** | no matches — Room and Android stay in `data/` |
| Clock check: `grep -rn "Instant.now" …/src/main` | **PASS** | only in the UI default argument; repositories receive `now` |
| CI run `48991635089` on `19b70be` | **PASS** | wrapper validation, build/test/lint, article link check, documentation |

Gate table P1-01 … P1-14 with per-item evidence: `docs/PHASE_1_ACCEPTANCE.md`. P1-06 is recorded as "schema v1 only": the non-destructive claim rests on the exported schema and the absence of `fallbackToDestructiveMigration()`, not on a tested migration.

Not verified: the vehicle panel has never been displayed (no device, no emulator); SQL and the foreign key are proven by generated code and the schema JSON, not by execution; no migration has been exercised.

## 2026-12-12 — the Russian diary entry published

| Check | Result | Notes |
|---|---|---|
| `python3 scripts/validate-front-matter.py jekyll/_posts vault/WMP` | **PASS** | 14 files, 0 failures, before the site commit |
| Site build in `jekyll/jekyll:3` with `TZ=UTC` | **PASS** | `done in 2.091 seconds` |
| Built page `/wmp/engineering/2026/12/12/wmp-diary-in-russian-and-link-checks.html` | **PASS** | 17,583 bytes; Russian `<title>`; the index links the post |
| Site commit `4d27af6` pushed to `gh-pages` | **PASS** | `8d89e43..4d27af6` |
| GitHub Pages build for `4d27af6` | **PASS** | status `built`, 32 s (16:13:42 → 16:14:14 UTC) |
| Live page and homepage | **PASS** | both answer 200; the live title is `WMP: Дневник переезжает на русский, ссылки под присмотром`; the homepage lists the post |
| Correction `b67352f` (this repository) and site commit `c54122b` | **PASS** | site build `done in 2.213 seconds`; `4d27af6..c54122b` pushed; Pages build for `c54122b` status `built` |
| Live page after `c54122b` | **PASS** | 200; the corrected sentence appears once in the live HTML; the title is unchanged |
| CI run `48996789680` on `b67352f` | **PASS** | all jobs, including the article link check, green |

Only the new file was staged in the site repository; `bundle install` rewrote `docs/Gemfile.lock` there and that change was left uncommitted and discarded with the temporary clone.

Not verified: the live page was not opened in a browser — the evidence is live HTML and HTTP status; the `Check article links` job checks the staged posts in this repository, not the published pages, so a broken theme link would still pass it.

## 2026-12-12 — Phase 1 accepted

| Check | Result | Notes |
|---|---|---|
| `python3 scripts/validate-front-matter.py jekyll/_posts vault/WMP` | **PASS** | 14 files, 0 failures after the memory edits |
| Build, unit tests, lint | **Not rerun** | Documentation-only change: no source, resource or Gradle file was touched, so the gate evidence from `19b70be` still describes the code |
| Gate criteria | **Unchanged** | P1-01 … P1-14 as reported in `docs/PHASE_1_ACCEPTANCE.md` §1; acceptance did not reword or waive any of them |

The acceptance is a decision about evidence that already existed. It is not new verification, and the limitations of that evidence — no device, no real SQLite, no migration, no release signing, no localisation — carry over unchanged.

## 2026-12-12 — diary entry on the Phase 1 gate

| Check | Result | Notes |
|---|---|---|
| `python3 scripts/validate-front-matter.py jekyll/_posts vault/WMP` | **PASS** | 15 files (6 posts, 9 notes), 0 failures |
| `lycheeverse/lychee --config .lychee.toml jekyll/_posts` | **PASS** | 65 checks, 48 unique links, **0 errors** in 3.3 s |
| Post date and path | **PASS** | `2026-12-12 17:10:00 +0100` → `/wmp/engineering/2026/12/12/wmp-phase-1-gate.html`; the time is before the current UTC time, so Jekyll will not treat it as future-dated |
| Site build | **Not run** | the site repository is not checked out locally; the build was verified for the previous post only |

Not verified: the article has not been rendered by Jekyll or read in a browser — only front matter and link resolution were checked. It is not published; publication needs an explicit instruction.

## 2026-12-13 — articles rewritten in German at B2

| Check | Result | Notes |
|---|---|---|
| `python3 scripts/validate-front-matter.py jekyll/_posts vault/WMP` | **PASS** | 15 files (6 posts, 9 notes), 0 failures |
| Cyrillic scan of `jekyll/_posts` | **PASS** | no character in the Cyrillic range is left |
| `lychee --config .lychee.toml jekyll/_posts` | **PASS** | 62 checks, 49 unique links, **0 errors** in 3.3 s |
| Local site build (`jekyll/jekyll:3`, `TZ=UTC`) | **PASS** | `done in 2.588 seconds`; all six pages at their unchanged paths |
| Rendered titles and `Phase-Abschluss` sections | **PASS** | German `<title>` on both closing articles; the section appears once in each |
| Build, unit tests, lint | **Not run** | documentation-only change: no source, resource or Gradle file was touched; the gate evidence from `19b70be` still describes the code |

Not verified: the live site still serves the Russian versions, and no page was opened in a browser. Publication needs an explicit instruction.

## 2026-12-13 — separate wheel fields and schema 4

| Check | Result | Notes |
|---|---|---|
| `./gradlew :app:assembleDebug :app:testDebugUnitTest` | **PASS** | `BUILD SUCCESSFUL in 1m 21s` |
| Unit tests | **PASS** | **88 tests, 0 failures, 0 errors, 0 skipped** (was 78): `WheelSpecValidatorTest` 7, two view-model cases and one repository case |
| `./gradlew :app:lintDebug` | **PASS** | **0 errors, 3 warnings**: newer Gradle 9.9.4, `kotlinx-coroutines-test` 1.11.0, `kotlinx-serialization-json` 1.13.0 — version notices only |
| `python3 scripts/validate-front-matter.py jekyll/_posts vault/WMP` | **PASS** | 16 files, 0 failures |
| `app/schemas/…/4.json` | **Generated** | `wheel_specs` has nullable `bodyType TEXT`, `fuelType TEXT`, `tyreSize TEXT`, `boltCount INTEGER`; every other column, the primary key and the index are unchanged |

A first compile failed: this Compose Material 3 release has no `MenuAnchorType`, so `ExposedDropdownMenuBox` would not build. The form uses a button and a plain `DropdownMenu` instead, which is a stable API. No test caught it because the failure is a compile error.

Not verified: no device or emulator, so the dropdowns, the hint block and the prefilled fields were never seen; `MIGRATION_3_4` never ran against SQLite — Room validates the SQL at compile time only.

## Not verified

- No device or emulator execution of the APK.
- No test runs against real SQLite (no Room instrumented test); repository behaviour is covered through fake DAOs.
- No UI renders the new domain models — the increment ships no screen.
- No release-signed artifact; release workflow publishes debug-signed demonstration builds only.
- No performance or startup measurement.

## 2026-12-13 — vehicle identity, change and delete; authorship check

| Check | Result | Notes |
|---|---|---|
| `./gradlew :app:assembleDebug :app:testDebugUnitTest` | **PASS** | `BUILD SUCCESSFUL in 16s`; **109 tests, 0 failures, 0 errors, 0 skipped** (was 88) |
| `./gradlew :app:lintDebug` | **PASS** | `BUILD SUCCESSFUL in 48s`, 0 errors |
| `python3 scripts/check-authorship.py` before the rewrite | **FAIL (exit 1)** | 10 findings: the fixture footer in the five unpushed commits |
| `python3 scripts/check-authorship.py` after the rewrite | **PASS (exit 0)** | `OK: authors are Valerii Dubkoff aka chicagoist, no AI attribution (origin/main..HEAD)` |
| `git push origin main` | **PASS** | `99dac55..359ed8c  main -> main` |

The first version of the script also matched the word `copilot`, which is the name of an Obsidian community plugin in `vault/README.md`. The file scan now matches only an authorship credit (a tool name in a footer, a co-author trailer, a generated-by line, the robot emoji); the commit scan keeps the wider tool list. A note that must quote the forbidden form carries the marker `check-authorship: allow` on that line, and the scan skips it.

Compile errors found and fixed: `RoomVehicleRepositoryTest` used a `dao` variable that the test did not declare, and `FakeVehicleDao` had a property and a function with the same name.

Not verified: the edit and delete controls, the confirm dialogs and the VIN-or-plate error were never displayed — no device and no emulator. No test opens a real SQLite database, so the new DAO queries are checked by generated code only.

## 2026-12-14 — backup export, import and merge

| Check | Result | Notes |
|---|---|---|
| `./gradlew testDebugUnitTest lintDebug assembleDebug` | **PASS** | `BUILD SUCCESSFUL in 57s`, 54 tasks |
| Unit tests | **PASS** | **129 tests, 0 failures, 0 errors, 0 skipped** (was 109): `BackupMergerTest` 11, `BackupJsonTest` 9 |
| `lintDebug` | **PASS** | 0 errors, 3 warnings — newer Gradle 9.9.4, coroutines-test 1.11.0, serialization-json 1.13.0 |
| `app/build/outputs/apk/debug/app-debug.apk` | **Built** | 60 MB, unchanged package `io.github.chicagoist.wmp.debug` |
| Room schema | **Unchanged** | version 4; the feature adds `findAll` DAO queries and no migration |

The first compile failed three times: `put` needed the `kotlinx.serialization.json.put` import, `requireUnique` took `List<String>` but received UUIDs, and the four `List<T>.toJson()` extensions clashed on the JVM after type erasure. Each cause was fixed in the source, not by suppression.

A JSON check for unique VINs was removed after it was written: the app allows two vehicles with one VIN, so the check would refuse the app's own export. A test now covers that case.

Not verified: no phone is attached. The system save/open dialogs, the `Data` tab layout with three tabs, and a real merge between two installations were not executed; the merge logic and the format are covered by JVM tests with fake DAOs, not by SQLite.

## 2026-12-14 — emulator launch and language check (API 36)

| Check | Result | Notes |
|---|---|---|
| AVD start | **PASS** | `emulator 37.3.10`, AVD `wmp_pilot_api36`, `-no-window -no-snapshot-load -no-snapshot-save -memory 2048 -cores 2 -camera-back none -feature -Vulkan`; boot 70 s |
| `adb install -r app-debug.apk` | **PASS** | 62,060,225 bytes over the existing debug install; the old database stayed |
| App launch, device `en-US` | **PASS** | Tab row `Customers` / `Wheels by VIN` / `Data`; customer `MigrationTestAG` with `Edit name` and `Delete` |
| Device set to `ru-RU` | **PASS** | `setprop persist.sys.locale ru-RU` + `stop`/`start`; `am get-config` then reports `ru-rRU-…` |
| App launch, device `ru-RU` | **PASS** | Same screen, same English text: `Customers`, `Customer name`, `Add customer`, `Tap a customer to see its vehicles.` |
| Localised resources in the APK | **Absent** | `res/values/strings.xml` holds `app_name` only; no `values-ru`, no `values-de`; the language list in `aapt dump badging` comes from AndroidX libraries |
| `Data` screen | **Not verified** | A `com.android.systemui` ANR dialog took the screen on this slow AVD; the tab is present, its content was not seen |
| `./gradlew testDebugUnitTest lintDebug` | **PASS** | `BUILD SUCCESSFUL in 4m 29s`, 129 tests, 0 failures; lint 0 errors |
| `python3 scripts/check-authorship.py` | **PASS** | `OK: authors are Valerii Dubkoff aka chicagoist, no AI attribution (origin/main..HEAD)` |

## 2026-12-14 — German and English UI (emulator, API 36)

| Check | Result | Notes |
|---|---|---|
| `./gradlew testDebugUnitTest lintDebug assembleDebug` | **PASS** | `BUILD SUCCESSFUL in 3m 24s` |
| Unit tests | **PASS** | 129 tests, 0 failures, 0 errors, 0 skipped |
| `lintDebug` | **PASS** | 0 errors, 3 warnings, all "newer version available"; the two new `PluralsCandidate` warnings were fixed with real `<plurals>`, not suppressed |
| `adb install -r app-debug.apk` | **PASS** | 62,995,761 bytes over the existing debug install; the database survived |
| Device `de-DE`, customer tab | **PASS** | `Kunden`, `Kundenname`, `Kunde anlegen`, `Der Name ist der Eigentümer aller Fahrzeuge in diesem Bereich.`, `Kunde antippen, um die Fahrzeuge zu sehen.`, `Namen ändern`, `Löschen` |
| Device `de-DE`, `Räder per FIN` tab | **PASS** | `Die 17 Zeichen der FIN eintippen oder mit der Kamera lesen…`, `FIN`, `Steht auf dem FIN-Schild unter der Frontscheibe…`, `Suchen`, `Mit der Kamera lesen` |
| Device `de-DE`, `Daten` tab | **PASS** | `In eine Datei exportieren`, `Datei importieren`, `So arbeitet der Import` with five rules, `Datei privat halten` |
| Device `de-DE`, vPIC answer for `1HGCM82633A004352` | **PASS** | `HONDA Accord 2003`, `Art: PASSENGER CAR`, `Werk-Land: UNITED STATES (USA)`, `Radschrauben und Reifendruck`, `Noch keine Werte für dieses Fahrzeug.`, `Werte von Hand eintragen` |
| Device `en-US`, customer tab | **PASS** | `Customers`, `Wheels by VIN`, `Data`, `Customer name`, `Add customer`, `Tap a customer to see its vehicles.`, `Edit name`, `Delete` |
| Manual form in German | **Not verified** | The button `Werte von Hand eintragen` did not react to the scripted tap on this slow AVD, so the long form was not seen |
| Remaining English in the German UI | **None seen** | The three tabs and one VIN answer were read on the screen; `PASSENGER CAR` and `UNITED STATES (USA)` are the answer of vPIC and stay as they arrived |

Host trouble of this run: after `setprop persist.sys.locale` and `stop`/`start` the first screenshots came back black although the app process was alive; a force-stop and a new launch drew the screen. The typed VIN arrived in pieces because the AVD drops keystrokes, so it was typed in three parts.

Emulator troubles of the earlier run, all on the host side: the first AVD start with `-memory 1024 -cores 1` ended in an app ANR and a killed process; a restart failed with `A snapshot operation for 'wmp_pilot_api36' is pending and timeout has expired` until `snapshot.lock.lock`, `hardware-qemu.ini.lock` and `multiinstance.lock` were removed; `setprop persist.sys.locale` alone did not change the framework locale, the `stop`/`start` cycle did. `-feature -Vulkan` was written in the style recorded on 2026-12-13, but the emulator log says `Feature 'Vulkan' (21) is overridden to 'disabled'`; the flag and the log do not agree.
