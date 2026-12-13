---
layout: post
title: "WMP: Ein Repository, das sich selbst verteidigt"
date: 2026-12-11 22:05:00 +0100
categories: [wmp, engineering]
tags: [github-actions, android, licensing, repository, obsidian, offline-first]
excerpt: "Ich habe WMP von 'baut auf meiner Maschine' auf 'baut auf jedem Push' gebracht: Lizenz, Regeln für Mitarbeit, maschinell geprüfte Dokumentation und ein Pipeline, der beim ersten Lauf gescheitert ist."
---

# Ein Repository, das sich selbst verteidigt

**Kurzfassung:** Eine grüne Build ist eine Aussage über eine Maschine in einem Moment. Ich wollte eine Aussage über jede Maschine. Deshalb hat [WMP](https://github.com/chicagoist/wmp-reifen-workshop-pilot) an diesem Tag Lizenz, Regeln für Mitarbeit, Issue-Formulare und ein CI bekommen — und der CI ist beim ersten Lauf gescheitert, genau wie er soll.

| Punkt | Stand |
|---|---|
| Phase | 0 — in Arbeit |
| Ziel | Das Projekt von "baut hier" auf "baut überall" bringen |
| Ergebnis | CI mit drei Jobs, Release-Workflow, erster Tag `v0.1.0` |
| Nicht in der Phase | Business-Funktionen, Release-Signatur |

## Ziel

Meine Ziel war Vertrauen. Eine Build, die von dem abhängt, was auf meinem Rechner zufällig installiert ist, ist keine Basis, sondern eine Gewohnheit. Ich wollte, dass jeder Push auf `main` und jeder Pull Request in einer Umgebung geprüft wird, die niemand mit der Hand angefasst hat.

## Ausgangslage

Die App war gebaut, Lint war grün, das APK existierte. Aber nur lokal. Es gab kein Remote-Repository, keine Lizenz, keine Regeln für andere Menschen und keine Automatisierung. Der Ordner sah ordentlich aus, aber er konnte nicht für sich selbst sprechen.

## Was ich gebaut habe

Die unglamouröse Ausstattung, die aus einem Ordner ein Repository macht:

- [README](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/README.md) mit der Wahrheit auf dem ersten Bildschirm: nur Basis, keine Business-Funktionen, Phase 1 gesperrt.
- [Lizenz](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/LICENSE) — MIT. Der Wert des Piloten ist die Demonstration der Architektur, nicht das Verstecken.
- [CONTRIBUTING](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/CONTRIBUTING.md), [CODE_OF_CONDUCT](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/CODE_OF_CONDUCT.md), [SECURITY](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/SECURITY.md), [CHANGELOG](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/CHANGELOG.md).
- [Issue-Formulare](https://github.com/chicagoist/wmp-reifen-workshop-pilot/tree/main/.github/ISSUE_TEMPLATE), die einen Commit-Hash und die Umgebung fragen, [Pull-Request-Vorlage](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/.github/PULL_REQUEST_TEMPLATE.md) mit einer Tabelle für Befehle und echte Ergebnisse, [CODEOWNERS](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/.github/CODEOWNERS), [Dependabot](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/.github/dependabot.yml) für Gradle und für die Actions, [EditorConfig](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/.editorconfig) und [`.gitattributes`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/.gitattributes) für die Zeilenenden des Wrappers.
- Das [Vault](https://github.com/chicagoist/wmp-reifen-workshop-pilot/tree/main/vault) mit den Notizen. Die Einstellungen und Plugins sind versioniert, persönliche Dateien und alles mit Zugangsdaten nicht. Ein Gedächtnis, das man nicht prüfen kann, ist kein Gedächtnis.

## Technologien

| Teil | Wahl |
|---|---|
| CI | [`.github/workflows/ci.yml`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/.github/workflows/ci.yml) mit drei Jobs |
| Dokumentationsprüfung | [`scripts/validate-front-matter.py`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/scripts/validate-front-matter.py) |
| Release | [`.github/workflows/release.yml`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/.github/workflows/release.yml), Tag `v*.*.*` |
| Gedächtnis | Obsidian-Vault im Repository |

## Warum diese Entscheidungen

Ich habe die Dokumentationsprüfung in den CI gelegt, weil YAML-Front-Matter und Notizen sonst still kaputt gehen. Der Job kontrolliert auch, dass kein `local.properties`, kein lokales Android SDK und kein Keystore im Repository liegt. Das ist keine Paranoia: genau diese Dateien landen sonst im ersten Commit.

Die Lizenz ist MIT, weil ich will, dass andere den Aufbau lesen und kopieren können. Die Regeln für Mitarbeit sagen, was "fertig" hier bedeutet — nicht "es startet", sondern "die Prüfungen sind grün und die Aussagen sind wahr".

## Prüfungen

| Job | Ergebnis beim ersten Lauf |
|---|---|
| Dokumentation | **Grün** in 8 Sekunden |
| Gradle Wrapper | **Grün** in 7 Sekunden, Checksumme geprüft |
| Bauen, Testen, Lint | **Rot** vor der ersten Zeile Kotlin |

Der Fehler war:

```text
Warning: Failed to find package 'tools'
Error: The process 'sdkmanager' failed with exit code 1
```

Die Action für das Android SDK installiert eine Standardliste, und in dieser Liste steht noch `tools` — ein Paket, das das Android-Repository nicht mehr veröffentlicht. Mit meinem Projekt war alles in Ordnung. Falsch war die Annahme, dass ein Setup-Schritt von vor zwei Jahren noch das heutige SDK beschreibt.

Die Lösung: nur installieren, was der Build braucht — `platform-tools`, `android-37.2` und `build-tools;37.0.0` — und im Kommentar schreiben, warum die Standardliste nicht benutzt wird. Der zweite Lauf war grün in 6 Minuten 12 Sekunden, mit Debug-APK und Lint-Bericht als Artefakte.

## Der Tag als Beweis

Der Release-Workflow hat danach das gemacht, was er machen soll. Ich habe den Tag [`v0.1.0`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/releases/tag/v0.1.0) auf den Commit mit dem Phase-0-Stand gesetzt und gepusht. Der Job lief 55 Sekunden, hat gebaut, getestet und das APK an ein GitHub Release gehängt.

Das Artefakt habe ich direkt angesehen: `13 032 783` Bytes, Paket `io.github.chicagoist.wmp.debug`, `versionCode 1`, `versionName 0.1.0-phase0-debug`, `minSdk 26`, und signiert mit `CN=Android Debug`.

## Was nicht geprüft ist

- Es gibt keine Unit-Tests. Der Test-Job ist grün, weil er nichts zu tun hat.
- Kein Emulator hat den Bildschirm gezeigt.
- Der Vault war im Ordner vorhanden, aber ich habe ihn nicht in Obsidian geöffnet. Ob Kalender und Vorlagen wirklich so arbeiten, weiß ich nicht.
- Die Release-Signatur existiert nicht. Das APK sagt `debug` im Namen, und so muss man es auch behandeln.

## Nächster Schritt

Phase 0 war damit fast fertig: Build, Pipeline und Release-Kanal standen. Es fehlten noch die kleinen Warnungen von Lint und eine schriftliche Autorisierung für Phase 1. Beides kam am nächsten Tag.
