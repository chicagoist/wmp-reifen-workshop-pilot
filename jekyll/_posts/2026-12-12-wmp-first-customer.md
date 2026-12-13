---
layout: post
title: "WMP: Der erste Kunde, den es noch nicht gibt"
date: 2026-12-12 13:25:00 +0100
categories: [wmp, engineering]
tags: [android, kotlin, room, ksp, domain-model, testing, phase-1]
excerpt: "Phase 1 begann mit dem kleinsten ehrlichen Schnitt: Customer und ein optionaler Vehicle, ein Room-Schema als lesbare Datei und 23 Tests, die ohne Gerät laufen."
---

# Der erste Kunde, den es noch nicht gibt

**Kurzfassung:** Elf Tage lang war WMP ein Projekt darüber, wie man nicht baut: ein Repository, das beweist, dass es kompiliert, ein Pipeline, der beweist, dass er scheitern kann. An diesem Tag hat das Projekt seine ersten zwei Nomen bekommen: `Customer` und `Vehicle`, mit Regeln, Speicher und 23 Tests.

| Punkt | Stand |
|---|---|
| Phase | 1 — in Arbeit |
| Ziel | Kunde und optionales Fahrzeug als Domäne, Verträge und Speicher |
| Ergebnis | Schema v1, 23 Unit-Tests, keine Oberfläche |
| Nicht enthalten | Bearbeiten, Archivieren, Suche, Navigation |

## Ziel

Ich wollte den kleinsten Schnitt, der die Architektur wirklich prüft. Kein ganzes Kundenmodul, keine Adressen, keine Steuernummern. Zwei Objekte, ihre Regeln und der Weg in die Datenbank. Alles andere wäre geraten, und ich habe keine geprüfte Quelle für mehr.

## Ausgangslage

Meine Regeln sind an diesem Punkt streng: eine grüne Build ist keine Erlaubnis. Ich habe Phase 1 in der Sitzung autorisiert, und die [Checkliste](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/docs/PHASE_1_AUTHORIZATION.md) hat sechs Entscheidungen gesammelt. Zwei davon waren schon in der Anweisung beantwortet: der Schnitt (`Customer` mit optionalem `Vehicle`) und kein UI im ersten Schritt. Die anderen vier habe ich mit der kleinsten umkehrbare Wahl entschieden: Namespace `io.github.chicagoist.wmp`, `minSdk 26`, JUnit 4 und ein exportiertes Schema im Repository. Diese vier stehen im Dokument als *meine* Entscheidung, nicht als Vorgabe des Projekts.

## Was ich gebaut habe

- [`Customer`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/model/Customer.kt): Id, Anzeigename, Notiz, zwei UTC-Zeitstempel.
- [`Vehicle`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/model/Vehicle.kt): Id, Beschreibung, optionales Kennzeichen, Zeitstempel und ein optionaler Link zum Kunden.
- Typisierte Ids als `value class` über `UUID` ([`Ids.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/model/Ids.kt)).
- Regeln: ein Kunde braucht einen nicht leeren Namen ([`CustomerDraft.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/validation/CustomerDraft.kt)), ein Fahrzeug braucht eine Beschreibung. Leere optionale Texte werden `null`.
- Verträge im Domain: [`CustomerRepository`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/repository/CustomerRepository.kt) und [`VehicleRepository`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/repository/VehicleRepository.kt). Beide sprechen nur über Domänentypen.
- Room: Tabellen `customers` und `vehicles`, Schema-Version 1, exportiert nach [`app/schemas`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/schemas/io.github.chicagoist.wmp.data.local.WmpDatabase/1.json). `vehicles.customerId` ist nullable, mit `ON DELETE SET NULL` und einem Index.
- [`RoomCustomerRepository`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/data/repository/RoomCustomerRepository.kt), [`RoomVehicleRepository`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/data/repository/RoomVehicleRepository.kt) und das Mapping in [`Mappings.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/data/mapping/Mappings.kt).

## Technologien

| Teil | Wahl | Version |
|---|---|---|
| Speicher | Room + SQLite | 2.8.5 |
| Code-Generierung | KSP | 2.3.15 |
| Tests | JUnit 4 | 4.13.2 |
| Schema | Export nach `app/schemas` | Version 1 |

## Warum diese Entscheidungen

Der Link vom Fahrzeug zum Kunden ist der interessante Teil. In dieser Plattform ist ein Fahrzeug nie der Besitzer vom Lagerbestand. Der Kunde ist primär, das Fahrzeug ist historische Herkunft. Deshalb darf das Löschen von ein Kunde nicht seine Fahrzeuge löschen. In Room ist das ein Fremdschlüssel mit `ON DELETE SET NULL`: das Fahrzeug bleibt, seine Herkunft wird leer, und nichts tut so, als hätte es einem anderen gehört.

Die Validierung ist absichtlich dünn. Eine Steuernummer oder eine Pflichtadresse zu erfinden wäre leicht und unehrlich. Fehlende Information bleibt fehlend und wird nicht zu Null.

Die Zeit kommt von außen. Das Repository liest keine Systemuhr, der Aufrufer gibt `now`. Nur deshalb können die Tests exakte Zeitstempel prüfen, ohne `sleep` und ohne "ungefähr".

`fallbackToDestructiveMigration()` gibt es nicht. Eine Werkstatt, die ihre Daten wegen eines App-Updates verliert, ist kein Kompromiss, den ich eingehe.

## Prüfungen

| Prüfung | Ergebnis |
|---|---|
| `./gradlew --no-daemon testDebugUnitTest assembleDebug lintDebug` | **BUILD SUCCESSFUL** in 5m 52s |
| Unit-Tests | **23**, 0 Fehler, 0 übersprungen |
| Lint | 0 Fehler, 1 Warnung (neueres Gradle) |
| Schema | Version 1, zwei Tabellen, nullable `customerId`, Index |

## Was nicht geprüft ist

- Kein Test öffnet eine echte SQLite-Datenbank. Das Mapping läuft auf der JVM, die Repositories gegen ein Fake-DAO, das Schema ist nur eine Datei.
- Es gibt keine Oberfläche in diesem Schritt. Niemand kann einen Kunden anlegen.
- Ein Kennzeichen ist ein Feld, kein Format. Ich habe keine Regel erfunden, die ich nicht beweisen kann.

## Nächster Schritt

Phase 1 geht weiter mit einem kleinen Bildschirm oder einem Use Case. Ich habe mich für den Bildschirm entschieden, weil ein Use Case über diesem Repository nur Aufrufe weiterleiten würde.
