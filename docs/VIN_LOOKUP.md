# Vehicle data by VIN

State: implemented on 2026-12-13, on the owner's instruction. Not part of the
Phase 1 gate and not a Phase 2 authorization.

## What the VIN screen does

1. The user types the 17-character VIN, or reads it with the camera
   (`Wheels by VIN` tab).
2. The app checks the two VIN rules it can check without an external table:
   17 characters, and no I, O or Q.
3. A cached answer for that VIN is shown at once, without a network call.
4. Otherwise the app asks NHTSA vPIC and stores the answer in SQLite.
5. Without a network the bundled WMI list still answers: manufacturer, plant
   country and vehicle type. The screen says that the model is missing.
6. Wheel data — tyre size, wheel bolt count, bolt torque and the tyre
   pressures — comes from the local `wheel_specs` table. When nothing is
   stored, the screen says so and offers manual entry.
7. Manual entry has one field per value: make, model, model year, body type,
   fuel type, tyre size, bolt count, bolt torque and the two pressures. The
   year, the body type, the fuel type and the bolt count are closed lists; the
   make and the model are free text, filled from the VIN answer.
8. Manual entry needs a source note. The values are append-only: a newer row
   for the same make, model and year wins, the older row stays.

## The manual form

The form opens from the vehicle card and shows the fields separately, as the
owner asked on 2026-12-13:

| Field | Input | Note |
| --- | --- | --- |
| Make | text | filled from the VIN answer |
| Model | text | filled from the VIN answer; vPIC often has none for a European car |
| Model year | list, 1980–2028 | filled from the VIN answer |
| Body type | list: saloon, hatchback, estate, SUV, coupé, convertible, van, pickup | stored by enum name |
| Fuel type | list: petrol, diesel, LPG/CNG, hybrid, plug-in hybrid, electric | stored by enum name |
| Tyre size | text | for example `205/55 R16 91V`; no format rule exists, so nothing is rejected |
| Wheel bolts | list: 1, 3, 4, 5, 6, 8, 10 | 1 is a centre-lock wheel |
| Bolt torque | number, N·m | |
| Pressure front, rear | number, typed in bar | stored in kPa |
| Source | text, required | a page in the workshop journal is a valid source |

Every list has a `Not specified` entry, so a value filled in from the VIN
answer can be removed again. A field that is not in a list cannot be stored:
the app never guesses a body type or a fuel type.

The form also shows a `Where to look` block. It names the tyre sidewall, the
label in the driver's door frame or on the fuel flap, the owner's manual, the
manufacturer's portal, the registration document (Zulassungsbescheinigung
Teil I) and the workshop journal.

A record needs the make, the model, at least one value and the source note.
A tyre size or a bolt count alone is a valid record; a number above zero is a
measurement, zero is not.

## Camera reading

The camera fills the same VIN field; the lookup itself does not change.

