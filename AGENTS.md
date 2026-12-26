# Prezzi Carburante agent guide

This public repository contains a native Android fuel price comparison app for Italy. Follow this guide from all agent entry points. Preserve tool-specific restrictions in [.claude/settings.json](.claude/settings.json).

## Before editing

Read [Current work and next steps](docs/NOTES.md#current-work-and-next-steps) first. Check which actions still require owner approval.

1. Explain the step to the owner in concise technical Italian. Read the relevant [behaviour](docs/SPEC.md), [implementation contracts](docs/DATA_SOURCES.md) and [maintenance constraints](docs/NOTES.md). Verify details against code and configuration. Never invent endpoints, data or outcomes.
2. Check branch, working tree and unrelated changes. Start from updated stable `main` on a dedicated `feature/`, `fix/` or `refactor/` branch. Preserve unrelated work.
3. Work in small, independently testable steps. Stop and ask one focused question for material ambiguity, conflicting evidence, new risks or decisions. Wait for approval before starting another phase, changing decisions, package structure, architecture, artwork, permissions, security or signing configuration, or adding dependencies.
4. Ask for explicit confirmation before any deletion. Leave file deletion and local builds to the owner. Give the owner exact commands and await results. Ask before destructive Git operations or credential access. Never access the signing key or Secrets, force-push, rewrite main history or publish a release. The owner handles pushes and merges.
5. Follow the [approved release workflow](docs/NOTES.md#signing-and-publication-requirements). Build on one VM and sign and publish on a second VM. Only the owner may push a new release tag, rerun jobs and grant the single manual approval for signing and publication in `release`. Never approve a deployment or treat local APK approval as workflow approval. Record the tag, commit, workflow run and public APK SHA-256 in the release document. Keep unsigned, locally signed and published checksums separate. Distinguish owner-reported updates from checks on the downloaded APK. See the [1.1.1 record](docs/RELEASE-1.1.1.md).

## Repository layout

| Location | Responsibility |
| --- | --- |
| [app](app/build.gradle.kts) | Only module. Follow the [approved application IDs and versioning](docs/NOTES.md#application-ids-and-versioning). Keep the Kotlin namespace stable when changing the debug ID. Check SDK levels, optimization, variants and verification tasks here. |
| [Main sources](app/src/main/java/com/dado/prezzicarburante/) | MainActivity wires dependencies and permissions. AppNavigation controls navigation. Feature screens and ViewModels consume data from repositories and search services. |
| [Online map](app/src/main/java/com/dado/prezzicarburante/feature/map/) | Both variants require consent before map initialization. Obtain [release approval](docs/NOTES.md#release-gates) before distribution. |
| [Resources](app/src/main/res/) and [assets](app/src/main/assets/) | Italian UI, icons, offline data and notices. Preserve the approved [artwork](docs/assets/prezzi-carburante.svg). |
| [Schemas](app/schemas/), [test](app/src/test/), [androidTest](app/src/androidTest/) | Room migrations, offline fixtures, map checks and device suites. |
| [Tools](tools/) and [Gradle](gradle/) | Offline generators, asset and device checks, dependency versions and verification metadata. |

## Development rules

- Write code, identifiers, comments, documentation and Conventional Commits in English. Put all UI strings in Android resources. Keep Italian as the default.
- Keep Kotlin, Compose Material 3, MVVM, StateFlow, unidirectional state updates, coroutines, manual constructor injection and the existing ViewModel factory. Keep business logic and error handling out of composables. Propose packages before implementation. Justify separate modules or platform changes first.
- Keep changes focused and builds reproducible. Avoid incidental refactoring, dependency upgrades and package renames. For a new feature, trace the existing data path, define success, failure and cancellation, then add UI and checks for the affected variants. Preserve [search and storage invariants](docs/DATA_SOURCES.md#persistence) and [map controls](docs/DATA_SOURCES.md#map-transport).
- Use maintained, stable, GPL-compatible dependencies and official Android APIs. Exclude proprietary SDKs, Google Play Services, Firebase, ads and tracking. Keep WorkManager out of the first release. Review necessity, licence, advisories, attribution and verification metadata before requesting approval.
- Minimize data collection. No accounts, analytics, proprietary backend, background location, storage or transmission of device coordinates. Require HTTPS, normal TLS validation, bounded responses and explicit handling of malformed or partial results.
- Anonymize all outputs, examples and fixtures. Use public reference points. Omit private locations and distances, personal addresses, local paths, device identifiers, distinctive configurations and raw logs. Never collect screenshots or device logs. Keep credentials, signing files, local mockups and external map experiments out of Git.

## Roadmap maintenance

- Consult [ROADMAP.md](ROADMAP.md) before planning work. Update affected entries when the owner adds an idea, reports a bug or changes a decision. A roadmap entry alone does not authorize implementation.
- Keep each item in one category. Use F for features, E for enhancements, B for bugs, M for maintenance and security, and D for documentation and distribution. Append a hyphen and the next unused three-digit number across all categories. Keep IDs stable when sorting by complexity and never reuse retired IDs.
- Follow the roadmap's status and priority definitions. Start new ideas as Proposed with priority TBD unless the owner specifies otherwise. Record dependencies by ID and keep open decisions for active work in [NOTES.md](docs/NOTES.md#current-work-and-next-steps).
- Once a change is verified, summarize it with its ID in [CHANGELOG.md](CHANGELOG.md) and retire its roadmap entry with owner approval. Preserve the ID in the changelog.

## Verification and handoff

- After every step, update [Current work and next steps](docs/NOTES.md#current-work-and-next-steps) in place. Keep only the current state, next agreed actions, open decisions and approval requirements. Replace superseded information and remove completed tasks. Never append a progress log.
- Give the owner the [build and test commands](docs/NOTES.md#verification) for application changes. Include lint, relevant standalone checks and [device tests](docs/NOTES.md#device-checks). For application ID or version changes, include the [variant checks](docs/NOTES.md#variant-checks) before device testing. Keep dependency verification strict. For documentation, check links, paths, commands and the diff.
- Update the relevant guide when behaviour, technical constraints or pending decisions change. Keep one current instruction per topic. Check the staged diff for scope, sensitive data and accidental assets.
- Verify both Git author and committer use the public project alias and its GitHub noreply address without printing identity values. Stop on mismatch. Commit each focused change locally on the dedicated branch without separate commit approval.
- Report changed files, checks run, warnings, skipped checks and next step. Distinguish your verification from owner-reported builds and device results. Identify the tested variant and flag any unconfirmed match to the [signed release candidate](docs/NOTES.md#signed-candidate-checks). Never claim unverified behaviour. Wait for “avanti” before the next step.
