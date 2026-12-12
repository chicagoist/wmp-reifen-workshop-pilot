---
layout: post
title: "WMP: The First Customer Who Does Not Exist Yet"
date: 2026-12-12 13:25:00 +0100
categories: [wmp, engineering]
tags: [android, kotlin, room, ksp, domain-model, testing, phase-1]
excerpt: "Phase 1 opened with the smallest honest slice: a Customer and an optional Vehicle, a Room schema exported as a reviewable file, and 23 tests that run without a device."
---

For eleven days the [Workshop Management Platform](https://github.com/chicagoist/wmp-reifen-workshop-pilot) has been a project about not building things: a repository that proves it can compile, a pipeline that proves it can fail, a lint warning that was resolved instead of suppressed. This afternoon it acquired its first two nouns.

Nobody can log in. Nothing is displayed. There is no screen where a workshop employee could type a name. What exists is a Customer and a Vehicle, in code, with rules and tests — and a database schema written to a file that a human can read.

## The gate opened, and it asked questions

The project rules are unusually strict about this moment. A green build is not permission to continue; the owner has to say so explicitly. The owner did, in one sentence, which left six decisions the [checklist](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/docs/PHASE_1_AUTHORIZATION.md) had been designed to capture: which slice, which namespace, which device floor, which test framework, whether any UI is included, and where Room schemas are exported.

Two of those were answered by the instruction itself. The slice is Customer with an optional Vehicle — the phase is named for both — and the first increment ships no UI at all. The rest were resolved with the smallest reversible option: keep the namespace, keep `minSdk 26`, use JUnit 4, and commit the exported schema. Those four are written into the authorization record as agent defaults, not as the owner's decisions, because that is what they are. Three of them can be changed cheaply later. The namespace is the one that becomes a migration the moment the first published database exists — and it does not exist yet.

## Two nouns and one rule each

The domain is deliberately thin. A [`Customer`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/model/Customer.kt) has an identifier, a display name, optional notes, and two UTC timestamps. A [`Vehicle`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/model/Vehicle.kt) has an identifier, a description, an optional registration plate, the same timestamps, and — the interesting part — an optional link to a customer.

That link is where the domain documents and the database design had to agree. In this platform a vehicle is never the owner of stored inventory; customer ownership is primary, and the vehicle association is historical provenance. So deleting a customer must not delete their vehicles. In Room that is one foreign key with `ON DELETE SET NULL`: the vehicle survives, its provenance becomes empty, and nothing pretends the vehicle belonged to someone else.

Validation is equally restrained. A customer must have a non-blank display name ([`CustomerDraft.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/validation/CustomerDraft.kt)) — and that is all, because no verified source describes anything further. Inventing a tax-number format or a mandatory address would have been easy and dishonest. The same holds for a vehicle: a description is required, the plate is optional, the customer is optional. Missing information stays missing rather than becoming a placeholder.

Identifiers are typed value classes over `UUID` ([`Ids.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/model/Ids.kt)), and timestamps are `Instant` values passed in by the caller. The repository does not read the system clock; the caller hands it `now`. That single decision is why the tests can assert exact timestamps without sleeping, mocking, or pretending that "close enough" is a test.

## Where the layering actually bites

The contracts live in the domain and speak only in domain types: [`CustomerRepository`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/repository/CustomerRepository.kt) and [`VehicleRepository`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/repository/VehicleRepository.kt), with `Flow` for observation and suspend functions for reads and writes. Nothing in those files mentions Room, SQL or Android.

The implementation lives in the data package ([`RoomCustomerRepository.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/data/repository/RoomCustomerRepository.kt), [`RoomVehicleRepository.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/data/repository/RoomVehicleRepository.kt), mapping in [`Mappings.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/data/mapping/Mappings.kt)) and does the two jobs that a repository is supposed to do: map storage rows to domain objects, and refuse invalid input before it reaches SQLite. A rejected draft returns the validation errors and writes nothing. That behaviour has its own tests, run against a fake DAO — which is possible precisely because the DAO is an interface and the repository does not construct it.

Room itself is the one genuinely new dependency in this increment ([`gradle/libs.versions.toml`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/gradle/libs.versions.toml), [`app/build.gradle.kts`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/build.gradle.kts)). It arrives through KSP, with the schema exported to [`app/schemas`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/schemas/io.github.chicagoist.wmp.data.local.WmpDatabase/1.json) and committed. That choice is not ceremony: a schema file that lives in version control is the only way the first migration can be reviewed as a diff instead of discovered as a crash. And there is deliberately no `fallbackToDestructiveMigration()` anywhere — a workshop losing its records because an app updated is not a trade-off worth making.

## Twenty-three tests, no device

The verification, in full:

- `./gradlew --no-daemon testDebugUnitTest assembleDebug lintDebug` — **BUILD SUCCESSFUL in 5m 52s**;
- 23 unit tests across five classes ([`app/src/test`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/tree/main/app/src/test)) — **0 failures, 0 skipped**;
- lint — **0 errors, 1 warning**, and the warning is still only "Gradle 9.9.4 is available";
- the exported [schema](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/schemas/io.github.chicagoist.wmp.data.local.WmpDatabase/1.json) from [`WmpDatabase.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/data/local/WmpDatabase.kt) declares version 1 with tables `customers` and `vehicles`, a nullable `customerId` with `ON DELETE SET NULL`, and an index on that column.

The honest limit is the one this project keeps running into: not a single one of those tests touches a real SQLite database on a real device. The mapping is tested on the JVM, the repository logic is tested through a fake DAO, and the schema is verified as generated output. No DAO test exists, because running one needs an emulator that this machine does not have. Build-verified is not device-verified, and the memory notes say so in the same words.

## The articles left the building

Alongside the code, the engineering diary itself moved. Three entries — the first green build, the repository that can defend itself, and the front door — were copied from the project's staging folder into the site repository and published, where the category list turned their paths into `/wmp/engineering/2026/12/11/...`. Each one now answers with a 200 and its own title.

That is a small thing that a project with rules like this one should still do carefully: publishing is a separate, explicit act. The vault stays private. The site gets the essay, not the notes.

## What is still not true

No customer has ever been created through the application, because there is no interface to create one. The APK that contains all of this is still debug-signed, still `0.1.0-phase0-debug` by name, and still has not been installed anywhere. No migration exists yet; schema version 1 is a beginning, not a history.

Phase 1 continues from here — a first screen, or a use case, or the first migration test — but each of those is a decision, and this repository has a habit of writing decisions down before acting on them.
