# PHASE 1 — Customer + Vehicle Foundation

**This phase is gated. Do not execute until Phase 0 acceptance has passed and the project owner explicitly authorizes Phase 1.**

## Objective

Implement the smallest coherent local-first foundation for Customer and optional Vehicle records. This is not authorization to implement the entire WMP domain.

## Before coding

- Re-read `PROJECT_RULES.md`, the current vault state in `vault/WMP/`, and the Phase 0 report.
- Verify the Phase 0 build state and Git history.
- Confirm explicit authorization for Phase 1 by completing [`../docs/PHASE_1_AUTHORIZATION.md`](../docs/PHASE_1_AUTHORIZATION.md).
- Propose a short implementation plan and the exact files expected to change.
- Do not proceed if scope or repository state is ambiguous.

## Scope

Potential first increment:

- Customer domain model;
- optional Vehicle domain model and relationship;
- repository interfaces;
- Room persistence and mapping;
- migrations if required;
- minimal use cases;
- minimal Compose UI only if explicitly included in the approved task;
- tests for validation and persistence.

Do not add inspections, tire inventory, warehouse, collection, disposal, cloud, backend, authentication, or SDK features in this phase unless a new task is separately authorized.

## Domain rules

- Customer is a distinct entity.
- Vehicle association is optional where business context permits.
- Do not assume one customer can only have one vehicle.
- Do not make a vehicle the owner of stored wheels/tires.
- Use UUID IDs and UTC timestamps.
- Validate required fields explicitly; do not invent legal validation rules.
- Preserve data through explicit migrations.
- Keep business rules out of Compose UI.

## Implementation method

1. Define acceptance criteria.
2. Implement one small vertical slice.
3. Add focused tests.
4. Run the relevant tests and the build.
5. Inspect the diff.
6. Update the vault immediately.
7. Commit and push under `PROJECT_RULES.md` §5.
8. Stop and report. Do not continue to another phase without authorization.

## Acceptance gate

P1-01: Customer domain model exists and is tested.
P1-02: Vehicle domain model exists only within the approved scope.
P1-03: Optional customer/vehicle relationship is modeled correctly.
P1-04: Repository contracts are clear.
P1-05: Room persistence is implemented without domain leakage.
P1-06: Migrations are explicit and non-destructive.
P1-07: UUID and UTC conventions are followed.
P1-08: Validation rules are explicit and tested.
P1-09: UI remains minimal and within the approved scope.
P1-10: relevant unit/data tests pass.
P1-11: debug build succeeds.
P1-12: no unrelated business modules added.
P1-13: vault memory updated.
P1-14: commit/push status and limitations reported.

Stop at the gate.
