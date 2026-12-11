# WMP Warehouse and Tire Logistics Workflows

## Receipt

Create transfer -> confirm handover -> receive -> reconcile discrepancies -> assign storage location -> mark available.

An item must not become `STORED_AVAILABLE` before receiving and location assignment are confirmed.

## Storage

Suggested configurable location hierarchy: Warehouse > Zone > Rack > Shelf > Position. The actual structure and codes belong to each deploying organization.

## Transfers

Every transfer must identify items, source/destination, operator, time, and reason/reference. Movements are append-only. Current state and movement must be committed transactionally.

## Customer collection

Reserve selected items -> pick -> mark ready -> hand over to customer -> record `CUSTOMER_COLLECTION` movement. Partial collection is allowed; the WheelSet remains open while any grouped items remain.

## Repair / quarantine

Items may be quarantined or placed under repair. They must not be available for collection while blocked. Return to storage is an explicit movement.

## Disposal

Create disposal record -> mark `DISPOSAL_PENDING` -> record configured evidence/method -> mark `DISPOSED`. Preserve item history. Legal and company-specific requirements must be supplied by the deploying organization; do not invent them.

## Disassembly and assembly

Disassembly is a transaction that supersedes the active complete-wheel representation and activates separate component records while preserving genealogy. Never count the same physical components both inside an active complete-wheel record and as separate active inventory.
