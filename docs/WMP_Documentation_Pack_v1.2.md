# WMP Documentation Pack v1.2
## Consolidated Product, Architecture and Domain Specification

**Project author:** Valerii Dubkoff aka chicagoist  
**GitHub:** https://github.com/chicagoist  
**Status:** Product/technical baseline for the pilot; not a claim that all described capabilities are implemented.

---

## 1. Product vision

Workshop Management Platform (WMP) is a universal, extensible framework for automotive workshops and vehicle-service organizations. It is designed so that each organization can configure the platform to its own structure, terminology, workflows, roles, and operational needs.

The first demonstrator is **WMP Reifen Workshop Pilot**, covering Reifenkontrolle and Reifen-/Rädermanagement. It should prove that the architecture can support a real, coherent workflow while remaining suitable for later extension.

The pilot is not a finished enterprise platform and is not a company-specific production integration.

## 2. Product layers

### WMP Core
Reusable platform foundation:
- application foundation and navigation;
- domain boundaries and shared primitives;
- local persistence infrastructure;
- configuration management;
- operator context;
- future permissions architecture;
- audit and event infrastructure;
- import/export;
- localization;
- module interfaces;
- future synchronization interfaces.

The Core must not embed company-specific business assumptions.

### WMP Modules
Business capabilities that can be enabled and configured:
- Reifenkontrolle;
- Customer Management;
- Vehicle Management;
- Tire Inventory;
- Wheel Management;
- Warehouse Management;
- Collection Management;
- Disposal Management;
- Workshop Management;
- Vehicle Maintenance;
- Fleet Management.

Do not create empty Gradle modules merely to make the architecture look modular. Start with clear packages and interfaces; split into Gradle modules when there is a concrete benefit.

### Company Configuration
Configuration may define:
- organization structure;
- locations, workshops, warehouses, and storage locations;
- roles and permissions;
- business workflows;
- required fields;
- inspection rules;
- terminology;
- reports;
- active modules.

A future Module SDK may support organization-specific extensions. It is not required in the pilot.

## 3. First demonstrator: Reifen Workshop Pilot

The pilot should demonstrate:
1. customer and optional vehicle context;
2. tire inspection with four wheel positions;
3. measurement and damage capture;
4. photo attachment;
5. customer-owned wheel/tire inventory;
6. warehouse receipt and location assignment;
7. transfers and traceable movements;
8. reservation and partial customer collection;
9. disposal recording;
10. an auditable history.

## 4. Technology baseline

### Android pilot
- Kotlin;
- Jetpack Compose;
- Room / SQLite;
- Kotlin Coroutines and Flow;
- Hilt;
- Kotlin Serialization;
- WorkManager only when justified;
- Retrofit / OkHttp only for an approved real remote integration;
- Gradle.

Architecture:
- Presentation;
- Domain;
- Data;
- Platform.

Principles:
- local-first/offline-first;
- local Kotlin services, no localhost HTTP backend;
- business rules in Domain;
- repository interfaces;
- UUID IDs;
- UTC timestamps;
- private app storage for photos;
- explicit migrations, never destructive fallback;
- no secrets in APK.

### Future backend (not implemented by this pilot)
- Java 25;
- Spring Boot 4.x;
- Spring Modulith 2.x;
- Spring Security;
- Spring Web MVC;
- Spring Data JPA;
- PostgreSQL;
- Flyway;
- OpenAPI;
- Gradle.

Check current compatibility before selecting exact versions. Use a modular monolith, not microservices by default.

## 5. Future Module SDK

Potential descriptor fields:
- module id, name, version, author;
- SDK compatibility;
- dependencies;
- permissions;
- public APIs;
- events;
- configuration schema;
- data migrations.

Do not dynamically load arbitrary third-party Java JARs in the pilot. Any future extension system needs a reviewed trust model, permissions, signatures, dependency verification, isolation, and controlled migrations.

## 6. Reifenkontrolle domain

Core entities:
- Customer;
- Vehicle;
- Inspection;
- TireInspection;
- InspectionPhoto;
- LocalOperator;
- InspectionEvent;
- RuleSet;
- DataSource.

Inspection statuses:
- DRAFT;
- IN_PROGRESS;
- COMPLETED;
- CANCELLED.

Wheel positions:
- FRONT_LEFT;
- FRONT_RIGHT;
- REAR_LEFT;
- REAR_RIGHT.

Potential tire fields:
- manufacturer;
- model;
- size;
- DOT;
- tread depth: inner / center / outer;
- pressure;
- damage;
- notes;
- photos.

Rules:
- unknown or unmeasured values remain absent/null, not zero;
- do not infer missing data;
- do not show PASS/FAIL unless backed by a verified, versioned rule source with scope, effective date, units, provenance, and audit;
- completed inspections must not be silently edited;
- corrections must be explicit, auditable events.

## 7. Inventory and warehouse domain

