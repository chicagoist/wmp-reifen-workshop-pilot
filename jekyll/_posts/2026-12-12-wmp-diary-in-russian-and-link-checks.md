---
layout: post
title: "WMP: Das Tagebuch wechselt die Sprache, die Links bekommen einen Wächter"
date: 2026-12-12 15:30:00 +0100
categories: [wmp, engineering]
tags: [jekyll, ci, link-checking, github-actions, documentation]
excerpt: "Vier Artikel wurden neu geschrieben ohne neue URL, ein falscher Satz über das Vault wurde durch die Wahrheit ersetzt, und der CI prüft jetzt jede Links in den Artikeln."
---

# Das Tagebuch wechselt die Sprache, die Links bekommen einen Wächter

**Kurzfassung:** Meine ersten vier Artikel waren auf Englisch, auf einem Blog, wo alles andere Russisch sprach. Das war keine Entscheidung, das war Gewohnheit. Ich habe alle vier neu geschrieben, einen falschen Satz korrigiert und eine Prüfung in den CI gelegt, die tote Links findet, bevor ein Leser sie findet.

| Punkt | Stand |
|---|---|
| Phase | 1 — in Arbeit |
| Ziel | Eine Sprache für den Blog, wahre Sätze, geprüfte Links |
| Ergebnis | Vier Artikel neu geschrieben, URL unverändert, Link-Job im CI |
| Nicht enthalten | Prüfung der gebauten Seite, Prüfung als anonymer Leser |

## Ziel

Ich wollte, dass der Blog die gleiche Sprache spricht wie sein Autor. Dazu kamen zwei kleinere Ziele: ein Satz, der nicht mehr wahr war, sollte korrigiert werden, und ein toter Link sollte den CI rot machen und nicht den Leser ärgern.

## Ausgangslage

Jekyll baut die Adresse aus drei Dingen: dem Datum im Dateiname, den Kategorien im Front Matter und dem Dateiname selbst. Wenn ich eine davon ändere, ändert sich die URL. Leser haben vielleicht schon ein Lesezeichen, deshalb war für mich klar: der Inhalt wird neu geschrieben, die Identität der Seite bleibt.

Es gab noch ein Problem. Solange das Repository privat war, haben alle 61 Links auf Dateien für einen anonymen Leser 404 gegeben. Die Artikel waren veröffentlicht, die Build war grün, die Links waren tot. So stirbt Dokumentation: nicht mit einem Fehler, sondern mit einem Vertrauensverlust.

## Was ich gebaut habe

- Vier Artikel neu geschrieben, gleiche Dateinamen, gleiche Daten, gleiche Kategorien `wmp` und `engineering`, gleiche Tags. Die URLs sind unverändert.
- Der Satz "The vault stays private. The site gets the essay, not the notes." ist ersetzt. Das Repository ist seit dem 12. Dezember öffentlich, das [Vault](https://github.com/chicagoist/wmp-reifen-workshop-pilot/tree/main/vault) kann jeder lesen. Jetzt steht dort, dass die Notizen nicht hinter dem Essay versteckt sind.
- Ein neuer Job `Check article links` in [`.github/workflows/ci.yml`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/.github/workflows/ci.yml). Er läuft mit `lycheeverse/lychee-action@v2.9.0` über [`jekyll/_posts`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/tree/main/jekyll/_posts), mit Konfiguration aus [`.lychee.toml`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/.lychee.toml).

## Technologien

| Teil | Wahl |
|---|---|
| Blog | Jekyll, Kategorien `wmp` und `engineering` |
| Link-Prüfung | lychee 2.9.0 als GitHub Action |
| Token | `GITHUB_TOKEN` aus dem Workflow |
| Wiederholungen | 3 Versuche, 30 Sekunden Timeout |

## Warum diese Entscheidungen

Die Links sind geblieben, weil eine URL ein Versprechen ist. Englische Slugs neben russischem Text sehen komisch aus, aber ein Lesezeichen zu brechen für die Kosmetik ist ein schlechter Handel.

Drei Wiederholungen sind kein Aberglaube. Ein 500er von GitHub ist Wetter und kein toter Link. Ein Pipeline, der bei der ersten Netzstörung rot wird, liest niemand mehr.

Das Token ist wichtig. Mit `GITHUB_TOKEN` geht lychee über die API von GitHub und nicht über die HTML-Seite. Ein Pfad, den es nicht mehr gibt, antwortet dann mit einem echte 404 und nicht mit einer schönen "Datei nicht gefunden"-Seite und Code 200.

## Prüfungen

| Prüfung | Ergebnis |
|---|---|
| Front-Matter-Validierung | 13 Dateien, 0 Fehler |
| lychee lokal | 52 Prüfungen, 43 einzigartige Links, **0 Fehler** |
| lychee im CI | 52 Prüfungen, **0 Fehler**, circa 4 Sekunden |
| Site-Build im Container | `jekyll build` in 2,2 Sekunden, alle vier Seiten 200 |
| Links im gebauten HTML | 9, 17, 8 und 18 Links auf das Repository |

Beim Zählen der Links habe ich eine einfache Methode benutzt: Links im Quelltext zählen, im gebauten HTML neu zählen und vergleichen. Beim Neuschreiben verschwindet eine Markdown-Link leicht mit dem Absatz, in dem sie steht.

## Was nicht geprüft ist

- Die Seiten habe ich nicht im Browser geöffnet. Die Beweise sind das gebaute HTML und der HTTP-Status.
- Der Job prüft die Artikel im Projekt, nicht die gebaute Seite. Ein Fehler im Theme sieht er nicht.
- Das Token sieht ein privates Repository. Wenn das Repository wieder privat wird, bleibt der CI grün und der Leser bekommt 404. Für diesen Fall bräuchte ich einen anonymen Abruf, und das ist eine andere Aufgabe.

## Nachtrag vom 13. Dezember

Diese Regel hat sich geändert. Ich schreibe die Artikel jetzt auf Deutsch, auf Niveau B2 oder darunter, in der ersten Person und in der Form von [`README.md`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/README.md). Der Grund ist einfach: die Texte sollen meine Ziele, meine Erfahrung und meine Entscheidungen zeigen, und die sollen in einer Sprache stehen, die ich selbst benutze. Die technischen Zahlen und Links bleiben dabei unverändert.

## Nächster Schritt

Die Artikel bleiben liegen, bis ich die Veröffentlichung ausdrücklich erlaube. Alles andere am Blog ist fertig: Sprache entschieden, Links geprüft, URLs stabil.