| Part | Choice | Why |
| --- | --- | --- |
| Preview and frames | CameraX 1.7.0 (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`) | Android's own camera library, no account, no key |
| Text recognition | `com.google.mlkit:text-recognition` 16.0.1, model bundled in the APK | Runs on the device, so it works offline and no picture leaves the phone |
| Finder | `VinTextFinder` in the domain, pure Kotlin | Unit-tested on the JVM; no camera needed for the rules |
| Permission | `android.permission.CAMERA`, `<uses-feature … android:required="false">` | A device without a camera still installs the app and types the VIN |

`VinTextFinder` applies these rules:

- The VIN alphabet has no I, O or Q, so an OCR `O` is a zero and an `I` is a one.
- Spaces inside the number are dropped, because a plate prints the VIN in groups.
- A hyphen, a slash, a colon or any other character ends the candidate. A
  17-character cut out of a longer run is refused: on a sticker it would be a
  plausible but wrong identifier.
- A candidate needs at least one digit. The label "Fahrgestellnummer" is exactly
  17 letters and would otherwise look like a VIN.
- Among the candidates, one whose ISO 3779 check digit is correct wins. The
  check is a hint, as everywhere else in this app: a European VIN may carry an
  arbitrary character in position 9, so a failed check never rejects a reading.

A wrong reading costs a correction in the field, never a wrong lookup: the user
sees the text before the app asks vPIC.

## Wheel values on the customer's vehicle

A vehicle of a customer carries a VIN or a registration plate, or both
(`vehicles.vin`, `vehicles.registrationPlate`). `VehicleValidator` rejects a
vehicle with neither, because a description alone cannot tell two cars apart.
When the VIN is set, the vehicle row on the customer screen shows the stored
wheel values of that vehicle next to the VIN.

- The values are found through the VIN cache: VIN → make and model → the newest
  `wheel_specs` row. A row without a model year applies to every year of the
  model; an exact year wins over it.
- The row updates by itself when a value is added on the VIN screen.
- A vehicle known by plate only, or a VIN whose model has no stored value,
  shows "No wheel values for this vehicle yet." Nothing is guessed and no zero
  is shown.
- Adding a vehicle with a VIN also asks vPIC once, so the customer row can show
  the data. When that call fails, the panel says why.

## Sources

| Data | Source | Cost | Key |
| --- | --- | --- | --- |
| Make, model, model year, body, plant | NHTSA vPIC, `DecodeVinValuesExtended` | free | none |
| Manufacturer, country, type by WMI | bundled `vin_cut` test database | owner's test variant | n/a |
| VIN characters | camera on the device (ML Kit text recognition) | free | none |
| Tyre size, bolt count, torque, pressure | manual entry with a source note | n/a | n/a |

`docs/DATA_SOURCE_REQUESTS.md` holds the contact addresses of four data
vendors, their trial terms, and a ready message to ask for a trial and a
price. No vendor publishes a free tier with advertising; that is a question to
ask, not an offer to expect.

vPIC returns about 154 fields. Its fields contain `WheelSizeFront`,
`WheelSizeRear` and `Wheels` — no torque and no pressure. The two numbers the
owner asked for therefore cannot come from vPIC.

## Why no Google, Bing or Yahoo

The owner asked to use these engines when no data exists. A script cannot use
them:

- the Bing Search APIs were retired on 2025-08-11;
- the Google Custom Search JSON API is closed to new customers since
  2026-01-20 and ends on 2027-01-01;
- Yahoo has no public search API;
- reading result pages with a script breaks their terms.

The replacement is the manual path: the mechanic reads the value in a browser
or in the manufacturer document and types it in with a source note. That also
keeps the project rule "no measurement without a verified source".

## Persistence

Room schema 4, migrations `MIGRATION_1_2`, `MIGRATION_2_3` and
`MIGRATION_3_4`, no destructive fallback. Exported to
`app/schemas/…/4.json`; the SQL of each migration matches the exported schema.

| Table | Row | Notes |
| --- | --- | --- |
| `vin_wmi` | WMI → manufacturer, country, type | seeded once from `assets/vin_cut`, `INSERT OR IGNORE` |
| `vehicle_vin_cache` | one vPIC answer per VIN | only vPIC answers are cached, so a network failure is retried |
| `wheel_specs` | tyre size, bolt count, torque and pressures for make/model/year, plus body and fuel type | append-only, newest row wins, source note required |
| `vehicles` | VIN column added in schema 3 | nullable, because the plate may be the identifier; the validator needs one of the two |

A missing number is `NULL`. It is never stored or shown as zero.

## Units

Torque in N·m. Pressure is typed in bar and stored in kPa, so the database has
one unit and the German screen shows `2.20 bar (220 kPa)`.

## Limits

- The bundled WMI cut has 6 rows (BMW and Mazda WMIs). A VIN with another WMI
  and no network has no data.
- vPIC covers US-market filings; a European car may come back with an empty
  model or without a model year.
- Values are stored per make, model and year, not per bolt thread or rim type;
  a tyre size and a bolt count are recorded, but the lookup does not check
  that they match the car.
- The body type, fuel type and bolt count lists are workshop vocabulary, not a
  legal or manufacturer classification.
- The three migrations ran on a real SQLite file on an emulator: schema 1 → 4 with an
  old APK per step, and the customer and vehicle rows survived with the same ids and
  values. There is still no instrumented migration test in CI, and no migration has
  run on a database that already held wheel values.
- Both screens were opened on an emulator. The camera path ran without a frame, so no
  VIN was ever read by OCR. On a device with no camera the `Read with the camera`
  button crashes the app: the failed `ProcessCameraProvider` future at
  `VinCameraScanner.kt` is read without a catch. A fix is not authorized yet.
- The join that finds a customer vehicle's values is checked by Room at compile
  time only; no test runs it against SQLite.
- The camera adds about 4 MB to the APK, because the text model is bundled
  instead of downloaded from Google Play services.