Core entities:
- Customer;
- optional Vehicle provenance;
- Warehouse;
- StorageLocation;
- InventoryItem;
- CompleteWheel details;
- TireOnly details;
- RimOnly details;
- WheelSet;
- WarehouseTransfer;
- WarehouseTransferItem;
- InventoryMovement;
- StockReservation;
- CustomerCollection;
- DisposalRecord.

Physical item types:
- COMPLETE_WHEEL;
- TIRE_ONLY;
- RIM_ONLY.

`InventoryItem` identifies one physical stock object. Avoid double-counting. If a complete wheel is disassembled, a transactional disassembly event must supersede/deactivate the complete-wheel stock representation and activate its physical components while preserving genealogy. Assembly is the corresponding inverse operation.

`WheelSet` is a logical grouping of separate `InventoryItem` records. It may be incomplete, split across locations, partially collected, repaired, or partially disposed.

## 8. Ownership and vehicle relationship

**Customer-owned inventory is primary. Vehicle association is optional historical provenance.**

- Every active stock item belongs to a customer.
- A vehicle link is optional and historical; it is not a mandatory permanent ownership relationship.
- Customers may collect stored wheels/tires for resale.
- WMP records the handover; it does not need to track the customer's later resale.
- Inventory belonging to different customers must never be mixed.
- Partial collection must be supported.

## 9. Storage hierarchy

Suggested configurable hierarchy:

`Warehouse > Zone > Rack > Shelf > Position`

Codes and hierarchy depth are organization-configurable. Examples in this document are conceptual, not real company identifiers.

An item is not considered stored until receiving is confirmed and a storage location is assigned.

## 10. Lifecycle states

Possible lifecycle states:
- REGISTERED;
- AWAITING_TRANSFER;
- IN_TRANSIT;
- RECEIVED_PENDING_CHECK;
- STORED_AVAILABLE;
- RESERVED_FOR_CUSTOMER;
- PICKING;
- READY_FOR_COLLECTION;
- COLLECTED_BY_CUSTOMER;
- QUARANTINED;
- UNDER_REPAIR;
- RETURNED_TO_STORAGE;
- DISPOSAL_PENDING;
- DISPOSED;
- TRANSFERRED_OUT.

Transitions must be explicit and validated. Not every state needs to be exposed in the first UI increment.

## 11. InventoryMovement

Append-only movement record:
- movementId;
- inventoryItemId;
- customerId;
- fromLocationId;
- toLocationId;
- movementType;
- referenceType / referenceId;
- performedBy;
- performedAt;
- reason;
- correctionOfMovementId.

Movement and current-state changes must occur in one database transaction. Corrections create new records; do not rewrite history.

## 12. Warehouse transfer workflow

1. Create transfer.
2. Confirm physical handover to transfer.
3. Record transit.
4. Receive items.
5. Record discrepancies.
6. Assign storage locations.
7. Mark items `STORED_AVAILABLE`.

Never mark an item available in storage before confirmed receiving and location assignment.

## 13. Customer collection

Support:
- reservation of all or selected items;
- picking;
- ready-for-collection state;
- customer handover;
- movement type `CUSTOMER_COLLECTION`;
- partial collection without closing the entire WheelSet.

## 14. Disposal

Use `DisposalRecord` with:
- reason;
- date;
- responsible operator;
- method/evidence when configured;
- status transition from `DISPOSAL_PENDING` to `DISPOSED`.

Do not invent German legal disposal requirements. The deploying organization must configure applicable rules and evidence requirements.

## 15. Audit, data integrity and security

- Append-only business history for movements and important lifecycle events.
- Explicit operator attribution where available.
- Atomic state + movement updates.
- No duplicate active storage assignment.
- No simultaneous active reservations for the same item.
- No issuing disposed items.
- No cross-customer inventory mixing.
- UUID identifiers and UTC timestamps.
- No credentials or secrets in source control.
- Do not expose customer/vehicle personal data in public reports.

## 16. Organization and authorization (future-ready)

Conceptual organization:
- Organization;
- Locations;
- Workshops;
- Warehouses;
- Employees;
- Management;
- Organization Settings.

Possible role vocabulary:
- Mitarbeiter;
- Facharbeiter;
- Teamleiter;
- Werkstattleiter;
- Abteilungsleiter;
- Manager;
- Administrator.

Future authorization should combine RBAC with scope/context (organization, location, workshop, department, permission). Multi-tenant isolation is a future backend concern, not a claim of current pilot support.

## 17. Non-goals for the first pilot

- full enterprise multi-tenancy;
- production backend;
- cloud synchronization;
- arbitrary runtime plugin loading;
- company-specific internal integrations;
- unverified regulatory decision engine;
- complete fleet management;
- microservices.

## 18. Acceptance philosophy

A feature is complete only when:
- its scope is explicit;
- business invariants are implemented;
- data persistence is verified;
- relevant tests pass;
- build succeeds;
- limitations are documented;
- project memory is updated;
- the change is committed and pushed when authorized and possible.

Architecture readiness is not the same as implemented functionality.
