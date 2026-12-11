# WMP Obsidian Vault

This folder is the canonical project memory required by [`PROJECT_RULES.md`](../PROJECT_RULES.md) §4. Open **this folder** (not the repository root) as a vault in Obsidian.

```text
vault/
├── .obsidian/          # versioned settings, core plugins, community plugins
└── WMP/
    ├── 00-Index.md
    ├── 01-Project-Overview.md
    ├── 02-Architecture-Decisions.md
    ├── 03-Domain-Model.md
    ├── 04-Implementation-State.md
    ├── 05-Testing-and-Builds.md
    ├── 06-Backlog-and-Open-Questions.md
    ├── Daily/YYYY-MM-DD.md
    ├── Templates/
    └── attachments/
```

## What is versioned

| Item | Committed | Why |
|---|---|---|
| `app.json`, `appearance.json`, `core-plugins.json`, `community-plugins.json`, `graph.json` | Yes | Reproducible editor setup |
| `daily-notes.json`, `templates.json`, `bookmarks.json` | Yes | Daily notes land in `WMP/Daily`; templates in `WMP/Templates` |
| `plugins/*/main.js`, `manifest.json`, `styles.css` | Yes | Same plugin set as the reference vault |
| `plugins/calendar/data.json`, `plugins/obsidian-pandoc/data.json`, `plugins/vault-to-blog/data.json` | Yes | Non-sensitive settings |
| `plugins/remotely-save/data.json`, `plugins/copilot/data.json` | **No** | These caches hold remote endpoints and API keys |
| `workspace.json`, `workspace-mobile.json`, `cache/`, `.trash/` | **No** | Machine-specific state |

## Installed community plugins

| Plugin | Version | Purpose |
|---|---|---|
| Remotely Save | 0.5.25 | Optional encrypted sync; **credentials are never committed** |
| Calendar | 1.5.10 | Navigate daily session notes |
| Copilot | 3.1.4 | Note assistant plugin; API keys stay in local `data.json` |
| Pandoc Plugin | 0.4.1 | Export notes to document formats |
| Linked Note Exporter | 0.2.2 | Export a note together with its linked notes |
| Mehrmaid | 0.0.2 | Mermaid diagrams with nested subgraphs |
| Vault to blog | 0.0.6 | Drafts posts for `chicagoist.github.io`; **shipped deactivated** |
| Importer | 1.8.3 | Import notes from other tools |

Core plugins enabled: file explorer, search, switcher, graph, backlinks, canvas, outgoing links, tags, properties, page preview, daily notes, templates, note composer, command palette, editor status, bookmarks, outline, word count, file recovery, sync, bases.

## First run on a new machine

1. Open `vault/` as a vault; accept the community plugins already present.
2. Configure Remotely Save (or your sync of choice) locally. Its `data.json` is git-ignored.
3. Enable the Copilot plugin and add your own API key locally if you want to use it.
4. Run **Templates: Insert template** inside a new daily note, or use the Daily notes entry that maps to `WMP/Daily/YYYY-MM-DD`.

## Publishing rules

The vault is **project memory, not publication material**. It contains engineering decisions, build evidence and open questions. `vault-to-blog` is committed with `isActivated: false`; nothing is published from this repository automatically, and publishing requires explicit authorization.

Do not add customer names, vehicle registration numbers, workshop procedures, credentials, API keys or personal data to any note.
