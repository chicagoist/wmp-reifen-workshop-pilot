---
type: wmp-domain-model
project: WMP
status: specified-not-implemented
updated: 2026-12-11
tags:
  - wmp
  - domain
---

# WMP — Domain Model (state)

## Implemented

Nothing. Phase 0 contains no domain entities, no persistence, no validation rules.

## Specified (not implemented)

- `Customer` (owner of active stored inventory), optional `Vehicle` provenance.
- `Inspection`, `TireInspection` (DRAFT / IN_PROGRESS / COMPLETED / CANCELLED; four wheel positions), `InspectionPhoto`, `InspectionEvent`, `RuleSet`.
- `InventoryItem` (COMPLETE_WHEEL / TIRE_ONLY / RIM_ONLY), `WheelSet` (logical grouping), `Warehouse`, `StorageLocation`, `InventoryMovement`, `WarehouseTransfer`, `StockReservation`, `CustomerCollection`, `DisposalRecord`.

Sources of truth: `docs/DOMAIN_MODEL.md`, `docs/WMP_Documentation_Pack_v1.2.md` §6–§15, `docs/WAREHOUSE_WORKFLOWS.md`.

## Rules to honour when implementation starts

1. UUID identifiers, UTC timestamps.
2. Missing measurements remain missing (never zero-filled).
3. No PASS/FAIL without a versioned rule source.
4. Append-only movements; corrections reference earlier records.
5. Atomic state + movement; one active location, one active reservation.
6. Disposed items are never issued again.
