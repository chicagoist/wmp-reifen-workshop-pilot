# Backup: export, import and merge

Status: implemented 2026-12-14. Schema 4. No migration.

The `Data` tab exports the whole local data set to one file and imports a file
from another phone of the same app. An import **merges**; it never deletes.

## 1. What the file holds

| Part | Content |
|---|---|
| `customers` | id, name, notes, created/updated UTC |
| `vehicles` | id, owner link, description, plate, VIN, created/updated UTC |
| `vinCache` | VIN, make, model, year, type, series, plant, WMI, decoded UTC |
| `wheelSpecs` | make, model, year, body, fuel, tyre size, bolts, torque, pressures, source, entered UTC |

The format is JSON, not a database copy:

```json
{
  "format": "wmp-backup",
  "formatVersion": 1,
  "schemaVersion": 4,
  "writtenAt": "2026-12-14T16:00:00Z",
  "customers": [ ... ],
  "vehicles": [ ... ],
  "vinCache": [ ... ],
  "wheelSpecs": [ ... ]
}
```

Why not the `wmp.db` file:

- A SQLite file cannot be merged with another one; it can only replace it.
- Opening a foreign database would bypass Room, the migrations and every
  validation rule.
- JSON can be read, checked and tested, and a newer schema is refused cleanly.

## 2. How to use it

1. Open the `Data` tab.
2. `Export to a file` → pick a place in the system file picker → the app writes
   `wmp-backup-YYYY-MM-DD.json`.
3. On the other phone: `Import a file` → pick the file → the app reads it and
   shows a report.

No storage permission is used: the picker grants access to that one document.

## 3. Merge rules

| Case | Rule |
|---|---|
| Same customer id | newer `updatedAt` wins; the stored creation time is kept |
| Same vehicle id | newer `updatedAt` wins |
| Same VIN, different id | one car: the stored id stays, newer data wins |
| VIN cache | one row per VIN; newer `decodedAt` wins |
| Wheel value | same id = same row; never overwritten; a correction is a new row |
| Owner not found | the link becomes `null`; no row points at a missing customer |
| Record already present | left unchanged and counted as skipped |

Order of work: customers, then vehicles, then the VIN cache, then the wheel
values. The whole import runs in one database transaction.

The result is idempotent: importing the same file twice changes nothing. The
second report says so.

## 4. What it does not do

- No deletion: a record removed on one phone stays on the other.
- No automatic sync: the file moves by hand.
- No photos: the app stores none yet.
- No foreign files: another app's export is refused by `format`.
- No file above 20 MB.
- No import from a newer schema: `schemaVersion` in the file must be 4 or lower.

## 5. Checks

- `app/src/test/java/.../domain/backup/BackupMergerTest.kt`: 11 tests for every
  merge rule, including the second import of the same file.
- `app/src/test/java/.../data/backup/BackupJsonTest.kt`: 9 tests for the round
  trip and for refused files (wrong format, newer schema, bad VIN, duplicate id,
  unknown enum, broken JSON), and for two cars that share a VIN.
- `./gradlew testDebugUnitTest lintDebug assembleDebug`: 129 tests, 0 failures,
  3 lint warnings about available dependency versions only.

Not verified on a real phone in this increment.

## 6. Privacy

The file contains customer names, registration plates and VINs. It is written
only to the document the user picks, and the app does not send it anywhere. Keep
it private and delete copies that are no longer needed.
