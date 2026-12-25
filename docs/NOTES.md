# Search, settings and map handoff

## Current handoff

**Map decision after 2D.6.** The owner wants the online debug map for the first release and closed the [offline trials](MAP_TRIALS.md). The size, perceived latency and missing detail outweighed offline access. No 2D.7 release experiment or further offline phone checks are planned. The prototypes and trial data stayed outside Git. At `f4997cf`, MapLibre and OkHttp are debug dependencies. The release map factory returns null. No release integration, permission change, signing or publication was performed.

**Phase 3A reviewed on 25 December 2026, recorded in 3A.1.** The [read-only review](DATA_SOURCES.md#native-security-review) covered `7d8d5c4`. MapLibre Android 13.8.1 retains the same three FreeType and four HarfBuzz advisory matches as the pinned 13.8.0. The debug client already restricts font requests. The release risk decision was pending at that point and is recorded below in 3B.4a. No dependency, permission or application change was made. No build, test suite, tile request or device check was performed during this review.

**Phase 3B.1a, debug assets only.** The owner approved option A and retention of both the MIT notice and Apache 2.0 terms for GeoJSON and Turf. Eight [library notice files](DATA_SOURCES.md#offline-map-library-notices) add 126,516 bytes before compression. The offline source check covers all 14 map assets. The two styles and four original notices are unchanged. No build, new APK inspection or device check was performed for this change.

**Phase 3B.1b, debug licence index.** The [option A dialog](SPEC.md#map) groups the four original notices and eight library documents from `d2b1c1f`. It reads only the selected entry. “Indice” returns to the previous index position. The [resource check](DATA_SOURCES.md#offline-map-library-notices) now covers the catalogue and legal texts. The source asset check passed for all 14 files. An independent static comparison found twelve distinct title references and reproduced all eight library documents with 114 HTTPS occurrences and 56 HTTP occurrences left as text. No Gradle tasks, new APK checks or device tests were run in 3B.1b.

**Phase 3B.1c, verification at `6aebc55`.** The owner reported successful builds and tests and confirmed correct behaviour on the phone. Local checks used the existing reports and APKs without rerunning Gradle or device tests. Debug lint reported zero errors and the same eight warnings as after cleanup. None concerned the licence index. The [APK comparison](DATA_SOURCES.md#offline-map-library-notices) verified all 14 debug map assets. The municipal check also passed for the boundaries, catalogue and notice, with MCB1 stored uncompressed.

**Phase 3B.2a, debug privacy notice.** The owner approved option A and retention of [the existing consent key](DATA_SOURCES.md#map-notice-preference). The [first-use panel](SPEC.md#map) links to the policy whenever an acceptance choice is available. The expanded Settings row adds an offline retention summary and the same link. The map client, consent state machine and storage are unchanged. The Settings suite now checks the URL and the original key. The implementation step included static resource and source checks only.

**Phase 3B.2b, verification at `8ac4a7d`.** The owner reported successful builds and tests and confirmed correct phone behaviour. Local inspection of the existing debug lint report found zero errors and the same eight warnings as in 3B.1c. None concerned the privacy changes. All 14 map assets matched the recorded SHA-256 values in source and the debug APK. Each packaged file also matched its source byte for byte. The municipal check passed for boundaries, catalogue and notice, with MCB1 uncompressed. The unsigned release had no map assets or `libmaplibre.so`. Gradle and device tests were not repeated during this inspection.

**3B.2b visual follow-up.** The owner requested a centred policy link in both the first-use panel and the expanded “Mappa online” row. The [shared button](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapInformation.kt) centres its label and external icon together and centres wrapped text. At `028c076` the owner reported a passing build and tests and confirmed correct link centring on the phone in both views. Local inspection of the existing debug lint report found zero errors and the same eight known warnings. All 14 map assets matched the recorded SHA-256 values in source and the debug APK and were byte-identical across both. The municipal boundary, catalogue and notice checks passed. MCB1 remained uncompressed. This concludes 3B.2b.

**Phase 3B.3a, debug network warning.** The owner approved option A and the staged plan. The [observer](DATA_SOURCES.md#debug-map-connectivity) distinguishes an absent default network from unvalidated Internet access. The [summary](SPEC.md#map) displays the warning after a 1.5-second grace period and clears it on validation. No changes to permissions, provider requests, cache, startup retry or consent. The offline session check now exercises initial absence, capability changes, transient and sustained outages, replacement networks, late events and teardown.

**3B.3a verification at `36ee33b`.** The owner reported a successful build, passing tests and correct behaviour on the phone. Local inspection of the existing debug lint report found zero errors and the same eight known warnings. All 14 map assets matched the recorded SHA-256 values and the packaged files matched the sources byte for byte. The municipal boundaries, catalogue and notice also passed verification, with MCB1 uncompressed. These checks cover the network warning. Tile recovery remains a separate step.

**3B.3a visual follow-up at `4d11d6d`.** Both network messages now use white text on the active error colour. When its relative luminance exceeds 0.18, the background uses the Material light scheme error red to preserve contrast. That colour change left the coordinates warning and station filtering unchanged.

**3B.3a summary follow-up at `dbc72c2`.** The owner requested removal of the municipal exclusion count from the [live map summary](SPEC.md#map) only. List and the unavailable map screen still show the count for missing or invalid coordinates. The geographic filter and the separate warning for stations visible only in List are unchanged.

**Verification of both visual changes at `dbc72c2`.** The owner reported a successful build, passing tests and correct behaviour on the phone. Local inspection of the existing debug lint report found zero errors and the same eight known warnings. None concerned `MapScreen.kt`. All 14 map assets matched the recorded SHA-256 values in source and the debug APK. Each packaged file matched its source byte for byte. The municipal boundaries, catalogue and notice also passed verification, with MCB1 stored uncompressed. This concludes 3B.3a. Tile recovery remains pending.

**Phase 3B.3b, debug tile warnings.** The [tile observer](DATA_SOURCES.md#debug-map-tile-recovery) follows MapLibre's automatic recovery and reports persistent errors or stalled loads in the [summary](SPEC.md#map). Network warnings take priority. The preview keeps the existing SDK, request restrictions, camera and station selection. No manual recovery control was added. At `6b34ff4` the owner reported a passing build and tests. Debug lint showed zero errors and the same eight warnings. All 14 source and APK map assets matched. On the phone, blank areas and the red warning persisted after reconnection until the owner moved the map. The warning sometimes reappeared briefly.

**Phase 3B.3b.1a, automatic recovery (option A).** The [active debug session](DATA_SOURCES.md#debug-map-connectivity) signals loss of the default network to MapLibre immediately. It returns control to Android on validated reconnection or session teardown. Tile tracking and warning thresholds are unchanged. The updated offline checks simulate transitions and cleanup.

**Phase 3B.3b.1b, verification at `045ccf0`.** The owner reported a passing build and tests and confirmed that missing map areas filled automatically on the phone after reconnection with the camera stationary. The existing debug lint report showed zero errors and eight known warnings, none in the changed files. `tools/check_map_assets.py` confirmed that all 14 reviewed assets matched in both the source tree and the debug APK. Gradle and device checks were not repeated locally.

**Phase 3B.3b.1c, closed.** The owner confirmed that the red incomplete map warning no longer reappears intermittently on the phone. The cause was not established. No code or warning thresholds changed in this phase.

**Phase 3B.3c.1, manual recovery (option A).** The debug [summary](SPEC.md#map) offers “Ricarica mappa” for incomplete tiles on validated Internet. One tap [replaces the native view](DATA_SOURCES.md#manual-debug-map-reload) inside the current session. Automatic recovery remains enabled. The offline checks cover initial validation, replacement requests, stale events, readiness, button eligibility and selection across frames.

**Phase 3B.3c.2, verification at `252d354`.** The owner reported a successful build and passing tests, confirmed automatic recovery and tested “Ricarica mappa” successfully on the phone. The existing debug lint report showed zero errors and eight known warnings. `tools/check_map_assets.py` confirmed that all 14 reviewed assets matched in both the source tree and the debug APK.

**Phase 3B.3c.3, closed.** No further code changes were needed. The owner confirmed manual recovery overall. Camera and selection retention, recentring, rapid taps, interrupted reloads, timeout and re-entry were not reported individually.

**Phase 3B.3d, repeated interruptions, closed.** In five consecutive ADB cycles the debug map showed a single offline warning and returned to a warning-free state after each reconnection without further panning. A separate sequence of three brief interruptions also ended with the map open and no warning. These checks used UI labels and could not establish visual tile coverage.

The ADB check for returning from List to Map was inconclusive because Android had no active network. The owner restored mobile data, completed the manual checks and reported success. The existing debug lint report showed zero errors and eight known warnings. All 14 reviewed map assets matched in the source tree and debug APK. No code changes were made.

**Phase 3B.4a, security decision at `840acac`.** After the [native security review](DATA_SOURCES.md#native-security-review), the owner chose option C and explicitly accepted the residual FreeType risk for the planned public release with the reviewed controls in place. The owner selected MapLibre Android OpenGL 13.8.1 for its TextureView redraw fix. The native advisory matches remain unchanged. At that step the project still used 13.8.0 in debug only. The decision did not enable the map in release or authorize publication.

**Phase 3B.4b, debug SDK update.** The [version catalogue and verification metadata](DATA_SOURCES.md#debug-map-dependency) now select MapLibre Android OpenGL 13.8.1. Static checks covered the published artifacts, dependency declarations, cached transitive files, changed API signatures and licence notices. All 14 source assets passed verification after updating the Native Base heading, source link and expected digest. The reviewed native risks remain unchanged. The debug APK available during 3B.4b predated this update.

**Phase 3B.4c, verification at `2c48d60`.** The owner reported successful builds and tests and confirmed that the map reloaded on each return from the background. The prior zoom and open station detail were lost. This matches the [foreground session lifecycle](SPEC.md#map) already in place before the SDK update. Manual reload within the session still has a separate camera and selection retention path. The owner subsequently approved in-memory restoration in separate steps.

The [artifact review](DATA_SOURCES.md#debug-map-dependency) confirmed OpenGL 13.8.1 and OkHttp Android 5.5.1 in the debug model, all four native libraries and all 14 map assets. The debug lint XML showed zero errors and the same eight warnings. No separate full release lint report was available. The unsigned release size remained unchanged and the APK excluded the map. No Gradle tasks or device tests were rerun locally.

**Phase 3B.4c.1a, camera only (option A).** The [map visit](DATA_SOURCES.md#station-camera) retains the most recent usable centre, zoom, bearing and tilt in RAM across stops and startup retries. The native session still closes on stop. An explicit recentre uses the original fit and existing List or search reference. The offline results checks cover repeated captures, interrupted startup, unavailable camera data, independent initial framing and clearing the visit.

**Phase 3B.4c.1b, station and detail.** The [debug map](DATA_SOURCES.md#map-station-card) restores a single validated station by ID and rebuilds its card without recentring. An open detail stays in RAM with any loaded offers and their expansion state. A stop cancels an unfinished detail request and leaves the local detail open. The offline checks now cover reordered, missing, duplicate and inconsistent markers, selection priority, detail visibility and visit cleanup.

**Phase 3B.4c.1c, verification at `d7ae712`.** The owner reported a passing build and tests and confirmed correct behaviour on the phone, including returning from the background. This was an overall result for the [camera](DATA_SOURCES.md#station-camera) and [station detail](DATA_SOURCES.md#map-station-card) changes. Individual scenarios were not reported separately.

Local checks used the existing debug lint XML and APK without rerunning Gradle or device tests. Lint showed zero errors and eight known warnings. No separate full release lint report was available. All 14 map assets matched the reviewed SHA-256 values in source and APK. The municipal boundary, catalogue and notice checks also passed.

**Phase 3B.4c.1d, background restoration closed.** The owner approved closure based on the verification recorded in `1890132`. No issue requiring a correction was reported. The debug map retains the camera, selected station, card and open detail in RAM for the same visit. The native session still closes on stop. This documentation update involved no code changes or additional test runs.

**Phase 3B.4d, final dependency review and 3B closure.** At `2955ce4`, the [current runtime reports](DATA_SOURCES.md#debug-map-dependency) confirmed that MapLibre OpenGL 13.8.1 and OkHttp Android 5.5.1 remain debug-only. The changes since the verified application at `d7ae712` are documentation only. No additional build or phone test was run. The accepted native risk and the requirement for a fresh review before public distribution remain in effect.

**Phase 3B merged.** The owner merged [PR #18](https://github.com/PicciHud/prezzicarburante/pull/18) at `b26a821`. Local `main` advanced from `f4997cf` by fast-forward and matched GitHub. All 29 commits in `f4997cf..ba98ebf` are reachable from the merge and the file tree matches `ba98ebf`. The local `docs/map-release-decision` branch was removed. Its remote branch still pointed to `ba98ebf` at the handoff check.

**Next step [DA CONFERMARE].** Phase 3C has not started. After owner approval, start a read-only review of the changes needed to integrate the map into release. Run the following from a clean working tree after the documentation PR has merged. Check the status before switching branches.

```sh
git status --short --branch
git switch main
git pull --ff-only origin main
git switch -c feature/map-release
```

**Release validation (3C) [DA CONFERMARE].** The owner should run the [strict verification commands](#verification-commands) after implementation. Extend the debug asset and dependency checks to release as appropriate. On a device, test first use and refusal, revocation after restart, both search modes, marker selection and recentring, loss of connectivity, automatic and manual recovery, background returns with an open detail and return to List. Check permissions, credits, logging, storage and actual APK size. No device action is needed for this documentation change. Version code policy, release signing workflow and publication remain pending (4). Public distribution requires explicit approval after the native review.

### Earlier release work

**Phase 1E RAM review (1E.1, 1E.1a and 1E.1b).** The owner sampled the optimized release from `3ec1229` on one device using Android’s `dumpsys meminfo`. The table summarizes proportional set size (PSS) in MiB. The repeated search and station detail runs each retained the same process throughout. Process continuity was not checked in the initial mixed run.

| Scenario | Observed memory use |
| --- | --- |
| Mixed searches | The highest sampled PSS was 155.08 after ten varied searches. It fell to 66.11 in the background and measured 71.30 on return. |
| Ten identical nearby searches | Searches 2–10 averaged 104.00 PSS, ranging from 103.50 to 104.40. The tenth reading was 0.18 above the second. |
| Recovery after identical searches | PSS fell from 104.00 to 85.92 after 30 seconds idle and measured 87.49 after five minutes. It reached 49.23 after three minutes in the background. |
| Station detail | Graphics memory rose from 33.43 to 63.07 on local opening, before the network request. Readings after loading the full detail, scrolling, collapsing and expanding ranged from 62.54 to 62.71. Closing the sheet brought it to 31.86. |
| Ten local open and close cycles | With the sheet closed, PSS rose from 94.42 after the first cycle to 109.19 after the tenth. After one more open and close and two minutes idle, PSS was 86.83 and graphics returned to the initial 33.43. |

**Interpretation.** Neither controlled run showed sustained accumulation after recovery. The higher mixed-search reading remains unexplained. These snapshots cannot rule out slow leaks, identify individual allocations or establish peak memory use. No code change or further phone test is planned from these observations. Startup timing and search latency were outside this review.

**Phase 1D merged.** The owner merged [PR #14](https://github.com/PicciHud/prezzicarburante/pull/14) at `9d56d67`. Local and GitHub `main` matched the reviewed tree at `68fb924` after the fast-forward. Removal of `refactor/release-optimization` was verified on both sides. The three implementation commits below leave dependencies, permissions, signing configuration and municipal boundaries unchanged. The owner retained release-only R8 and the existing [online debug map](SPEC.md#map) with consent before provider requests. At that handoff, the owner deferred the offline study. Release still has no map tab.

| Revision | Change | Unsigned release APK (bytes) | Packaged province index (bytes) |
| --- | --- | ---: | ---: |
| `6707f1c` | Gradle heap, before R8 | 50,484,287 | 3,917,757 |
| `e6ef6ee` | R8 code and resource optimization | 25,054,902 | 3,917,757 |
| `3ec1229` | PCB2 shared segments | 23,755,918 | 2,618,740 |

**Final verification (1D.3c).** The unsigned APK shrank by 26,728,369 bytes (52.94%) from the baseline. At `3ec1229` the owner reported passing builds, tests and phone checks first on debug and then on the locally debug-signed release. The debug lint report recorded zero errors and eight warnings, none in the changed province code. The local test copy measured 23,772,745 bytes. `apksigner verify` passed. All 143 original entries matched the unsigned APK byte for byte. The only three extra ZIP entries were signature metadata. The test copy is for local verification only.

**Shared provincial boundaries (1D.3a).** The [PCB2 asset](DATA_SOURCES.md#packaged-offline-selector) reuses 437,312 points in 373 reversed runs. The conversion used the reviewed PCB1 asset. Decoding the signed test copy reproduced the complete PCB1 file byte for byte. The owner chose to leave municipal boundaries unchanged.

**Source reproduction verified.** At `8bcd70b`, the generator accepted the pinned ISTAT ZIP and verified the PCB2 checksum. `cmp` confirmed that all 3,015,943 bytes matched the bundled asset. To repeat the check, set `ISTAT_ZIP` to its location and run the following from the repository root with PyShp and pyproj installed. A successful comparison produces no output from `cmp`.

```sh
workdir=$(mktemp -d) &&
  python3 -B tools/generate_provinces.py "${ISTAT_ZIP:?Set ISTAT_ZIP first}" "$workdir/provinces.bin" &&
  cmp "$workdir/provinces.bin" app/src/main/assets/nearby/provinces.bin
```

**Release optimization (1D.2b–d).** Only release enables [R8 code and resource optimization](https://developer.android.com/topic/performance/app-optimization/enable-app-optimization). The unsigned APK shrank from 50,484,287 bytes at `6707f1c` to 25,054,902 at `e6ef6ee`. All geographic assets matched the sources and MCB stayed uncompressed in the APK. The owner reported passing builds and tests, then installed a locally debug-signed copy of the optimized release over debug. The owner confirmed startup, absence of the map, both searches, services, details, offline restoration, error handling, preferences and responsiveness, and approved keeping R8.

**Gradle heap (1D.2a).** At `178a9ae`, the owner reported a heap warning and a failure in `:app:mergeExtDexRelease` with a 512 MiB heap. A retry with a 2 GiB override succeeded. The project now sets `-Xmx2g` and keeps the remaining JVM options. At `6707f1c` the owner reported a passing release build without the override.

**Visible debug map labels (1C.7a).** The [selection model](DATA_SOURCES.md#map-station-selection) reuses visible label rectangles across frames. Dot handling is unchanged. An independent Python comparison matched the previous lookup for 32,712 synthetic queries across 500 frames. The offline `:app:checkMapSearchResults` check now covers sparse indices, shared edges and stale targets after redraws. At `e000788` the owner reported a passing build, tests and correct phone behaviour. PR #13 merged at `178a9ae` with the same tree. Device performance remains unmeasured.

**Single-town aggregation (1C.6).** The reader keeps the first row per ID and collects offers across rows only for repeated IDs. The Kotlin `:app:checkMunicipalityFilter` check compares the ordered results with the previous grouping algorithm. An independent Python comparison matched the original behaviour in 503 cases, including 500 generated combinations of fixture data. At `13181d3` the owner reported a passing build, tests and correct phone behaviour. On-device allocation changes remain unmeasured.

**Municipal boundary reads (1C.5).** An independent Python replay compared all 25,040 arc slices with the original byte stream and matched the reference geometry digest for all 7,894 municipalities and 6,968,899 vertices. At `9bafb60` the owner reported a passing build, tests and correct phone behaviour. On-device allocation and timing changes remain unmeasured.

**Municipality suggestions (1C.4).** An independent Python comparison found the same ordered results for all 47,918 distinct normalized nonempty prefixes in the packaged catalogue. The Kotlin `:app:checkMunicipalityCatalogue` check compares the new lookup with the previous full scan for alternate names and selected prefixes. At `9633f35` the owner reported a passing build, tests and correct phone behaviour. Typing latency and memory use have not been measured on a device.

**Price sorting (1C.3).** Both searches compute the minimum during offer selection. The comparator reuses that value without building price lists. The offline `:app:checkNearbyStations` check compares complete rows against the previous algorithm for all three service modes, including ties and missing prices in both input orders. At `4eb39d2` the owner reported a passing build, tests and correct phone behaviour. Allocation and timing changes have not been measured on a device.

**Buffered province reader (1C.2).** The [selector](DATA_SOURCES.md#packaged-offline-selector) keeps the decoded geometry for reuse. An independent Python comparison matched all province records and 1,354,858 points using whole-file input and chunks of 8,192 and 509 bytes. The Kotlin `:app:checkNearbyAreas` check now covers fragmented reads, selection order and malformed input. At `546222d` the owner reported a passing build, tests and correct phone behaviour. Peak memory has not been measured on a device.

**Progressive nearby filtering (1C.1).** Each search keeps only in-range rows between area requests. The offline checks compare complete and partial results with a single batch and cover repeated IDs across areas. After a KSP snapshot failure at `b1c89a1`, the owner reported passing builds and tests with `-Pksp.incremental=false` and again with standard settings, plus correct phone behaviour. No persistent Gradle setting changed.

**Cleanup merge.** [PR #12](https://github.com/PicciHud/prezzicarburante/pull/12) merged at `dc298d2`. Local and GitHub `main` matched and `refactor/remove-unused-theme-icon` was verified absent on both sides.

**Unused resource cleanup (1B).** The static inventory identified one unreferenced drawable, `ic_settings_theme.xml`. The owner approved its removal and deleted it in `6f7a630`. The debug map checks still use the Dark style. Keep the offline notices and the release map stubs. The owner reported success with `./gradlew assembleDebug compileReleaseKotlin test lint` and correct phone behaviour.

**Debug lint after cleanup.** The available report shows zero errors and eight warnings, down from nine. The unused resource warning is gone and the available debug APK has no entry for the removed drawable. Four version notices cover Gradle, Compose BOM, Activity Compose and Ktor. The remaining warnings concern the Tamoil vector path, missing drawable densities, the map overlay constructor and a Canvas KTX suggestion. The report does not identify a Git revision.

**Search fixes (1A).** [PR #11](https://github.com/PicciHud/prezzicarburante/pull/11) merged all three fixes at `1a073be`, with the same tree as `3dd6b56`. Local and GitHub `main` matched after the fast-forward. Removal of `fix/station-directions` was verified locally and on GitHub.

**Nearby retry.** After a total coverage failure, “Cerca entro … km” repeats the search directly from the results screen. The Room check covers permission handling, duplicate submission, a fresh lookup, partial coverage with no matches and preservation of the saved search. At `3dd6b56` the owner reported a passing build, tests and correct phone behaviour.

**Single-town duplicates.** The owner approved retaining all distinct offers for repeated station IDs. The Room check simulates overlapping rows, checks both service modes and two self-service prices, then reopens the saved search offline. At `052a96c` the owner reported a passing build, tests and correct phone behaviour.

**Station directions.** The shared detail now ignores an exact zero pair from MIMIT and keeps the selected station’s usable coordinates. The Room suite covers fallback, two unusable positions, a valid detail replacing a zero pair and preservation of the saved search. At `3091de3` the owner reported a passing build, tests and correct phone behaviour.

**Claude settings, [PR #9](https://github.com/PicciHud/prezzicarburante/pull/9).** Local and GitHub `main` matched at `746c3bb`, with the same tree as `1ccca6d`. The only addition was `.claude/settings.json`, with deny rules for `Bash(rm:*)` and `Bash(git push:*)`. JSON parsing and Git whitespace checks passed. The rules were not tested in Claude. The owner removed `feature/claude-settings`. Its absence was verified locally and on GitHub.

**Settings merge, [PR #8](https://github.com/PicciHud/prezzicarburante/pull/8).** The merge at `0495b18` has the same tree as `1e16efa`. The branch `codex/settings-wording` was verified absent locally and on GitHub.

**Settings wording.** The radius row and its picker use a dedicated label. The nearby search form keeps its original title. The ISTAT credit explains area selection for nearby searches and filtering by municipal boundaries, including stations exactly on the boundary. Dates and source links are unchanged. At `f148b39` the owner reported successful checks and confirmed the changes on the phone. No further wording decisions are open. [DA CONFERMARE] Separate results for large text in both themes and opening each ISTAT link were not reported.

**PR #7 verified.** Local and GitHub `main` matched at `450de44`, with the same tree as `cf43a87`. Both `codex/docs-consolidation` and `codex/docs-ui-redesign-handoff` were absent locally and on GitHub.

**Documentation after PR #6.** The owner merged [PR #6](https://github.com/PicciHud/prezzicarburante/pull/6) at `c8e1549`. Its tree matches `00efddc`. Local and GitHub `main` matched, and the owner’s removal of `codex/docs-visual-refinements-handoff` was verified on both sides.

**Consolidation.** The [README](../README.md) and [UI checklist](SPEC.md#ui-verification) incorporate the useful map guidance from `c398289` with the current List entry and recentring behaviour. The [privacy review](#repository-privacy-review) records the historical PR #4 scans. The owner removed the original local branch after selective recovery. The original commit was not merged directly.

**PR #5 merged and branch cleanup verified.** The owner merged [visual refinements](https://github.com/PicciHud/prezzicarburante/pull/5) at `4ef027c` with parents `f19414b` and `1f10027`. Local and GitHub `main` matched at verification. The merge and the reviewed feature tip have identical Git trees. All 23 commits are reachable from the merge. The owner deleted `feature/visual-refinements` on both sides. Local refs and a direct GitHub check confirmed its absence. The working tree was clean before this documentation update.

**Review evidence.** The branch changed 47 files. The whitespace check passed. The review parsed all 12 changed XML files, matched the eight Commons credit links to the bundled notice and compared the map assets and logo credits in the available debug APK with the sources. The existing debug lint report showed zero errors and nine warnings covering four version notices, the Tamoil vector path, the unused theme icon, drawable densities, the map overlay constructor and a Canvas KTX suggestion. No build, test suite or lint task was rerun during the merge verification. The owner reported successful checks and phone behaviour through `1f10027`. The complete standalone verification suite was not separately confirmed.

**Follow-up.** Check the expanded detail with a long station name, large text and limited landscape height. The owner prefers a white rounded square for the launcher. The system controls the outer mask. No further artwork change or TV support was approved. Keep the [Costantin provenance caveat](DATA_SOURCES.md#station-brand-logos) and the [native review requirement](DATA_SOURCES.md#native-security-review) before any public distribution that includes MapLibre.

### Visual refinements in PR #5

**Map recentring, variant A.** The original station opened from List remains the camera target for this map visit, independent of subsequent marker selection. Direct tab entry retains the search reference. At `1f10027` the owner reported successful checks and phone behaviour. A restored nearby search has no saved origin. Opening a station from List still provides a target for that visit.

**Expanded station detail scrolling.** At `00f7b3c` the owner reported successful checks and confirmed on the phone that upward swipes no longer flicker from either Map or List.

**List search forms, adaptive C.** The form arrangement uses measured spare height to lower the controls after the header by up to 64 dp. It keeps the original row spacing when scrolling is needed. The results lists are unchanged. The change shipped in PR #5 at `6eec7fe`. Separate phone results for the keyboard, suggestions, large text and rotation were not recorded.

**Information, variant C.** The owner reported successful checks and phone behaviour at `ea517d7` for the grouped rows, tonal icons and inline details.

**Search preferences, variant C.** At `19e3561` the owner confirmed on the phone that diesel retained self-service and LPG retained attended service after restart. These preferences are independent and editable. No change to service selection was needed. Use a disposable search for checks that clear saved results.

**Settings appearance, variant C.** The owner reported successful checks and phone behaviour at `f49591b` for the compact header, inline theme choices and independent device colour switch. The debug lint report flagged the retained `ic_settings_theme` drawable as unused.

**Visual map guide.** The owner reported successful checks and phone behaviour for option A at `8a11cec`. The guide now illustrates the “Mappa” action from List details between “Dettagli” and “Indicazioni”. The owner reported successful checks and phone behaviour at `b871ed3`.

**Map licences.** The Settings dialog formats the four bundled notices offline. The source asset checksum check passed. A separate static comparison found all 53 HTTPS occurrences, including duplicate destinations. At `e95039c` the owner reported successful checks and phone behaviour.

**Map attribution alignment.** At `133fb80` the owner reported successful checks and phone behaviour for the centred links.

**Logo credits.** At `27cb406` the owner reported successful checks and phone behaviour. All eight file links now display “Wikimedia Commons” and an external link icon. The accessibility labels include each brand. The pinned revisions and separate Costantin licence link remain unchanged. At `dff9b7b` the owner reported successful checks and phone behaviour for the revised links.

**Debug map detail prices.** The owner chose option A and reported successful checks and phone behaviour at `3cfecb8`.

**Debug map recentring.** At `5f27a70` the owner reported successful checks and phone behaviour for north-up recentring.

**Eni alias.** At `7bc3869` the owner reported that “AgipEni” lacked the Eni logo on the phone. The shared lookup now accepts that exact alias alongside “Agip Eni” and “Eni”. At `cf1d79a` the owner confirmed the Eni logo on the phone. Separate checks of fresh and restored rows and the selected marker remain unconfirmed. The stored brand and displayed title are unchanged.

**Second logo group.** The owner approved Eni on anthracite, the isolated Giap emblem, Vega and Costantin. See [sources and the Costantin provenance caveat](DATA_SOURCES.md#station-brand-logos). All eight credits are packaged in `station-logos.txt`. Check both palettes and device colours in the list, detail, map sheets and selected marker, including switching from Eni to a white tile. The owner confirmed the corrected Eni alias at `cf1d79a`. Separate results for the full palette matrix were not recorded.

**Selected marker logo (debug).** The owner chose option A. Only the selected label may show a local brand logo. Multi-marker logo placement is deferred. The offline `:app:checkMapSearchResults` checks now cover logo selection, clearing, generic brands, width, collisions and taps. At `fd98789` the owner reported successful checks and phone behaviour. Check selection changes, the minimum star, narrow windows, large text, the nearby reference, label edges, pan and zoom. Confirm that tapping the logo closes the card and that ordinary labels stay compact.

**Debug map sheets.** The station heading uses the shared 40 dp tile and each chooser row uses a 32 dp tile. Check both palettes, large text, narrow screens, long addresses, the generic pump, both service modes and tied minimum prices. At `28a307a` the owner reported successful checks and phone behaviour.

**Station detail logo.** The shared header uses the list tile and the original search station for both the logo and title. Check wrapping and closing with large text, both palettes, offline restoration and full offers. From the debug map, check that closing the detail preserves zoom and selection. At `9e07980` the owner reported successful checks and phone behaviour.

**Station logos in lists.** Both lists use the same [local mapping](DATA_SOURCES.md#station-brand-logos) and 40 dp tile. No Room, network, detail or map changes. Static checks covered the source hashes, embedded PNG, vector colours and paths. A local preview is outside Git. At `1bd2a8a` the owner reported success with the standard build, test, lint and `:app:checkNearbyStations` command, without the KSP workaround, and confirmed the list logos on the phone.

**Search filters.** Both forms reuse the 20 dp drop and car from `e4d5491` before the selected values. With 328 dp of available width, the 8 dp gap leaves two 160 dp buttons. Each reserves 66 dp for padding, spacing and icons. Below that threshold or its scaled equivalent, the controls stack. Check all four fuels and three service choices, including “Self + Servito”, with large text and both palettes. At `936891a` the owner reported success with `-Pksp.incremental=false` after a KSP snapshot error and confirmed phone behaviour. No persistent Gradle setting changed. The owner kept the existing white adaptive launcher background.

**TV banner.** The owner chose banner integration only. The application references a [320 × 180 xhdpi PNG](../app/src/main/res/drawable-xhdpi/tv_banner.png) with the approved SVG on a white rounded square and the app name in Inter Variable. The manifest retains the phone launcher entry. TV discovery and remote navigation require separate review.

**Launcher icon.** After PR #4 merged at `f19414b`, the owner approved the circular, rounded-square and monochrome previews and reported success at `15522bb` without a separate lint breakdown. The [adaptive icon](../app/src/main/res/mipmap-anydpi/ic_launcher.xml) centres the 60 dp tall artwork inside the 66 dp safe circle. The owner prefers a rounded square. [Android controls the outer mask](https://developer.android.com/develop/ui/compose/system/icon_design_adaptive). The launcher and search header are unchanged in the banner step.

### Previous redesign review

**R3, merged in PR #4.** Local and public `main` matched at `e4d5491` during the review. The last application revision on `codex/ui-redesign` is `dce29f0`. The owner reported a passing build, tests and correct phone behaviour there. R3 changes only this handoff and [AGENTS.md](../AGENTS.md). No blocking regression was identified. The owner merged PR #4 at `f19414b`. Its tree matches `d3181a0`.

**Review scope.** Through `dce29f0`, the branch was 21 commits ahead and zero behind, with no merge commits and 44 changed files. This includes the previous handoff at `dc88910`, also referenced by the local `codex/docs-station-cards-handoff` branch. The history, Conventional Commit subjects, [identity and secret checks](#repository-privacy-review), whitespace checks and `git fsck --full --no-dangling` passed. The working tree was clean. Git ignored the mockups and tracked no files under `local/`. Dependencies, permissions, signing, release entry points and the map transport are unchanged.

**Verification evidence.** The existing debug lint report showed zero errors and five warnings in four categories. The two dependency notices concern Compose BOM and Activity Compose. The others cover the Gradle wrapper, launcher icon and map overlay constructor. The report does not identify a revision. The offline checks against the available debug APK verified the catalogue, notice, boundaries for 7,894 municipalities and all six map assets. No Gradle build or device suite was rerun for R3. The owner reported overall results, without separate outcomes for each [device case](SPEC.md#ui-verification). See the [verification commands](#verification-commands) for repeat runs.

**Follow-up.** The [Settings wording update](#current-handoff) addresses the nearby radius label and the ISTAT credit. These wording issues predate the redesign. Keep [launcher, accessibility and release decisions](#merge-checks-and-deferred-work) separate. MapLibre remains debug-only.

### UI redesign history

| Area | Reviewed commits and behaviour |
| --- | --- |
| Appearance and Settings | `0da89e8` introduced green palettes, typography and shapes. `f5f87d7` added the independent [Material You preference and sheets](SPEC.md#settings). The missing Kotlin import was fixed at `02a67d1`. Appearance changes preserve results and pending resets. |
| Navigation and search | `24de78e` updated the header and navigation. `fa9a570` and `f8c8cb5` introduced the two explicit forms and shared filter sheets. `8bfc480` separated results from editing. `fd2e345` fixed Back from municipal results. |
| Results and details | `9ef5cfa` keeps every matching offer, unit and tied minimum. `b4b5335` and `2f24596` added [local and expanded station details](SPEC.md#station-detail). Only an explicit load or retry sends the station ID to MIMIT. |
| Map and markers | `bc905e0`, `9d1465b` and `918f5f7` added the floating summary, controls, municipal recentring and rounded markers. Recentring restores the initial zoom. Restored nearby searches have no origin. |
| Station sheet and map states | `dabcc3f`, `b0a02fb` and `0881aec` opened the shared detail above the map and refined alignment and the close button. `655772f` updated the chooser, consent notice and progress, empty and error states. |
| R1 and R2 | `7a78147` excludes [covered dot centres](DATA_SOURCES.md#map-station-selection). `dce29f0` updates [camera and label margins](DATA_SOURCES.md#station-camera) without resetting the selected station or zoom during live resizing. A chooser still closes on resize. A recreated preview starts fresh. |

**Earlier evidence.** The step 1 contrast check covered 15 opaque pairs per green palette, with minimum ratios above 6.09 in light mode and 6.91 in dark mode. The Settings suite covers absent and mistyped device colour keys, persistence, failed writes and interrupted resets. The Room suite checks preservation of a nearby draft and a populated snapshot across both appearance changes. The debug map check covers ambiguous taps, panel exclusions, changed margins, unavailable messages and all eight consent states.

**Regression checks.** The owner reported passing builds, tests and phone behaviour after the settings import fix, the Back fix with the compact list, the remaining UI stages and both review fixes. For repeat checks, test large text, narrow screens, TalkBack, both palettes, offline retry and revocation. Pan dots behind the floating panels and tap just outside their edges. Resize in multi-window after manual zoom, from List and with an open sheet. Check the selection, prices and recentring. Use public search areas and share only anonymous summaries.

### Previous merge

**List and Settings merged at `e4d5491`.** The owner merged [PR #3](https://github.com/PicciHud/prezzicarburante/pull/3) with parents `0489556` and `00d76ad`, preserving all 11 commits from `codex/station-cards`. The merged tree matched `00d76ad` exactly. The last two branch commits updated documentation (`eccc89a`) and ignored `local/` (`00d76ad`). The app sources match the owner-tested `2e9506c`.

**Post-merge checks.** Local and GitHub `main` matched at `e4d5491` with 180 reachable commits. The diff whitespace check and `git fsck --full --no-dangling` passed. The owner removed `codex/station-cards` locally and on GitHub and removed the local `codex/docs-map-handoff` branch. After cleanup, only `main` and its remote tracking references remained. The working tree was clean. Git ignored `local/mockup/` and tracked no files under `local/`.

### List and Settings verification history

**Map work merged into `main` at `0489556`.** [PR #2](https://github.com/PicciHud/prezzicarburante/pull/2) preserved all 69 commits from `feature/map`. The owner reported a passing build, tests and correct phone behaviour at `9b856bf`, including the shared [station detail layout](SPEC.md#station-detail). The merged file tree is identical. The map remains debug-only.

**Station cards.** At `582fa07` the owner reported a passing build, tests and correct behaviour on the phone. The owner approved the [shared result card](SPEC.md#list-home-screen) for municipality and nearby searches based on the first panel of the original mockup outside Git. The card now uses brand initials and a pump for independent stations. It keeps all matching offers, with self-service first, and shows the station communication time in the footer. The nearby distance remains a straight-line estimate. Search filters, map selection, local detail opening and consent boundaries are unchanged.

**Station card checks.** Static review covered both list call sites, vector XML, resource references and calculated contrast in both themes. The recorded nearby fixtures include 586 of 1,106 stations with both service modes. The offline `:app:checkNearbyStations` task now covers initials, generic brands, service filters, repeated prices and an unknown service mode with a missing price.

**Search controls.** Both [forms](SPEC.md#list-home-screen) now use paired controls and a full-width submit button. “Self + Servito” is the label for both service modes in the search forms and Settings. The owner requested removal of the inline search notices. Settings previously credited MIMIT without explaining search requests. “Privacy delle ricerche” now provides that information offline under “Informazioni”. The full-detail and map notices are unchanged.

**Layout follow-up.** The owner requested lower, uniform search controls in both modes. A scrolling app header precedes two equal columns. In nearby search, “Ricerca” with a magnifying glass returns to municipality search. The [municipal filter](DATA_SOURCES.md#municipal-result-filter) still rejects out-of-boundary stations silently. The list and map reserve no space for an outside count. The missing or invalid coordinate warning remains.

**Checks.** Static checks covered resources, the header vector against the SVG, search actions, the width rule and warning visibility. `:app:checkMunicipalityFilter` now includes outside-only and mixed cases for the visible warning. At `145170b` the owner reported a passing build, tests and correct behaviour on the phone. The owner chose to keep the bottom navigation unchanged.

**Last search time.** Both [search forms](SPEC.md#list-home-screen) use the same centred clock and “Ultima ricerca” label. The existing saved acquisition time determines when the row appears. Each station retains its separate communication time. At `c571d4e` the owner reported a passing build, tests and correct phone behaviour.

**Settings, first visual update.** A fixed green header shares its return action with Android Back. The [Settings cards](SPEC.md#settings) show theme, then nearby radius, preferred fuel and service mode. Values can wrap below their labels. The menu uses “Self + Servito” for the combined mode. The autosave notice remains visible with the existing delayed progress indicator. The bottom navigation, information content, map controls, storage and reset logic are unchanged.

**Checks.** Static checks covered resources, preference actions, LPG mode selection, reset and retry handling, the shared return action, unchanged bottom navigation and calculated header contrast. At `32b404f` the owner reported a passing build, tests and correct behaviour on the phone.

**Settings, second visual update.** [“Informazioni”](SPEC.md#settings) uses compact rows. The app version is always visible. The license and source rows open external links on tap. Search privacy, MIMIT and ISTAT expand independently to reveal offline content. Static checks covered resources, the six existing URLs, local descriptions, expansion state, preference actions and the debug map slot. At `0ba297b` the owner reported a passing build, tests and correct behaviour on the phone.

**Settings, third visual update.** The [debug map rows](SPEC.md#map) expand independently. “Attribuzioni della mappa” includes the three credits and offline licenses. “Mappa online” keeps the current choice, errors and available reset or retry action visible when collapsed. Expanding it reveals the privacy explanation, policy link and map guide. Acceptance remains exclusive to the map tab. Extended `:app:checkMapSearchResults` to check the status, error and action labels for every notice decision. Static checks covered resource references, the four unchanged HTTPS links, the first-use notice, consent actions outside the expandable content and all six source map asset hashes. At `2e9506c` the owner reported a passing build, tests and correct behaviour on the phone.

**Restyling status at `2e9506c`.** The local branch `codex/station-cards` contained nine commits beyond local `main` (`0489556`), including the map handoff in `4ebeca4`. `git diff --check main...HEAD` passed. The local debug lint report showed zero errors and four warnings (`AndroidGradlePluginVersion`, `GradleDependency`, `MissingApplicationIcon`, `ViewConstructor`). The report does not identify a Git revision. No remote refresh was performed.

**Pre-merge review.** Static review found no blocking regressions in the List, Settings or debug map changes. The [history scan](#repository-privacy-review) covered the final branch tip. The review identified two wording issues. The radius label omitted the search mode and the ISTAT credit omitted municipal filtering.

**Verification scope.** The owner reported overall success at `2e9506c`. Individual task and device case results were not reported separately. No fresh build, lint or device run was performed for the merge. See the [verification commands](#verification-commands) and [UI checks](SPEC.md#ui-verification), especially large text, rotation in both themes, offline licenses before consent, external links and revocation from the collapsed row. Share only summary results.

**App icon.** The owner approved the [SVG artwork](assets/prezzi-carburante.svg) from `ad250d3`. Both search headers use the same shapes and gradients with a transparent background. The Android launcher and manifest remain unchanged.

**Open decisions.** [DA CONFERMARE] Decide when to integrate the adaptive and monochrome launcher icon. See [deferred work](#merge-checks-and-deferred-work) for accessibility, performance and release decisions.

**Map merge checks.** From the repository root, the last command should return no differences between the tested revision and the merge.

```sh
git --no-optional-locks status --short --branch
git log -2 --first-parent --oneline main
git diff --exit-code 9b856bf 0489556 --
```

### Map verification history

**UI verification at `003c273`.** The owner reported a passing build, tests and correct behaviour on the phone. This covered the revision with the offline “Licenze” dialog in Settings, the lower-right map target, the municipal detail buttons and the stable autosave notice.

**Regression checks for future UI changes.** Compare the station sheet in both lists and themes. Check the action order, local offers, explicit loading and retry. Open the map from a distance-sorted nearby list and verify the selected marker.

**Map centring at `28f7f80`.** The owner reported that the station sheet could cover the selected marker after “Mostra sulla mappa”. The [list action](DATA_SOURCES.md#list-to-map-selection) now centres that station above the measured sheet. Direct tab entry fits the stations around the municipal centre or nearby reference when available. “Ricentra” returns to the original nearby search point without a new location request.

**Checks.** Extended `:app:checkMapSearchResults` for centred bounds and one-time focus after sheet measurement. An independent calculation verified centring and containment for 5,000 synthetic areas. The pinned SDK signatures, text resources, six source assets and five device-helper tests passed local checks. See the [device checks](#list-to-map-device-checks) for the camera and selection scenarios.

**Draft recovery (P3) at `20e215b`.** The owner reported a passing build, tests and correct behaviour on the phone. The review at `7b995c0` found that a successful settings retry could overwrite draft filters after a failed first read. With no pending reset, the [retry](DATA_SOURCES.md#search-reset) now preserves manual municipality choices and all filters on an open nearby form. A confirmed reset still clears both forms and Room.

**Checks.** The Room suite simulates a failed first read with a populated snapshot. It retries after a fuel choice alone, a municipality selection with manual filters, an open nearby draft with LPG and a custom radius, and an interrupted reset. It checks the forms, map inputs, saved row and preference writes.

**Verification scope.** The owner reported overall success at `9b856bf`. [DA CONFERMARE] The final lint count and individual device scenarios were not reported separately.

**Italian plurals at `7b995c0`.** Both [exclusion messages](../app/src/main/res/values/strings.xml) now include `many`. The owner reported a passing lint run with zero errors and four warnings after the two `MissingQuantity` fixes.

**Interrupted search reset at `87bad68`.** The owner reported a passing build, tests and correct behaviour on the phone. The app waits for confirmed settings before restoring either saved list or using the municipality fallback. A failed initial read leaves new searches available with defaults. A retry can restore an untouched form or [complete the pending reset](DATA_SOURCES.md#search-reset). Once a reset is known, further read failures keep navigation in Settings.

**Checks.** The Room suite combines a populated test database with a simulated settings read failure and a pending reset on retry. It checks both search forms, the map inputs, the saved row and the confirmed defaults. Other cases cover deferred restoration, empty results and failed requests with matching filters. The Settings suite covers a read failure after observing the reset flag.

**Retesting.** See the [verification commands](#verification-commands) and [search reset checks](#search-defaults) for both modes. The tests simulate read errors in isolation.

**Map notice revocation at `51c06b3`.** The owner reported a passing build, tests and correct behaviour on the phone. A failed first read can hide a remembered choice. After “Apri per questa sessione”, [resetting the notice](DATA_SOURCES.md#map-notice-preference) removes the key from DataStore as well as ending the session. A failed reset blocks map access in the current session until a successful retry. The saved choice can survive a restart if the user leaves before the retry succeeds.

**Checks.** The Settings regression check starts with remembered consent, simulates a read error and accepts session access. It checks immediate removal and a failed removal followed by retry, including blocked acceptance, preservation of other preferences and reopening the private test store.

**Explicit station detail at `6066986`.** The owner reported a passing build, tests and correct behaviour on the phone. Both lists open the [station dialog](SPEC.md#station-detail) with local search data. Only “Carica dettaglio completo” and “Riprova” send the station ID to MIMIT. Closing the dialog discards full details. Map selection and directions remain separate actions.

**Checks.** Extended the offline Room suite to count detail requests for both search modes and cover repeated taps, failure, retry, cancellation, reopening and unchanged saved data. Static checks covered string references and the detail request path.

**List to Map at `ff56706`.** The owner reported a passing build, tests and correct behaviour on the phone for [“Mostra sulla mappa”](DATA_SOURCES.md#list-to-map-selection). The action opens the matching station sheet from the debug list detail dialog. That version kept the full search framing, superseded by the [station centring change](#current-handoff).

**Checks.** Extended `:app:checkMapSearchResults` for availability, duplicate IDs, coincident points, invalid locations, missing amounts, selection priority and round trips. An independent Python replay matched 146 station-to-marker round trips across the complete and partial Arese fixtures in both sort orders. String references, debug resource isolation and all six source map assets passed static checks.

**Map to List at `9cf2293`.** The owner reported a passing build, tests and correct behaviour on the phone for the [direct return](DATA_SOURCES.md#map-to-list-selection). No individual task or lint counts were supplied.

**Checks.** Extended `:app:checkMapSearchResults` for chooser dismissal and selection, absent or duplicate IDs, missing prices and positions, search modes, partial results and both nearby sort orders. A separate Python replay of the public Arese fixtures matched all 1,168 combinations of station, coverage, order and header count. String references and all six source map assets passed static checks. These checks do not run Kotlin or verify scrolling on Android.

**Search reset verified.** Commit `5294492` implemented the [approved reset](SPEC.md#settings) for changes to fuel, service mode or radius, including the saved Room search. The first debug and release builds failed because the map exit callback assigned to a read-only value. Commit `3a018f2` fixed the callback by updating the saved navigation destination.

**Owner report.** After the fix the owner reported success for the [build, asset checks and device suites](#verification-commands) and the [manual checks](#search-defaults) in both search modes, including offline restart. No separate lint counts were supplied. At `0a6ad48` the owner had also confirmed the coloured dots and bottom chooser on the phone.

**Verification scope.** The Settings suite covers effective changes, retries and reopening with a [pending reset](DATA_SOURCES.md#search-reset). Room checks cover cancellation, clearing and reopening. Separate in-memory SQLite checks against schema v3 passed for cascading deletes, rollback and repeated removal of empty and populated searches. No manual process interruption was reported.

**Earlier checks.** At `0b3af53` the owner confirmed a successful build, both device suites, the station card and directions on the phone. At `e5183d9` the owner reported success for step 3D without separate test results. At `fe9a5f6` the owner confirmed a successful build, both device suites and correct prices and colours on the phone. Individual lint, Gradle and APK asset results were not reported separately. The owner previously reported passing tests at `b0dc46e` and a successful build, both suites and phone checks at `16a0d24`.

- **3C.2b.** [Separate search controls](SPEC.md#separation-of-search-modes) keep the radius in the nearby form. Only “Cerca entro … km” submits a location search. The municipal centre remains invisible. The precise dot and approximate ring remain blue.
- **3C.2c.** The [map](SPEC.md#map) now fits every eligible station with a usable position and the optional reference. The [municipal filter](#municipal-filter-handoff) already checks membership, so a valid isolated station remains in the first view. Removed the reduced fit, “Mostra tutti”, its warning and the temporary diagnostic panel, camera sampling, resources and zero-pair flag. The owner explicitly approved deleting `MapDiagnostics.kt`. Zero pairs still count as unavailable. The consent flow, credits, permissions, assets and Room schema are unchanged.
- **3C.3.** The [price scale](DATA_SOURCES.md#local-station-prices) compares all known prices across the mapped results. Every minimum gets a dark green label with a star and a larger dot. Higher prices progress through light green, yellow and orange. Missing prices remain grey. The settings guide describes the scale. Search, storage, permissions, dependencies and release behaviour are unchanged.

**Step 3D.** [Station selection](DATA_SOURCES.md#map-station-selection) highlights one dot and price without opening a detail request. The overlay gives that label priority during pan and zoom. Tap it again or tap empty space to clear it. The settings guide describes the gesture. No new permission, dependency, storage, network path or release feature.

**3D checks.** The cached MapLibre 13.8.0 archive matched the pinned checksum. Static inspection confirmed click registration, removal, projection and single-tap dispatch. The [offline test](../app/src/testDebug/java/com/dado/prezzicarburante/feature/map/MapSearchResultsCheck.kt) covers hit priority, toggling, collisions, hidden targets, the blue reference, frame changes and edge placement. An independent Python model matched the 20 synthetic tap expectations and checked drawing order for every selection with 1–150 markers. Resource checks and all six source map hashes passed. These checks do not run Kotlin or Android.

**Step 3E.** The [card](DATA_SOURCES.md#map-station-card) shows matching offers with the lowest first, station title, available address and last communication time. It shares the existing directions action. Closing clears the highlight. The camera and credits stay in place. No change to release behaviour, permissions, dependencies or persistence.

**3E checks.** Extended `:app:checkMapSearchResults` for station identity, mismatches, filters, missing values, closing, restored results, sorting and partial coverage. Static checks covered the callback, shared directions action, resources and six source map assets. A separate Python model compared 183 marker and card pairs across three service filters and both coverage cases in the public Arese fixtures. These checks do not execute the Kotlin code.

**LPG follow-up at `c1e7847`.** The owner approved an editable “Servito” preset after the [service mode review](DATA_SOURCES.md#lpg-and-methane-service-modes). Updated both search forms, settings help and device checks. Methane retains all modes.

**Bottom sheet follow-up.** Added a scrollable [station sheet](SPEC.md#map) with a drag handle, close icon, mode labels, coloured prices and a full-width directions action. The expanded offline check covers both-mode detection, missing prices, ties and extra offers beyond the marker range. Static checks covered resources, both new vectors, the unchanged directions payload and all six source map assets. The original phone report applies to the earlier card.

**Attribution follow-up at `eb678cd`.** Moved the full three-link footer to “Impostazioni” → “Informazioni” → “Attribuzioni della mappa”. Two [compact links](DATA_SOURCES.md#map-attribution) remain above the map. No change to map notice, assets, provider URLs or release navigation.

**Settings follow-up.** The owner observed the general mode next to LPG and requested a separate saved preference. This supersedes the read-only row in `b5ced11`. The [DataStore key](DATA_SOURCES.md#settings-storage) defaults to “Servito”. Expanded the Settings suite for missing and invalid values, write failure, retry, reopening and independent mode choices. The Room suite also checks both search forms with a custom LPG preference. Restoration uses the original mode while the snapshot exists. A subsequent [search preference change](#search-defaults) removes that snapshot.

**Device checks for `04dede8`.** The owner reported successful in-place installs and a passing Settings suite. The helper stopped at Room. Room passed separately on the same installation with the expected message and success code. A second combined run stopped again. The original generic failure does not identify a cause.

**Recovery.** With the diagnostic helper from `877223d`, the next run stopped at Settings startup. The active user check detected the test package and registered runner but did not find the target app. The local test manifests contained one matching runner and target. The owner updated only the main debug APK in place, confirmed its presence and passed Settings and Room in sequence. Why the app was unavailable and whether the earlier stops had the same cause remain unknown. No Android code or storage changes were needed.

**Local artifacts.** The available debug APK matched the ISTAT boundaries, catalogue, notice and all six map assets. The boundary asset was stored uncompressed. The available debug lint XML showed zero errors and six warnings, including two `MissingQuantity` warnings for Italian `many` in `search_outside` and `search_unavailable` in addition to the four earlier categories. These artifacts alone do not verify a build of the current commit.

**Original step 3F.** The owner approved [40 dp grouping](DATA_SOURCES.md#station-clustering-study) and a price-ordered bottom sheet. At `f10126a` numbered circles reserved space that could otherwise show prices.

**3F checks.** Extended `:app:checkMapSearchResults` for the inclusive threshold, density, nearest anchor and ties, clipping, zoom, coincident points, missing prices, selection and label clearance. An independent Python model matched the synthetic grouping examples and a nearest-distance comparison across 500 generated frames. Repeating the [Arese simulation](DATA_SOURCES.md#station-clustering-study) retained 39 IDs with 18 and 15 anchors in the two example views. All six source asset hashes and five device-helper tests passed. These checks do not run the Kotlin code or validate the Android UI.

**3F device report.** At `f10126a` the owner confirmed the build, both device suites, group behaviour, the group list, credits and LPG preferences. The owner requested a readability comparison before deciding whether to keep the visual treatment. The pre-grouping revision was `63f5306`. A separate illustration used the same public Arese sample and simplified ISTAT background for both variants. It was not a device capture. That comparison did not change the app.

**Earlier draft behaviour at `66ef7e4`, superseded by `5294492`.** Fuel and mode changes applied to drafts without results. Previously an open nearby form ignored changes and municipal manual flags could mask later preferences. Updated both ViewModels and extended the Room checks. A separate Python model checked 15,552 combinations of previous defaults, new defaults and draft values. This does not execute Kotlin.

**3F follow-up at `0a6ad48`.** The owner chose [individual dots with a chooser on ambiguous taps](DATA_SOURCES.md#map-station-clusters). Reinstated the pre-grouping price layout and small dots. Tapping a price or an isolated dot opens one card. Multiple exposed dots within the existing 24 dp tap radius open the price-ordered chooser. Removed the numbered drawing, its space reservations and count labels from the map. Updated the settings guide. No changes to search filters, storage, permissions, networking or release code in this step.

**Checks.** Source comparison with `63f5306` matched the price formatting, placement and drawing code. The debug map resource references, documentation links, all six source map assets and five device-helper tests passed. A separate Python simulation compared 5,000 taps against a distance-based reference. The Kotlin check now covers overlapping positions, ties, missing prices, the inclusive hit radius, covered points, selection, dismissal and frame replacement.

## Merge checks and deferred work

The review at `6066986` identified two failure paths by code inspection. The owner verified the [map notice revocation](DATA_SOURCES.md#map-notice-preference) change at `51c06b3`. The owner also reported success for the [interrupted search reset](DATA_SOURCES.md#search-reset) change at `87bad68`. Neither original failure was reported on the phone.

**Repository checks after cleanup**

1. [PR #1](https://github.com/PicciHud/prezzicarburante/pull/1) merged at `7ce4e44`. PR #2 has `7ce4e44` and `9b856bf` as parents.
2. After the owner removed both feature branches, local and remote `main` matched at `0489556`. At that check `main` was the only branch on both sides, with 168 reachable commits.
3. The working tree was clean. `git fsck --full --no-dangling` reported no errors. See the [pre-merge history scan](#repository-privacy-review) for its exact scope.

**Deferred beyond the map merge**

- [DA CONFERMARE] Review marker accessibility with TalkBack, label readability with larger text and rendering performance in dense areas. Preserve the list alternative, individual dots and the price-ordered chooser.
- The [redesign](#ui-redesign-history) preserves the bottom navigation destinations and their order. Keep the [lint decisions](#owner-decisions-after-the-lint-review) and [overlay warning](#debug-map-price-markers) separate.
- [DA CONFERMARE] The first release version and version code formula remain open.
- Before public distribution of any build containing MapLibre, repeat the [native security review](DATA_SOURCES.md#native-security-review), including FreeType, and recheck provider terms, licence notices, network behaviour and storage. Obtain explicit owner approval before enabling the release map or distributing a build containing MapLibre.

## Repository privacy review

The [PR #4](https://github.com/PicciHud/prezzicarburante/pull/4) handoff at `c398289` recorded no findings with Gitleaks 8.30.1 across the 22 commits in `e4d5491..d3181a0` and 202 commits across local refs before the merge. Author and committer checks passed for those 22 commits. After the merge, the checks for secrets covered 23 commits in `e4d5491..f19414b` and 203 commits across local refs, again with no findings. These historical scans predate PRs #5 and #6. They were not rerun during documentation consolidation.

Through `00d76ad`, Gitleaks 8.30.1 reported no findings in the 11 commits in `0489556..00d76ad` or in all 179 commits reachable from local refs before PR #3 merged. The binary matched the published SHA-256 checksum. Author and committer checks passed for the project alias and GitHub noreply address. The scan preceded merge commit `e4d5491`.

Through `9b856bf`, Gitleaks 8.30.1 reported no findings in the diffs of all 167 commits reachable from local refs, including merges, or in the 69 commits in `7ce4e44..9b856bf`. Both author and committer used the project alias and GitHub noreply address on all 69 commits. The scan preceded the merge commit.

On 12 December 2026, Gitleaks 8.30.1 reported no findings in the diffs of all 99 commits reachable from local refs through `f19a1cc`, including the merge. That revision anonymized public device reports and documented the GitHub noreply identity check. Earlier commits retain their original metadata and content.

To repeat the PR #4 merge scan and separately scan all current local refs with redacted output, run from the repository root with Gitleaks installed.

```sh
gitleaks git --log-opts="e4d5491..f19414b --full-history --diff-merges=first-parent" --ignore-gitleaks-allow --redact=100 .
gitleaks git --log-opts="--all --full-history --diff-merges=first-parent" --ignore-gitleaks-allow --redact=100 .
```

This scan excludes uncommitted changes and cannot detect every secret or personal detail. Review staged changes before committing. The ignore rules cover common local files and Android artifacts. They do not protect tracked files or remove history. Keep raw reports private.

## Map review

On 12 December 2026 the owner approved evaluating MapLibre Native with `AndroidView`, OpenGL ES and OpenFreeMap, then examining seven native security advisories and the feasibility of packaging Liberty and Dark. The [technical record](DATA_SOURCES.md#planned-in-app-map) covers alternatives, evidence and limits. The review changed documentation only. No Gradle tasks, APK installation or device checks were performed.

The subsequent desktop check reproduced HTTP 403 with Cloudflare error 1010 using Python's default client identification. A descriptive test User-Agent yielded HTTP 200 for TileJSON and both styles. Liberty and Dark matched the reviewed templates after host substitution. Nine resource URLs returned HTTP 200 to HEAD requests. This establishes desktop reachability for the sample. Android access, decoding and rendering were untested at that stage.

**Approved on 12 December 2026.** The owner chose a debug-only experiment in the existing app on `feature/map`. Step 2A adds the [dependency, checksums and manifest rules](DATA_SOURCES.md#debug-map-dependency). The owner accepted residual FreeType risk for this experiment only. **Repeat the [security review](DATA_SOURCES.md#native-security-review) before public distribution of any build containing MapLibre.** The owner also approved a [first-use notice](SPEC.md#map) before contacting OpenFreeMap. No map SDK initialization, provider requests or UI changes are part of step 2A.

**First attempt at `8c4c824`.** The owner's build stopped at `:app:processDebugNavigationResources` while resolving `debugRuntimeClasspath`. The local report identified 17 missing checksums and no mismatches. The [verified SHA-256 additions](DATA_SOURCES.md#debug-map-dependency) cover every file in that report. Packaging, tests and lint did not run.

**Retry at `397eed8`.** The owner passed `:app:processDebugNavigationResources`. Dependency verification stopped `:app:checkDebugDuplicateClasses` on two missing Kotlin 1.8.21 JAR checksums. The report identified no checksum mismatch or duplicate class. Both [JARs](DATA_SOURCES.md#debug-map-dependency) are now pinned.

**Successful retry at `c846f9a`.** The owner's strict build passed duplicate class checking and produced both debug APKs. The two standalone nearby checks passed, including 39 stations with complete coverage, 34 with partial coverage, cancellation and the single regional request for Sardinia. Gradle reported `testDebugUnitTest NO-SOURCE`. No instrumentation run was reported. The local debug lint XML showed zero errors and the three deferred warning categories (Gradle, Compose BOM and launcher icon). See the [package inspection](DATA_SOURCES.md#debug-map-dependency) for permissions, ABIs, size and the separate native stripping warning.

**Release runtime check.** At `d136e9d` the owner ran the strict dependency report below. Filtering for MapLibre, failed resolutions and build success returned only the success line. This completes the step 2A dependency checks. The command did not produce a release APK or measure its size.

```sh
./gradlew --dependency-verification strict --console=plain :app:dependencies --configuration releaseRuntimeClasspath
```

**Repeat debug checks.** The heap override applies only to the build invocation.

```sh
./gradlew '-Dorg.gradle.jvmargs=-Xmx2g -XX:MaxMetaspaceSize=1g -Dfile.encoding=UTF-8' \
  --dependency-verification strict --console=plain --warning-mode all \
  :app:assembleDebug :app:assembleDebugAndroidTest :app:test :app:lint \
  :app:checkNearbyStations :app:checkNearbySearch
./gradlew --dependency-verification strict --console=plain :app:dependencies --configuration debugRuntimeClasspath
```

Expect `org.maplibre.gl:android-sdk-opengl:13.8.1` only in debug, no Vulkan SDK and no `org.maplibre.gl` components in release. Check both graphs for unresolved dependencies and unexpected version changes. If strict verification stops, verify each missing file against its repository before adding any pins. Keep the report private.

After a successful build, use [apkanalyzer](https://developer.android.com/tools/apkanalyzer) from the Android SDK command-line tools to check the packaged result.

```sh
apk=app/build/outputs/apk/debug/app-debug.apk
apkanalyzer manifest permissions "$apk"
apkanalyzer files list "$apk" | grep 'libmaplibre[.]so$'
apkanalyzer apk file-size "$apk"
```

Expect `ACCESS_NETWORK_STATE` and no `ACCESS_WIFI_STATE`. Check that the existing Internet and location permissions remain unchanged. Compare the packaged libraries with the four AAR ABIs (arm64-v8a, armeabi-v7a, x86 and x86_64). Record the APK size and compare lint with the [verified baseline](#lifecycle-verification). Share only anonymized summaries.

### Debug style checks

The owner approved step 2B. [Liberty, Dark and their notices](DATA_SOURCES.md#debug-style-assets) are in `app/src/debug/assets/map`. The offline checker verified the six source files. In-memory ZIP tests accepted matching assets and rejected missing, unexpected, duplicate and modified entries. The earlier step 2A APK correctly failed the check because it predates the assets.

**Verified at `5806686`.** The owner reported a successful build, both standalone nearby checks and six matching files in both source and APK. A local repeat of the checker confirmed the result. The debug lint XML showed zero errors and the three deferred warning categories. No device test was reported.

To repeat the check after a [strict debug build](#map-review), run from the project root.

```sh
python3 -B tools/check_map_assets.py --apk app/build/outputs/apk/debug/app-debug.apk
```

Expect six matches for the source directory and six for the APK. No installation or provider access is required. Rendering, on-screen attribution and runtime network restrictions remain untested.

### Debug OkHttp checks

**First attempt at `bf06f4b`.** The owner's strict build with OkHttp 4.12.1 stopped at `:app:processDebugNavigationResources` while resolving `debugRuntimeClasspath`. The report identified one missing checksum for `kotlin-stdlib-jdk7-1.9.10.pom`. The verified SHA-256 is now pinned. This failure did not establish an OkHttp compatibility problem.

**Successful build at `2684bc1`.** The owner reported a successful build and six matches for both the source and APK assets. The dependency reports confirmed [OkHttp 5.5.1](DATA_SOURCES.md#debug-okhttp-dependency) and its Android variant on both debug classpaths. Gradle selected 5.5.1 over MapLibre's 4.12.0 request at runtime. The release runtime report found no OkHttp dependency. Local checks confirmed the APK assets and the same three deferred lint warnings with no errors.

To repeat these checks, run the [strict debug build, tests and lint](#map-review), then the [asset check](#debug-style-checks) and inspect dependency selection from the project root.

```sh
for configuration in debugCompileClasspath debugRuntimeClasspath releaseRuntimeClasspath; do
  ./gradlew --dependency-verification strict --console=plain :app:dependencyInsight \
    --configuration "$configuration" --dependency com.squareup.okhttp3 || break
done
```

**Device results on 13 December 2026.** The owner had uninstalled the previous app before installing both APKs built at `2684bc1`. The [settings and Room suites](#settings-repository-checks) both returned success (code `-1`). The settings repository, settings ViewModel and last-search cache checks passed. The owner also confirmed normal operation and that settings persisted after closing and reopening the app. The Room suite uses disposable databases. This run could not test retention of the previous installation's data.

**Next in-place update.** Keep the app installed, save a complete search and note the selected preferences. After updating, launch from a stopped state with connectivity and location disabled. Check that the preferences and search are restored without a permission prompt or a new location lookup. This offline scenario was not separately confirmed for `2684bc1`.

### Debug map resource checks

The owner approved step 2C.2 on 13 December 2026. The [policy](DATA_SOURCES.md#debug-map-resource-policy) lives in the debug source set under `data.map`. The [standalone JVM check](../app/src/testDebug/java/com/dado/prezzicarburante/data/map/MapResourcePolicyCheck.kt) reads the two bundled styles, checks their source declarations and font stacks, and exercises allowed and rejected requests. It uses the previously observed tile version and a synthetic alternative to check that one session cannot use another version. No provider connection, device, SDK initialization or installation is required.

All six source assets matched the reviewed hashes. An offline Python comparison checked the patterns against both styles, the observed vector template, tile coordinate formats and all 256 glyph blocks for each listed face. At `13b125a` the owner reported a successful build and a passing `:app:checkMapResourcePolicy`. No separate lint counts or device checks were reported.

### Debug map HTTP checks

The owner approved step 2C.3 on 13 December 2026. The [HTTP client](DATA_SOURCES.md#debug-map-http-client) is confined to debug. The [JVM check](../app/src/testDebug/java/com/dado/prezzicarburante/data/map/MapHttpClientCheck.kt) supplies an in-memory transport to the application interceptor logic. It exercises request isolation, header filtering, status and media types, length mismatches, gzip expansion, TileJSON, sprite indexes, PNG framing and PBF envelopes. It does not initialize MapLibre, open sockets or run the Android network stack. The actual TLS connection, redirects on the wire, cancellation, timeout behaviour and rendering remain untested.

Static checks confirmed the six source asset hashes, the standalone task entry point and the absence of app calls to `openMapSession`. An independent Python check inspected the synthetic JSON, PNG and gzip examples.

**Verified at `028f477`.** The owner reported a successful build with passing `:app:checkMapResourcePolicy`, `:app:checkMapHttpClient`, `:app:checkNearbyStations` and `:app:checkNearbySearch`. These standalone tasks run separately from `:app:test`. Gradle reported `NO-SOURCE` for `:app:testDebugUnitTest`. The local debug lint XML contained no errors and only the three deferred warnings. No installation or rendering test was reported.

### Debug map storage review

The [step 2C.4 review](DATA_SOURCES.md#debug-map-storage-and-logging-review) at `f3f8d9a` identified early database initialization and automatic legacy cache cleanup. The owner approved the [scoped directory lookup and privacy controls](DATA_SOURCES.md#debug-map-privacy-controls) on 13 December 2026. They apply only to debug. The app has no entry point that invokes them yet.

Static inspection confirmed the 20 method and callback signatures used from the pinned MapLibre archive, the order of the checks before TileJSON and the six reviewed asset hashes. The dependency declarations and manifests are unchanged.

The [JVM check](../app/src/testDebug/java/com/dado/prezzicarburante/data/map/MapPrivacyCheck.kt) uses isolated files in the Gradle task's temporary directory and a simulated SDK. It checks misplaced databases and sidecars, directory mismatches, refusal of the notice, setup order, repeated entry, initialization outside the guard, error paths, pending callbacks, cancellation and concurrent callers. It never uses the phone, MapLibre native libraries or a provider connection.

**Verified at `e50cc77`.** The owner reported a successful build and passing resource policy, HTTP, privacy and both nearby checks. The local debug lint report showed zero errors and the three deferred warning categories. All six reviewed assets matched the sources and the existing debug APK. No device test was reported.

**Future device checks.** Verify cold and warm starts, declined and accepted notices, the actual database path, zero ambient caching, no offline regions, and no files in the default locations. Check journal and log output for sensitive values after success and failure. Report anonymized results only. Confirm that the list remains available on failure. Keep the current installation for the [offline restoration check](#debug-okhttp-checks).

### Debug map session checks

The owner approved step 2C.5 on 13 December 2026. The [combined JVM check](../app/src/testDebug/java/com/dado/prezzicarburante/data/map/MapSessionCheck.kt) exercises the [session opening sequence](DATA_SOURCES.md#debug-map-session-check) with the bundled styles, a simulated SDK and an in-memory implementation of OkHttp calls. It checks that privacy failures prevent metadata access and that invalid responses or cancellation prevent creation of the rendering client.

At `bd4999f` the owner reported a successful build and passing `:app:checkMapSession`. The available debug lint XML showed zero errors and the three deferred warning categories. No rendering test was reported.

### Debug map preview

The owner approved step 2D on 13 December 2026. The [debug preview](DATA_SOURCES.md#debug-map-preview) uses `feature.map` with AndroidView, the public Arese test point and the two local styles. The [notice](SPEC.md#map) is per activity session and can be reset in Settings. No change was made to permissions, dependencies, Room or DataStore.

The owner reported a successful build, a passing `:app:checkMapSession` and six matching files in both source and APK at `63d7b12`. Local checks confirmed the [debug package and lint results](DATA_SOURCES.md#debug-map-package-verification). Release Kotlin compilation is included in the repeat command below. A fresh release APK was not verified.

For step 2D, run all six standalone tasks explicitly. Gradle can report `NO-SOURCE` for `:app:testDebugUnitTest` because these checks have their own entry points. No installation, location or provider connection is required.

```sh
./gradlew '-Dorg.gradle.jvmargs=-Xmx2g -XX:MaxMetaspaceSize=1g -Dfile.encoding=UTF-8' \
  --dependency-verification strict --console=plain --warning-mode all \
  :app:checkMapResourcePolicy :app:checkMapHttpClient :app:checkMapPrivacy :app:checkMapSession \
  :app:compileReleaseKotlin \
  :app:assembleDebug :app:assembleDebugAndroidTest \
  :app:test :app:lint :app:checkNearbyStations :app:checkNearbySearch
```

Repeat the [APK asset check](#debug-style-checks) after the build. Do not infer successful Android rendering from a passing JVM check.

### Debug map device checks

**Step 2E approved on 13 December 2026.** The owner reported that the Settings and Room suites passed and confirmed that the saved search and preferences survived the in-place update. The owner also reported that the manual map checks passed. The [storage and log observations](DATA_SOURCES.md#debug-map-package-verification) matched expectations at both checkpoints.

**Readability follow-up.** The owner found the Dark style difficult to read and requested a light map even in dark mode. The [debug preview](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapScreen.kt) now always selects Liberty. At `26cc538` the owner reported a successful build, six verified assets and correct light rendering with light, dark and system themes. The local asset check also matched all six files in source and APK. The available debug lint report showed zero errors and the three deferred warnings.

**Original step 2E procedure.** The following checks apply to the two debug APKs from `63d7b12`. The [owner-run helper](../tools/check_map_device.py) needs Python 3 and one authorized ADB target. The helper is independent of the APKs. No rebuild is needed for the helper alone. Keep raw logs, screenshots, paths and device details private.

1. Keep the existing app installed. Save a complete municipality search for a public reference such as Arese and note the preferences privately. Disable connectivity and location. Update both APKs [in place](https://developer.android.com/tools/adb) and run the existing Settings and Room suites. Stop if installation or either suite fails. Do not uninstall, grant permissions or clear app data to work around an error.

```sh
adb install -r -t app/build/outputs/apk/debug/app-debug.apk &&
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk &&
python3 -B tools/check_map_device.py suites
```

2. Open the updated app offline. Confirm that settings, the previous list and its filters are restored. Read “Licenze” offline in Settings under map credits. Open “Mappa” and choose “Torna alla lista”. Check that the list is unchanged and there was no location prompt. With the app still open, run the following check before the first acceptance on this installation.

```sh
python3 -B tools/check_map_device.py before
```

3. Expect no map directory or database on this first run. Stop on a storage conflict or log match. If already accepted on this installation, report that the baseline is unavailable. Resetting consent does not remove a database. Do not delete anything to recreate the baseline.
4. Keep location disabled. Accept the notice while offline, check the failure and return path, then reconnect and retry at the public Arese reference point. Loading reveals the IP address and viewed area to OpenFreeMap or its CDN. Avoid personal areas. Confirm that roads and labels render in both light and dark themes. Check zoom, rotation, Back, settings, tab switches, background and return. Check the three credits and the offline notices. Opening external links is optional and contacts their respective sites. Verify that losing and restoring connectivity does not require Wi-Fi state permission.
5. In “Impostazioni”, reset the map decision. Reopen “Mappa” and confirm that the notice appears again. Return to the list and run the following check before closing or restarting the process.

```sh
python3 -B tools/check_map_device.py after
```

6. Report only the fixed summaries and which manual checks passed or failed. Review unexpected files, retained rows or log matches before proceeding. An unavailable check remains unverified. Read the [limits of these observations](DATA_SOURCES.md#debug-map-package-verification). The subsequent approval covers the offline results function only.

### Debug map search results

**Step 3A approved on 13 December 2026.** The [debug function](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapSearchResults.kt) reads the active search forms. A separate Room read could show an older search because partial nearby results remain in memory. See the [selection and privacy rules](DATA_SOURCES.md#active-list-results-for-the-map). No UI, release code, dependency, permission or schema changed.

The [offline check](../app/src/testDebug/java/com/dado/prezzicarburante/feature/map/MapSearchResultsCheck.kt) uses the existing Arese fixtures. It covers restored nearby results during municipality initialization, visible results during refresh or failure, edited filters, both orderings, incomplete coverage, empty responses, missing coordinates and return to the municipality list. It constructs form values directly and does not exercise Android lifecycle or Room restoration.

An independent local calculation on the fixtures matched the reference sets of 39 IDs with full coverage and 34 without VA. Ordering by price differed from ordering by distance in both cases. This only checks the input data and expectations. At `b00eace` the owner reported a successful build and passing `:app:checkMapSearchResults`. The available debug lint report showed zero errors and the three deferred warnings. Run the standalone tasks explicitly, including `:app:checkMapSearchResults` registered in the [app build script](../app/build.gradle.kts).

```sh
./gradlew '-Dorg.gradle.jvmargs=-Xmx2g -XX:MaxMetaspaceSize=1g -Dfile.encoding=UTF-8' \
  --dependency-verification strict --console=plain --warning-mode all \
  :app:assembleDebug :app:assembleDebugAndroidTest :app:compileReleaseKotlin :app:test :app:lint \
  :app:checkNearbyStations :app:checkNearbySearch :app:checkMapResourcePolicy \
  :app:checkMapHttpClient :app:checkMapPrivacy :app:checkMapSession :app:checkMapSearchResults
```

### Debug map camera

**Step 3B, 13 December 2026.** The owner requested automatic framing. The [debug tab](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapTab.kt) observes the existing activity search models while “Mappa” is open. The [screen](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapScreen.kt) waits for results and session acceptance before starting the [preview](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapPreview.kt). The [notice](../app/src/debug/res/values/map.xml) in the map and Settings explains the nearby area disclosure. No changes were made to release, dependencies, permissions, storage or HTTP policy.

The extended `:app:checkMapSearchResults` covers pending searches, missing and out-of-projection locations, single and coincident points, order-independent bounds and partial coverage. An independent fixture calculation identified the northern, eastern, southern and western stations as 60037, 8741, 36375 and 63490. Without VA only the northern limit changes, to 35748. The [camera implementation](DATA_SOURCES.md#station-camera) uses the SDK for the final fit. Offline tests cannot verify native layout or rendering.

**Owner results at `8bff18a`.** The owner reported a successful build, passing `:app:checkMapSearchResults` and six verified assets. The local APK and source hashes also matched. The available debug lint report showed zero errors and the three deferred warnings. The owner confirmed nearby framing and the empty-result message with a return to the list. A municipality search showed a different continent. Station markers are outside step 3B. Other device cases remain unconfirmed.

**Original issue.** The [initial investigation](DATA_SOURCES.md#municipality-framing-investigation) could not isolate the cause. The owner approved a [temporary diagnostic](#temporary-map-diagnostics) to compare the input, requested centre and initial view. The [follow-up](#municipality-framing-checks) changes the debug map only. Price markers remain pending.

**Repeat procedure.** Repeat the [strict build and standalone checks](#debug-map-search-results), including the expanded `:app:checkMapSearchResults`. Verify the six assets and update in place.

```sh
python3 -B tools/check_map_assets.py --apk app/build/outputs/apk/debug/app-debug.apk &&
adb install -r -t app/build/outputs/apk/debug/app-debug.apk
```

1. Use public municipality searches. Verify that changing filters with no matching saved results offers a return to the list. Empty results should also leave the map unloaded. Check “Licenze” offline in Settings.
2. With location disabled and usable results, read the updated notice. Decline and check the same list. Accept and verify that two distant municipalities open in their respective areas. Check a single station if available. Price markers are outside this step.
3. Pan, zoom, rotate and switch tabs. Check the linked credits, light basemap, return to the same list, offline failure and retry after reconnection. Reset acceptance in Settings and confirm the notice reappears with usable results.
4. Only use nearby results if comfortable disclosing that area. Keep locations, distances, screenshots and logs private. Report which cases were verified. See [step 3C](#debug-map-price-markers) for the later marker checks.

### Temporary map diagnostics

**Historical, step 3B.1.** At `8a1e4e5` the owner reported one extreme extent with a zero pair and two less pronounced offsets. Both centres aligned and the area fit the screen in all three cases. See the [anonymized analysis](DATA_SOURCES.md#municipality-framing-observations). Step 3C.2c removed these observations from the app.

### Municipality framing checks

**Historical, step 3B.2.** The owner approved [zero-pair exclusion and a narrower initial fit](DATA_SOURCES.md#initial-municipality-fit). Step 3C.2c keeps the exclusion and always uses the complete bounds.

**Offline evidence.** A separate Python comparison evaluated the four-extreme strategy against trying every individual omission. Both agreed in both input orders on 11,220 small grid combinations with repeated positions, 3,000 seeded random sets and three public province fixture sets. The comparison also checked both sides of the 60% threshold and equality. This validates the decision rule independently.

**Results at `2ae9670`.** The owner reported a successful build, passing `:app:checkMapSearchResults` and six verified assets. On the device the maps were correctly centred and “Mostra tutti” worked. Local inspection also matched the six source and APK assets. The available debug lint report showed only the three deferred warning categories. See the [distinction between search radius and map framing](SPEC.md#map).

### Debug map price markers

**Step 3C approved on 13 December 2026.** The [debug screen](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapScreen.kt) identifies the fuel and price criterion. See the [display rules](SPEC.md#map) and [implementation and privacy review](DATA_SOURCES.md#local-station-prices).

**Local evidence.** Static checks covered resource references in both variants, all six source hashes, MapLibre projection and listener signatures in the cached Android library, setup order and listener removal. An independent Python calculation on the public fixtures verified the minima and thousandth precision for 39 stations with full coverage and 34 without VA. A separate simulation checked placement bounds and spacing for 40,000 candidate labels across four viewport sizes. These checks do not execute the Kotlin or exercise the Android renderer.

The [extended offline check](../app/src/testDebug/java/com/dado/prezzicarburante/feature/map/MapSearchResultsCheck.kt) covers both service offers, individual filters, unknown service, a different fuel, missing prices, ties, formatting and unit selection. It also checks both nearby orderings, partial coverage, excluded coordinates, a distant station and label collisions, edges and resets.

**Results at `917aa7a`.** The owner reported a successful build, passing `:app:checkMapSearchResults` and six verified assets. The owner confirmed correct prices and a working map on the device. Individual cases below were not reported separately. The source and available debug APK matched all six reviewed hashes on recheck. The local debug lint XML contains zero errors and four warnings. Alongside the [three deferred categories](#owner-decisions-after-the-lint-review), ViewConstructor flags the callback constructor of [MapPriceOverlay](../app/src/debug/java/com/dado/prezzicarburante/feature/map/MapPriceOverlay.kt). The preview constructs it programmatically. Review the tooling constructor in a separate code step. No suppression or additional deferral was approved.

**Repeat procedure.** Run the [strict build, lint and standalone checks](#debug-map-search-results) including `:app:checkMapSearchResults`, then the [APK asset check and in-place update](#debug-map-camera). Keep the installed app and its saved data.

1. With location disabled, search a public municipality. Decline the notice, then reopen and accept. Compare prices with the list for “Self-service”, “Servito” and “Entrambi”. Check the minimum per station, decimal comma and units, including methane if available. Check a restored search and any missing-price or missing-location cases available.
2. Compare a dense and a sparse result. Pan, zoom, rotate and return from the background. Check alignment after gestures stop, smoothness during movement, readable labels, distant stations in the initial view and all three credits. Check light and dark app themes. Labels may overlap dots and coincident stations may need the list.
3. Switch results, verify the empty state and retry after a network failure. If comfortable disclosing the area, compare nearby results in both orders and any partial warning. Report only anonymous outcomes. Keep private locations, distances, screenshots and logs off the repository.

### Municipality membership handoff

**Step 3C.1, 13 December 2026. Documentation only.** The owner reported an outlying price after “Mostra tutti” and requested a clear separation between municipality and radius searches. The [public data review](DATA_SOURCES.md#municipality-membership-review) reproduces the discrepancy with municipal, provincial and regional requests. The current camera works on the supplied points. The existing municipality search already omits the radius. The owner also requested a [relative price colour scale](SPEC.md#map).

The owner approved checking [MIMIT town membership and ISTAT containment](DATA_SOURCES.md#candidate-policies-for-municipality-searches) together. This cannot recover stations assigned to a different town. A wider query recovers some omissions and can also import misplaced points. The [initial size trial](DATA_SOURCES.md#municipal-geometry-and-size-trial) is an in-memory estimate. No new asset, dependency, endpoint, permission, storage change or production filter was introduced.

1. The owner confirmed the [municipal filter rules](#municipal-filter-handoff) for missing positions, border points and old snapshots. Separate the [two search modes](SPEC.md#separation-of-search-modes) without starting location access on mode selection. Test list, map, saved search, retry and empty results together.
2. Step 3C.3 implements the price scale over the eligible map results.
3. Steps 3D and 3E add selection and the station card. See the [current handoff](#current-handoff) for the tap chooser and list synchronization.

### Municipal compression handoff

**Step 3C.1b, 13 December 2026. Documentation only.** The owner approved the [dual membership rule](SPEC.md#separation-of-search-modes) and a compression comparison. The [in-memory study](DATA_SOURCES.md#shared-municipal-boundaries) compared ten encodings of the detailed ISTAT layer. It checked the source hashes, both municipal unions, reconstruction from shared arcs, block decompression and membership of 23,882 public points. The last three millimetre-grid simplification cases were rerun after an interrupted session. No raw files or test programs were added to the repository.

**Proposed choice.** Keep all vertices on a 1 mm grid. Estimated storage including indexes is 17.02 MiB. All reference memberships matched. Every smaller tested variant changed at least one point. The exact coordinate representation needs 24.02 MiB. The [package comparison](DATA_SOURCES.md#shared-municipal-boundaries) uses an existing debug APK. Final release size, random access in an installed APK and device memory use remain unverified. No new Gradle build, lint run or device test was performed.

**Decision.** The owner approved the 17.02 MiB representation with all vertices rounded to millimetres. Step 3C.2 covers generation and verification only.

### Municipal asset handoff

**Step 3C.2, 13 December 2026.** The [generator and binary format](DATA_SOURCES.md#packaged-municipal-boundaries) use only the detailed ISTAT archive and the existing catalogue. The main asset and [notice](../app/src/main/assets/municipalities/NOTICE.txt) apply to debug and release. Gradle keeps the individually compressed blocks seekable by requesting uncompressed packaging for the dedicated extension. No new dependency, permission, HTTP request, ABI change, runtime reader, UI change or cache migration was introduced.

**Desktop results.** Two generations produced the same 17,847,948 bytes. The offline verifier decoded the 606 blocks and checked 25,040 arcs, 8,872 closed rings and all 7,894 catalogue codes. All 6,968,899 reconstructed vertices matched the rounded source in order, including holes, islands and both unions. Eight tests passed for metadata and corruption, invalid offsets, decompression bounds, integer decoding, ring direction and connectivity, nesting and simulated APK entries with and without outer compression.

A separate in-memory replay read only the indexed blocks for each current municipality. Using the [same public registry and projection](DATA_SOURCES.md#shared-municipal-boundaries), all 23,882 membership sets matched the detailed source. This includes 23,867 points in one municipality and 15 outside all polygons. The three public cases 55979, 35355 and 7261 matched the [Friuli observations](DATA_SOURCES.md#public-comparison-in-friuli-venezia-giulia). Block counts per municipality were three at the median, six at the 95th percentile and twelve at most. This is a desktop comparison on a single snapshot. The registry was not stored or used as a generation input.

**Owner results at `4b9870e`.** The owner reported a successful strict build, tests and lint. The standalone boundary digest, catalogue, three nearby checks and five debug map checks passed. The ordinary debug unit test task reported no sources. The owner confirmed all eight Python tests, the verified geometry, uncompressed MCB1 packaging and all six map assets. Rechecking the available APK confirmed the geometry, catalogue, notice, storage method and six map assets. It measured 103,150,958 bytes for this multi-ABI debug build. Debug lint XML showed zero errors and the [same four warning categories](#debug-map-price-markers).

**Repeat procedure.** From the root, run the following with the installed Android SDK. The Gradle task checks the pinned asset digest. The Python verifier checks the geometry and inspects the actual APK entries. The upstream ZIP is only needed for [regeneration or a full source comparison](DATA_SOURCES.md#packaged-municipal-boundaries).

```sh
./gradlew '-Dorg.gradle.jvmargs=-Xmx2g -XX:MaxMetaspaceSize=1g -Dfile.encoding=UTF-8' \
  --dependency-verification strict --console=plain --warning-mode all \
  :app:assembleDebug :app:assembleDebugAndroidTest :app:compileReleaseKotlin :app:test :app:lint \
  :app:checkMunicipalityCatalogue :app:checkMunicipalityBoundaries :app:checkNearbyAreas \
  :app:checkNearbyStations :app:checkNearbySearch :app:checkMapResourcePolicy \
  :app:checkMapHttpClient :app:checkMapPrivacy :app:checkMapSession :app:checkMapSearchResults &&
python3 -B tools/test_municipality_boundaries.py &&
python3 -B tools/check_municipality_boundaries.py --apk app/build/outputs/apk/debug/app-debug.apk &&
python3 -B tools/check_map_assets.py --apk app/build/outputs/apk/debug/app-debug.apk
```

No installation or device data is needed for the packaging check. The final release size and on-device lookup costs remain unknown.

### Municipal reader handoff

**13 December 2026. Reader and offline tests only.** The owner approved the next step after the packaged asset checks. The [reader and point classification](DATA_SOURCES.md#kotlin-municipal-boundary-reader) use the existing municipality data package. No search, UI, Room, settings, asset, permission or dependency changed. The new [standalone JVM check](../app/src/test/java/com/dado/prezzicarburante/data/municipality/MunicipalityBoundaryReaderCheck.kt) is registered in the [app build script](../app/build.gradle.kts). It runs separately from the ordinary test task and depends on the reviewed asset checksum.

**Local evidence.** An independent desktop decoder calculated the expected geometry digest for all 7,894 codes. A second replay rounded station positions to millimetres and compared the resulting memberships against the original detailed source. All 23,882 sets agreed in the [public comparison sample](DATA_SOURCES.md#shared-municipal-boundaries). The Python replay uses the same series as the Kotlin projection and does not execute Kotlin. The existing eight Python tests passed again.

**Owner results at `f1711ea`.** The owner reported a successful build, a passing `:app:checkMunicipalityBoundaryReader` and all assets verified. The available debug lint report contained only the previous four warning categories. For a targeted repeat use the following command.

```sh
./gradlew '-Dorg.gradle.jvmargs=-Xmx2g -XX:MaxMetaspaceSize=1g -Dfile.encoding=UTF-8' \
  --dependency-verification strict --console=plain --warning-mode all :app:checkMunicipalityBoundaryReader
```

This task reads a local file. It cannot verify Android descriptor offsets, on-device performance or lifecycle handling.

### Municipal filter handoff

**Step 3C.2a, 13 December 2026.** The owner approved the [selection and persistence rules](DATA_SOURCES.md#municipal-result-filter). The same offline check now runs after offer matching and before a restored municipality result becomes visible. The [list and debug map](SPEC.md#separation-of-search-modes) share checked rows and transient exclusion counts. Total exclusion preserves the previous snapshot. Room v3, nearby searches, map consent, assets, permissions and dependencies remain unchanged.

**Checks added.** The standalone [filter check](../app/src/test/java/com/dado/prezzicarburante/feature/search/MunicipalityFilterCheck.kt) covers real fixture order, one boundary load, a synthetic edge through the projected Arese reference, a point one millimetre outside, unavailable positions, total exclusion, an empty response, read failure and cancellation. The [map check](../app/src/testDebug/java/com/dado/prezzicarburante/feature/map/MapSearchResultsCheck.kt) checks counts, markers, empty and error states and isolation from nearby results. These tasks run separately from the ordinary test task.

The [Room suite](../app/src/androidTest/java/com/dado/prezzicarburante/data/cache/MunicipalitySearchCacheCheck.kt) uses the installed asset with a disposable database and offline transport. It covers mixed results, total exclusion, read failure, original timestamps, legacy lookup, invalid stored coordinates, fallback and unresolved snapshots. The [paired test](../app/src/androidTest/java/com/dado/prezzicarburante/data/cache/PairedMunicipalitySearchCheck.kt) uses the reader's two interior chord probes converted to WGS84 for the synthetic records. The nearby tests guard against municipal reads during restoration.

**Local evidence.** The eight Python tests passed. Rechecking the existing APK confirmed the uncompressed boundary asset, catalogue, notice and six map assets. With a separate Python replay of the projection and decoded rings, the MI fixture had three points inside Arese (12065, 30892 and 37165). Both predecessor probes fell inside the combined territory. The two public outside points in the [Udine comparison](DATA_SOURCES.md#public-comparison-in-friuli-venezia-giulia) were outside and both provincial control points were inside. These checks use the existing data and do not exercise the new Kotlin code. The APK and lint report inspected during that step predated the integration.

**Owner report at `7874e88`.** The map and nearby radius worked on the phone. [DA CONFERMARE] Separate results for the full check list at that revision.

### Verification commands

Run from the repository root after code changes. Compare lint with the [latest debug lint report](#current-handoff).

```sh
./gradlew \
  --dependency-verification strict --console=plain --warning-mode all \
  :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease :app:test :app:lint \
  :app:checkMunicipalityCatalogue :app:checkMunicipalityBoundaries \
  :app:checkMunicipalityBoundaryReader :app:checkMunicipalityFilter \
  :app:checkNearbyAreas :app:checkNearbyStations :app:checkNearbySearch \
  :app:checkMapResourcePolicy :app:checkMapHttpClient :app:checkMapPrivacy \
  :app:checkMapSession :app:checkMapSearchResults &&
python3 -B tools/check_municipality_boundaries.py --apk app/build/outputs/apk/debug/app-debug.apk &&
python3 -B tools/check_map_assets.py --apk app/build/outputs/apk/debug/app-debug.apk
```

Update in place and run the offline device suites. Keep the installation and its data.

```sh
adb install -r -t app/build/outputs/apk/debug/app-debug.apk &&
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk &&
python3 -B tools/check_map_device.py suites
```

To repeat just the sequence, run `python3 -B tools/check_map_device.py suites` without reinstalling. The [helper](../tools/check_map_device.py) checks Settings first, then Room. Each requires all expected messages and a final success code. It stops on the first failure without retrying. The device filters instrumentation output before returning a fixed category. Share only the summary. Test the filters offline with `python3 -B tools/test_map_device.py`.

If Android cannot find the target app but the test APK is present, repeat only `adb install -r -t app/build/outputs/apk/debug/app-debug.apk` and rerun the suites. The helper distinguishes a missing target from missing runner information when Android supplies the corresponding [startup reason](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/services/core/java/com/android/server/am/ActivityManagerService.java#14474). A generic launch failure alone does not establish either cause. Keep app data intact.

1. If a municipality search was saved before the update, launch offline first. Verify filters, original time, eligible rows or the specific explanation. A saved nearby search should reopen unchanged. No location prompt should appear on startup.
2. With location access disabled, search Udine for standard petrol and self-service. Compare the list, prices and map counts after consent. If the public response is unchanged, 34 of 36 stations qualify and the Cervignano and Pozzuolo points are absent from the list and the map. Counts can change with MIMIT data. Recheck a paired municipality and an empty search.
3. Reopen offline after a mixed result. The eligible rows and acquisition time should survive. Counts from the earlier live response should be gone. A failed refresh should retain matching checked rows. Change filters and confirm that stale rows and warnings clear.
4. Check a municipality with geographically separated stations. Verify all eligible stations fit on opening, including isolated stations. Zoom in to compare overlapping prices. Check rotation, tab switches, both compact credits, offline failure and retry. Confirm “Mostra tutti”, its warning and “Diagnostica” are absent, including on failure.
5. Confirm no radius in municipality search, no diamond or municipal legend and retained notice choice. Open “Vicino a me” and check [defaults and overrides](#search-defaults). Check Back without submitting, then reopen. No location access or previous municipal markers should appear in nearby mode before submission.
6. Submit with “Cerca entro … km”. Verify denial and retry. In an area suitable for sharing with the provider, check the precise blue dot or approximate ring. A restored search must show no position marker.
7. Compare prices against the list for all service filters. Check stars for all tied minima, larger minimum dots, the colour progression, grey missing prices and the settings guide. Check a single price level where available. Pan the cheapest station off screen, zoom and change nearby sort order. Remaining markers must retain their colours. Verify contrast and label spacing in light and dark themes.
8. Tap an individual price, then an isolated station dot, including one whose label was hidden. Check the ring, outline, price colours and minimum star. Tap again and tap empty space to clear. Test crowded and sparse views, edge labels and the blue reference. The card should open without a full detail dialog, lookup or recentering.
9. Pan, pinch and double-tap to zoom. Verify selection follows its station without accidental changes or stale targets. Check that Back returns to the list and a recreated preview or different search opens unselected. Check the guide in Settings.
10. Compare the card with the list for municipality and nearby results, including distance sorting and a restored search after reconnecting. Check both individual service filters and “Entrambi”, the first price against the marker, units, address and station communication time. Check missing values where available.
11. In both themes, tap isolated dots in each half. Check that the sheet always enters from below. Compare the first badge colour and star with its marker. Check the mode beside each offer and “Entrambi” only with both present. Switch stations, close via the X and drag the handle down. Check scrolling in landscape and with larger text, gestures outside the sheet and the two compact links above the map. Check that the old footer is gone, all three full credits open from Settings and “Licenze” works offline. Press “Indicazioni” and verify the external destination. If no map handler is installed, check the error. After a lifecycle stop expect a fresh preview.
12. Set petrol to self-service in Settings, then select LPG. Without a prior LPG preference expect “Servito”. Change it to “Self + Servito”, reopen the app and check it persisted. Switch to methane and back to LPG. Confirm “Self-service” and “Self + Servito” respectively. Start a fresh municipality search and a fresh nearby search. Check switching to LPG, changing the radius and overriding the mode once. Confirm Settings remains unchanged. Save a complete LPG search using a manual override, reopen offline and verify the original filter and results. Report only anonymous outcomes. Do not send locations, logs or screenshots.

13. In a dense municipality verify individual coloured dots, the minimum star, no numbered circles and no counts beside prices. Tap a price near other dots for its card. Tap among close dots to open the chooser. Compare rows, prices, ties, missing values and units with the list. Repeat with nearby results sorted by distance. The chooser should stay price-ordered and never include the blue reference.
14. Pick a non-first row. Confirm the correct card, highlight and directions. Close it and repeat with coincident points if available. Check that tapping the same set again or moving the map dismisses the chooser. Zoom in and tap a now isolated point for its card. Check rapid taps, a replacement search, clipping near the blue reference, landscape, large text and both themes. Report only anonymous outcomes.

### Station detail device checks

1. Open a municipality result and a nearby result. Repeat offline with a restored search. Check the last communication time, filtered offers and disclosure. Wait and rotate. Expect no loading message or network error on opening.
2. Tap “Carica dettaglio completo” offline. Check that the search data remain visible after failure. Reconnect and verify that loading waits for “Riprova”. Check the original summary and all returned offers, units and validity dates or missing values. Disconnect again. Use “Riduci”, rotate and tap “Mostra tutti i carburanti”. Expect the same offers without loading. Close and reopen the same row. Expect only the original search offers and the explicit load button.
3. Check long labels, repeated service modes, large text, narrow screens, TalkBack, both palettes, scroll position and readable prices in both search modes.
4. Try a double tap and rotate during loading. Close during loading and open another row. Check that no previous response replaces it. Check “Indicazioni” and [“Mappa”](#list-to-map-device-checks) directly from the local sheet and try switching to the map during loading. Report only anonymous outcomes.
5. From a municipality or nearby map, select a station, pan and zoom. Tap “Dettagli”. Check the local offers, disclosure and absence of a redundant map action. Load the full offers explicitly and try “Riduci”. Dismiss with Back, the close action and a swipe in separate runs. Check that the selected card, map position and zoom remain unchanged. Repeat from the chooser and List. Close while loading, select another station and check that no stale offers appear. Test narrow widths, large fonts, both themes, TalkBack and offline retry.

### List to Map device checks

1. Use a public municipality with several results. Reset the map notice in Settings. Open a row in List, tap “Mappa” and decline the notice. Expect the same list without the detail sheet. Opening “Mappa” directly should have no pending selection.
2. Repeat through the detail sheet and accept. Choose a station near the edge of the results. Check that the selected ring is centred in the map space above the matching sheet. Verify the selected price and compact credits. Pan with the sheet open and check that the camera stays where released. Compare its offers with the search filters. Check an overlapping station if available. Use Back with the sheet open and verify the [highlighted row](#map-to-list-device-checks).
3. Close the sheet and move the map. The sheet should stay closed. Select a different station. Pan, zoom and rotate, then use the target. Expect the original List station at the initial zoom with north up. Leave Map and reopen the tab directly. Expect all stations to fit with no selection. Repeat the gestures and verify that the target now returns to the municipal fit. Check rotation and a background round trip. Try the map action after “Carica dettaglio completo” fails offline, then reconnect and retry map startup. Check “Indicazioni” separately.
4. If comfortable sharing the area with the provider, repeat for nearby results ordered by distance. On direct entry, the target should return to the original blue point or ring without a new location request. Check with an open card and with a chooser. On entry from List, expect the original station instead. A restored nearby search has no blue reference. Check that the target is absent on direct entry and available when opening a station from List. Check both themes and large text. Share only anonymized outcomes.

### Map to List device checks

1. Use a public municipality with several results. Select a station outside the previous list viewport and tap “Lista”. Check the correct title, address, border and “Selezionato sulla mappa” without a detail sheet. Scroll away and verify there is no second jump.
2. Repeat with Back, a fully visible row and a non-first choice from an ambiguous tap. Close the card or leave the chooser open before returning. Expect no highlight or automatic scroll in those two cases.
3. If comfortable sharing the area with the provider, repeat with nearby results sorted by distance, including a restored search. Change the sort order in List and check that the highlight follows the station. Verify that changing a filter, starting a search or resetting preferences removes it. Reopening Map starts unselected.
4. Check light and dark themes. Tap a list row and confirm the usual detail sheet still works. Report only anonymous outcomes.

### Map usability handoff

At `ae553df` the owner reported a successful build, both device suites passing and correct phone behaviour, including [notice persistence](DATA_SOURCES.md#map-notice-preference). That version centred the three attribution links in a full-width footer, since replaced by [compact map credits](DATA_SOURCES.md#map-attribution). Settings retains help and reset. The nearby origin stays in memory only. See [current decisions](#current-handoff) before changing any marker or control.

**Historical centre check.** A Python replay of the [reference algorithm](DATA_SOURCES.md#map-reference-points) found an interior point for every municipality. The signed centroid worked for 7,731 and the fallback for 163. This tested the geometry independently of Kotlin. The six map source assets matched their pins.

## Current implementation

- As implemented on `feature/android-bootstrap`, precise access requires a new fix from GPS, fused or network within 30 seconds. The owner approved a separate approximate path. After a short explanation, the app can use a fused or network fix up to ten minutes old. If none is available, it listens for up to six seconds. [Location selection and checks](DATA_SOURCES.md#nearby-area-requests)
- The owner reported successful build, tests and lint for the earlier strategy at `7566400`.
- Commit `ad1853a` removed the temporary location diagnostics from both build variants. The device timings below predate that cleanup.

## Earlier device observations

Two approximate lookups timed out after about 30 seconds under the earlier two-minute recency limit. Neither reached the station search. Reuse of a previous position after relaunch was suspected but unconfirmed.

On `2978e35`, the owner reported a slow search after switching to 50 km. All [five recorded lookups](DATA_SOURCES.md#nearby-area-requests) selected a position. In the last lookup a usable fix was already available, but the app waited 30 seconds for a newer one and then used the original fix. The trace ends before area selection.

On `a6ba32f`, two approximate lookups received only fixes older than eight minutes from fused and network. Both timed out. The owner approved precise access to investigate repeated lookups.

On `f8349bb`, the owner reported faster acquisition. With precise access, network supplied a new fix on both attempts. Both lookups took about five seconds. All three subscriptions stopped on each attempt. [Device timings](DATA_SOURCES.md#nearby-area-requests)

On `9bbbefd`, the owner reported that all tests passed. After closing and reopening the app, the owner saw saved municipality results but no previous nearby results. That version kept nearby results in the search ViewModel only.

## Last search and sorting

The owner reported a successful installation and `Last search cache check passed.` with code `-1` at `cf02ca5`. The [Room v3 migration](DATA_SOURCES.md#approved-extension-to-nearby-searches) ran against disposable v1 and v2 databases. The owner had uninstalled the earlier app, so the original cache was unavailable for an upgrade check.

- At `687a8e0` the owner confirmed that the municipality search remained unchanged after the update. The owner reported success at `4437ade` for nearby saving and all tests passed at `b92b583` for offline restoration. As approved, only a complete search, including an empty one, replaces the previous snapshot. Partial nearby results and warnings stay in memory.
- Commit `023020e` added [nearby sorting](SPEC.md#sorting) for current, partial and restored results. Price is the initial order. Distance uses unrounded values. The choice lasts for the session. Municipality results keep price order. The owner acknowledged the change without listing individual checks.

## Approved settings

The activity-scoped settings ViewModel connects the [settings screen](SPEC.md#settings) to [Preferences DataStore 1.3.0](DATA_SOURCES.md#preferences-datastore-review) (Apache-2.0). The repository saves theme, preferred fuel, nearby radius and service mode in `noBackupFilesDir` and handles read and write errors separately. Theme changes apply throughout the app after saving. The owner verified the [search defaults](#search-defaults) and the [replacement license link](#app-information) on the device.

## App information

The owner requested “Informazioni” after the warning fixes. `feature/settings/AboutContent.kt` uses installed package metadata and `res/values/about.xml`. The original debug output metadata had an empty version name. The compact “Versione app” row now shows “In sviluppo” in that case. Release versioning is unchanged. The repository link follows the public Git origin. The [credits](SPEC.md#settings) use the bundled ISTAT notices and the MIMIT dataset terms.

At `646ae78` the owner confirmed readability in both themes, persistent preferences and offline search restoration. Five links worked. The GNU link failed on the phone and a desktop HTTPS check could not reach that host. The replacement [project license](https://github.com/PicciHud/prezzicarburante/blob/main/LICENSE) returned HTTP 200 and the raw file matched the local `LICENSE` byte for byte.

At `4f811d3` the owner confirmed that the replacement GPL link works on the phone.

## Settings navigation

The owner approved manual constructor injection and manual Compose navigation. The existing factory creates `SettingsViewModel` with `SettingsRepository` and the application DataStore. `AppNavigation.kt` uses Material 3 bottom navigation with “Lista” and “Impostazioni”. It remembers the selected destination and uses a separate saveable state key for each section. Add “Mappa” between the two when the map is functional. No navigation or injection dependency was added.

At `f6329fc` the Gradle daemon log recorded a successful 26-second build. Lint reported zero errors and six warnings. The Gradle problems report still lists the plugin's `Configuration.setVisible` deprecation. The owner reported both instrumentation suites passing with code `-1` and successful manual checks. At that commit the three saved search preferences had no effect on searches.

To repeat the navigation checks, use a saved nearby list offline. Sort by distance, scroll down and open settings. Change only the theme. Check the system bar icons, rotate and return using Back. Repeat using the list tab. Verify the mode, filters, results, timestamp, sort and scroll position. Check Back from a station detail and from nearby search. Repeat tab switching with an edited municipality form and the keyboard open.

Check persistence after a cold start. Switching sections must not submit a new search. Open settings during location acquisition and check that returning shows an interruption without a new lookup. The Room suite now also checks cancellation, late permission callbacks and preservation of partial and restored results when leaving the list.

## Search defaults

`MainActivity` passes confirmed defaults to both search ViewModels. A first read error allows searches with the built-in defaults. Room restoration waits for DataStore to rule out a pending reset. The Room suite checks defaults, explicit filter selections, the submitted municipality fuel code, partial results, retries and restored lists with and without stations.

At `2d9e751` the owner reported a successful 32-second build and both in-place APK updates. The settings repository and ViewModel checks passed, as did the Room suite. Both instrumentation runs returned `-1`. The owner confirmed the manual checks passed and preferences persisted.

The local Gradle report lists the [six requested tasks](#settings-repository-checks), 15 diagnostics for the plugin's deprecated `Configuration.setVisible` call and one Kotlin warning for an unnecessary safe call in `PairedMunicipalitySearchCheck.kt` at line 73. The test line dates to `0f4c4d0`. Debug lint reported zero errors and six warnings.

To repeat the [device checks](#verification-commands), update both APKs in place and run both suites. Use a fresh complete search before each reset test.

1. With results visible, change only the theme, reset the map notice or reselect a saved preference. Verify the list and offline snapshot survive.
2. In each search mode, separately change the preferred fuel, service mode (including LPG) and radius in Settings. Return to List. Check that the active form uses the new defaults, the town is cleared and nearby sorting starts by price. Neither List nor Map should show earlier results.
3. Reopen offline. Check that the cleared search stays absent and the preferences persist. No location prompt or search should start automatically.
4. Override a filter in List. Check that the saved preference is unchanged. Submitting a new complete search should restore normal offline saving.

## Settings packages

The owner approved the following packages under `com.dado.prezzicarburante` in the existing app module:

- `data.settings` in `src/main`: `AppSettings.kt` holds the preferences and defaults, including the separate LPG mode. `SettingsDataStore.kt` owns one application-scoped instance in `noBackupFilesDir`. `SettingsRepository.kt` exposes a Flow and updates individual preferences, distinguishing read and write errors. Keep storage independent of Compose and the resource-backed enums in `feature.search`. Map stable fuel and service codes at the feature boundary.
- `data.settings` in `src/androidTest`: `SettingsRepositoryCheck.kt` runs against a separate temporary file. Check defaults, individual updates, reopening the file, invalid values and read/write failures. The single instrumentation entry point delegates to this check only when requested.
- `feature.settings` in `src/main` contains `SettingsViewModel.kt`. `SettingsScreen.kt` displays the four selectors and read/write errors. Theme selection is applied in `ui.theme`.

## Settings ViewModel

`SettingsViewModel` exposes a read-only StateFlow. It accepts changes once the repository has loaded the settings and serializes writes in selection order. The repository flow supplies the confirmed values. A read error preserves any previous values and allows explicit retry. Write errors are tracked per field until a successful write to that field. Unsupported radii are ignored.

The `settings` suite now runs the repository check and `feature.settings.SettingsViewModelCheck.kt` through the same instrumentation entry point. The ViewModel check uses the real repository with an in-memory DataStore test double on the main dispatcher. It covers loading, read retry, queued changes, a failed write, recovery and an independent repository update. This test does not exercise Compose navigation.

At `d48c337` the owner reported a successful 26-second build and both APK installations. The settings repository and ViewModel checks passed together, and the original Room check passed separately. Both invocations returned `-1`. The owner confirmed the saved search was still available offline. Debug lint reported zero errors and six warnings.

The Gradle problems report attributed all 15 deprecation entries to `com.android.internal.application` calling `Configuration.setVisible(boolean)`. The console summary mentions Gradle 10. The detailed report and the [Gradle migration guide](https://docs.gradle.org/current/userguide/upgrading_version_9.html#deprecate-visible-property) specify Gradle 11 for this API. Compatibility with Gradle 10 has not been tested. The owner approved replacing the deprecated [srcDir method](https://developer.android.com/reference/tools/gradle-api/9.4/com/android/build/api/dsl/AndroidSourceDirectorySet) with `assets.directories.add("schemas")` for Android test assets. The schema path is unchanged. This change is independent of the plugin warnings. At `931a114` the owner reported that the build and Room check passed. The local report still showed 15 occurrences of `Configuration.setVisible(boolean)` in the Android plugin. Debug lint reported zero errors and six warnings. The three Room schema assets in the available test APK matched the source files byte for byte. The APK timestamp predates this build, so this comparison does not establish a fresh package build.

## Android build warnings

The owner requested fixes for the warnings at `2d9e751`. Commit `615dbc6` checks the merged station list for null once before asserting IDs and service modes. All 15 `Configuration.setVisible` diagnostics came from the Android application plugin. The [AGP 9.5 release notes](https://developer.android.com/build/releases/agp-9-5-0-release-notes) list fixes for issues 560282299 and 565740572. The owner approved AGP 9.5.3 with the existing Gradle 9.8.1 wrapper, JDK 17, SDK 37 and strict dependency verification. The [plugin POM](https://dl.google.com/dl/android/maven2/com/android/tools/build/gradle/9.5.3/gradle-9.5.3.pom) declares Apache-2.0. A targeted public advisory search found no issue specific to this plugin version. This is a build tool change.

The SHA-256 values of 95 files across 47 components matched Google Maven's published checksums. These cover 48 JARs, 36 POMs and 11 Gradle module files, including AAPT2 for Linux, macOS and Windows. The publisher provided both files and digests. The other 625 pins and the verification policy were preserved. The [UTP worker POM](https://dl.google.com/dl/android/maven2/com/android/tools/utp/gradle-work-action/32.5.3/gradle-work-action-32.5.3.pom) replaces the old module metadata and requires Android test tooling 1.0.8. A static scan of the new plugin JAR found no class referencing both the Gradle configuration interface and `setVisible`.

At `63c18ca` the owner's first strict build failed during root classpath configuration. The initial review missed the Bouncy Castle BOM imported through dependency management in the [sdk-common 32.5.3 POM](https://dl.google.com/dl/android/maven2/com/android/tools/sdk-common/32.5.3/sdk-common-32.5.3.pom). Gradle reported the same POM from two repositories and one module file. Both cached files matched Maven Central's [POM](https://repo.maven.apache.org/maven2/org/bouncycastle/bc-jdk18on-bom/1.80.2/bc-jdk18on-bom-1.80.2.pom) and [module metadata](https://repo.maven.apache.org/maven2/org/bouncycastle/bc-jdk18on-bom/1.80.2/bc-jdk18on-bom-1.80.2.module) byte for byte and matched their published SHA-256 values. Both hashes were added. All 65 of the 95 updated tool files present in the local cache matched their pins.

At `646ae78` the owner's strict build with `--warning-mode all` succeeded in 3m 29s. All 86 actionable tasks executed. Neither `Configuration.setVisible` nor the Kotlin safe-call warning appeared in the log. Both standalone nearby checks passed. The debug unit test task reported `NO-SOURCE`. Both APK updates succeeded and the settings and Room suites returned `-1` with their success messages.

Debug lint reported zero errors and six warnings. One warning, `ObsoleteLintCustomCheck`, indicates that `lifecycle-runtime` references an incompatible Kotlin lint API. Lint skipped `UnsafeLifecycleWhenUsage` and `RepeatOnLifecycleWrongUsage`. No dependency change or warning suppression was made for this issue.

## Debug lint review

At `4f811d3` the existing debug report recorded zero errors and six warnings. This review used the report, compiled dependency model, APK and published AndroidX archives. No build was run for the review.

- `ObsoleteLintCustomCheck` is a gap in static analysis. The bundled Lifecycle 2.9.4 lint JAR matches the rejected JAR and references an incompatible signature of `KtLightModifierList.getKotlinOrigin()`. No direct calls to `repeatOnLifecycle` or the suspending Lifecycle state helpers were found in app sources. The runtime archives for 2.10.0, 2.11.0 and [2.11.1](https://developer.android.com/jetpack/androidx/releases/lifecycle#2.11.1) contain both detectors without this reference. The owner approved a targeted Lifecycle 2.11.1 update after this review.
- `GradleDependency` suggests Compose BOM 2026.12.00 over 2026.09.00. Its [published mapping](https://dl.google.com/dl/android/maven2/androidx/compose/compose-bom/2026.12.00/compose-bom-2026.12.00.pom) selects Compose UI 1.13.1. The Android archive requires [compile SDK 37.1](https://developer.android.com/jetpack/androidx/releases/compose-ui), while the project uses 37.0. Evaluate this separately.
- `AndroidGradlePluginVersion` concerns the Gradle wrapper (9.8.1 to 9.9.4). AGP is already 9.5.3.
- `Typos` misreads the Italian word “momento” as English. Declare [the Italian tools locale](https://developer.android.com/studio/write/tool-attributes#tools_locale) in the default Italian string resources.
- `UseKtx` suggests `String.toUri()` for the directions intent. Core KTX 1.18.0 is already on the compile classpath.
- Recheck `MissingApplicationIcon` after the [launcher integration](#current-handoff).

### Owner decisions after the lint review

| Lint finding | Decision and verification |
| --- | --- |
| `ObsoleteLintCustomCheck` | Approved Lifecycle 2.11.1. The runtime version constraint and [checksums](DATA_SOURCES.md#lifecycle-and-savedstate-review) are in place. The debug model and APK confirmed the versions. Lint no longer reports the skipped checks. |
| `Typos` | Approved in `75a3bf7`. `strings.xml` and `about.xml` declare `tools:locale="it"` for the spellchecker. Keep the Italian wording and the device language behaviour unchanged. |
| `UseKtx` | Approved in `3475d29`. `StationDetailDialog.kt` uses Core KTX's `toUri()` with the original `geo:` URI and station coordinates. The owner verified that “Indicazioni” opens the correct station in the maps app. |
| `MissingApplicationIcon` | Deferred to visual refinement before release. Review the launcher artwork, adaptive layers and monochrome variant separately. The manifest stays unchanged. |
| `GradleDependency` | Defer Compose BOM 2026.12.00 and the associated compile SDK upgrade. Keep BOM 2026.09.00 and compile SDK 37.0. |
| `AndroidGradlePluginVersion` | Keep the verified wrapper at Gradle 9.8.1 and AGP at 9.5.3. No move to Gradle 9.9.4 is planned in this step. |

Keep lint warnings visible and dependency verification strict. The launcher icon and the two available-version notices are the only remaining warnings in the verified debug report.

### Lifecycle verification

At `d57a52c` the owner's strict build succeeded in 1m 8s with 34 tasks executed and 52 up to date. The two standalone nearby checks passed, including 39 Arese stations with complete coverage and 34 without VA. The debug unit test task reported `NO-SOURCE`. Both APK installations succeeded. The owner reported passing settings repository, settings ViewModel and Room checks with instrumentation code `-1` for both runs.

The debug dependency model and APK version files confirmed Lifecycle 2.11.1 and SavedState 1.4.0. All 34 newly pinned files in the local cache matched their SHA-256 values. Lint reported zero errors and three warnings, down from six. The report no longer lists `ObsoleteLintCustomCheck`, `Typos` or `UseKtx`. The report does not enumerate every executed detector.

The owner confirmed that the saved search remained available offline, preferences persisted, rotation and navigation worked and “Indicazioni” opened the correct destination. To repeat the checks, use the [strict build and device commands](#settings-repository-checks). For a detailed dependency report, run the following commands.

```sh
./gradlew --dependency-verification strict --console=plain :app:dependencyInsight --configuration debugRuntimeClasspath --dependency androidx.lifecycle:lifecycle-runtime
./gradlew --dependency-verification strict --console=plain :app:dependencyInsight --configuration debugRuntimeClasspath --dependency androidx.savedstate:savedstate
```

On the device, update in place. Check that the restored search remains available offline, rotate with settings open and return to the same list. Check the saved preferences and open “Indicazioni” on a station with coordinates. Confirm that the maps app receives the intended destination.

## Settings repository checks

At `0f0bc4e` the owner reported that the debug app installed on the test device. Gradle reported no connected devices during `:app:installDebugAndroidTest`. Separately, the generated test manifest listed `SettingsRepositoryCheck` twice and omitted `LastSearchCacheCheck`. Both classes were in the test DEX. The owner approved using `LastSearchCacheCheck` as the sole instrumentation entry point. With no suite argument or with `-e suite room`, it runs the original Room checks. With `-e suite settings`, it runs only the settings check. Other suite names fail explicitly.

At `2fe4ce9` the Gradle report and daemon log confirmed that the six tasks below completed successfully in 6 seconds with a 2 GiB heap. Debug lint reported zero errors and six warnings. The packaged test manifest contained only `LastSearchCacheCheck` and both classes were present in the DEX. The owner installed the rebuilt test APK, reported both success messages with result code `-1` and confirmed that the saved search remained available offline.

To repeat the build checks independently of the device connection, run the following command.

```sh
./gradlew '-Dorg.gradle.jvmargs=-Xmx2g -XX:MaxMetaspaceSize=1g -XX:+HeapDumpOnOutOfMemoryError -Dfile.encoding=UTF-8' \
  --dependency-verification strict --console=plain --warning-mode all \
  :app:assembleDebug :app:assembleDebugAndroidTest :app:test :app:lint \
  :app:checkNearbyStations :app:checkNearbySearch
```

With the test device listed as `device` by `adb devices -l`, update both APKs in place. Keep the saved search. Run the settings and Room suites separately.

```sh
adb install -r -t app/build/outputs/apk/debug/app-debug.apk &&
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -r -e suite settings com.dado.prezzicarburante.test/com.dado.prezzicarburante.data.cache.LastSearchCacheCheck
adb shell am instrument -w -r com.dado.prezzicarburante.test/com.dado.prezzicarburante.data.cache.LastSearchCacheCheck
```

Expect both `Settings repository check passed.` and `Settings ViewModel check passed.` in the settings result. The Room result should contain `Last search cache check passed.`. Each invocation should return code `-1`. The repository check exercises a live Flow, writes and reopening, invalid values, an injected write failure and malformed protobuf input. It never opens the production settings file. Verify that the existing saved search still opens offline after the update. Check the settings screen separately on the device.

## Checks for the current app

At `b1092d4` the owner reported that Room instrumentation and all requested manual checks passed. The nearby search survived the in-place update. Offline with location disabled, the app restored the filters, prices, distances, saved time and notice without requesting location. Distance sorting, rotation, opening a detail and returning to price order worked. This covered the existing search and cache with the dependency installed, before the preferences repository was added.

For future in-place updates, first save a complete nearby search with multiple stations. Keep the existing app installed and preserve its data. Use the [build, installation and instrumentation commands](#settings-repository-checks) above.

- Expect `Last search cache check passed.` and result code `-1`. Open the updated app offline with location disabled. Check the original nearby filters, radius, prices, distances, saved time and distance notice. There should be no permission prompt or automatic lookup. This update keeps schema v3.
- Switch to ascending distance while offline. Check that the nearest station appears first, rotate the screen, open its detail, then switch back to price. Check that the stations, saved time and distance notice remain intact. A fresh launch starts with price. Municipality results should have no sort picker.
- With precise permission, run two consecutive nearby searches. Distinguish the wait during “Ricerca della posizione…” from “Ricerca in corso…”.
- With approximate permission, check the explanation, the return to municipality search and the displayed position age after continuing. With location denied, check that municipality search still works.

## DataStore dependency checks

The owner generated the baseline reports in `app/build/reports/datastore-before/` at `f6961ba`. Debug and release had identical runtime graphs with Tracing 1.2.0 and no DataStore or Tink. The existing debug APK measured 38,372,294 bytes. Both report directories are ignored by Git.

At `1ca359b` the owner generated the three reports in `app/build/reports/datastore-after/`. The [runtime comparison](DATA_SOURCES.md#preferences-datastore-review) matched the expected changes in both variants. The debug report includes a deprecation warning for the existing Android test schema source directory (`srcDir`), introduced in `0f4c4d0`. The plugin also still reports 15 uses of deprecated `Configuration.setVisible`.

```sh
./gradlew --console=plain :app:dependencies --configuration debugRuntimeClasspath
./gradlew --console=plain :app:dependencies --configuration releaseRuntimeClasspath
./gradlew --console=plain :app:dependencyInsight --configuration debugRuntimeClasspath --dependency androidx.tracing
```

The owner's first strict build at `49c9b47` stopped before tests and lint. The missing checksum for `collection-ktx-1.4.2.module` was verified against Google Maven and added. On retry at `a5e9c7e`, all 37 additional cached files matched their checksums. D8 failed to allocate a byte buffer in `:app:mergeExtDexDebug` with `OutOfMemoryError: Java heap space`. The failing daemon used `-Xmx512m`.

At `4b481bc` the owner reported a successful retry in 1m 16s. The matching daemon log records `-Xmx2g`. The project setting remains `-Xmx512m`. The retry does not establish whether concurrent builds contributed to the previous failure. No permanent heap change has been approved.

The Gradle problems report lists all five tasks below. The nearby checks reported 39 Arese stations with full coverage and 34 without VA. Empty searches, Sardinia, location selection and cancellation checks passed. Debug lint reported zero errors and six warnings covering version updates, the Italian word “momento”, the missing app icon and a KTX suggestion. The plugin deprecation warnings remain. To repeat the checks with a 2 GiB heap, run

```sh
./gradlew '-Dorg.gradle.jvmargs=-Xmx2g -XX:MaxMetaspaceSize=1g -XX:+HeapDumpOnOutOfMemoryError -Dfile.encoding=UTF-8' \
  --dependency-verification strict --console=plain \
  :app:assembleDebug :app:test :app:lint :app:checkNearbyStations :app:checkNearbySearch
```

The [debug APK comparison](DATA_SOURCES.md#preferences-datastore-review) measured a 4.21% increase. The owner confirmed the [in-place update](#checks-for-the-current-app).
