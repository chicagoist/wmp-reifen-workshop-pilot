---
layout: post
title: "WMP: Die Eingangstür der App"
date: 2026-12-12 01:00:00 +0100
categories: [wmp, engineering]
tags: [android, kotlin, ci, lint, obsidian]
excerpt: "Ein kleiner Durchgang durch die Robustheit von WMP: ein verschobenes Action-Update, das erste Launcher-Icon, harte Backup-Regeln und ein Formular, das aus der Phase-1-Autorisierung eine Entscheidung macht."
---

# Die Eingangstür der App

**Kurzfassung:** Meine App hat keine Kunden, keine Fahrzeuge, keine Prüfungen und kein Lager. Aber sie hat seit heute ein Gesicht und eine Tür: ein Launcher-Icon und einen Namen. Dazu kommen zwei Regeln, die auf dem Gerät wirken, und ein Dokument, das die Autorisierung von Phase 1 schriftlich macht.

| Punkt | Stand |
|---|---|
| Phase | 0 — Abschluss |
| Ziel | Sichtbarkeit, Backup-Politik und eine schriftliche Autorisierung |
| Ergebnis | Icon, ein Name, zwei Backup-Dateien, Checkliste für Phase 1 |
| Nicht enthalten | Release-Signatur, Gerätetest, Business-Funktionen |

## Ziel

Ich wollte drei Dinge erledigen, die klein aussehen und trotzdem wichtig sind. Erstens: die App soll auf dem Startbildschirm wie eine App aussehen. Zweitens: sie soll nichts aus dem Gerät in die Cloud kopieren. Drittens: Phase 1 soll nicht mit einem Satz im Chat beginnen, sondern mit einem Formular, das ich ausfülle.

## Ausgangslage

Ein Update von `actions/upload-artifact` von Version 4 auf 7 war als Pull Request gekommen und wieder geschlossen. Die Branch war älter als ein Fix für das Android SDK, deshalb ist der Lauf aus einem fremden Grund gescheitert. Es gab auch kein Icon im Manifest, die Launcher-Aktivität hatte eine zweite Kopie des Namens, und Lint hat beides gemeldet.

## Was ich gebaut habe

- Das Update auf `upload-artifact@v7` neu auf dem aktuellen `main` ([CI-Datei](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/.github/workflows/ci.yml)). Die Artefakte sind danach wieder hochgeladen: Debug-APK und Lint-Bericht.
- Ein adaptives [Icon](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/res/mipmap-anydpi/ic_launcher.xml): Reifenring, Nabe, vier Speichen, weiß auf dunklem Graphit. Es kommt aus einem [Vector Drawable](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/res/drawable/ic_launcher_foreground.xml), deshalb brauche ich keine PNG-Dateien für jede Dichte. Der monochrome Layer benutzt den gleichen Vektor.
- [Backup-Regeln](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/res/xml/backup_rules.xml) für Android 11 und älter und [Datenextraktions-Regeln](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/res/xml/data_extraction_rules.xml) für Android 12 und neuer. Beide schließen `root`, `file`, `database`, `sharedpref` und `external` aus, im Cloud-Backup und im Gerätewechsel.
- [`docs/PHASE_1_AUTHORIZATION.md`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/docs/PHASE_1_AUTHORIZATION.md) mit sechs blockierenden Entscheidungen und einem Formular zum Ausfüllen.
- `wrapper-validation` von v4 auf v6. Version 6 läuft auf `node24` mit den gleichen Eingaben. `setup-gradle` bleibt auf v4, das ist eine eigene Änderung mit eigenem Risiko.

## Technologien

| Teil | Wahl |
|---|---|
| Icon | Adaptive Icon, Vector Drawable, `minSdk 26` |
| Backup | `fullBackupContent` und `dataExtractionRules` |
| CI | `upload-artifact@v7`, `gradle/actions/wrapper-validation@v6` |
| Autorisierung | Markdown-Checkliste im Repository |

## Warum diese Entscheidungen

`allowBackup="false"` hat auf alten Versionen funktioniert und ab Android 12 nichts mehr über den Gerätewechsel gesagt. Eine App, die auf ein Backup verzichtet und den Wechsel nicht regelt, hat auf nichts verzichtet: das neue Telefon würde die Werkstatt erben. Deshalb ist die Politik jetzt zwei Mal geschrieben, eine pro Android-Epoche.

Das Icon ist bewusst einfach. Ein Reifen ist ein Ring und vier Speichen, und das kann ein Vektor besser als ein PNG-Satz. Der monochrome Layer benutzt den gleichen Vektor, damit Android 16 die Farbe aus dem Hintergrund nehmen kann und nicht aus einer farbigen Kopie.

Die Checkliste ist ein Dokument und keine Autorisierung. Sie sagt selbst, dass sie nichts erlaubt: sie ist der Ort, wo ich die Entscheidung schreibe, und nicht der Ort, wo jemand sie errät.

## Prüfungen

| Prüfung | Ergebnis |
|---|---|
| `./gradlew --no-daemon lintDebug assembleDebug` | **BUILD SUCCESSFUL**, 0 Fehler, 2 Warnungen |
| `aapt2 dump badging` | Name `WMP Reifen Pilot`, Icon als `mipmap-anydpi/ic_launcher.xml` |
| Pull Request #8 | drei Jobs grün, Run `48900266256` |
| Artefakte | APK 12 541 083 Bytes, Lint-Bericht 24 462 Bytes |

Ein Fehler ist dabei passiert und war lehrreich. Ich habe den Icon-Ordner von `mipmap-anydpi-v26` nach `mipmap-anydpi` verschoben, weil `-v26` bei `minSdk 26` überflüssig ist. Danach kam:

```text
AAPT: error: resource mipmap/ic_launcher (...) not found
```

Der Quellcode war richtig. Der Ordner `merged_res` war alt und hatte nur das Drawable. Mit `:app:mergeDebugResources --rerun-tasks` war der Fehler weg. Das war ein Problem der inkrementellen Build, kein Fehler im Projekt.

## Was nicht geprüft ist

- Das Icon hat niemand auf einem echten Launcher gesehen. Es gibt kein Gerät und kein Emulator-Image.
- Das Backup habe ich nicht mit `adb backup` getestet. Geprüft ist die Konfiguration im kompilierten Manifest und in den Ressourcen.
- Die Release-Signatur fehlt weiter. Das Demo-APK ist mit dem Debug-Zertifikat signiert.

## Nächster Schritt

Phase 1 bleibt gesperrt. Der nächste Schritt gehört mir: das Formular ausfüllen und die sechs Entscheidungen schreiben. Erst danach beginnt die Arbeit an `Customer` und `Vehicle`.
