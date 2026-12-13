# Vehicle data by VIN

State: implemented on 2026-12-13, on the owner's instruction. Not part of the
Phase 1 gate and not a Phase 2 authorization.

## What the screen does

1. The user types the 17-character VIN (`Wheels by VIN` tab).
2. The app checks the two VIN rules it can check without an external table:
   17 characters, and no I, O or Q.
3. A cached answer for that VIN is shown at once, without a network call.
4. Otherwise the app asks NHTSA vPIC and stores the answer in SQLite.
5. Without a network the bundled WMI list still answers: manufacturer, plant
   country and vehicle type. The screen says that the model is missing.
6. Wheel bolt torque and tyre pressures come from the local `wheel_specs`
   table. When nothing is stored, the screen says so and offers manual entry.
7. Manual entry needs a source note. The values are append-only: a newer row
   for the same make, model and year wins, the older row stays.

## Sources

| Data | Source | Cost | Key |
| --- | --- | --- | --- |
| Make, model, model year, body, plant | NHTSA vPIC, `DecodeVinValuesExtended` | free | none |
| Manufacturer, country, type by WMI | bundled `vin_cut` test database | owner's test variant | n/a |
| Wheel bolt torque, tyre pressure | manual entry with a source note | n/a | n/a |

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

Room schema 2, migration `MIGRATION_1_2`, no destructive fallback. Exported to
`app/schemas/…/2.json`; the SQL of the migration matches the exported schema.

| Table | Row | Notes |
| --- | --- | --- |
| `vin_wmi` | WMI → manufacturer, country, type | seeded once from `assets/vin_cut`, `INSERT OR IGNORE` |
| `vehicle_vin_cache` | one vPIC answer per VIN | only vPIC answers are cached, so a network failure is retried |
| `wheel_specs` | torque and pressures for make/model/year | append-only, newest row wins, source note required |

A missing number is `NULL`. It is never stored or shown as zero.

## Units

Torque in N·m. Pressure is typed in bar and stored in kPa, so the database has
one unit and the German screen shows `2.20 bar (220 kPa)`.

## Limits

- The bundled WMI cut has 6 rows (BMW and Mazda WMIs). A VIN with another WMI
  and no network has no data.
- vPIC covers US-market filings; a European car may come back with an empty
  model or without a model year.
- Values are stored per make and model, not per tire size or bolt thread; the
  owner has not defined that contract yet.
- The migration has no instrumented test: no emulator or device was available.
- The screen was not opened on a device. Only the build, the lint run and the
  JVM unit tests were executed.
