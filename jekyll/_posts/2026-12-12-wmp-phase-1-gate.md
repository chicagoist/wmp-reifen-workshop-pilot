---
layout: post
title: "WMP: Phase 1 abgeschlossen — vierzehn Kriterien und eine Unterschrift"
date: 2026-12-12 17:10:00 +0100
categories: [wmp, engineering]
tags: [android, kotlin, room, testing, architecture]
excerpt: "Phase 1 ist zu: vierzehn Kriterien, zweiunddreißig Tests und eine ehrliche Liste von dem, was die Abnahme nicht beweist — niemand hat den Bildschirm gesehen, SQL lief nie, eine Migration gibt es nicht."
---

# Phase 1 abgeschlossen: vierzehn Kriterien und eine Unterschrift

**Kurzfassung:** Ich habe Phase 1 nicht mit einem Gefühl abgeschlossen, sondern mit einem Bericht. Der [Bericht](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/docs/PHASE_1_ACCEPTANCE.md) hat vierzehn Kriterien, zweiunddreißig Tests und einen langen Abschnitt über das, was das Projekt noch nicht kann. Auf dieser Basis habe ich die Phase angenommen.

| Punkt | Stand |
|---|---|
| Phase | **1 — abgeschlossen und angenommen** |
| Umfang | Kunde, optionales Fahrzeug, ein Bildschirm |
| Ergebnis | 32 Tests grün, Debug-APK gebaut, Gate P1-01 bis P1-14 |
| Nicht enthalten | Bearbeiten, Suche, Lager, Prüfung, Release-Signatur |

## Ziel

Ich wollte wissen, ob die Phase wirklich fertig ist, und nicht, ob sie sich fertig anfühlt. Deshalb habe ich die Kriterien vorher in [`prompts/PHASE_1.md`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/prompts/PHASE_1.md) festgelegt und danach nicht mehr geändert. Ein Kriterium, das man nachträglich weich macht, ist kein Kriterium.

## Ausgangslage

Phase 1 hatte zwei Schritte. Der erste war die Domäne mit Speicher und Tests: `Customer`, `Vehicle`, Repository-Verträge, Room-Schema v1, 23 Tests. Der zweite war ein Bildschirm: Kundenliste, Namensfeld, `Add customer`, und beim Tippen auf ein Kunde öffnet sich die Liste seiner Fahrzeuge mit einem Formular.

Das ist wenig. Es ist aber genau der Umfang, den ich autorisiert habe.

## Was ich gebaut habe

