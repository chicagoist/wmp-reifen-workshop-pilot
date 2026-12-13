# WMP Project Rules

**Owner / author:** Valerii Dubkoff aka chicagoist
**GitHub identity:** https://github.com/chicagoist
**Project:** Workshop Management Platform (WMP)

This file is binding for all work in this repository — code, tests, documentation, scripts, reviews and releases. If a request conflicts with a safety, data-integrity or repository-protection rule below, stop and explain the conflict rather than silently bypassing it.

---

## 1. Product identity and scope

WMP is a universal, configurable framework for automotive workshops and vehicle-service organizations.

The first demonstrator is **WMP Reifen Workshop Pilot**, focused on:

- Reifenkontrolle;
- tire and wheel inventory;
- warehouse receipt, storage, transfer, collection, and disposal;
- customer-owned inventory.

The pilot must demonstrate sound foundations and a working user-facing flow. It must not pretend that all future platform capabilities already exist.

### Three platform layers

1. **WMP Core** — reusable application foundation, domain boundaries, persistence infrastructure, configuration, audit, events, localization, import/export, and future integration interfaces.
2. **WMP Modules** — business capabilities such as Reifenkontrolle, Customer Management, Vehicle Management, Tire Inventory, Wheel Management, Warehouse Management, Collection, Disposal, Workshop, Maintenance, and Fleet Management.
3. **Company Configuration** — organization structure, locations, warehouses, roles, permissions, workflow settings, required fields, inspection rules, terminology, and reports.

A future company-specific extension mechanism may be designed later. Do not build speculative plugin loading in the pilot.

## 2. Absolute project constraints

- Work in small, reviewable increments.
- Implement only the currently authorized phase/task.
- Never generate the whole platform in one large change.
- Do not silently expand scope.
- Do not invent company processes, legal requirements, credentials, internal identifiers, or integrations.
- Do not name real companies, workshop operators, suppliers or their internal production processes; do not claim compatibility with any of them without evidence.
- Do not introduce cloud/backend dependencies into the offline-first pilot unless explicitly approved.
- Do not replace missing measurements with zero.
- Do not create PASS/FAIL inspection conclusions without a verified, versioned rule source.
- Do not destructively migrate or delete user/project data.
- Do not rewrite Git history or force-push.
- Do not publish private notes, secrets, customer data, vehicle registration data, or personal information to the public site.

## 3. Mandatory work-session startup

At the beginning of every work session:

1. Read this `PROJECT_RULES.md`.
2. Read the vault index and the latest session note in `vault/WMP/`.
3. Read the current phase prompt and the relevant specifications.
4. Inspect `git status`, current branch, remotes, and recent commits.
5. Inspect repository structure and the actual build/test setup.
6. Identify what was completed, what remains, and what is explicitly out of scope.
7. Record a short session-start entry in the vault before making changes.

Never assume the previous task completed because a note says it was planned. Verify the repository state.

## 4. Durable project memory — mandatory

The project maintains an Obsidian vault at `vault/` so work can resume without relying on chat history, tickets or recollection.

### Required behaviour

- The canonical vault is `vault/` in this repository. Never guess or hard-code a machine-specific absolute vault path.
- Open `vault/` directly as an Obsidian vault; its settings, core plugins, community plugins and templates are versioned.
- `workspace.json` and credential-bearing plugin data (`remotely-save`, `copilot`) are git-ignored and configured per machine.
- If the vault cannot be opened, keep writing plain Markdown into `vault/WMP/` and state clearly that the notes were not reviewed in Obsidian.
- Do not store credentials, tokens, private keys, or unnecessary personal/customer data in notes.

### Update timing

Update project memory:

- at session start;
- after every meaningful architectural or domain decision;
- after each completed implementation increment;
- after tests/builds and their outcomes;
- when a blocker or unresolved question is discovered;
- before ending a work session.

Do not wait until the end of the day. Memory updates should be concise, dated, and factual.

### Minimum notes

Maintain:

