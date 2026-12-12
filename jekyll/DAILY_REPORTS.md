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

## Editorial structure

A good report may include:
1. Opening scene / engineering question.
2. What the project needed today.
3. What was actually changed.
4. Technical decisions and trade-offs.
5. Verification: exact build/tests and honest outcomes.
6. What remains unresolved.
7. The next step.

Use narrative language and restrained metaphor, but never invent events or results.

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
