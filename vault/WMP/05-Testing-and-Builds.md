---
type: wmp-testing
project: WMP
status: phase-0-verified
updated: 2026-12-11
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

## CI pipeline

`.github/workflows/ci.yml` runs on every push to `main` and every pull request:

1. Gradle wrapper validation.
2. `assembleDebug`, `test`, `lintDebug` with JDK 17 and Android SDK 37.2.
3. Debug APK and lint report uploaded as artifacts.
4. Front-matter validation for `jekyll/_posts` and `vault/WMP`.
5. Guard that `local.properties`, `.android-sdk/` and keystores are not tracked.

The first remote runs are the real proof of the pipeline; local YAML parsing is not. Two runs were needed: the first exposed the SDK setup bug, the second passed.

## Not verified

- No device or emulator execution of the APK.
- No automated unit tests exist yet (`NO-SOURCE`).
- No release-signed artifact; release workflow publishes debug-signed demonstration builds only.
- No performance or startup measurement.
