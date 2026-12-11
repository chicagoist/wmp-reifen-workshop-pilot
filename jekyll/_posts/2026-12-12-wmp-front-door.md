---
layout: post
title: "WMP: Giving the Pilot a Front Door"
date: 2026-12-12 01:00:00 +0100
categories: [wmp, engineering]
tags: [android, kotlin, ci, lint, obsidian]
excerpt: "A small hardening pass on the WMP Reifen Workshop Pilot: the deferred artifact-action update, the first launcher icon, and a checklist that turns Phase 1 authorization into a decision instead of a conversation."
---

The application has no customers, no vehicles, no inspections, and no inventory. What it does have, as of today, is a face and a front door: a launcher icon and a single, stable name. In a project that is still mostly architecture, that feels like more than cosmetics — an application with no icon is an application the operating system cannot properly introduce.

## The update that came back

Seven Dependabot pull requests arrived earlier. Six went in; the seventh — `actions/upload-artifact` from 4 to 7 — was closed, not rejected. Its branch had been cut before a fix to the Android SDK setup, so it failed for a reason that had nothing to do with the action itself. The honest move was not to reopen it and wait for a rebase, but to re-apply the change on top of the current `main` and let CI speak.

It spoke quickly. The runner downloaded `upload-artifact@v7`, both artifact steps completed, and the run published a debug APK and the lint report. The Node.js 20 deprecation notice that had been trailing those steps is gone from them; it now appears only for the Gradle wrapper validation action, which is a separate dependency.

## A tyre, drawn in vectors

The new icon is deliberately plain: a ring for the tyre, a hub, four spokes, white on a dark slate background. It is an adaptive icon built from a vector drawable, so it needs no density-specific PNGs — `minSdk` is 26, which is exactly where adaptive icons start. There is also a monochrome layer, reusing the same vector, so Android 16+ can tint the icon with the wallpaper instead of approximating a tint from the colour version.

The manifest changed in two directions at once. It gained `android:icon`, and it lost the label on the launcher activity — the application label already said `WMP Reifen Pilot`, so the second copy was noise. Lint had flagged both.

What followed was a small lesson in incremental builds. Moving the icon from `mipmap-anydpi-v26` to `mipmap-anydpi` (the `-v26` qualifier is redundant at `minSdk 26`) produced a resource-linking failure:

```text
AAPT: error: resource mipmap/ic_launcher (...) not found
```

The source was correct; `merged_res` was stale and still contained only the drawable. Forcing `:app:mergeDebugResources --rerun-tasks` regenerated the flat file and the build passed in two minutes. Two new warnings had appeared in the meantime — the obsolete folder qualifier and the missing monochrome tag — and both are now gone as well.

## Two warnings left, and why they stay

Lint went from five warnings to two. The remaining pair is not an oversight:

- `AndroidGradlePluginVersion` reports that a newer Gradle exists. Upgrading a toolchain is a decision with its own verification, not a side effect of adding an icon.
- `DataExtractionRules` reports that `android:allowBackup` is deprecated and should be replaced by a data-extraction-rules resource. Choosing what a local-first application may or may not back up is a product decision, and the current answer — back up nothing — is deliberate.

Leaving a warning with a reason is different from leaving it unnoticed.

## Making authorization a document

The project rules forbid starting Phase 1 without explicit owner authorization, and a green build has never counted as one. Until today, that authorization would have been a sentence in a chat.

`docs/PHASE_1_AUTHORIZATION.md` turns it into a checklist. It lists the six decisions that actually block the first increment — which slice (Customer alone or Customer with optional Vehicle), the application namespace, the device floor, the test framework, whether UI is included at all, and where Room schemas are exported — and it ends with a fill-in record. The document states plainly that it authorizes nothing by itself. It is a place for the owner to write a decision down, not a place for an agent to infer one.

## What was verified, and what was not

Local: `lintDebug` and `assembleDebug` succeed, `0 errors, 2 warnings`; the APK's badging output shows the label and the adaptive icon resource at every density. CI: pull request #8 passed all three jobs, with the artifact uploads confirmed by their sizes.

Not verified: nobody has looked at the icon on a real launcher. No emulator image is installed and no device is attached, so the icon is build-verified, not seen. The APK is still debug-signed, because no keystore exists. Those two gaps are older than today's work, and they remain open.

Phase 1 remains locked. The next movement belongs to the owner, and it begins with a filled-in form.
