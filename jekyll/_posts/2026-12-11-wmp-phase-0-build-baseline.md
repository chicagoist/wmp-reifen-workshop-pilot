---
layout: post
title: "WMP: Phase 0 abgeschlossen — die erste grüne Basis"
date: 2026-12-11 20:10:00 +0100
categories: [wmp, engineering]
tags: [android, kotlin, gradle, build-baseline, phase-0]
excerpt: "Mein Pilot WMP Reifen Workshop Pilot hatte am Anfang keine Build-Datei. In Phase 0 habe ich geprüft, ob hier überhaupt eine Android-App gebaut werden kann, und drei Toolchain-Versuche gebraucht."
---

# Phase 0 abgeschlossen: die erste grüne Basis

**Kurzfassung:** Der [Repository](https://github.com/chicagoist/wmp-reifen-workshop-pilot) war am Anfang nur ein Ordner mit Regeln und Dokumente. Ich habe in Phase 0 geprüft, ob man hier überhaupt eine Android-App bauen kann. Nach drei Versuche mit verschiedene Toolchains war die Antwort ja: das Debug-APK ist gebaut, Lint ist grün, und der Test-Task hat noch nichts zu testen.

| Punkt | Stand |
|---|---|
| Phase | **0 — abgeschlossen** |
| Ziel | Umgebung prüfen, Basis bauen, Ergebnis prüfen, dann stoppen |
| Ergebnis | `assembleDebug`, `test` und `lintDebug` laufen; ein Debug-APK ist gebaut |
| Nicht in der Phase | `Customer`, `Vehicle`, Datenbank, Business-Oberfläche |

## Ziel

Meine Ziel war nicht "eine App". Ich wollte wissen, ob die Umgebung auf dieser Maschine eine aktuelle Android-App bauen kann, bevor ich überhaupt über Funktionen nachdenke. Die Regeln von [mein Projekt](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/PROJECT_RULES.md) sind hier sehr klar: Phase 0 ist Umgebung, Basis und Bericht. Keine Business-Funktionen.

Der [Prompt für Phase 0](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/prompts/PHASE_0.md) sagt das gleiche. Ich habe mich daran gehalten, auch wenn es schwer war: In einem neuen Projekt möchte man sofort Architektur bauen.

## Ausgangslage

Im Ordner lagen die Regeln, das [Domänen-Dokument](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/docs/DOMAIN_MODEL.md) und die Prompts. Es gab keine `build.gradle.kts`, kein Modul, keine Git-Historie und keine einzige Zeile Kotlin.

Die Maschine war auch nicht bereit. Die JVM war Java 25, Gradle war 4.4.1 aus dem Jahr 2012, und im Android SDK lag nur `platform-tools`. Das JDK 17 war ein JRE ohne `javac`. Gradle hat das sehr genau gesagt:

```text
Toolchain installation ... does not provide the required capabilities: [JAVA_COMPILER]
```

So habe ich die Umgebung zwei Mal gebaut: einmal für das Toolchain, einmal für das Projekt.

## Was ich gebaut habe

Ein Modul `:app` mit einem leeren Compose-Bildschirm ([`MainActivity.kt`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/src/main/java/io/github/chicagoist/wmp/MainActivity.kt)) und eine [Build-Datei](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/app/build.gradle.kts), die ein APK erzeugt. Mehr nicht. Kein `Customer`, kein `Vehicle`, keine Datenbank — alles das gehört zu einer Phase, für die ich noch keine Erlaubnis gegeben habe.

## Technologien

| Teil | Wahl | Version in Phase 0 |
|---|---|---|
| Sprache | Kotlin, in AGP 9 eingebaut | 2.4.20 |
| Build | Gradle Wrapper | 9.6.0 |
| Android Plugin | `com.android.application` | 9.5.3 |
| Oberfläche | Jetpack Compose | BOM 2026.12.00 |
| SDK | `minSdk 26`, `targetSdk 37`, `compileSdk 37.2` | — |

Heute sind die Versionen schon etwas neuer, die aktuelle Tabelle steht in [`gradle/libs.versions.toml`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/gradle/libs.versions.toml) und im [README](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/README.md).

## Warum diese Entscheidungen

Ich habe die Kompatibilitätstabellen gelesen und nicht aus dem Kopf gearbeitet. Der erste Versuch war AGP 8.13.2 mit `compileSdk 36`, und er ist schnell gescheitert: das aktuelle `androidx.core` braucht AGP 9.1 oder höher. Der zweite Versuch war AGP 9.5.3 mit `compileSdk 37` und ist an einer feinere Sache gescheitert: Compose 1.13.1 will gegen API 37.1 oder neuer kompiliert werden, und das Android SDK liefert jetzt *Minor*-Versionen der Plattform.

Die dritte Kombination hat funktioniert: AGP 9.5.3, Gradle 9.6.0, Kotlin 2.4.20 als eingebaute Sprache und `compileSdk 37.2`. AGP 9 braucht kein `kotlin-android` mehr, deshalb sind im Build nur das Android-Plugin und der Compose-Compiler.

Alle drei Versuche stehen in [`docs/BUILD_BASELINE.md`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/docs/BUILD_BASELINE.md). Eine Basis, die ihre Fehler versteckt, ist keine Basis.

## Prüfungen

| Befehl | Ergebnis |
|---|---|
| `./gradlew assembleDebug` | **BUILD SUCCESSFUL**, APK circa 13 MB |
| `./gradlew test` | **BUILD SUCCESSFUL**, aber `NO-SOURCE` |
| `./gradlew lintDebug` | **BUILD SUCCESSFUL**, 0 Fehler |

Das APK habe ich auch angesehen: Paket `io.github.chicagoist.wmp.debug`, `minSdk 26`, `targetSdk 37`, `compileSdk 37`.

## Phase-Abschluss

| Kriterium | Ergebnis |
|---|---|
| Umgebung geprüft und dokumentiert | **Ja** — in `docs/BUILD_BASELINE.md` |
| Minimale Basis gebaut | **Ja** — ein Modul, ein Bildschirm |
| Build, Test-Task und Lint grün | **Ja** |
| Keine Business-Funktionen | **Ja** — nichts aus der Domäne |
| Projektgedächtnis geschrieben | **Ja** — zuerst im Ordner `project-memory/`, später im [Vault](https://github.com/chicagoist/wmp-reifen-workshop-pilot/tree/main/vault/WMP) |

## Was nicht geprüft ist

- Das APK war nie auf ein Gerät oder ein Emulator. Geprüft ist der Build, nicht der Start.
- Der Test-Task ist grün, aber es gibt keine Tests. Grün bedeutet hier nur: die Aufgabe ist angeschlossen.
- Es gab in dieser Phase kein Remote-Repository, deshalb ist der Commit nur lokal. Das Repository selbst ist eine Entscheidung von mir, nicht von der Umgebung.
- Das Projektgedächtnis war ein Ordner im Repository, kein offener Vault. Ich habe nicht behauptet, dass es anders ist.

## Nächster Schritt

Phase 1 — `Customer` und ein optionaler `Vehicle` — ist beschrieben, aber nicht autorisiert. Ich habe die Phase hier beendet, obwohl die Versuchung groß war, weiterzubauen. Eine grüne Bau ist ein Anfang, kein Erlaubnis.
