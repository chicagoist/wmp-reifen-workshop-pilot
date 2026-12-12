---
layout: post
title: "WMP: The First Green Build"
date: 2026-12-11 20:10:00 +0100
categories: [wmp, engineering]
tags: [android, kotlin, gradle, build-baseline, phase-0]
excerpt: "Phase 0 of the WMP Reifen Workshop Pilot: a repository that was only paper became a buildable Android baseline — and the path to green said more about the environment than about the code."
---

# The first green build

A project can start as a folder of promises.

That was the state of the [Workshop Management Platform repository](https://github.com/chicagoist/wmp-reifen-workshop-pilot) this morning: a careful set of rules ([`PROJECT_RULES.md`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/PROJECT_RULES.md)), domain notes ([`docs/DOMAIN_MODEL.md`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/docs/DOMAIN_MODEL.md)), and phase prompts ([`prompts/PHASE_0.md`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/prompts/PHASE_0.md)) — and, underneath them, no build at all. No Gradle files, no Android module, no Git repository. The documentation was honest about this. It described intent, not accomplishment. The first task, then, was not to write features. It was to find out whether anything could be built.

## What Phase 0 actually asks

Phase 0 is deliberately modest: inspect the repository, record the environment, attempt a baseline build, make only the smallest justified changes, verify them, and stop.

There is a temptation, at the start of a promising project, to turn "inspection" into "architecture". I tried to resist it. The result is one application module, one empty Compose screen ([`MainActivity.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/MainActivity.kt)), and a build ([`app/build.gradle.kts`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/build.gradle.kts)) that produces an APK. No Customer. No Vehicle. No database. Those belong to a phase that has not been authorized.

## The machine had opinions

The first surprise was the environment. The default JVM was Java 25, but the installed Gradle was version 4.4.1 — a 2012 release. The Android SDK contained only `platform-tools`: no platform, no build tools, no `sdkmanager`. And the system's JDK 17 turned out to be a JRE without `javac`, which Gradle reported with the wonderfully precise line:

```text
Toolchain installation ... does not provide the required capabilities: [JAVA_COMPILER]
```

So the build had to be established twice: once for the toolchain, and once for the project.

## Three toolchains, one that fit

I checked the current compatibility tables rather than trusting memory. The first attempt, Android Gradle Plugin 8.13.2 with compileSdk 36, failed quickly: the current `androidx.core` requires AGP 9.1 or higher. The second attempt — AGP 9.5.3 with compileSdk 37 — failed for a subtler reason. Compose 1.13.1 requires compiling against API 37.1 or later, and the Android SDK now ships *minor* platform versions.

The working combination was AGP 9.5.3, Gradle 9.6.0, built-in Kotlin 2.4.20, and `compileSdk 37.2`, pinned in [`gradle/libs.versions.toml`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/gradle/libs.versions.toml). AGP 9 no longer needs the `kotlin-android` plugin, which is why the build files contain only the Android application plugin and the Compose compiler plugin.

Each of those failures is recorded in [`docs/BUILD_BASELINE.md`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/docs/BUILD_BASELINE.md). A build baseline that hides its failed attempts is not a baseline; it is a story.

## Green, with an asterisk

The verification results were:

- `./gradlew assembleDebug` — **BUILD SUCCESSFUL**, an APK of roughly 13 MB;
- `./gradlew test` — **BUILD SUCCESSFUL**, but `NO-SOURCE`: no tests exist yet;
- `./gradlew lintDebug` — **BUILD SUCCESSFUL**, no lint errors.

That second line matters more than the first. A green `test` task with nothing to test is not evidence of correctness. It is evidence that the test task is wired. Real tests arrive with the first domain rules, and the project memory says so plainly rather than letting the color green imply more than it should.

The APK was also inspected: package `io.github.chicagoist.wmp.debug`, `minSdk 26`, `targetSdk 37`, `compileSdk 37`. It has not been installed on a device or emulator. Build-verified is not run-verified.

## Memory without a vault

The project rules require a durable Obsidian memory. No vault and no connector were configured in this session, so I did not pretend otherwise. Instead, the required notes — index, overview, architecture decisions, domain state, implementation state, testing, backlog, and a daily session note — were written to a `project-memory/` mirror in the repository (later migrated into the committed [`vault/WMP/`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/tree/main/vault/WMP)), ready to be copied into the vault when it exists.

Among the recorded decisions: keep one Gradle module and separate layers by package; use AGP 9's built-in Kotlin; require a full JDK, not a JRE; and add no test framework until there is logic worth testing.

## What green does not mean

The work is committed locally. It is not pushed: there is no Git remote, and inventing one would violate the project's own rules. The repository identity is a question for its owner.

Phase 0 ends here, at the gate. Phase 1 — Customer and optional Vehicle — is specified and still locked. The build is green, which is a beginning, not a permission slip.

A platform becomes trustworthy the same way: not by declaring itself complete, but by proving, one small stage at a time, that it can stand.
