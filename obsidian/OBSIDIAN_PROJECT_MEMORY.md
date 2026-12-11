# Obsidian Project Memory Protocol

## Purpose

Keep durable project memory in an Obsidian vault so work can resume tomorrow without depending on chat history, a ticket thread, or someone's recollection.

## Vault location

The canonical vault is committed at [`vault/`](../vault/README.md) in this repository and is opened directly in Obsidian. `vault/WMP/` holds the required notes; `vault/.obsidian/` holds the versioned settings, core plugins, community plugins and templates.

Do not move the vault to a machine-specific absolute path. Do not commit `workspace.json` or credential-bearing plugin data (`remotely-save`, `copilot`); both are git-ignored. See `vault/README.md` for the per-machine first-run checklist.

A Markdown-only copy of `vault/WMP/` is sufficient to resume research or writing on a machine without Obsidian: every note is plain Markdown with YAML front matter.

## Required notes

```text
vault/WMP/
├── 00-Index.md
├── 01-Project-Overview.md
├── 02-Architecture-Decisions.md
├── 03-Domain-Model.md
├── 04-Implementation-State.md
├── 05-Testing-and-Builds.md
├── 06-Backlog-and-Open-Questions.md
└── Daily/
    └── YYYY-MM-DD.md
```

Templates live in `vault/WMP/Templates/`; the daily notes plugin maps to `WMP/Daily` and uses `Templates/Daily-Session-Template.md`.

## Update protocol

Update after meaningful events, not only at shutdown:

- work session start;
- decision made;
- implementation increment completed;
- test or build completed, with its real outcome;
- failure or blocker discovered;
- scope changed;
- before the session ends.

Each note records a timestamp and facts, and links related notes with `[[wikilinks]]`.

## Memory quality

Always distinguish:

- **Done:** work actually performed.
- **Verified:** work validated by a command, a test or direct inspection.
- **Not verified:** implemented or planned but not validated.
- **Blocked:** unable to proceed, with the reason.
- **Next:** the next authorized action.

Record:

- repository branch, remote and commit;
- exact commands and outcomes;
- changed files;
- decisions and rationale;
- known limitations;
- open questions;
- the next authorized step.

## Privacy

Never record:

- secrets, tokens, passwords or private keys;
- customer names, contact details or vehicle registration numbers;
- a real company's internal procedures;
- local absolute paths or machine names;
- unpublished business plans.

The vault lives in a private repository, but treat every note as if it could be copied to a public page tomorrow.

## Rules for notes

- One note, one purpose; keep notes short and factual.
- Date every claim that could age.
- Prefer links over duplication: two copies of project memory guarantee that one of them is wrong.
- Write in a neutral engineering voice; attribute work to the project, not to a tool.
