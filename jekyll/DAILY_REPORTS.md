# Daily Engineering Reports for chicagoist.github.io

## Purpose

Create a daily editorial-style engineering diary about the actual WMP work. The writing can be vivid and literary, but all technical claims must remain verifiable.

Target site: https://chicagoist.github.io/

## File location and naming

Create the page in the actual Jekyll site's repository:

`_posts/YYYY-MM-DD-wmp-<short-topic>.md`

If the site repository is not available locally, create the Markdown file in a clearly labeled staging folder. Do not pretend it has been added to the site repository.

## Front matter template

```yaml
---
layout: post
title: "WMP: <clear editorial title>"
date: YYYY-MM-DD HH:MM:SS +0100
categories: [wmp, engineering]
tags: [android, kotlin, architecture]
excerpt: "A concise, factual summary of the day's engineering work."
---
```

Use the correct timezone offset for the actual date. Escape YAML strings correctly. Avoid unsupported front matter fields unless the site configuration confirms them.

## Language and voice

- German only, level B2 or lower: short sentences, common words.
- Keep the typical mistakes of a B2 learner. The owner writes these texts himself, so the language stays his.
- First person: the owner's goals, experience, technology choices and reasons.
- Technical terms, commands, versions, file names and links stay exact.

## Structure: README standard

Every article uses the shape of [`README.md`](https://github.com/chicagoist/wmp-reifen-workshop-pilot/blob/main/README.md):

1. `# Title` and a short summary in bold.
2. A status table (phase, goal, result, what is not included).
3. `## Ziel` — what the owner wanted.
4. `## Ausgangslage` — the real starting point.
5. `## Was ich gebaut habe` — the concrete change.
6. `## Technologien` — a table of what is used.
7. `## Warum diese Entscheidungen` — the reasons and the trade-offs.
8. `## Prüfungen` — a table of commands and real results.
9. `## Was nicht geprüft ist` — the limits.
10. `## Nächster Schritt`.

Never invent events or results.

## One closing article per phase

- Each phase gets one article that closes it. The title names the phase, and the body has a `## Phase-Abschluss` table with the result and the limits.
- Phase 0: `2026-12-11-wmp-phase-0-build-baseline.md`.
- Phase 1: `2026-12-12-wmp-phase-1-gate.md`.
- Do not close a phase before the owner accepts it.

Every post links the project repository once and, wherever the text names a concrete artifact — build file, workflow, manifest, resource, domain or data source, schema, test directory — links that file directly, so a reader can go from the sentence to the exact source.

## Accuracy and privacy

- Never fabricate implementation, tests, commits, performance results, or deployment.
- Separate implemented work from plans.
- Mention failures and blockers.
- Include real commit hash only after verifying it.
- Do not include private company processes, customer identities, vehicle registration numbers, secrets, credentials, local absolute paths, private Obsidian URLs, or internal screenshots without permission.
- Do not name real companies, workshop operators, suppliers or their internal processes, and never claim an integration or endorsement.
- Do not expose personal data.
- Do not automatically publish or push the blog unless explicitly authorized.

## Validation

Before marking the report complete:
- check front matter syntax;
- verify filename and date;
- inspect Markdown rendering conventions;
- run the site's available Jekyll build if the site repository is available;
- record validation outcome in Obsidian.

A report page being created locally does not mean it is published.
