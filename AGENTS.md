# Prezzi Carburante — Agent Guidelines

A free and open-source Android app (GPL-3.0-or-later) for browsing fuel prices in Italy and finding the cheapest fuel stations nearby or in a specific municipality. No ads, no accounts, no proprietary backend, no analytics. Data stays on the device whenever possible. The repository is public.

Related documents (update them at the end of each task if they change):

- [Features and Interface](docs/SPEC.md)
- [Data Sources, Persistence, and Mapping](docs/DATA_SOURCES.md)
- [Current handoff and deferred decisions](docs/NOTES.md#current-handoff)

## Project status and handoff

The owner closed the [external offline basemap trials](docs/MAP_TRIALS.md) after 2D.6. Skip 2D.7. The first-release target is the existing online MapLibre and OpenFreeMap experience. The [phase 3A review](docs/DATA_SOURCES.md#native-security-review) at `7d8d5c4` found that Android 13.8.1 retains the same native revisions as 13.8.0. Keep the map debug-only and consent-gated. Phase 3B.1a adds eight [offline licence assets](docs/DATA_SOURCES.md#offline-map-library-notices) in debug. The [debug licence index](docs/SPEC.md#map) now opens one of twelve documents at a time (option A, 3B.1b). At `6aebc55` the owner reported passing builds, tests and correct phone behaviour. Phase 3B.1c verified all 14 debug map assets and confirmed zero debug lint errors and eight known warnings. Phase 3B.2a adds the [OpenFreeMap policy link](docs/SPEC.md#map) before acceptance and retention details in Settings. Preserve `openfreemap_notice_v1`. At `8ac4a7d` the owner reported passing builds, tests and correct phone behaviour. Phase 3B.2b confirmed the same lint results and matching assets. At `028c076` the owner reported a passing build and tests and confirmed the centred privacy link in both views. The [follow-up checks](docs/NOTES.md#current-handoff) confirmed unchanged lint results and matching debug assets. The owner approved option A for network interruptions. Phase 3B.3a adds a [foreground network warning](docs/DATA_SOURCES.md#debug-map-connectivity) to the debug map. At `36ee33b` the owner reported a successful build, passing tests and correct phone behaviour. Debug lint and asset results were unchanged. At `dbc72c2` the owner reported a passing build, tests and correct phone behaviour for the red network warnings and removal of the municipal exclusion count from the live map summary. The [follow-up checks](docs/NOTES.md#current-handoff) confirmed unchanged lint results and matching assets. Phase 3B.3b adds [tile failure and recovery detection](docs/DATA_SOURCES.md#debug-map-tile-recovery) in debug. At `6b34ff4` the owner reported passing builds and tests but had to pan to recover missing tiles. The [3B.3b.1a connectivity change](docs/DATA_SOURCES.md#debug-map-connectivity) defers native reconnection until Android validates the replacement network. Keep the override scoped to the active debug session. In 3B.3b.1b at `045ccf0`, the owner reported a passing build and tests and confirmed automatic map recovery without panning. Debug lint showed zero errors and eight known warnings. All 14 source and APK map assets matched. The owner confirmed that the red warning no longer flickers. Phase 3B.3b.1c closed without code changes. Phase 3B.3c.1 adds [manual reload](docs/DATA_SOURCES.md#manual-debug-map-reload) to the incomplete map warning. Preserve the active search, camera, selected station and original recentring target. At `252d354` the owner reported a passing build and tests and confirmed automatic and manual recovery on the phone. Debug lint showed zero errors and eight known warnings. All 14 source and APK map assets matched. Phase 3B.3c closed without further code changes. Phase 3B.3d closed after repeated ADB interruptions and successful manual checks reported by the owner. Phase 3B.4a records option C. [Phase 3B.4b](docs/DATA_SOURCES.md#debug-map-dependency) pins MapLibre Android OpenGL 13.8.1 in debug only. Published dependency declarations and reviewed native risks are unchanged. In [3B.4c](docs/DATA_SOURCES.md#debug-map-dependency) at `2c48d60`, the owner reported passing builds and tests and a successful redraw after backgrounding. At that revision a full stop reset zoom and open details. Debug lint showed zero errors and eight known warnings. [Phase 3B.4c.1a](docs/DATA_SOURCES.md#station-camera) retains the camera in RAM for the current map visit while still closing the native session on stop. Keep the original recentring target and zoom independent. [Phase 3B.4c.1b](docs/DATA_SOURCES.md#map-station-card) retains the selected station, card and open detail in RAM for the same visit. Never repeat a MIMIT request automatically. In 3B.4c.1c at `d7ae712`, the owner reported a passing build and tests and confirmed correct phone behaviour after backgrounding. Debug lint showed zero errors and eight known warnings. All 14 map assets matched in source and APK. Phase 3B.4c.1d closed background restoration without further code changes. [Phase 3B.4d](docs/DATA_SOURCES.md#debug-map-dependency) closed 3B after confirming that the release runtime excludes MapLibre and OkHttp. The owner merged [PR #18](https://github.com/PicciHud/prezzicarburante/pull/18) into `main` at `b26a821`. All 29 commits are present and the tree matches `ba98ebf`. The local source branch was removed. Wait for approval before starting 3C with a read-only review on `feature/map-release` from updated `main`. See the [handoff](docs/NOTES.md#current-handoff). No offline trial assets, dependencies, device logs or signing material belong in Git.

The [phase 1E RAM review](docs/NOTES.md#current-handoff) covered the optimized release on one device. Repeated nearby searches and station detail cycles showed no sustained memory growth in the sampled intervals. Keep the results aggregate and anonymous. No further device checks are requested for this review.

The owner merged [PR #14](https://github.com/PicciHud/prezzicarburante/pull/14) at `9d56d67`. Its tree matches `68fb924`. Removal of `refactor/release-optimization` was verified locally and on GitHub. At `3ec1229` the unsigned release APK measured 23,755,918 bytes. The owner reported passing builds, tests and phone checks for debug and a locally signed copy of the optimized release. At `8bcd70b`, direct regeneration from the pinned ISTAT archive reproduced the [PCB2 asset](docs/DATA_SOURCES.md#packaged-offline-selector) byte for byte. Keep the online map debug-only and consent-gated. The later external basemap study is recorded above.

At `6707f1c` the owner reported a passing release build with the project's 2 GiB Gradle heap and no override. The owner confirmed [release-only R8 optimization](docs/NOTES.md#current-handoff) after the optimized build, tests and phone checks at `e6ef6ee`.

The [debug map](docs/DATA_SOURCES.md#map-station-selection) reuses tap targets for visible price labels. Preserve marker order on shared edges and List selection before the first frame. At `e000788` the owner reported a passing build, tests and correct phone behaviour.

The [municipal boundary reader](docs/DATA_SOURCES.md#kotlin-municipal-boundary-reader) avoids copying inflated blocks, single-block arcs and single-arc rings. Keep the index check on every asset load. At `9bafb60` the owner reported a passing build, tests and correct phone behaviour.

The [offline catalogue](docs/DATA_SOURCES.md#packaged-offline-municipality-catalogue) uses binary search for Italian names and checks alternate names in catalogue order. Preserve exact matches first and at most ten distinct suggestions. At `9633f35` the owner reported a passing build, tests and correct phone behaviour.

Both searches compute the lowest known price while selecting matching offers. Preserve offer order, stable price ties and unpriced stations last. At `4eb39d2` the owner reported a passing build, tests and correct phone behaviour.

The [PCB2 province reader](docs/DATA_SOURCES.md#packaged-offline-selector) streams the index through an 8 KiB buffer and copies exact reversed runs from completed rings. Recheck counts, bounds and digests on asset updates. Keep the municipal format unchanged.

The [nearby station filter](docs/DATA_SOURCES.md#offline-nearby-station-filter) applies the radius after each decoded area response. Keep the final merge and price sort across all successful areas. At `b1c89a1` the owner reported passing builds and tests with both KSP configurations and correct phone behaviour.

The owner removed the unused `ic_settings_theme.xml` at `6f7a630` and reported a passing build, tests and correct phone behaviour. The [current handoff](docs/NOTES.md#current-handoff) records the cleanup scope and eight remaining debug lint warnings.

The owner merged [PR #11](https://github.com/PicciHud/prezzicarburante/pull/11) at `1a073be`. The tree matches `3dd6b56`. After a total nearby search failure, show “Cerca entro … km” below the warning. Keep retries explicit and preserve the last complete search on failure. At `3dd6b56` the owner reported a passing build, tests and correct phone behaviour.

For [single-town searches](docs/DATA_SOURCES.md#search-by-citytown), keep the first record for each station ID and every distinct offer, including different prices for the same fuel and service. Keep the existing predecessor and nearby rules. At `052a96c` the owner reported a passing build, tests and correct phone behaviour. The owner reported the same for optimized aggregation at `13181d3`.

Station directions now ignore an exact zero pair and fall back to the same station’s search coordinates. Keep the action hidden without a usable destination. At `3091de3` the owner reported a passing build, tests and correct phone behaviour.

The owner merged [PR #9](https://github.com/PicciHud/prezzicarburante/pull/9) at `746c3bb`. The project’s `.claude/settings.json` lists `rm` and `git push` in Claude’s Bash deny rules. The [current handoff](docs/NOTES.md#current-handoff) records the merge and branch checks for PRs #8 and #9.

The owner merged [PR #8](https://github.com/PicciHud/prezzicarburante/pull/8) at `0495b18`. Settings now identifies the nearby radius explicitly and explains both uses of ISTAT boundaries. At `f148b39` the owner reported successful checks and confirmed the updated [Settings](docs/SPEC.md#settings) wording on the phone.

The owner merged [PR #7](https://github.com/PicciHud/prezzicarburante/pull/7) at `450de44`. The tree matches `cf43a87`. Both documentation branches were verified absent locally and on GitHub.

The owner merged [PR #6](https://github.com/PicciHud/prezzicarburante/pull/6) at `c8e1549`. The tree matches `00efddc`. Removal of the documentation branch was verified locally and on GitHub. The [current handoff](docs/NOTES.md#current-handoff) records selective recovery of `c398289`, including map checks and historical scan results.

The owner merged [PR #5](https://github.com/PicciHud/prezzicarburante/pull/5) at `4ef027c`. Local and GitHub `main` matched the reviewed tree at `1f10027`. All 23 commits are in `main`. The owner removed `feature/visual-refinements` locally and on GitHub. Both removals were verified. See the [current handoff](docs/NOTES.md#current-handoff) for verification scope and remaining checks.

### Visual refinements

The owner kept the white adaptive launcher background at `e99a830`. At `936891a` the owner reported success with `-Pksp.incremental=false` and on the phone for the search icons. At `1bd2a8a` the owner reported success with standard KSP settings and confirmed list logos on the phone. At `9e07980` the owner confirmed the shared detail on the phone and reported successful checks. The debug map card and chooser now reuse the [offline station logos](docs/DATA_SOURCES.md#station-brand-logos) at 40 and 32 dp. The owner reported successful checks and phone behaviour at `28a307a`. Only the selected debug marker now uses a 24 dp logo where available. Keep other markers compact. At `fd98789` the owner reported successful checks and phone behaviour. Eni, Giap, Vega and Costantin now share the same mapping across all views. Keep Eni on anthracite for “Eni”, “Agip Eni” and “AgipEni”. The owner confirmed the unspaced alias on the phone at `cf1d79a`.

At `5f27a70` the owner reported successful checks and phone behaviour for north-up recentring. Details opened from the debug map now use the marker scale for individual search price chips (option A). Keep list details and additional MIMIT offers unchanged. At `3cfecb8` the owner reported successful checks and phone behaviour for the price chips.

Settings now exposes all eight [logo credits](docs/DATA_SOURCES.md#station-brand-logos) offline in both builds. Keep the Costantin source caveat and share-alike link. The owner reported successful checks and phone behaviour at `27cb406`. At `dff9b7b` the owner reported successful checks and phone behaviour for the Wikimedia Commons buttons. At `133fb80` the owner reported successful checks and phone behaviour for the centred map attribution links.

Debug Settings now includes the approved compact visual guide (option A). Keep its examples local and non-interactive. At `8a11cec` the owner reported successful checks and phone behaviour. The new “Mappa” illustration between “Dettagli” and “Indicazioni” represents the internal map action from List details. At `b871ed3` the owner reported successful checks and phone behaviour for this addition.

The debug licence dialog preserves formatting for the four original notices and opens HTTPS links only on explicit taps. Keep the original assets intact. Source checksum verification passed. At `e95039c` the owner reported successful checks and phone behaviour. The owner approved Settings variant C.

The compact Settings header and “Aspetto” now use the active surface, direct theme choices and a separate device colour switch. The owner reported successful checks and phone behaviour at `f49591b`. At `19e3561` the owner confirmed that diesel retained self-service and LPG retained attended service after restart. The owner reported successful checks and phone behaviour at `ea517d7` for Information. Both search forms now use spare height below the header for easier reach (adaptive C). At `00f7b3c` the owner confirmed that expanded station details no longer flicker from Map or List. At `1f10027` the owner reported successful checks and phone behaviour for recentring. Keep the original List entry station as the target throughout the map visit, even after the selection changes.

The owner reported success at `15522bb` for the adaptive and monochrome launcher icon. The [TV banner](docs/NOTES.md#current-handoff) uses a rounded-square logo. Keep TV support separate. The launcher mask remains system-controlled. The owner reported no separate TV test.

### Previous redesign review

The owner reported a passing build, tests and correct phone behaviour at `dce29f0`, the last application change on `codex/ui-redesign`. The [R3 review and handoff](docs/NOTES.md#current-handoff) cover the redesign against `main` at `e4d5491`. The owner merged PR #4 at `f19414b`. Its tree matches the reviewed tip at `d3181a0`.

Keep the approved logo unchanged and local mockups outside Git. Preserve independent [theme and device colours](docs/SPEC.md#settings), explicit searches, “Modifica”, all matching offers and the shared [station detail](docs/SPEC.md#station-detail). Opening details from the [debug map](docs/SPEC.md#map) keeps the selected station and zoom. Keep the borderless tonal close button and price scale. Exclude covered dot centres from taps and update margins on live resize. Map requests still require consent.

The owner merged `feature/android-bootstrap` at `7ce4e44` and `feature/map` at `0489556` into `main`. Both feature branches were removed locally and on GitHub. The merged tree matches the tested `9b856bf` tree. MapLibre remains debug-only.

At `582fa07` the owner reported a passing build, tests and correct phone behaviour for the [shared station cards](docs/SPEC.md#list-home-screen). Preserve every matching offer. The approved logos and generic pump now replace the original initials. The owner approved the icon artwork. Both search forms now use it above equal-width controls. At `145170b` the owner reported a passing build, tests and correct phone behaviour. Keep the bottom navigation destinations and their order. At `c571d4e` the owner reported a passing build, tests and correct phone behaviour for “Ultima ricerca”. At `32b404f` the owner reported a passing build, tests and correct phone behaviour for the [Settings](docs/SPEC.md#settings) header, cards and preferences. At `0ba297b` the owner reported a passing build, tests and correct phone behaviour for the compact information rows. At `2e9506c` the owner reported a passing build, tests and correct phone behaviour for the [debug map information](docs/SPEC.md#map). Keep licenses available offline and consent errors and revocation accessible with the details collapsed. Keep both searches explicit, with the radius only in “Vicino a me”. The owner requested the search disclosure in [Settings](docs/SPEC.md#settings) instead of the forms. Keep the separate detail and map notices.

The owner merged `codex/station-cards` into `main` at `e4d5491` (PR #3). The merged tree matches `00d76ad`. The owner removed the merged branches and confirmed a clean working tree. See the [current handoff](docs/NOTES.md#current-handoff) for the review and verification scope.

At `ae553df` the owner confirmed the build, Settings and Room suites, phone behaviour and persistence of the map notice choice.

At `16a0d24` the owner reported a passing build, both device suites and correct phone behaviour for the [separate search controls](docs/SPEC.md#separation-of-search-modes). At `b0dc46e` the owner reported passing tests for the full map fit and removal of temporary controls. Keep the invisible municipal centre and blue nearby reference. At `fe9a5f6` the owner confirmed the build, both device suites and correct [price colours](docs/DATA_SOURCES.md#local-station-prices) and amounts on the phone. Preserve ties and the non-colour cue.

At `e5183d9` the owner reported success for [map selection](docs/DATA_SOURCES.md#map-station-selection). At `0b3af53` the owner confirmed the build, both device suites, the [debug station card](docs/DATA_SOURCES.md#map-station-card) and directions. Keep taps local and share only station coordinates on explicit “Indicazioni”. The owner approved [editable attended service for LPG](docs/DATA_SOURCES.md#lpg-and-methane-service-modes). Store the owner-approved [LPG mode](docs/DATA_SOURCES.md#settings-storage) independently of the general service preference, defaulting to “Servito”. Keep one-off search overrides separate from saved preferences. The [bottom sheet](docs/SPEC.md#map) uses the marker price scale, pairs each offer with its mode and leaves the [compact map credits](docs/DATA_SOURCES.md#map-attribution) visible. Keep full links in the debug information section. At `f10126a` the owner reported a passing build, both suites and working groups, group list, credits and LPG preferences. The owner then chose [individual price dots with a chooser for ambiguous taps](docs/DATA_SOURCES.md#map-station-clusters). Keep all dots, the search-wide price scale and the blue reference. A price opens one card. A tap reaching multiple exposed dots opens a price-ordered sheet. At `0a6ad48` the owner confirmed the build, Settings and Room suites, coloured dots and chooser on the phone.

At `3a018f2` the owner reported success after the search reset in `5294492` and the map exit fix. See the [handoff](docs/NOTES.md#current-handoff) for the verification scope.

At `9cf2293` the owner reported a passing build, tests and phone behaviour for the [Map to List handoff](docs/DATA_SOURCES.md#map-to-list-selection). At `ff56706` the owner reported the same for [“Mostra sulla mappa”](docs/DATA_SOURCES.md#list-to-map-selection). After consent, centre the requested search marker above the measured sheet. Ordinary tab entry starts unselected, centred on the municipality or nearby search origin when available, with all eligible stations in view. The lower-right target restores north up and the initial zoom at the List entry station, or the municipal fit or in-memory nearby search origin on direct tab entry. Marker taps must never replace this reference. Keep the offline style notices in Settings. At `003c273` the owner reported a passing build, tests and correct behaviour on the phone.

Keep [station details](docs/SPEC.md#station-detail) local on opening in both lists. Only “Carica dettaglio completo” and an explicit “Riprova” send the station ID to MIMIT. Keep the privacy notice next to the explicit request. Both lists show all local offers above the detail request. Keep the debug “Mappa” action separate from external “Indicazioni”. At `9b856bf` the owner reported a passing build, tests and correct behaviour on the phone for the shared layout. Keep the full response out of Room. At `6066986` the owner reported a passing build, tests and correct behaviour on the phone.

[Map notice revocation](docs/DATA_SOURCES.md#map-notice-preference) must remove any remembered choice even after a session granted following a read error. Keep the preview blocked if removal fails and allow retry. At `51c06b3` the owner reported a passing build, tests and correct behaviour on the phone.

Wait for confirmed settings before [restoring search history](docs/DATA_SOURCES.md#search-reset) or using Room after a failed municipality search. If the initial read fails, allow new searches with defaults. Keep a known pending reset locked across read failures and retries. At `87bad68` the owner reported a passing build, tests and correct behaviour on the phone. At `7b995c0` the owner reported zero lint errors and four warnings after the Italian plural fix.

On a successful retry without a pending reset, preserve manual municipality filters and all filters on an open nearby form. At `20e215b` the owner reported a passing build, tests and correct behaviour on the phone. See the [merge checks and deferred work](docs/NOTES.md#merge-checks-and-deferred-work).

During verification of `04dede8`, the owner confirmed both device suites passed in sequence after updating the main debug APK in place. See the [device checks](docs/NOTES.md#current-handoff) for the initial launch failure and remaining manual checks. Share only fixed summaries.

### Decisions to preserve

- Use the [offline catalogue](docs/DATA_SOURCES.md#packaged-offline-municipality-catalogue). For the five predecessor pairs, require both responses and merge by station ID. Apply the [municipal filter](docs/DATA_SOURCES.md#municipal-result-filter) to live and restored rows. Include exact boundary points. Keep outside counts internal. Show the missing or invalid coordinate count in List and on the unavailable map screen when positive. Omit it from the live map summary. Never broaden the request to recover omitted stations.
- Keep the radius exclusive to [nearby search](docs/DATA_SOURCES.md#nearby-area-requests), including one regional request for Sardinia per search. Partial results and warnings stay in memory. Keep the last complete search in Room v3, including genuine empty results. Preserve it on total geographic exclusion, cancellation or failure. Update the installed app in place for retention checks.
- [Settings](docs/SPEC.md#settings) use private no-backup DataStore. Apply the theme immediately. A saved change to fuel, either service mode or radius must [reset both forms and clear Room](docs/DATA_SOURCES.md#search-reset). Preserve the search on theme, palette or notice changes, unchanged values and failed preference writes. Resume interrupted resets before showing results. Handle read and write failures. Add no permissions, sensitive data or Tink module for settings. Keep manual navigation, constructor injection and the single instrumentation entry point (`-e suite settings` for DataStore, Room by default).
- Keep the map debug-only. Use the active list without a separate search or cache read. Leave MapLibre unloaded without usable results. Use a light bundled style in all themes and the [restricted HTTP client](docs/DATA_SOURCES.md#debug-map-http-client). Require [session or remembered acceptance](docs/DATA_SOURCES.md#map-notice-preference) before any provider request. Keep the nearby origin in memory only. Never reconstruct it on restore or start a location lookup on map entry.
- Keep `ACCESS_NETWORK_STATE` and exclude `ACCESS_WIFI_STATE` in debug. Preserve the [scoped directory lookup](docs/DATA_SOURCES.md#debug-map-privacy-controls) before SDK initialization. Reject legacy cache conflicts without removing files. Do not collect logs, screenshots or private locations.
- Keep Gradle 9.8.1 and AGP 9.5.3 with strict dependency verification. Defer the Compose BOM and compile SDK upgrades. The [icon artwork](docs/assets/prezzi-carburante.svg) is the source for both search headers and the adaptive and monochrome launcher layers. Review further artwork changes with the owner. See [lint decisions](docs/NOTES.md#owner-decisions-after-the-lint-review) and the [map overlay warning](docs/NOTES.md#debug-map-price-markers).

In [phase 3B.4a](docs/DATA_SOURCES.md#native-security-review) the owner accepted the reviewed residual FreeType risk for the planned public release under the existing mitigations (option C). Reassess new findings separately. Keep the map debug-only until the owner authorizes release integration in 3C. **Before any public distribution of a build containing MapLibre, repeat the [native security review](docs/DATA_SOURCES.md#native-security-review) and obtain explicit owner approval.** Bundled styles reduce exposure to remote fonts without fixing native vulnerabilities. Show the [first-use privacy notice](docs/SPEC.md#map) before any map request.

- At each handoff, update this summary when implementation status, verification or the next agreed step changes. Keep detailed source checks in `docs/DATA_SOURCES.md` and user-facing behaviour in `docs/SPEC.md`.

## Working Guidelines

- The user is the project owner. Explain every step in Italian, concisely and technically.
- Code, comments, identifiers, commit messages, and repository documentation must be in English. Italian is the default UI language. UI strings must always be stored in Android resources, never hardcoded.
- Analyse before making changes. Keep modifications small and focused. Do not perform unrequested refactoring.
- Never invent endpoints, fields, dates, prices, or behaviours: inspect the code and the sources.
- If a new decision or an unforeseen risk arises, stop and ask. A general request does not authorize additional operations.
- Ask for confirmation before: starting an unauthorized phase, changing existing decisions, adding significant dependencies, modifying Android permissions or security configurations, touching signing configuration, accessing credentials, performing destructive operations, or publishing releases.
- If technical checks (`docs/DATA_SOURCES.md`) produce results that conflict with existing decisions, stop and request approval before changing direction.
- Always distinguish between what you have verified (code, build, automated tests) and what can only be verified by the user on a device. Never claim that a feature is complete if it has not been verified.
- Work in small, independently testable steps. After each step report: files changed, verification result, next step. Wait for "avanti" before the next one.
- If a material requirement is ambiguous, ask ONE focused question.
- Do not run local builds or delete files yourself: give user the exact command and wait for the result. Distinguish device tests reported by user from checks you performed.
- Ask for explicit confirmation before file deletions and destructive Git operations (hard reset, force push). The project owner handles branch pushes and merges. The scheduled sync workflow has its own scoped push.
- Preserve unrelated work. No incidental refactors, dependency upgrades or package renames.
Keep builds reproducible from source and credentials out of the repo.

## Project Identity

- Name: Prezzi Carburante. applicationId: `com.dado.prezzicarburante`. minSdk: `35`.
- Versioning scheme: versionName `X.Y.Z`, tag `vX.Y.Z`, asset `PrezziCarburante-X.Y.Z.apk`, versionCode incrementally derived from the version (formula to be agreed upon). Do not change it after the first release: it is required by Obtainium and for app updates.

## Technology Stack

| Technology | Purpose |
| --- | --- |
| Kotlin | Primary language |
| Jetpack Compose + Material 3 | User interface |
| MVVM, StateFlow, UDF | Architecture |
| Room / SQLite | Structured data |
| Preferences DataStore 1.3.0 | Settings and search defaults verified on device by the owner |
| Ktor + Kotlin Serialization | HTTP and JSON |
| WorkManager | Excluded from the first version |
| MapLibre Native + OpenStreetMap | Debug-only OpenGL preview with AndroidView, bundled styles and restricted OpenFreeMap requests. The basemap stays light in every theme. |

Native Android app. No Flutter, React Native, or Rust without justification and approval. Use stable dependency versions, official Android APIs, and maintained libraries.

Architecture: a single module, organized by feature. UI separated from business logic, data access through repositories, ViewModels for state management, Coroutines and Flow, centralized error handling. The package structure must be proposed before implementation. Separate modules only when technically justified.

Use manual constructor injection with the existing ViewModel factory and manual Compose navigation in `AppNavigation.kt`. The debug trial uses `AndroidView` with the native `MapView`. Confirm any change of integration approach before implementation.

## Privacy and Security

- Always anonymize personal data in responses, reports, documentation, examples and test fixtures. Omit private locations and distances to them, personal email addresses, local paths, device identifiers, distinctive device configurations and raw logs. Summarize test outcomes and use public reference points for geographic checks.
- Before committing, verify that both Git author and committer use the public project account alias and its GitHub noreply address. Never print personal identity values. If the identity check fails, stop before committing and report the issue without exposing the values.

- Collect only the data that is necessary. No accounts, telemetry, or analytics.
- Request `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION` together only when the user submits “Cerca entro … km”. Respect the granted precision. With precise permission, use GPS, fused and network for a new fix measured since lookup start, with a 30-second deadline. With approximate permission, explain the tradeoff and accept fused or network fixes at most ten minutes old. If no eligible last known fix exists, wait up to six seconds for an eligible update. Stop listening on selection, cancellation or timeout. Never access location in the background. If permission is denied, municipality search must continue to work normally.
- Keep the user’s coordinates in memory only. Do not persist them in the last search. Never send them off the device. Perform radius filtering locally. If a user-requested feature makes data transmission essential, limit it to the strictly necessary data, document it, and make it transparent.
- Online maps reveal the displayed area to the provider, even without sending GPS coordinates. Document the provider and its privacy implications (`docs/DATA_SOURCES.md`). Never claim that no location information is communicated.
- HTTPS only: configure `network_security_config` to disable cleartext traffic. Never disable TLS verification.
- Validate all received data. Handle timeouts, malformed responses, and partial responses.
- Never include tokens, passwords, or credentials in code, logs, or documentation.

## License and Dependencies

- All code and dependencies must be compatible with GPL-3.0-or-later. No proprietary components, Google Play Services, Firebase, tracking SDKs, or advertising SDKs.
- Before adding a dependency, verify: is it really necessary? Is it maintained? What is its license? Are there known vulnerabilities? Document it and ask for approval. Prefer not to add dependencies.
- Use Gradle dependency verification (`gradle/verification-metadata.xml`): dependencies represent the main software supply-chain risk.
- Document dependencies and their licenses, as well as data attributions (IODL 2.0 for MIMIT, OpenStreetMap for mapping).

## Git

- `main` is the stable branch. Never work directly on `main`: start from an up-to-date `main` and create a dedicated branch (`feature/...`, `fix/...`, `refactor/...`).
- Keep commits small and consistent. Use Conventional Commits in English. Create a local commit on the dedicated branch for each focused change without asking for separate commit approval.
- Merging into `main` is the user's responsibility. Never force-push, rewrite `main` history, or delete branches without authorization.
- Protect `main` and release tags using repository rules (pull request required, force pushes disabled). A rule documented here is not a technical safeguard by itself.

## Build and Tests

Commands (from the project root):

```sh
./gradlew assembleDebug
./gradlew test
./gradlew lint
```

Before reporting a task as complete: build the project, run tests and lint, check relevant warnings, and report any checks that were not performed. If the environment does not have the Android SDK, provide the command to the user and wait for the result.

Tests to introduce progressively: unit tests, repository tests, MIMIT data parser tests (using real fixtures), update logic tests, and UI tests where appropriate. Device testing is performed by the user.

## Signing and Releases

The keystore is generated and stored exclusively by the user, with independent backups. The agent must never search for, read, copy, or modify it.

- Never store it in the repository, Git, shared folders, build artifacts, or debug APKs. Passwords must never appear in code or logs.
- The same key is required for every published version. Losing or replacing it prevents future updates.
- Environment Secrets for the `release` environment: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Base64 is not encryption: confidentiality depends on Secrets and Environment protection rules. Do not modify the signing configuration without approval.

Release workflow (`workflow_dispatch`, automated build and signing):

1. **`build`**: no Secrets and no Environment. Runs tests and Gradle, produces the unsigned APK, and uploads it as an artifact.
2. **`sign`** (`needs: build`, `release` Environment with maintainer approval): downloads only the artifact. **No checkout, no Gradle, no repository scripts.** Reconstructs the keystore in a temporary runner directory, signs with `apksigner`, verifies the signature, and checks that the certificate matches the expected one. Deletes the keystore even if an error occurs.
3. **`publish`** (`needs: sign`, no signing Secrets, `contents: write`): creates the GitHub Release with the signed APK, only if all checks have passed.

Requirements:

- Only one approval point, on the `sign` job. If you are the sole maintainer, disable "Prevent self-review" in the Environment; otherwise, you will not be able to approve your own workflow runs.
- Restrict the Git reference: configure the Environment to allow only deployment branches/tags, and add an explicit `github.ref` check in the workflow. `workflow_dispatch` alone does not provide protection.
- Never expose Secrets to workflows triggered by pull requests or forks. Never use `pull_request_target` with untrusted code.
- Apply minimum `permissions` at workflow and job level (`contents: read` by default).
- Pin third-party Actions to a verified full SHA, with a comment indicating the version.
- Never print credentials or keystore contents. Never upload the keystore as an artifact.
- A workflow must run only once per version: no duplicate releases and no overwriting existing releases.

The agent may implement and modify workflows, but must never access Secrets or initiate releases without authorization.

## Priorities

Speed is not the goal. The goal is a free, secure, reliable, and maintainable app. Every change must be understandable, verifiable, and reversible. The user retains control over the repository, keys, architectural decisions, and publication. When in doubt, stop and ask.
