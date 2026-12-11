# Contributing to WMP

Thanks for your interest in the Workshop Management Platform. This repository is a pilot demonstrator with strict phase gates, so please read the boundaries before opening a pull request.

## Ground rules

1. **One phase at a time.** Phase 0 (build baseline) is complete. Phase 1 (Customer + optional Vehicle foundation) is locked until the project owner explicitly authorizes it. Pull requests that add features from a later phase will be closed.
2. **No invented requirements.** Do not add company-specific processes, legal rules, credentials, internal identifiers or integrations without an approved specification.
3. **Local-first.** No backend, cloud service, localhost HTTP server or analytics SDK is added to the pilot without explicit approval.
4. **Honest reporting.** Never describe planned work as done, and never claim a test, benchmark, build or deployment that did not happen.
5. **No private data.** Customer names, vehicle registration numbers, workshop procedures, secrets and personal data must never appear in code, tests, fixtures, screenshots, commits or notes.

The binding rules live in [`PROJECT_RULES.md`](PROJECT_RULES.md) and [`docs/DELIVERY_CONTRACT.md`](docs/DELIVERY_CONTRACT.md).

## Development setup

- JDK 17 (a full JDK — a JRE without `javac` breaks Gradle toolchain detection).
- Android SDK with `platforms;android-37.2`, `build-tools;37.0.0`, `platform-tools`.
- Use the Gradle wrapper; do not commit a machine-specific Gradle installation.

```bash
echo "sdk.dir=/path/to/android-sdk" > local.properties
./gradlew assembleDebug test lintDebug
```

`local.properties`, `.android-sdk/` and keystores are git-ignored and must stay that way. CI fails the build if any of them is tracked.

## Branch and pull request workflow

- Branch from `main`; use a descriptive name such as `feat/customer-repository` or `docs/phase-0-baseline`.
- Keep pull requests small and reviewable. Split work that mixes a refactor with a behaviour change.
- Fill in the pull request template, including the exact verification commands and their real outcomes.
- A pull request merges only when CI is green. Failing checks are fixed, never skipped or weakened to pass.

## Commit convention

[Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/), one logical change per commit:

```text
<type>(<scope>): <imperative summary>
```

Common types: `feat`, `fix`, `test`, `docs`, `build`, `ci`, `refactor`, `chore`. Scope examples: `wmp`, `reifen`, `customer`, `repo`, `vault`.

Examples from this repository:

- `feat(wmp): establish phase 0 android build baseline`
- `ci(repo): add build, lint and documentation workflows`
- `docs(wmp): record phase 0 commit hashes and push blocker`

## Definition of done

A change is complete only when all of the following are true, and each is reported separately:

- implementation is finished and reviewed;
- relevant checks (`assembleDebug`, `test`, `lintDebug`, documentation validation) were run **after** the final edit;
- the working tree contains only intended files, with no secrets, build output or unrelated changes;
- documentation affected by the change is updated;
- project memory in `vault/WMP/` records what is **Done**, **Verified**, **Not verified**, **Blocked** and **Next**.

## Documentation and memory

- Architecture and domain documentation lives in `docs/`.
- Session memory lives in the canonical Obsidian vault at `vault/`. Open that folder as a vault, and follow [`obsidian/OBSIDIAN_PROJECT_MEMORY.md`](obsidian/OBSIDIAN_PROJECT_MEMORY.md).
- Daily engineering reports are staged in `jekyll/_posts/`. Creating one locally is not authorization to publish it.

## Licensing of contributions

By submitting a pull request you agree that your contribution is licensed under the [MIT License](LICENSE), matching the project.
