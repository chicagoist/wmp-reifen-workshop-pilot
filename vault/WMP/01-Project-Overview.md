---
type: wmp-overview
project: WMP
status: active
updated: 2026-12-11
tags:
  - wmp
  - overview
---

# WMP — Project Overview

## What it is

Workshop Management Platform (WMP): a configurable framework for automotive workshops. First demonstrator: **WMP Reifen Workshop Pilot** (Reifenkontrolle, tire/wheel inventory, warehouse logistics, customer collection, disposal).

## Layers

1. **WMP Core** — reusable foundation (persistence, audit, config, i18n, boundaries).
2. **WMP Modules** — business capabilities (Reifenkontrolle, Customer, Vehicle, Inventory, Warehouse, Collection, Disposal, …).
3. **Company Configuration** — organization, locations, roles, terminology, workflows.

## Product invariants (summary)

- Customer owns active stored inventory; vehicle is optional provenance.
- One physical object = one `InventoryItem`; `WheelSet` is only a logical grouping.
- Append-only movements; atomic state + movement; no double storage location or reservation.
- Unknown measurements stay missing; no PASS/FAIL without a verified rule source.

Full detail: `docs/WMP_Documentation_Pack_v1.2.md`, `docs/DOMAIN_MODEL.md`, `docs/ARCHITECTURE.md`, `docs/WAREHOUSE_WORKFLOWS.md`.

## Repository

- `github.com/chicagoist/wmp-reifen-workshop-pilot` (public since 2026-12-12), branch `main`.
- Apache-2.0, single `:app` module, package `io.github.chicagoist.wmp`.
- CI runs on every push and pull request; tags `v*.*.*` produce a demonstration release.

## Phase state

- Phase 0 (repository/environment/build baseline): **completed 2026-12-11**, repository published, CI configured.
- Phase 1 (Customer + Vehicle foundation): **accepted by the owner on 2026-12-12** — domain, repository contracts, Room schema v1, 32 unit tests, and one screen holding the customer list with the optional vehicle panel. Gate report and acceptance record: `docs/PHASE_1_ACCEPTANCE.md` §1 and §6.
- Phase 2 and later: **not authorized**.
