# App redesign proposal — two screens, one vehicle record

Status: proposal for owner review, 2026-12-14. No application code changed.
Author: Valerii Dubkoff aka chicagoist.

This paper answers four questions from the owner's test of `app-debug.apk` on a
phone:

1. Where does the app keep its data?
2. Why does manually entered data not appear after a VIN search?
3. What must change so the app has a search screen and an add screen?
4. Which screen variants fit the pilot?

The mockups are in `docs/mockups/` (PNG) with the editable source
`docs/mockups/screens.html`.

---

## 1. Where the app keeps the data

| Data | Place | Survives |
|---|---|---|
| Customers, vehicles, VIN cache, wheel values | Room database `wmp.db` in the private app storage | app update, reboot |
| Journal file `-wal`, `-shm` | same folder | next database close |
| Photos | not implemented yet | — |

Debug APK path on the phone:

```text
/data/data/io.github.chicagoist.wmp.debug/databases/wmp.db
/data/data/io.github.chicagoist.wmp.debug/databases/wmp.db-wal
/data/data/io.github.chicagoist.wmp.debug/databases/wmp.db-shm
```

The debug build has `applicationIdSuffix = ".debug"` (`app/build.gradle.kts`).
A release APK uses `io.github.chicagoist.wmp` and a **different** database. Data
does not move between the two.

The app sets `android:allowBackup="false"` and excludes every domain in
`backup_rules.xml` and `data_extraction_rules.xml`. A cloud backup and a
device-to-device transfer do not copy the database. Uninstall, "Clear storage",
or a new signing key with a reinstall deletes it. There is no export yet.

Check on the phone with the debug build:

```bash
adb shell run-as io.github.chicagoist.wmp.debug ls -l databases
adb shell run-as io.github.chicagoist.wmp.debug sqlite3 databases/wmp.db ".tables"
```

---

## 2. Why manual data looks lost

The code shows one design cause and several UX causes. I did not inspect the
phone's database, so the exact case on the device is **not verified**.

### 2.1 The VIN screen stores no vehicle

The "Wheels by VIN" screen saves a `wheel_specs` row only. The row is keyed by
make + model + model year (`WheelSpecEntity`, `VinEntities.kt:85`). No row is
written to `vehicles`.

The VIN search never reads the `vehicles` table. The only VIN query is against
the vPIC cache (`VinDaos.kt:26`). So a car typed by hand cannot appear in a VIN
search, whatever the user does.

### 2.2 The saved values need a make **and** a model

The screen shows stored values through `specFor`:

```kotlin
// RoomVehicleDataRepository.kt:176
private suspend fun specFor(vehicle: VehicleData): WheelSpec? {
    val (make, model) = vehicle.makeAndModel ?: return null
    return wheelSpecDao.newestFor(make, model, vehicle.modelYear)?.toDomain()
}
```

`makeAndModel` returns `null` when the decoded vehicle has no model
(`VehicleData.kt:37`). vPIC often has no model for a European car. In that case
the row exists in the database, but the screen shows "No values for this vehicle
yet". The user reads this as "not saved".

A test request for `WBADT43452G296706` returned `Make = BMW`,
`Model = 525i`, `ModelYear = 2002`, `ErrorCode = 1` (check digit). The model is
present for this VIN. For many EU-market VINs it is empty. The app must handle
both cases without hiding data.

### 2.3 The form opens only after a successful lookup

```kotlin
// VinViewModel.kt:132
fun openManual() {
    val vehicle = _state.value.vehicle ?: return
    ...
}
```

Without a VIN answer there is no form. `saveManual` also returns silently when
no vehicle is loaded (`VinViewModel.kt:201`). A user who wants to type a car
without a network answer has no path.

### 2.4 The customer screen hides the vehicle form

"Add vehicle" appears only after a customer is selected (`CustomersScreen.kt`).
Before that the screen shows one name field and a list. Nothing tells the user
that the vehicle form exists behind a customer.

### 2.5 Other causes to check on the device

- Debug and release APKs use different package names (see 1).
- A wheel value is refused without the source note; the message is at the end of
  a long form and is easy to miss.
- A value saved with a model year that differs from the cached vPIC year does not
  match the year filter.

