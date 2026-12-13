---
layout: post
title: "WMP: Ein Feld pro Wert, und ein Brief an die Datenhändler"
date: 2026-12-13 18:00:00 +0100
categories: [wmp, engineering]
tags: [android, kotlin, room, compose, domain-model, vehicle-data]
excerpt: "Das Formular bekommt für jeden Wert ein eigenes Feld, die geschlossenen Felder werden Listen, und vier Datenhändler bekommen eine kurze Anfrage."
---

# Ein Feld pro Wert, und ein Brief an die Datenhändler

**Kurzfassung:** Das Formular für die Raddaten war zu schmal. Ein Reifenbetrieb braucht nicht zwei Zahlen, sondern sieben Angaben. An diesem Tag hat jede Angabe ihr eigenes Feld bekommen, drei davon als Auswahlliste. Dazu kam ein Hinweis, wo man die Werte findet, und ein fertiger Text für die Anfrage an die Datenhändler.

| Punkt | Stand |
|---|---|
| Ziel | Reifengröße, Bolzenzahl, Drehmoment, Druck, Modell, Jahr, Karosserie, Kraftstoff |
| Ergebnis | Schema 4, 88 Tests, ein Formular mit Listen und einem Hinweisblock |
| Nicht enthalten | Eine Lizenz, ein Vertrag, eine Antwort eines Händlers |
| Nicht geprüft | Kein Gerät, kein Emulator, keine Migration gegen echtes SQLite |

## Ziel

Meine Anweisung war klar: einzelne Felder für Reifengröße, Anzahl der Radbolzen, Anzugsdrehmoment, Modell, Baujahr, Karosserieform und Kraftstoffart. Jahr, Karosserie, Bolzenzahl und Kraftstoff sollten Auswahllisten sein. Dazu wollte ich einen Hinweis, wo diese Werte stehen. Die Daten will ich während der Arbeit in der Werkstatt eintragen.

## Ausgangslage

Bis heute konnte das Formular nur Drehmoment und zwei Drücke. Es kannte auch nur den Schlüssel aus Marke, Modell und Jahr, und den füllte die Fahrgestellnummer. Bei einem europäischen Auto liefert die kostenlose US-Datenbank oft kein Modell. Dann war das Formular gesperrt. Das war ehrlich, aber unbrauchbar.

## Was ich gebaut habe

- Ein eigenes Feld für jeden Wert im Formular auf dem Tab `Wheels by VIN`: Marke, Modell, Baujahr, Karosserieform, Kraftstoffart, Reifengröße, Radbolzen, Drehmoment, Druck vorn, Druck hinten und die Quellennotiz.
- Baujahr (1980–2028), Karosserieform, Kraftstoffart und Bolzenzahl sind Auswahllisten. Jede Liste hat den Eintrag `Not specified`, damit ein aus der Fahrgestellnummer gefüllter Wert wieder weg kann.
- Marke und Modell bleiben freier Text. Das Formular öffnet auch dann, wenn die Fahrgestellnummer kein Modell geliefert hat. Gespeichert wird erst, wenn Marke und Modell da sind.
- Ein Block `Where to look`: Reifenflanke, Aufkleber im Türrahmen oder am Tankdeckel, Betriebsanleitung, Herstellerportal, Zulassungsbescheinigung Teil I und das Werkstattjournal.
- Ein neuer Satz Regeln im [`WheelSpecValidator`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/domain/vin/WheelSpec.kt): Marke und Modell sind Pflicht, mindestens ein Wert ist Pflicht, jede Zahl muss größer als null sein, die Quelle ist Pflicht. Eine Reifengröße allein ist schon ein Wert.
- Vier neue, nullable Spalten in `wheel_specs` (Schema 4, [`MIGRATION_3_4`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/data/local/Migrations.kt)): `bodyType`, `fuelType`, `tyreSize`, `boltCount`.
- [`docs/DATA_SOURCE_REQUESTS.md`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/docs/DATA_SOURCE_REQUESTS.md): Adressen, Testbedingungen und ein fertiger Anfragetext auf Deutsch und Englisch.

## Technologien

| Teil | Wahl | Version |
|---|---|---|
| Formular | Jetpack Compose, Material 3 | BOM 2026.12.00 |
| Speicher | Room + SQLite | 2.8.5 |
| Schema | Export nach `app/schemas` | Version 4 |
| Tests | JUnit 4 | 4.13.2 |

## Warum diese Entscheidungen

Die Auswahllisten sind Absicht. Eine Karosserieform ist keine Messung, aber sie ist auch kein freier Text: Wenn jeder Monteur ein anderes Wort tippt, findet man später nichts wieder. Die Liste ist Werkstattsprache, keine Typgenehmigung. Deshalb steht sie im Code und nicht in der Datenbank: gespeichert wird der Name des Aufzählungswerts, angezeigt das Etikett.

Marke und Modell bleiben Text, weil ich sie nicht erfinden kann. Die Fahrgestellnummer füllt sie, der Monteur korrigiert sie nach dem Fahrzeugschein.

Die Migration ist additiv und nullable. Eine Zeile, die vorher ohne Reifengröße gespeichert wurde, behält keine. Ich fülle nichts mit einem geratenen Wert.

Eine Lizenz habe ich nicht. Deshalb bleibt das Werkstattjournal eine gültige Quelle: Seite und Datum in die Notiz, fertig. Für die Lizenz habe ich die vier Händler herausgesucht, die solche Daten wirklich verkaufen: TecAlliance, Autodata, HaynesPro und Hella Gutmann. Drei davon nennen einen Testzeitraum, zwei verlangen danach ein Jahr Laufzeit. Ob es eine kostenlose Variante mit ihrer Werbung gibt, steht nirgends. Ich habe die Frage in den Brief geschrieben, aber ich verspreche keine Antwort.

## Prüfungen

| Prüfung | Ergebnis |
|---|---|
| `./gradlew :app:assembleDebug :app:testDebugUnitTest` | **BUILD SUCCESSFUL** in 1m 21s |
| Unit-Tests | **88**, 0 Fehler, 0 übersprungen (vorher 78) |
| `./gradlew :app:lintDebug` | 0 Fehler, 3 Warnungen (nur Versionshinweise) |
| Front-Matter-Prüfung | 16 Dateien, 0 Fehler |
| Schema 4 gegen Migration | vier nullable Spalten, alles andere unverändert |

Der erste Build ist gescheitert. Diese Version von Material 3 kennt `MenuAnchorType` nicht, also ließ sich die vorgefertigte Auswahlbox nicht kompilieren. Jetzt öffnet ein Knopf eine einfache Liste. Das ist eine stabile Schnittstelle und für vier Listen genug.

## Was nicht geprüft ist

- Kein Gerät, kein Emulator. Das Formular, die Listen und der Hinweisblock waren nie auf einem Bildschirm.
- `MIGRATION_3_4` lief nie gegen eine echte SQLite-Datei. Room prüft das SQL beim Kompilieren, mehr nicht.
- Keine Anfrage ist verschickt, also gibt es keine Antwort, keinen Preis und keinen Testzugang.
- Ob eine Reifengröße zum Fahrzeug passt, prüft die App nicht. Sie speichert, was der Monteur einträgt.

## Nächster Schritt

Ich schicke den Text an die vier Händler und trage in der Werkstatt 20 bis 30 Fahrzeuge ein. Bei jedem Fahrzeug vergleiche ich den Wert mit dem Aufkleber am Auto. Erst danach entscheide ich, ob eine Lizenz nötig ist oder ob das Journal reicht.
