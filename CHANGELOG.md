# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- Repository governance: `README`, MIT `LICENSE`, `CONTRIBUTING`, `CODE_OF_CONDUCT`, `SECURITY`, issue forms, pull request template, `CODEOWNERS` and Dependabot configuration.
- CI workflow (Gradle wrapper validation, `assembleDebug`, `test`, `lintDebug`, documentation validation, artifact upload) and tag-driven demonstration release workflow.
- Canonical Obsidian vault at `vault/` with versioned settings, templates and the WMP project memory migrated from the former `project-memory/` mirror.

## [0.1.0] — 2026-12-11

Phase 0: build baseline.

### Added

- Android application skeleton: Gradle 9.6.0 wrapper, AGP 9.5.3, built-in Kotlin 2.4.20, Compose BOM 2026.12.00.
- Single `:app` module with namespace `io.github.chicagoist.wmp`, `minSdk 26`, `compileSdk 37.2`, `targetSdk 37`.
- Placeholder Compose screen stating the Phase 0 status.
- `docs/BUILD_BASELINE.md`: environment, versions, failed attempts and Phase 0 gate results.
- Version catalog (`gradle/libs.versions.toml`) and repository Git configuration.

### Notes

- No business features. No Room, Hilt, WorkManager, Retrofit or test framework yet.
- Debug APK verified to build; never installed on a device or emulator.

[Unreleased]: https://github.com/chicagoist/wmp-reifen-workshop-pilot/compare/v0.1.0...HEAD
[0.1.0]: https://github.com/chicagoist/wmp-reifen-workshop-pilot/releases/tag/v0.1.0
