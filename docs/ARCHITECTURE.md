# WMP Architecture Notes

## Architectural intent

Build a modest, demonstrable Android application with boundaries that can support later growth. Avoid speculative enterprise infrastructure in the pilot.

## Android application layers

- **Presentation:** Compose screens, UI state, navigation.
- **Domain:** use cases, entities/value objects, validation, business rules, repository contracts.
- **Data:** Room entities/DAOs, repository implementations, mapping, migrations.
- **Platform:** Android-specific services, file/photo handling, clock/UUID abstractions where justified.

Dependencies should point inward. Domain must not depend on Android UI or Room implementation details.

## Local-first data flow

Compose UI -> ViewModel/state holder -> Use case -> Repository interface -> Room-backed repository -> SQLite.

Use Kotlin Flow for observable local state and coroutines for asynchronous work. Avoid adding an HTTP service inside the Android application.

## Persistence rules

- UUID primary identifiers.
- UTC timestamps; present local time only at the UI boundary.
- Explicit schema migrations.
- Never use destructive migration fallback.
- Preserve audit history.
- Use transactions for multi-record invariants.
- Store photo files in app-private storage; persist metadata and controlled references in Room.
- Define backup/export behavior only when the product scope requires it.

## Modularity

Start with package-level boundaries. Introduce separate Gradle modules only when build isolation, ownership, reuse, or dependency enforcement materially benefits the project.

## Future backend

A future Java 25 / Spring Boot 4 / Spring Modulith modular monolith may expose APIs and synchronize with clients. It is outside Phase 0 and Phase 1. Verify actual versions and ecosystem compatibility when that work is authorized.

## Quality strategy

- unit tests for domain rules;
- repository/data tests for persistence behavior;
- migration tests for schema changes;
- Compose/UI tests for critical flows when useful;
- static architecture checks when boundaries become meaningful;
- reproducible build instructions.

Do not add test frameworks or infrastructure without a concrete test need.
