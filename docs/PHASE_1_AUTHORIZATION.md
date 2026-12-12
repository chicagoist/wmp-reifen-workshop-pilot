# Phase 1 Authorization Checklist

**Status: Phase 1 was authorized on 2026-12-12 and accepted by the owner on 2026-12-12 (§8). Phase 2 is not authorized.** The owner instructed the session to start Phase 1, and the scope below was fixed before any code was written. Decisions D1 and D5 were explicit in that instruction; D2, D3, D4 and D6 were not, so the smallest option was taken and is marked as an agent default pending owner confirmation.

`PROJECT_RULES.md` §9 forbids automatic phase transitions: a green build does not authorize Phase 1, and neither does this document. Phase 0 must be accepted and the owner must confirm the items below.

---

## 1. Preconditions already satisfied

| Precondition | State | Evidence |
|---|---|---|
| Phase 0 acceptance gate P0-01…P0-14 | **Done** | [`BUILD_BASELINE.md`](BUILD_BASELINE.md) §6 |
| Build baseline (`assembleDebug`, `test`, `lintDebug`) | **Verified** | `BUILD_BASELINE.md` §5 |
| CI on `main` green | **Verified** | GitHub Actions `CI` workflow |
| Repository, remote, commit/push policy | **Configured** | `PROJECT_RULES.md` §5 |
| Canonical project memory | **Done** | `vault/WMP/` |
| Business features implemented | **None** — as required | Placeholder screen only |

## 2. Owner decisions required before the first commit

Every item is an open question in [`../vault/WMP/06-Backlog-and-Open-Questions.md`](../vault/WMP/06-Backlog-and-Open-Questions.md). Phase 1 cannot start with a guess on any of them.

| # | Decision | Options | Why it blocks Phase 1 |
|---|---|---|---|
| D1 | First vertical slice | (A) Customer only · (B) Customer + optional Vehicle | Determines the domain model, repository contracts and the size of the first increment |
| D2 | Application ID / namespace | Keep `io.github.chicagoist.wmp` · change now | Changing it after Room schemas and published artifacts exist is a migration, not a rename |
| D3 | Device floor | Keep `minSdk 26` · raise it | Affects available APIs and the test matrix |
| D4 | Test framework | JUnit 4 · JUnit 5 | First domain tests are written in this phase |
| D5 | UI in the first slice | Domain + tests only · also a minimal Compose screen | `PHASE_1.md` allows UI only when explicitly included |
| D6 | Room schema export location | e.g. `app/schemas` committed · not committed | Required before the first migration can be reviewed |

## 3. Scope of the authorized first slice

Record the chosen option. Anything not written here is out of scope.

### Option A — Customer only

- Customer domain model with UUID identity and UTC timestamps.
- Repository interface in Domain, Room implementation and mapping in Data.
- Explicit required-field validation with unit tests.
- No Vehicle entity, no Vehicle table, no Vehicle UI.

### Option B — Customer + optional Vehicle

- Everything in Option A.
- Vehicle domain model, optional association to Customer.
- One customer may have several vehicles; a vehicle is never the owner of stored inventory.
- Tests for the optional relationship, including a customer without a vehicle.

### Explicitly out of scope for both options

Inspection, tire/rim inventory, wheel sets, warehouse movements, collection, disposal, authentication, cloud or backend of any kind, Module SDK, plugin loading, company-specific workflows, Hilt/WorkManager/Retrofit, and any UI beyond what D5 approves.

## 4. Acceptance criteria for the slice

The Phase 1 gate in [`../prompts/PHASE_1.md`](../prompts/PHASE_1.md) applies unchanged. Any criterion the owner wants changed must be reworded here before work starts.

- P1-01 Customer domain model exists and is tested.
- P1-02 Vehicle domain model exists **only** if D1 chose Option B.
- P1-03 Optional customer/vehicle relationship modeled correctly.
- P1-04 Repository contracts are clear and Domain-owned.
- P1-05 Room persistence implemented without domain leakage.
- P1-06 Migrations explicit and non-destructive; no `fallbackToDestructiveMigration`.
- P1-07 UUID identifiers and UTC timestamps.
- P1-08 Validation rules explicit and tested; no invented legal rules.
- P1-09 UI minimal and within the approved scope.
- P1-10 Relevant unit/data tests pass.
- P1-11 Debug build succeeds.
- P1-12 No unrelated business modules added.
- P1-13 Vault memory updated.
- P1-14 Commit/push status and limitations reported.

## 5. Evidence the owner will receive

Before the gate is declared passed, the report must contain exact command output for `./gradlew test`, `lintDebug` and `assembleDebug`, the CI run identifier, the commit hash, the diff summary, and an explicit list of what is **not** verified. Planned work is never reported as completed work.

## 6. Authorization record

To be completed by the owner. Until this block is filled, Phase 1 remains locked.

```text
Phase 1 authorized:      yes
D1 first slice:          B — Customer + optional Vehicle
D2 namespace:            keep io.github.chicagoist.wmp   (agent default, not owner-confirmed)
D3 minSdk:               keep 26                       (agent default, not owner-confirmed)
D4 test framework:       JUnit 4 (4.13.2)               (agent default, not owner-confirmed)
D5 UI in first slice:    no
D6 Room schema export:   app/schemas, committed         (agent default, not owner-confirmed)
Authorized by:           Valerii Dubkoff (owner), session instruction
Date:                    2026-12-12
First authorized task:   Customer and optional Vehicle domain model, repository contracts,
                         Room persistence with exported schema and unit tests — no UI.
```

Anything the owner has not confirmed is reversible in the next increment: the namespace is the only item that becomes expensive once a migration exists, and no migration exists yet.

## 7. Second increment authorization (2026-12-12)

The owner authorized one further Phase 1 increment in the same session, choosing between a minimal screen and a use case. The screen was taken because a use case over the current repository would only forward calls that already carry the rule.

```text
Increment authorized:    yes
Scope:                   minimal customer screen over the existing Customer repository
Authorized by:           Valerii Dubkoff (owner), session instruction
Date:                    2026-12-12
Included:                CustomersViewModel and CustomersScreen, manual AppContainer wiring,
                         MainActivity hosting the screen, the optional vehicles of the
                         selected customer (create, optional plate), JVM tests for the view model
Excluded:                editing, archiving, search, navigation, theming, localisation,
                         Hilt, instrumented tests, any invented customer or vehicle field
Phase scope complete:    yes — gate report in PHASE_1_ACCEPTANCE.md; accepted 2026-12-12, see §8
```

## 8. Phase 1 acceptance (2026-12-12)

```text
Phase 1 accepted:        yes
Accepted by:             Valerii Dubkoff (owner), session instruction
Date:                    2026-12-12
Basis:                   docs/PHASE_1_ACCEPTANCE.md — gate P1-01 … P1-14 all passing,
                         commands and outcomes in §2 of that report
Not confirmed:           D2 namespace, D3 minSdk, D4 test framework, D6 schema location
                         remain agent defaults (§6 above)
Phase 2:                 not authorized; any next increment needs its own approval
```

The acceptance covers the scope and the evidence, not the four defaults. It is recorded in `docs/PHASE_1_ACCEPTANCE.md` §6 as well, so the gate report and this checklist do not disagree.

## 9. How to authorize

Reply with the completed block from §6 and one sentence describing the increment, for example: *"Option A, Customer only, no UI in the first increment, JUnit 5, schema exported to `app/schemas`."* The next session then proposes the exact file list, implements that single increment, runs the checks, updates the vault and stops at the Phase 1 gate.