- `vault/WMP/00-Index.md`
- `vault/WMP/01-Project-Overview.md`
- `vault/WMP/02-Architecture-Decisions.md`
- `vault/WMP/03-Domain-Model.md`
- `vault/WMP/04-Implementation-State.md`
- `vault/WMP/05-Testing-and-Builds.md`
- `vault/WMP/06-Backlog-and-Open-Questions.md`
- `vault/WMP/Daily/YYYY-MM-DD.md`

Every session note must distinguish **Done**, **Verified**, **Not verified**, **Blocked**, and **Next**. Planned work is not completed work.

## 5. Git commit and push policy — mandatory

Git is the source-of-truth change record. After a successful implementation or documentation increment:

1. Run the relevant tests, build, static checks, formatting/lint checks, or documentation validation.
2. Inspect the complete diff (`git diff` and `git status`).
3. Confirm no secrets, generated junk, private data, or unrelated files are included.
4. If checks pass, create a focused commit with a meaningful message.
5. Push the commit to the already-authorized upstream branch/remote, when the repository has a configured remote and pushing is authorized.
6. Record commit hash, branch, remote, checks run, and push result in the vault.

### Commit/push safeguards

- Never commit code as successful when relevant checks fail.
- If tests fail, fix the failure or report it. Do not push a broken implementation as a successful milestone.
- If no automated tests exist, run the strongest appropriate verification available and clearly record its limits.
- For a documentation-only change, run Markdown/front-matter/link checks where available; if no checker exists, inspect the diff and validate YAML front matter manually.
- Do not commit unrelated changes. If the worktree was already dirty, preserve and isolate your own changes.
- Never use `git add .` blindly. Stage only intended paths.
- Never use `git push --force`, `--force-with-lease`, history rewriting, or destructive reset/clean commands unless the exact operation is explicitly authorized after the risk is stated.
- Never create or publish a new remote repository without explicit authorization.
- If remote, branch, authentication, or push permission is missing, create the local commit only if safe, then report that push could not be completed. Do not claim it was pushed.
- Do not expose tokens or credentials in logs, notes, commits, or reports.
- Commit messages, code comments and documentation describe the project, not the tools used to produce it. No tool attribution, generated-by footers or co-author trailers from software.

### The author is always the owner — absolute

The author of every commit, push, pull request, tag, release and deployment in this repository is **Valerii Dubkoff aka chicagoist <le.legioner@gmail.com>**. An AI coding agent is a tool. It is never an author.

- Never add `🤖 Generated with …`, `Co-Authored-By: <tool>`, `Generated by AI`, or any other tool attribution to a commit message, a pull request, a tag, a release note, a vault note or a blog post. <!-- check-authorship: allow -->
- Never write that an "AI agent", "assistant", "bot" or tool made the commit, the push, the pull request, the release or the deployment. Write the owner's action, or write no attribution at all.
- Never pass `--author` or `--committer` to another identity.
- Text that names a tool as the *reason* for a decision is allowed, for example "the first version did not compile". Text that gives the tool the *credit* is not.

**Mandatory check before every commit and every push:**

```
python3 scripts/check-authorship.py          # unpushed commits and notes
python3 scripts/check-authorship.py --all    # whole history, informational
```

The check must print `OK` and exit 0. If it fails, fix the message before the commit or the push. Never commit or push with a failing check.

If a wrong footer is already in a local commit that is **not** pushed, remove it before the push. If it is already pushed, report it and do not force-push.

### Commit format

`<type>(<scope>): <imperative summary>`

Examples:

- `docs(wmp): add phase 0 implementation handoff`
- `test(reifen): cover inspection draft validation`
- `feat(customer): add local customer repository`

Use one logical change per commit.

## 6. Daily Jekyll work report — mandatory

At the end of each workday, create a polished, editorial-style engineering diary page for:

https://chicagoist.github.io/

### File convention

`_posts/YYYY-MM-DD-wmp-<short-kebab-topic>.md`

Use valid Jekyll front matter:

- `layout: post`
- `title`
- `date` with timezone
- `categories: [wmp, engineering]`
- `tags`
- optional `excerpt`

### Language and voice

