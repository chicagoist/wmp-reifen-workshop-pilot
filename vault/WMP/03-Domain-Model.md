---
type: wmp-domain-model
project: WMP
status: partly-implemented
updated: 2026-12-13
tags:
  - wmp
  - domain
---

# WMP — Domain Model (state)

## Implemented

- `Customer` (id, display name, notes, timestamps) and optional `Vehicle` (customer link as provenance, description, plate, optional VIN) — Phase 1 and 2026-12-13.
- `Vin` — value object with the two ISO 3779 rules the app can check alone: 17 characters, no I/O/Q. The check digit is a vPIC hint, not a rejection reason.
- `VehicleData` — per-VIN record: make, model, model year, type, series, plant country, WMI manufacturer and country, `decodedOnline`, `decodedAt`, `hints`. Every field is nullable and stays null when no source answers.
- `WheelSpec` — one field per value for make + model + optional model year: tyre size, bolt count, torque (N·m), front/rear pressure (kPa), body type and fuel type, with a mandatory source note and the entry time. Append-only: a newer row supersedes an older one, nothing is edited in place.
- `BodyType` and `FuelType` — closed lists of workshop words (saloon … pickup; petrol … electric). The database keeps the enum name, the screen shows the label.
- `WheelSpecValidator` — make and model required, at least one value (a tyre size or a bolt count is a value too), every number greater than zero, source note required. No plausibility range and no tyre-size format check: no verified rule source exists.
- `VinLookupOutcome` — `InvalidVin`, `Resolved` (with an optional `problem` when only the local list answered), `Unresolved`.
- `VinTextFinder` — finds a VIN in text the camera read. ISO 3779 alphabet (an OCR O is a zero, an I is a one), spaces dropped, any other character ends a candidate, at least one digit required, the check digit only ranks candidates. Pure Kotlin, no camera in the tests.
- `Vehicle.vin` — the VIN of a customer's vehicle, as a `Vin` value object; `VehicleValidationError.InvalidVin` rejects a typing error before anything is stored.
- `VehicleValidator` identity rule — a vehicle needs a VIN or a registration plate. `VehicleValidationError.IdentifierRequired` is the error; the description stays mandatory.
- `CustomerUpdate`, `VehicleUpdate` — `Updated`, `Rejected`, `NotFound`; a change keeps the identifier, the customer link and the creation time and sets `updatedAt`. Deletes return `Boolean`, so a missing row is visible.
- `VehicleDataRepository.observeWheelSpecs(vins)` — the stored values of several VINs, keyed by VIN and kept up to date, so a customer's vehicle row follows a new value without a reload.

## Specified (not implemented)

- `Customer` (owner of active stored inventory), optional `Vehicle` provenance.
- `Inspection`, `TireInspection` (DRAFT / IN_PROGRESS / COMPLETED / CANCELLED; four wheel positions), `InspectionPhoto`, `InspectionEvent`, `RuleSet`.
- `InventoryItem` (COMPLETE_WHEEL / TIRE_ONLY / RIM_ONLY), `WheelSet` (logical grouping), `Warehouse`, `StorageLocation`, `InventoryMovement`, `WarehouseTransfer`, `StockReservation`, `CustomerCollection`, `DisposalRecord`.

Sources of truth for vehicle data: `docs/VIN_LOOKUP.md`.

Sources of truth: `docs/DOMAIN_MODEL.md`, `docs/WMP_Documentation_Pack_v1.2.md` §6–§15, `docs/WAREHOUSE_WORKFLOWS.md`.

## Rules to honour when implementation starts

1. UUID identifiers, UTC timestamps.
2. Missing measurements remain missing (never zero-filled).
3. No PASS/FAIL without a versioned rule source.
4. A vehicle is identified by a VIN or a plate; a description alone is not identity.
5. Master data (customer, vehicle) may be changed and deleted; wheel values stay append-only.
6. Deleting a customer keeps its vehicles as provenance with no owner.
4. Append-only movements; corrections reference earlier records.
5. Atomic state + movement; one active location, one active reservation.
6. Disposed items are never issued again.
