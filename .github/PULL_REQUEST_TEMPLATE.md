## Summary

<!-- What changed, and why? One logical change per pull request. -->

## Scope and phase

- Phase gate: <!-- Phase 0 / Phase 1 (authorized by ...) / repository tooling (no product scope) -->
- Explicitly not included: <!-- e.g. no backend, no speculative modules -->

## Type of change

- [ ] Build / dependency / version catalog
- [ ] Android application code
- [ ] Tests
- [ ] CI or release pipeline
- [ ] Documentation
- [ ] Obsidian vault / project memory
- [ ] Repository configuration

## Verification

<!-- Run the checks AFTER the final edit and paste the real outcome. A green task with no tests is not proof. -->

| Command | Result |
|---|---|
| `./gradlew assembleDebug` | |
| `./gradlew test` | |
| `./gradlew lintDebug` | |
| `python scripts/validate-front-matter.py jekyll/_posts vault/WMP` | |

## Checklist

- [ ] The change is limited to the stated scope and authorized phase.
- [ ] All checks above were run after the last edit and their real results are recorded.
- [ ] No secrets, keystores, `local.properties`, `.android-sdk/`, customer data or vehicle registration data are included.
- [ ] Documentation affected by the change is updated.
- [ ] Project memory in `vault/WMP/` records Done / Verified / Not verified / Blocked / Next.
- [ ] No failing test, lint rule or check was skipped, weakened or suppressed to make this pass.

## Notes for reviewers

<!-- Trade-offs, follow-ups, known limitations, and anything intentionally left unverified. -->