- Write every article in **German at level B2 or lower**: short sentences, common words, simple clauses.
- Keep the typical mistakes of a B2 learner. The owner writes these articles himself, so the language stays his; do not polish the text to C1.
- Write in the **first person of the owner**: his goals, his experience, the technologies he chose and why he chose them.
- Never change a command, a version number, a resource name or a link to make a sentence easier.

### Structure: README standard

- Follow the structure of [`README.md`](README.md): a short summary, a status table, headed sections, tables, code blocks and direct links to the files a sentence names.
- Use this order: summary, goal, starting point, what was built, technologies, why these decisions, checks, what is not verified, next step.
- Never fabricate progress, test results, screenshots, benchmarks, commits, or deployment.
- Include a commit hash only if a real commit exists.
- Mention failed tests and unresolved issues honestly.
- Remove customer names, registration numbers, internal company procedures, secrets, local filesystem paths, private vault links, and other confidential material.
- Do not mention the tools used to produce the work.
- Do not publish automatically unless the configured publishing workflow is explicitly authorized. Creating a local Jekyll page is not permission to deploy or push the blog.

### One closing article per phase

- Each phase gets one article that closes it: the title names the phase, and the body holds a `## Phase-Abschluss` table with the result and the limits.
- Phase 0 is closed by `2026-12-11-wmp-phase-0-build-baseline.md`; Phase 1 by `2026-12-12-wmp-phase-1-gate.md`.
- Do not close a phase before the owner accepts it.

If no implementation work occurred, write a short truthful note or state that no public daily article is warranted; never manufacture a success story.

## 7. Development architecture

Pilot:

- Kotlin;
- Android;
- Jetpack Compose;
- Room + SQLite;
- Coroutines / Flow;
- Hilt;
- Kotlin Serialization;
- WorkManager only when background work is justified;
- Retrofit / OkHttp only when a real remote integration is approved.

Principles:

- local-first / offline-first;
- no localhost HTTP backend;
- Presentation / Domain / Data / Platform separation;
- business rules in Domain;
- repository interfaces;
- UUID identifiers;
- UTC timestamps;
- private app storage for photos;
- explicit Room migrations;
- no destructive migration fallback;
- no secrets in APK.

Future backend (not part of the pilot unless separately authorized):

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

Verify actual stable versions and compatibility before introducing dependencies.

## 8. Domain invariants

- Customer ownership is primary for active warehouse inventory.
- Vehicle association is optional historical provenance, not mandatory permanent ownership.
- A WheelSet is a logical grouping, not one indivisible physical inventory object.
- Each physical tire/rim/wheel has a distinct identity.
- Partial collection is supported.
- Items in one logical set may be in different locations or have different statuses.
- Disassembly/assembly must preserve physical identity and genealogy; do not count a complete wheel and its separated components as simultaneously active stock.
- Inventory movements are append-only and auditable.
- State and movement changes occur atomically.
- An item cannot have two active storage locations or simultaneous active reservations.
- Disposed inventory cannot be issued again.
- Corrections are new records referencing the corrected record, not silent edits.

## 9. Phase gates

### Phase 0

Repository and environment inspection, build baseline, architecture skeleton only as justified, build verification, and a report. Do not implement business features. **Status: delivered on 2026-12-11.**

### Phase 1

Customer + Vehicle foundation only, after Phase 0 acceptance and explicit owner authorization. **Status: locked.**

No automatic phase transition. A successful build does not itself authorize the next phase.

## 10. Change budget and delivery format

For each task:

- state objective and non-goals;
- list files expected to change;
- implement the smallest coherent increment;
- explain important decisions;
- run checks;
- report exact outcomes;
- update the vault;
- commit and push under the Git policy;
- create or update the daily Jekyll article at day end.

If the requested change is too large, split it into smaller tasks and ask for approval before proceeding.

## 11. Completion report format

Every task completion report must include:

- **Scope**
- **Files changed**
- **Implementation**
- **Verification commands**
- **Test/build results**
- **Git commit**
- **Git push**
- **Authorship check**
- **Project memory updated**
- **Jekyll report**
- **Known limitations**
- **Next authorized step**

Use `Not done`, `Blocked`, or `Not applicable` where appropriate. Never imply success when an action failed or was not performed.
