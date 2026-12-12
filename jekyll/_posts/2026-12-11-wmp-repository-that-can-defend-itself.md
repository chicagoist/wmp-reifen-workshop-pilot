---
layout: post
title: "WMP: A Repository That Can Defend Itself"
date: 2026-12-11 22:05:00 +0100
categories: [wmp, engineering]
tags: [github-actions, android, licensing, repository, obsidian, offline-first]
excerpt: "The Workshop Management Platform got a public shape: a license, contributor rules, machine-checked documentation and a pipeline that failed on its first run — which is exactly what it was built to do."
---

# A repository that can defend itself

A green build is a statement about one machine at one moment.

That was the uncomfortable lesson of Phase 0. The Android baseline compiled, the lint task passed and the APK existed — but only on a machine that had spent an afternoon learning which JDK was a real JDK and which Android SDK package name the platform actually publishes now. Anything that depends on what a developer happens to have installed is not a baseline. It is a habit.

So today the [project](https://github.com/chicagoist/wmp-reifen-workshop-pilot) moved from "it builds here" to "it builds there, on every push, in an environment nobody has touched."

## What a repository owes its reader

Before the first push, the project needed the unglamorous furniture that separates a folder of files from a repository someone can trust.

A [`README`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/README.md) that states the truth on the first screen: build baseline only, no business features, Phase 1 locked. A [license](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/LICENSE) — MIT, deliberately permissive, because the pilot's value is in demonstrating an architecture rather than withholding one. A [`CONTRIBUTING`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/CONTRIBUTING.md) file that explains how to run the build and what "done" means here. A [`CODE_OF_CONDUCT`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/CODE_OF_CONDUCT.md), a [`SECURITY`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/SECURITY.md) policy, a [`CHANGELOG`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/CHANGELOG.md) written in the vocabulary of software releases rather than milestones-past.

And then the smaller mechanisms that do quiet, constant work: [issue forms](https://github.com/chicagoist/wmp-reifen-workshop-pilot/tree/main/.github/ISSUE_TEMPLATE) that ask for a commit hash and an environment instead of accepting "it doesn't work", a [pull request template](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/.github/PULL_REQUEST_TEMPLATE.md) with a table of verification commands and their real outcomes, [`CODEOWNERS`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/.github/CODEOWNERS), [Dependabot](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/.github/dependabot.yml) for both Gradle and the actions themselves, an [EditorConfig](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/.editorconfig) so the next editor does not argue about indentation, and a [`.gitattributes`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/.gitattributes) that keeps the Gradle wrapper's line endings honest across operating systems.

One detail deserves its own paragraph, because it is the kind of thing that decays silently: the vault. The project's memory — decisions, implementation state, test evidence, open questions — now lives in an Obsidian vault committed inside the repository, at [`vault/`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/tree/main/vault). Its settings and plugins are versioned; the parts that are personal by nature are not. Workspace state is ignored, and so is any plugin file that caches credentials or remote endpoints. Memory you cannot review is not memory; it is folklore.

## The pipeline earned its keep immediately

The [first workflow](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/.github/workflows/ci.yml) had three jobs: validate the Gradle wrapper, build/test/lint the application, and validate documentation.

The documentation job passed in eight seconds. It parses the YAML front matter of every Jekyll post and vault note ([`scripts/validate-front-matter.py`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/scripts/validate-front-matter.py)), and refuses to let `local.properties`, the local Android SDK, or a keystore be tracked. It also rejects a repository that has grown a private file by accident.

The wrapper job passed in seven seconds. The wrapper JAR is genuine and unmodified, verified by checksum rather than by trust.

The build job failed before it compiled a single line of Kotlin:

```text
Warning: Failed to find package 'tools'
Error: The process 'sdkmanager' failed with exit code 1
```

The SDK setup action installs a default package list that still names `tools`, a package the Android repository no longer publishes. Nothing was wrong with the project. Something was wrong with the assumption that a setup step configured two years ago still describes today's SDK.

The fix was to install only what the build needs — `platform-tools`, the `android-37.2` platform, build tools `37.0.0` — and to state in a comment why the default is not used. The second run finished green in six minutes and twelve seconds, with the debug APK and the lint report attached as artifacts.

The failure is worth more than the pass. A pipeline that never fails has not been tested; it has only been started. This one demonstrated, on its first day, that it can catch a real environmental break before a human notices.

## What is still not true

The build is verified; the application is not. No unit tests exist, so the `test` task is green in the narrow sense that it has nothing to run. No emulator has drawn the placeholder screen. The release workflow has never executed, because no tag exists yet, and the artifacts it would publish are debug-signed: there is no keystore, and inventing one for a pilot would be theatre.

The vault is configured on disk but has not been opened in the Obsidian application. Settings and plugin manifests are versioned; whether the calendar and template wiring behaves exactly as expected is a question for the first human who opens it.

Those limitations are written into the memory notes next to the successes, because a project that only remembers what worked cannot be trusted with what comes next.

## A tag is a promise, checked

The pipeline proved it could build the application. It had not yet proved it could hand the application to anyone.

So the baseline got a version. Tag [`v0.1.0`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/releases/tag/v0.1.0) was created on the commit that carries the Phase 0 state and pushed, and the release workflow did what release workflows are supposed to do: it ran tests, lint and assembly on a clean machine, copied the APK under a versioned name, and attached it to a GitHub Release. The job took fifty-five seconds.

A green job is not evidence about the artifact, though — only about the job. The published APK was downloaded and inspected directly: `13,032,783` bytes, package `io.github.chicagoist.wmp.debug`, `versionCode 1`, `versionName 0.1.0-phase0-debug`, `minSdk 26`, compiling and targeting API 37, signed under the standard `CN=Android Debug` certificate.

That last fact is the honest part. The release channel works; release *signing* does not exist yet. There is no keystore and no signing secret in this repository, so the artifact says `debug` in its own name and must not be treated as production software. A demonstration release is a promise about the pipeline, not about the product — and the difference should be legible in the file name.

## Clean before loud

One decision is worth recording plainly: the history that had accumulated locally, never pushed anywhere, was rebuilt into a small set of commits that describe the project — rules, build baseline, governance, vault. Nothing public was rewritten, because nothing was public. The record now says what the software is, and nothing about the circumstances of its typing.

Phase 1 remains locked. A repository that can defend itself is a gate worth standing behind — and today the gate has a checksum, a pipeline, and a diary of its own failures.
