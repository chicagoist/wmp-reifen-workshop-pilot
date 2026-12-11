# Security Policy

## Supported versions

This repository is a pilot demonstrator. Only the current `main` branch and the latest published demonstration build receive security fixes.

| Version | Supported |
|---|---|
| `main` (unreleased pilot) | Yes |
| Tagged `v0.1.x` demonstration builds | Latest tag only |
| Older tags | No |

## Reporting a vulnerability

Do **not** open a public issue for a security problem.

Contact the maintainer [@chicagoist](https://github.com/chicagoist) privately on GitHub. If private vulnerability reporting is enabled for this repository, the "Security" tab → "Report a vulnerability" form is preferred.

Please include:

- affected version, tag or commit;
- a description of the issue and its impact;
- steps to reproduce, ideally with a minimal proof of concept;
- any suggested remediation.

You can expect an initial acknowledgement and a decision on scope. Please allow reasonable time for a fix before public disclosure.

## Scope

WMP is an offline-first Android application. Relevant areas include, but are not limited to:

- local data handling and private app storage for photos and inventory records;
- Room schema migrations, especially anything that could lose or corrupt inventory data;
- exported files, imports and backups;
- permission handling and any future integration surface;
- build and release pipeline integrity (workflows, artifacts, signing configuration).

## Known limitations of the pilot

- No backend, no cloud service and no remote API exist, so there is no server-side attack surface yet.
- There is no authentication or multi-user authorization layer; the app is single-device and local.
- Release builds are **not signed with a production key**. Demonstration artifacts are debug-signed and must not be distributed as production software.
- The app is not installed on real workshop devices, and no security review or penetration test has been performed.

## Handling of secrets and personal data

- No credentials, keystores or customer data are stored in this repository.
- `local.properties`, the project-local Android SDK and signing material are git-ignored; CI fails if they become tracked.
- Never include customer names, vehicle registration numbers, workshop procedures or personal data in an issue, pull request, log or screenshot.