**Conclusion.** The pilot confuses two records: the vehicle the workshop owns,
and the model-level wheel knowledge. The add flow must create a vehicle. The VIN
search must read local vehicles first. Model-level values stay as a fallback.

---

## 3. Requirements and current gaps

| Owner requirement | Current state | Gap |
|---|---|---|
| Screen 1: VIN search by hand or camera, data from DB or internet | VIN search only asks vPIC cache/API | no local vehicle search, no merge |
| Screen 2: add a car to the local DB, check local DB first, then internet | manual wheel form after an online lookup | no vehicle record, no owner, no "local first" |
| All fields for the car | description, plate, VIN only | make, model, year, body, fuel, owner missing on `vehicles` |
| Different tyre width front and rear | one `tyreSize` text for the whole car | no per-axle tyre data |
| Owner of the car | optional customer link, hidden behind the customer tab | no owner field in the add flow |
| Makes always shown in capitals (`BMW`, not `bmw`) | only the VIN is uppercased | make/model stored as typed, no alias table |
| UI in the OS language | 82 hardcoded English strings in 3 Compose files; `strings.xml` holds `app_name` only | no resources, no `values-ru` / `values-de` |
| Camera works on a phone | crash when the device has no camera (`VinCameraScanner.kt:141`) | catch the provider error, hide the button |

---

## 4. Data sources

### 4.1 NHTSA vPIC (already used)

- Free, no key, no registration, no daily limit; 50 VINs per batch request.
- Built from US market filings (49 CFR Part 565). It is strongest for US cars.
- A European domestic-market car often decodes to make and year only, sometimes
  with error 7 or 8. It never returns wheel torque, tyre size or pressure.
- Empty string means "no data", not "not equipped".

The pilot already caches each vPIC answer in `vehicle_vin_cache` and falls back
to the bundled WMI list. The bundled list is small: 6 WMIs in
`app/src/main/assets/vin_cut/`.

### 4.2 Paid fitment data (not approved, not integrated)

TecDoc, Autodata, Hella Gutmann and similar services hold wheel and tyre fitment
for European cars. They need a contract, a key and a per-request licence. They
are the only realistic source for "all available data" including tyre sizes. A
VIN alone often does not select the exact engine/brake variant, so a workshop
still confirms the value on the car.

**Decision needed.** Keep vPIC (free, partial) or buy a fitment service later.
The pilot stays offline-first and keeps the source note for every value.

### 4.3 Local knowledge

The most reliable source in a tyre workshop is the car itself: the door-frame
label, the tyre sidewall, the registration document and the workshop journal.
The add screen must stay usable with no network and no VIN data.

---

## 5. Screen variants

### Variant A — two tabs and a card (recommended)

- Bottom bar: **Поиск** and **Гараж**.
- Search: VIN field with camera, "Найти". Order: local vehicles → vPIC cache →
  vPIC online → manual. The result card shows the source and the age of the data.
- Garage: list of stored cars, search by VIN, plate or owner; `+` opens the form.
- Add form: VIN and camera, local check, online fill, then the fields; owner
  picker with inline "new owner"; per-axle tyres.
- Card: all values, source, history, edit and delete.

Pros: matches the request, one clear place for stored cars, small navigation
graph, works offline. Cons: three screens to build, the add form is two steps.

### Variant B — three tabs (Поиск / Добавить / Гараж)

The add form is always one tap away. Cons: a tab that holds a half-filled form
is easy to leave by accident; three tabs crowd a phone bar; back behaviour is
less clear. Good as a later shortcut (the `+` button in Variant A does the same).

### Variant C — start screen with a wizard

One start screen with "Найти авто" and "Добавить авто"; the add flow is a
4-step wizard (VIN → car → wheels → source). Pros: best guidance for a new
worker; each step fits one screen. Cons: more taps for a repeated task, more
state to keep, and the garage still needs a list. Use it if data quality matters
more than speed.

**Recommendation: Variant A.** It fixes the data model, keeps the pilot small,
and leaves room for the wizard later.

---

## 6. Target screens