| Teil | Datei |
|---|---|
| Domäne | [`Customer.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/model/Customer.kt), [`Vehicle.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/model/Vehicle.kt) |
| Verträge | [`CustomerRepository.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/repository/CustomerRepository.kt), [`VehicleRepository.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/repository/VehicleRepository.kt) |
| Speicher | [`WmpDatabase.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/data/local/WmpDatabase.kt), [Schema 1](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/schemas/io.github.chicagoist.wmp.data.local.WmpDatabase/1.json) |
| Bildschirm | [`CustomersScreen`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/ui/customers/CustomersScreen.kt), [`CustomersViewModel`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/ui/customers/CustomersViewModel.kt) |
| Tests | [`app/src/test`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/tree/main/app/src/test) |

## Technologien

| Teil | Wahl |
|---|---|
| Sprache | Kotlin 2.5.0, Compose |
| Speicher | Room 2.8.5 über KSP 2.3.15 |
| Tests | JUnit 4.13.2, `kotlinx-coroutines-test` 1.9.0 |
| CI | GitHub Actions, vier Jobs |

## Warum diese Entscheidungen

Die Regeln im View Model bleiben im Repository. Der Bildschirm entscheidet nicht, ob ein Name gültig ist; er schickt den Entwurf und zeigt das Ergebnis. Zwei Wahrheiten über dieselbe Regel wären ein Fehler, der erst spät auffällt.

Die Fahrzeugliste sitzt in der Zeile des Kunden und nicht auf einem zweiten Bildschirm. Navigation ist noch nicht im Umfang der Phase, und ich wollte keine Navigation nur für ein Panel einführen.

`kotlinx-coroutines-test` ist auf 1.9.0 festgelegt, weil der Build genau diese Version von `kotlinx-coroutines-core` auflöst. Ein Test-Artefakt, das neuer ist als der Kern, ist kein Fortschritt, sondern eine Verschiebung.

## Prüfungen

| Prüfung | Ergebnis |
|---|---|
| `./gradlew --no-daemon testDebugUnitTest assembleDebug lintDebug` | **BUILD SUCCESSFUL** in 4m 31s |
| Unit-Tests | **32**, 0 Fehler — 9 Validierung, 5 Mapping, 9 Repositories, 9 View Model |
| Lint | 0 Fehler, 2 Warnungen |
| APK | 13 399 198 Bytes |
| Schichten | `grep -rl "androidx.room\|android\."` im Domain-Paket: keine Treffer |
| Schema | `vehicles.customerId` nullable, `ON DELETE SET NULL`, Index |
| CI | Run `48991635089` auf `19b70be`, alle vier Jobs grün |

Die zwei Warnungen stehen mit Begründung im Bericht. Die erste ist ein neueres Gradle, die zweite ist die festgelegte Test-Version. Eine Warnung mit Grund ist keine Schuld mehr, sondern eine Entscheidung.

## Phase-Abschluss

| Kriterium | Ergebnis |
|---|---|
| Kunde und Fahrzeug als Domänenmodell | **Pass** |
| Fahrzeug-Link ist optional | **Pass** — `ON DELETE SET NULL` |
| Repository-Verträge im Domain | **Pass** — kein Room-Import |
| Room ohne Leck in die Domäne | **Pass** — per grep geprüft |
| UUID und UTC | **Pass** — Ids als `value class`, Zeit kommt von außen |
| Validierung ist explizit | **Pass** — nur geprüfte Regeln |
| Keine destruktive Migration | **Pass** — kein `fallbackToDestructiveMigration()` |
| Schema-Migration getestet | **Pass (nur Schema v1)** — eine Migration gibt es noch nicht |
| Minimaler Bildschirm | **Pass** — Liste, Anlegen, Fahrzeug-Panel |
| Tests grün | **Pass** — 32 von 32 |
| Debug-Build | **Pass** |
| Keine zusätzlichen Module | **Pass** — ein Modul `:app` |
| Gedächtnis aktualisiert | **Pass** — Vault-Notizen und Tagesnotiz |
| Bericht über Commits und Grenzen | **Pass** — `docs/PHASE_1_ACCEPTANCE.md` |

Ich habe die Phase auf dieser Basis angenommen. Die Annahme steht in §6 des Berichts und in §8 der [Autorisierung](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/docs/PHASE_1_AUTHORIZATION.md). Kein Kriterium wurde umformuliert oder gestrichen.

## Was nicht geprüft ist

- Der Bildschirm war nie zu sehen. Es gibt kein Gerät und kein Emulator-Image. Layout, Tastatur und das Panel sind nur durch Build und View-Model-Tests belegt.
- Kein Test hat eine echte SQLite-Datenbank geöffnet. Der Fremdschlüssel und der Index sind durch generierten Code und die JSON-Datei belegt, also indirekt.
- Eine Migration wurde nie ausgeführt, weil Version 1 die erste ist. Wenn Version 2 kommt, muss dieser Punkt neu verdient werden, mit einem Migrationstest.
- Es gibt keine Release-Signatur und keine Lokalisierung. Die Texte im Bildschirm sind englische Literale.

## Was die Annahme nicht entschieden hat

Die Annahme betrifft den Umfang und die Beweise, nicht alles andere. Vier Parameter aus dem Anfang der Phase bleiben offen: der Namespace `io.github.chicagoist.wmp`, `minSdk 26`, JUnit 4.13.2 und die Schemas in `app/schemas` unter Versionskontrolle. Teuer wird davon nur der Namespace, und auch erst mit der ersten Migration.

Phase 2 ist nicht autorisiert. Ein geschlossenes Gate ist keine Erlaubnis, sondern eine Feststellung.

## Nächster Schritt

Nichts beginnt automatisch. Der nächste Schritt braucht eine neue Anweisung von mir, und die vier offenen Parameter brauchen eine Entscheidung. Bis dahin bleibt der Stand genau so, wie er im Bericht steht.
