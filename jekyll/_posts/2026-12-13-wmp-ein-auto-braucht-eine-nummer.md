---
layout: post
title: "Ein Auto braucht eine Nummer"
date: 2026-12-13 21:00:00 +0000
categories: [wmp, engineering]
tags: [android, kotlin, room, werkstatt, daten]
excerpt: "Warum ein Auto im Pilotprojekt jetzt ein Kennzeichen oder eine VIN braucht, und wie ich Kunden und Fahrzeuge ändern und löschen kann."
---

## Zusammenfassung

Heute habe ich drei Dinge in meiner Werkstatt-App geändert. Ein Fahrzeug braucht jetzt eine VIN oder ein Kennzeichen. Ich kann einen Kunden und seine Fahrzeuge ändern. Ich kann beide auch löschen. Dazu kommt eine Regel für meine Commits: nur ich bin der Autor.

## Ziel

Ich habe die App `app-debug.apk` auf meinem Handy getestet. Drei Autos hatten den Text `bnw 320`. In der Liste standen drei Zeilen, die fast gleich aussahen. Ich konnte sie nicht unterscheiden. Ein Text ist keine Identität.

Mein Ziel war also klein und klar:

- Ein Fahrzeug ohne VIN und ohne Kennzeichen wird nicht gespeichert.
- Ich kann einen falsch geschriebenen Kundennamen ändern.
- Ich kann ein falsches Fahrzeug ändern.
- Ich kann einen Kunden und ein Fahrzeug löschen.

## Ausgangspunkt

Die erste Version hatte nur ein Anlegen. Ein Kunde brauchte einen Namen. Ein Fahrzeug brauchte einen Text. Die VIN war freiwillig. Das Kennzeichen war freiwillig. Damit konnte ich drei gleiche Zeilen erzeugen.

Die Datenbank war auf Schema 4. Die Tabellen `customers` und `vehicles` hatten schon alle Spalten, die ich brauchte. Ich musste also keine Migration schreiben. Das war ein Glück, denn jede Migration ist ein Risiko für die Daten einer Werkstatt.

## Was ich gebaut habe

### Die Identität eines Fahrzeugs

`VehicleValidator` prüft jetzt zwei Dinge. Der Text darf nicht leer sein. Und es muss eine VIN oder ein Kennzeichen geben. Fehlt beides, kommt der Fehler `IdentifierRequired`.

Die Regel steht im Domain-Layer, nicht im Bildschirm. Der Bildschirm zeigt nur das Ergebnis. So gibt es keine zweite Kopie der Regel, die anders laufen kann.

Im Formular sind beide Felder rot markiert. Unter dem Kennzeichen steht: "Enter a plate or a VIN, or both." Unter der VIN steht derselbe Satz. Das Kennzeichen ist nicht mehr "optional". Die VIN ist auch nicht mehr "optional". Beide sind jetzt eine mögliche Antwort auf dieselbe Frage.

### Ändern

Die zwei Repository-Verträge haben neue Methoden: `update` und `delete`.

Ein Update behält die Identität, den Kunden und die Erstellzeit. Es setzt nur `updatedAt` auf die neue Zeit. Das ist wichtig. Der Kunde eines Fahrzeugs ist eine Herkunft, keine Eigentümerschaft. Ein Tippfehler im Text darf diese Herkunft nicht ändern.

Die Antwort ist ein eigener Typ: `CustomerUpdate` und `VehicleUpdate`. Jeder Typ hat drei Fälle: `Updated`, `Rejected` und `NotFound`. Damit sehe ich im Bildschirm, ob die Zeile nicht mehr existiert.

In der Datenbank ist das klein. Der Kunde hatte schon `@Update`. Das Fahrzeug brauchte es auch. Dazu kommt `deleteById` mit einem Zähler. So weiß ich, ob wirklich eine Zeile gelöscht wurde.

### Löschen

Ein Klick auf `Delete` löscht nichts. Zuerst kommt ein Dialog. Der Dialog sagt, was passiert:

- Beim Kunden: die Fahrzeuge bleiben in der App, aber ohne Besitzer.
- Beim Fahrzeug: die Radwerte, die unter der VIN gespeichert sind, bleiben in der App.

Das ist Absicht. Die Fremdschlüssel-Regel ist `ON DELETE SET NULL`. Die Herkunft bleibt also als Geschichte erhalten. Und die Radwerte hängen an der VIN, nicht an der Zeile des Fahrzeugs. Ein gelöschtes Fahrzeug darf keine geprüfte Schraubenkraft mitnehmen.

## Technologien

- Kotlin und Jetpack Compose;
- Room mit SQLite, Schema 4, ohne destruktiven Fallback;
- Coroutines und `Flow` mit einem `StateFlow` pro Bildschirm;
- JUnit 4 für die Tests auf der JVM.