| File | Screen |
|---|---|
| `docs/mockups/screen-1-search.png` | Search by VIN, result from the local database |
| `docs/mockups/screen-2-add-vehicle.png` | New car: VIN, local/internet steps, car fields, owner |
| `docs/mockups/screen-3-tyres.png` | Tyres and rims: different front and rear, pressures, source |
| `docs/mockups/screen-4-garage.png` | Garage list with search and `+` |
| `docs/mockups/overview.png` | All four screens on one image |

The UI text in the mockups is Russian because the phone is set to Russian. The
real app takes the language from the OS.

---

## 7. Data model for schema 5 (proposal)

All changes are additive. No column is dropped and no row is deleted.

### 7.1 `vehicles`

Add nullable columns: `make`, `model`, `modelYear`, `bodyType`, `fuelType`.
`customerId` stays the owner link. Two cars with the same model stay separate
records, which the current model-level `wheel_specs` cannot do.

### 7.2 `wheel_specs`

Add `vehicleId` (nullable, indexed). A value can belong to one car. A row
without `vehicleId` stays model-level knowledge, as today.

### 7.3 New table `tyre_specs`

One row per axle:

| Column | Meaning |
|---|---|
| `id` | UUID string |
| `specId` | link to `wheel_specs` |
| `axle` | `FRONT` or `REAR` |
| `widthMm` | 225 |
| `aspectPercent` | 45 |
| `rimInch` | 17 |
| `loadSpeed` | 91V |

Index on `(specId, axle)`. Old `tyreSize` stays for compatibility; a migration
does not parse free text, because a parse can guess wrong.

Rim width, ET and bolt pattern are out of scope for this increment.

### 7.4 Make casing

`MakeNames.normalize()` in the domain: trim, collapse spaces, uppercase. A small
alias table maps common spellings to one canonical form (`VW` → `VOLKSWAGEN`,
`MERCEDES` → `MERCEDES-BENZ`). Both the stored value and the display use the
canonical form. Add a test with `bmw`, `bMw`, `Bmw`, `bmW` → `BMW`.

### 7.5 Language

Move every user-visible string to `strings.xml`; add `values-de` and
`values-ru`; use `stringResource`. Dates and numbers use the device locale.
Android 13+ per-app language is optional and off by default.

---

## 8. Plan

Each increment is small, buildable and has its own commit. No phase transition
without explicit authorization.

| # | Increment | Main files | Check |
|---|---|---|---|
| 1 | Reproduce "saved but not shown" with tests; no silent save; form reachable without a lookup | `VinViewModel`, `RoomVehicleDataRepository`, tests | unit tests, `assembleDebug`, emulator |
| 2 | Schema 5: vehicle fields, `vehicleId`, `tyre_specs`; migration 4→5 | `Entities`, `VinEntities`, `Migrations`, schema 5 JSON | migration test on a real DB with data, unit tests |
| 3 | Add screen: local check → vPIC → manual; owner picker; save car + tyres | new `AddVehicleScreen`/VM, `VehicleRepository`, `CustomerRepository` | unit tests, device: add a car, restart, see it |
| 4 | Search screen: local first, then internet; source badge; open card | new `SearchScreen`/VM, DAO query by VIN, merge | unit tests, device: search a stored VIN offline |
| 5 | Garage and card: list, search, edit, history | new screens, DAO queries | device flow, delete and re-add |
| 6 | Localization + camera crash fix + device QA | all UI files, `values-*`, `VinCameraScanner` | `lintDebug`, both languages, phone without camera |

Verification for every step: `./gradlew test lintDebug assembleDebug`, the
migration test, and a check on the phone. The daily Jekyll article and the
Obsidian notes follow the project rules.

---

## 9. Open questions for the owner

1. Owner: a customer from the base (recommended, one owner link) or a free-text
   name?
2. Tyre fields: width, profile, rim, load/speed index only — or also rim width
   (J), ET and bolt pattern?
3. Languages: Russian and German, or Russian, German and English?
4. Online source: keep free vPIC, or plan a paid fitment service?
5. Must a car without a VIN (plate only) be allowed in the add flow?
6. Should the search also find a car by plate and by owner name?

---

## 10. Limits of this paper

- Not verified: the database on the owner's phone; the exact cause of his case.
- Not verified: which VINs he used and what vPIC returned for them.
- The mockups are HTML renders of a 390 × 844 dp screen, not screenshots of the
  app.
- No application code, database or build file changed in this increment.
