# WMP — Workshop Management Platform

[![CI](https://github.com/chicagoist/wmp-reifen-workshop-pilot/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/chicagoist/wmp-reifen-workshop-pilot/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-MIT-green.svg)](LICENSE)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.5.0-7F52FF.svg)](https://kotlinlang.org)
[![Android](https://img.shields.io/badge/Android-API%2026%2B-3DDC84.svg)](https://developer.android.com)
[![Phase](https://img.shields.io/badge/phase-1%20%C2%B7%20customer%20%2B%20vehicle-lightgrey.svg)](docs/PHASE_1_AUTHORIZATION.md)

**WMP Reifen Workshop Pilot** is the first demonstrator of the Workshop Management Platform: a universal, configurable framework for automotive workshops and vehicle-service organizations. The pilot focuses on Reifenkontrolle, tire and wheel inventory, warehouse receipt, storage, transfer, collection and disposal, and customer-owned inventory.

> **Status: Phase 1 — Customer + optional Vehicle foundation, accepted by the owner on 2026-12-12. Phase 2 is not authorized.**
> The project builds, lints, runs 32 unit tests and is wired into CI. **Customer** and **Vehicle** exist as domain models with repository contracts and Room persistence; one **customer screen** lists customers, creates one, and shows the optional vehicles of the selected customer. No Inspection, Inventory or Warehouse code exists.
> Phase 1 was authorized and accepted on 2026-12-12 by the project owner; the records are [`docs/PHASE_1_AUTHORIZATION.md`](docs/PHASE_1_AUTHORIZATION.md) §6–§8 and [`docs/PHASE_1_ACCEPTANCE.md`](docs/PHASE_1_ACCEPTANCE.md) §6. Every further increment needs its own approval.

## Contents

- [Project summary](#project-summary)
- [Status at a glance](#status-at-a-glance)
- [Architecture](#architecture)
- [Technology stack](#technology-stack)
- [Repository layout](#repository-layout)
- [Getting started](#getting-started)
- [Quality gates and CI/CD](#quality-gates-and-cicd)
- [Project memory](#project-memory)
- [Documentation map](#documentation-map)
- [Contributing](#contributing)
- [License](#license)

## Project summary

WMP is organized in three layers:

1. **WMP Core** — reusable application foundation: domain boundaries, persistence infrastructure, configuration, audit, events, localization, import/export and future integration interfaces.
2. **WMP Modules** — business capabilities such as Reifenkontrolle, Customer, Vehicle, Tire Inventory, Wheel Management, Warehouse, Collection, Disposal, Workshop and Fleet.
3. **Company Configuration** — organization structure, locations, warehouses, roles, permissions, workflow settings, required fields, inspection rules, terminology and reports.

The pilot is **local-first**: no backend, no cloud dependency, no localhost HTTP server. Data stays in private app storage on the device.

## Status at a glance

| Area | State | Evidence |
|---|---|---|
| Build baseline (Gradle, AGP, Compose) | Verified | [`docs/BUILD_BASELINE.md`](docs/BUILD_BASELINE.md) |
| `assembleDebug` | Verified | Debug APK produced, CI artifact |
| `test` | Verified | 32 unit tests, 0 failures (`testDebugUnitTest`) |
| `lintDebug` | Verified | 0 errors, 1 reviewed warning (newer Gradle version available) |
| Device / emulator run | Not verified | No installation performed |
| Business features | Customer + optional Vehicle, one screen — Phase 1 accepted 2026-12-12 | Phase 1 gate in [`docs/PHASE_1_ACCEPTANCE.md`](docs/PHASE_1_ACCEPTANCE.md) |
| CI (build, test, lint, docs) | Configured | [`.github/workflows/ci.yml`](.github/workflows/ci.yml) |
| Release automation | Configured for debug demo builds | [`.github/workflows/release.yml`](.github/workflows/release.yml) |
| Release signing | Not configured | No keystore exists in the repository |

## Architecture

The pilot follows a strict Presentation / Domain / Data / Platform separation inside a single Android module. Business rules live in Domain, persistence access is hidden behind repository interfaces, and Gradle modules are introduced only when there is a concrete build or ownership benefit.

Domain invariants that already bind all future code:

- Customer ownership is primary for active warehouse inventory; vehicle association is optional historical provenance.
- A WheelSet is a logical grouping, not one indivisible physical object — each tire, rim and wheel has its own identity.
- Inventory movements are append-only and auditable; state and movement changes are atomic.
- An item cannot have two active storage locations or simultaneous active reservations; disposed inventory cannot be issued again.
- Corrections are new records that reference the corrected record, never silent edits.
- Missing measurements are never replaced by zero.

Full rules: [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md), [`docs/DOMAIN_MODEL.md`](docs/DOMAIN_MODEL.md), [`docs/WAREHOUSE_WORKFLOWS.md`](docs/WAREHOUSE_WORKFLOWS.md).

## Technology stack

| Layer | Choice | Version |
|---|---|---|
| Language | Kotlin (built into AGP 9) | 2.5.0 |
| Build | Gradle wrapper | 9.9.3 |
| Android Gradle Plugin | `com.android.application` | 9.5.3 |
| UI | Jetpack Compose + Material 3 | Compose BOM 2026.12.00 |
| SDK levels | `minSdk 26`, `targetSdk 37`, `compileSdk 37.2` | — |
| Java source/target | JVM 17 toolchain | 17 |
| Persistence | Room + SQLite | Room 2.8.5, schema v1 exported to `app/schemas` |
| Annotation processing | KSP | 2.3.15 |
| Unit tests | JUnit 4 | 4.13.2 |

Planned but **not yet added** — each requires a justification in the phase where it is introduced: Hilt, Kotlin Serialization, WorkManager, Retrofit/OkHttp, Navigation, theming, localization, UI test frameworks.

## Repository layout

```text
.
├── .github/                 # CI/CD, issue and PR templates, Dependabot, CODEOWNERS
├── app/                     # Single Android module: domain, data, presentation packages
├── docs/                    # Architecture, domain, workflow specs, build baseline
├── gradle/                  # Version catalog and Gradle wrapper
├── jekyll/_posts/           # Staged daily engineering reports for chicagoist.github.io
├── obsidian/                # Project-memory protocol and note templates
├── prompts/                 # Phase gates (PHASE_0 executed, PHASE_1 locked)
├── scripts/                 # Repository validation helpers used by CI
├── vault/                   # Canonical Obsidian vault (settings, plugins, WMP notes)
├── PROJECT_RULES.md         # Binding engineering, memory and delivery rules
└── README.md
```

## Getting started

### Requirements

- JDK 17 **full JDK** (a JRE without `javac` fails Gradle toolchain detection).
- Android SDK with `platforms;android-37.2`, `build-tools;37.0.0` and `platform-tools`.
- No local Gradle installation is needed — use the wrapper.

```bash
# Point Gradle at the Android SDK (file is git-ignored)
echo "sdk.dir=/path/to/android-sdk" > local.properties

# Build, test, lint
./gradlew assembleDebug
./gradlew test
./gradlew lintDebug
```

The debug APK is written to `app/build/outputs/apk/debug/` with application ID `io.github.chicagoist.wmp.debug`.

Common setup failures are documented in [`docs/BUILD_BASELINE.md`](docs/BUILD_BASELINE.md), including the JRE-without-compiler error, the AGP/compose version floors, and the minor SDK platform naming (`android-37.2`, not `android-37`).

## Quality gates and CI/CD

Every push to `main` and every pull request runs the [CI workflow](.github/workflows/ci.yml):

| Job | What it proves |
|---|---|
| Verify Gradle wrapper | The wrapper JAR is genuine and unmodified |
| Build, test and lint | `assembleDebug`, `test` and `lintDebug` pass on a clean runner; APK and lint report are uploaded |
| Validate documentation | Jekyll front matter and Obsidian note front matter parse; no `local.properties`, `.android-sdk/` or keystore is tracked |

Tags matching `v*.*.*` trigger the [release workflow](.github/workflows/release.yml), which rebuilds, re-verifies and attaches a **debug-signed demonstration APK** to a GitHub Release. Release signing is not configured; a production keystore and Play-style publishing pipeline are deliberately out of scope for the pilot.

## Project memory

`vault/` is the canonical Obsidian vault required by [`PROJECT_RULES.md`](PROJECT_RULES.md) §4. It holds the session-start and session-end notes, architecture decisions, implementation state, testing evidence, backlog and daily sessions under `vault/WMP/`.

- Open the folder `vault/` as a vault in Obsidian.
- Settings, core plugins, community plugins and templates are versioned so a future session resumes with the same environment.
- `workspace.json` and credential-bearing plugin data (`remotely-save`, `copilot`) are **git-ignored** and must be configured locally per machine.
- The vault is project memory, not publication material. `vault-to-blog` ships deactivated; nothing is published from this repository automatically.

Details: [`vault/README.md`](vault/README.md) and [`obsidian/OBSIDIAN_PROJECT_MEMORY.md`](obsidian/OBSIDIAN_PROJECT_MEMORY.md).

## Documentation map

| Document | Purpose |
|---|---|
| [`PROJECT_RULES.md`](PROJECT_RULES.md) | Binding project rules: phases, memory, Git, privacy, delivery format |
| [`docs/WMP_Documentation_Pack_v1.2.md`](docs/WMP_Documentation_Pack_v1.2.md) | Consolidated product and technical specification |
| [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) | Platform architecture and technology boundaries |
| [`docs/DOMAIN_MODEL.md`](docs/DOMAIN_MODEL.md) | Reifenkontrolle and inventory domain rules |
| [`docs/WAREHOUSE_WORKFLOWS.md`](docs/WAREHOUSE_WORKFLOWS.md) | Customer-owned wheel and tire logistics |
| [`docs/DELIVERY_CONTRACT.md`](docs/DELIVERY_CONTRACT.md) | Delivery contract and honest status vocabulary |
| [`docs/BUILD_BASELINE.md`](docs/BUILD_BASELINE.md) | Phase 0 environment, versions, failures and gate status |
| [`prompts/PHASE_0.md`](prompts/PHASE_0.md) | Executed phase gate |
| [`prompts/PHASE_1.md`](prompts/PHASE_1.md) | Current phase gate — authorized 2026-12-12 |
| [`docs/PHASE_1_AUTHORIZATION.md`](docs/PHASE_1_AUTHORIZATION.md) | Checklist the owner signs to authorize the first Phase 1 slice |

## Contributing

Contributions follow [`CONTRIBUTING.md`](CONTRIBUTING.md): one logical change per pull request, Conventional Commit messages, all CI checks green, no fabricated claims, no customer or vehicle data. Security issues go through [`SECURITY.md`](SECURITY.md), and all participation is covered by the [Code of Conduct](CODE_OF_CONDUCT.md).

## License

MIT License — see [`LICENSE`](LICENSE). Copyright 2026 Valerii Dubkoff (chicagoist).

WMP is an independent demonstrator. It is not affiliated with, endorsed by, or integrated into any workshop operator's production process.