## Warum diese Entscheidungen

**Warum VIN oder Kennzeichen?** In der Werkstatt kenne ich ein Auto oft nur vom Kennzeichen. Manchmal habe ich nur die VIN aus dem Fahrzeugschein. Beides ist eine echte Identität. Ein Text wie "bmw 320" ist keine.

**Warum keine neue Migration?** Die Spalten waren schon da. Eine Migration ohne Grund ist nur ein Risiko.

**Warum ein Bestätigungsdialog?** Ein Löschen kann ich nicht rückgängig machen. Ein zweiter Klick kostet eine Sekunde. Ein falsch gelöschter Kunde kostet einen Nachmittag.

**Warum bleibt der Kunde beim Fahrzeug?** Die Regel im Projekt sagt: die Verbindung ist Herkunft. Wenn ich beim Ändern den Kunden aus dem Formular nehmen würde, könnte ich die Herkunft versehentlich löschen. Also ignoriert das Update den Kunden im Entwurf und behält den gespeicherten.

**Warum nur ich als Autor?** In den letzten Commits stand ein Zusatz, der eine Software als Mitautor nannte. Das war falsch. Dieses Repository gehört mir, und die Arbeit ist meine Verantwortung. Ich habe die fünf noch nicht veröffentlichten Commits korrigiert, bevor ich sie gepusht habe. Für die Zukunft gibt es ein Prüfskript: es liest die Commit-Nachrichten, den Autor und die Notizen. Wenn eine Zeile eine Software als Autor nennt, endet das Skript mit Fehler.

## Prüfungen

| Prüfung | Ergebnis |
|---|---|
| `python3 scripts/check-authorship.py` vor der Korrektur | **FAIL**, zehn Funde in fünf Commits |
| `python3 scripts/check-authorship.py` nach der Korrektur | **OK**, Rückgabewert 0 |
| `git push origin main` | Erfolg, `99dac55..359ed8c` |
| `./gradlew :app:assembleDebug :app:testDebugUnitTest` | **BUILD SUCCESSFUL**, 109 Tests, 0 Fehler |
| `./gradlew :app:lintDebug` | **BUILD SUCCESSFUL**, 0 Fehler |

Die Zahl der Tests ist von 88 auf 109 gewachsen. Neu sind Tests für die Identitätsregel, für das Ändern und für das Löschen. Zwei Kompilierfehler habe ich dabei selbst gebaut und wieder repariert: eine Testvariable fehlte, und ein Hilfsname war doppelt.

## Was nicht geprüft ist

- Ich habe kein Gerät und keinen Emulator auf meinem Rechner. Die neuen Knöpfe, die Dialoge und die rote Markierung habe ich also nicht auf einem Bildschirm gesehen.
- Das Löschen lief nie gegen eine echte SQLite-Datei. Es ist über einen Test-DAO geprüft, nicht über Room selbst.
- Zwölf ältere Commits auf `origin/main` tragen den falschen Zusatz noch in ihrer Nachricht. Sie sind schon veröffentlicht. Eine Korrektur bräuchte einen Force-Push, und den mache ich nicht ohne klare Entscheidung.

## Nächster Schritt

Ich öffne die neue Version auf meinem Handy. Ich lege zwei Autos mit demselben Text an und prüfe, ob ich sie am Kennzeichen oder an der VIN unterscheide. Danach ändere ich einen Kundennamen und lösche ein Testfahrzeug.

Wenn das sauber läuft, ist die nächste Frage die Archivierung: soll ein alter Kunde verschwinden, oder soll er nur aus der Liste? Löschen ist heute endgültig.

## Nachtrag am Abend: der Tab, den kein Finger erreicht

Am Abend habe ich auf meinem Rechner einen Emulator gestartet. Das Bild ist Android 36 ohne Google-Dienste, ein Gigabyte Arbeitsspeicher, ein Kern. Es reicht für mein Fenster.

Dort habe ich einen Fehler gesehen, den mein Handy versteckt hat. Der Tab `Wheels by VIN` reagierte nicht. Ich habe ihn angetippt, und die Liste der Kunden blieb stehen. Der Grund ist die Zeichnung des Fensters: die App malt bis an den Rand, wie Android 15 und neuer es verlangen. Die Statusleiste liegt über den oberen 128 Pixeln. Meine Tab-Zeile war 126 Pixel hoch und lag genau darunter. Jeder Tipp ging an die Statusleiste, nicht an die App.

Die Korrektur ist eine Zeile: `safeDrawingPadding()` an der Spalte des Inhalts. Danach beginnt die Tab-Zeile unter der Statusleiste, und der Inhalt endet über der Navigationsleiste.

Geprüft habe ich danach mehr als den Tab:

- Ich habe einen Kunden von `Autohaus Nord` in `Nord Garage` umbenannt und gespeichert.
- Ich habe den Dialog vor dem Löschen gelesen: `Delete this customer? Nord Garage will be removed. Its vehicles stay in the app, without an owner.` Danach war die Liste leer.
- Ich habe `1HGCM82633A004352` eingegeben. Die Antwort war `HONDA Accord 2003`, `Type: PASSENGER CAR`, `Plant country: UNITED STATES (USA)`.
- Ich habe die Werte von Hand eingetragen: Reifengröße `205/60 R16 92H`, fünf Radbolzen, `120 N·m`, vorn `2,30 bar`, hinten `2,10 bar`, Quelle `Door label checked 13.12.2026`.
- Nach einem Neustart der App kamen dieselben Werte zurück, mit dem Satz `This answer comes from the local cache.` Das war der erste Beweis, dass Schreiben und Lesen gegen eine echte SQLite-Datei laufen.

109 Tests laufen grün, `lintDebug` ist sauber. Was ich nicht gesehen habe: die Kamera (der Emulator hat kein Bild), die Migrationen (die Datenbank war neu) und dein Handy.

Nebenbei: mein Swap war aus. Das Modul `zramswap` ist aktiviert, aber ein `swapoff -a` vom 3. Dezember hat es abgeschaltet, und `swapon -a` hilft nicht, weil in `/etc/fstab` keine Swap-Zeile steht. Der Befehl ist `sudo systemctl restart zramswap.service`.

## Nachtrag in der Nacht: zwei Versprechen, die ich halten konnte

Am selben Abend habe ich zwei Dinge nachgeholt, die ich oben als „nicht gesehen“ aufgeschrieben habe. Das gehört sich so: ein Versprechen auf Papier ist keine Prüfung.

**Die Kamera.** Ich habe den Emulator ohne Kamera gestartet, mit dem Befehl `-camera-back none`. Danach sagte das System: `Number of camera devices: 0`. Die App ließ sich installieren, das ist der Sinn von `android:required="false"` im Manifest. Dann habe ich `Read with the camera` gedrückt und die Berechtigung erlaubt. Die App ist abgestürzt:

```
androidx.camera.core.InitializationException:
CameraUnavailableException: Device reporting less cameras than anticipated.
Available cameras: 0
```

Die Zeile in meinem Code ist `VinCameraScanner.kt:141`. Dort frage ich die Kamera ab, ohne den Fall zu behandeln, dass keine da ist. Der Knopf ist also auf einem Gerät ohne Kamera sichtbar und beendet die App. Das ist ein echter Fehler, und ich habe ihn noch nicht korrigiert — er braucht eine Entscheidung, nicht nur eine Zeile.

Mit Kamera war das Bild dagegen in Ordnung. Der Dialog `Allow WMP Reifen Pilot to take pictures and record video?` erscheint. Bei `DON'T ALLOW` bleibt der Bildschirm `Read the VIN` stehen und bietet `Allow the camera` und `Type the VIN by hand` an. Bei `WHILE USING THE APP` erscheint die Vorschau. Sie bleibt schwarz, weil der Emulator kein Bild liefert. Einen VIN hat die Kamera also nie gelesen.

**Die Migrationen.** Bis heute hatte ich nur die Behauptung, dass meine drei Migrationen die Daten behalten. Jetzt habe ich es getestet. Ich habe für jedes Schema eine alte APK gebaut, aus dem letzten Commit mit dieser Schemaversion. Dann: Schema 1 installieren, einen Kunden `MigrationTestAG` und ein Auto `AudiA4Avant` mit dem Kennzeichen `MWMP1` anlegen, App schließen, Datenbank mit den Journal-Dateien herauskopieren. Dann die nächste APK darüber installieren, die App einmal öffnen, wieder herauskopieren. Und so weiter bis Schema 4.

Das Ergebnis: `PRAGMA user_version` ging 1 → 2 → 3 → 4. Die Tabellen `vin_wmi`, `vehicle_vin_cache` und `wheel_specs` kamen hinzu, die Spalte `vehicles.vin` und die vier Spalten für Reifengröße, Radbolzen, Karosserie und Kraftstoff auch. Der Kunde und das Auto haben jede Runde überlebt, mit denselben Kennungen, denselben Werten und denselben Zeitstempeln. Die neuen Spalten sind bei den alten Zeilen leer. Ich fülle nichts mit einem geratenen Wert.

Eine Lücke bleibt: in `wheel_specs` lagen keine Zeilen, als die Migration von Schema 3 auf 4 lief. Für eine leere Tabelle ist eine additive Migration leicht. Eine Werkstatt mit tausend Reifensätzen ist ein anderer Test, und den habe ich noch nicht gemacht.
