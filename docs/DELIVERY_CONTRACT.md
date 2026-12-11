# Delivery Contract

## One task at a time

For every task, record:

- goal;
- explicit non-goals;
- acceptance criteria;
- expected files;
- risk and rollback approach.

Do not silently begin the next task after finishing the current one.

## Required cycle

1. Resume from the vault (`vault/WMP/`).
2. Inspect repository and Git state.
3. Plan the smallest increment.
4. Implement.
5. Test, build and validate.
6. Review the full diff.
7. Update the vault.
8. Commit and push if the work is successful and the remote is authorized.
9. At day end, create the Jekyll diary page.
10. Report honestly and stop at the phase gate.

## No false completion

Use separate, independently verifiable statuses:

- implemented;
- tested;
- build verified;
- committed;
- pushed;
- documented;
- published.

These are independent facts. Never collapse them into a single "done" label.

## Change budget

For each task, state the objective and the non-goals, list the files expected to change, implement the smallest coherent increment, explain the important decisions, run the checks, report exact outcomes, update the vault, and commit under `PROJECT_RULES.md` §5.

If the requested change is too large, split it into smaller tasks and ask for approval before proceeding.
