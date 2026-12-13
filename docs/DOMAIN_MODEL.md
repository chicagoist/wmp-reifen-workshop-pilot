# WMP Domain Model — Pilot Baseline

## Customer and Vehicle

Customer is the owner of active stored inventory. Vehicle is optional context and may describe the vehicle from which an item originated. Do not make vehicle association mandatory for inventory ownership.

A vehicle is identified by a VIN or a registration plate. A description alone is not enough, because a workshop often has two cars with the same text.

Customer and vehicle master data may be corrected in place and may be deleted. Deleting a customer keeps its vehicles as historical provenance with no owner. Wheel values stay append-only: a correction is a newer row.

## Reifenkontrolle

Inspection statuses: `DRAFT`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`.

Positions: `FRONT_LEFT`, `FRONT_RIGHT`, `REAR_LEFT`, `REAR_RIGHT`.

Measurements may include inner/center/outer tread depth, pressure, DOT, tire size, manufacturer/model, damage, notes, and photos. Missing measurements remain missing. Inspection completion is auditable; corrections are explicit.

## Inventory

`InventoryItem` represents one physical object. Supported conceptual types:
- `COMPLETE_WHEEL`;
- `TIRE_ONLY`;
- `RIM_ONLY`.

`WheelSet` groups items logically; it does not own or replace their physical identities.

## Core invariants

1. Active inventory has exactly one owning Customer.
2. Vehicle association is optional.
3. One physical object has one active stock representation.
4. A WheelSet may be partial or distributed.
5. An item has at most one active storage location.
6. An item has at most one active reservation.
7. Disposed items cannot be collected or returned to available stock without an explicit, modeled reversal process.
8. State changes and movement records are atomic.
9. History is append-only; corrections reference earlier records.
10. Customer boundaries are enforced in every query and workflow.
