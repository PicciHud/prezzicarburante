# Prezzi Carburante — Agent Guidelines

A free and open-source Android app (GPL-3.0-or-later) for browsing fuel prices in Italy and finding the cheapest fuel stations nearby or in a specific municipality. No ads, no accounts, no proprietary backend, no analytics. Data stays on the device whenever possible. The repository is public.

Related documents (update them at the end of each task if they change):

- [Features and Interface](docs/SPEC.md)
- [Data Sources, Persistence, and Mapping](docs/DATA_SOURCES.md)
- [Current handoff and deferred decisions](docs/NOTES.md#current-handoff)

## Project status and handoff

At `d57a52c` the owner completed both device suites and manual checks for settings and lint. The [three remaining lint warnings](docs/NOTES.md#owner-decisions-after-the-lint-review) reflect explicit decisions. The owner merged `feature/android-bootstrap` into `main` at `7ce4e44` and created `feature/map` from that merge. The [repository privacy review](docs/NOTES.md#repository-privacy-review) did not change the app.

On `feature/map` the owner completed the [step 2A checks](docs/NOTES.md#map-review). At `c846f9a` the owner's strict debug build and both nearby checks passed. Lint reported the same three warning categories. The [debug APK](docs/DATA_SOURCES.md#debug-map-dependency) includes MapLibre OpenGL 13.8.0 for four ABIs, keeps `ACCESS_NETWORK_STATE` and excludes `ACCESS_WIFI_STATE`. The owner reported no MapLibre entries in the release runtime graph.

At `5806686` the owner reported a successful step 2B build and both nearby checks passed. The [APK check](docs/NOTES.md#debug-style-checks) confirmed all six [debug style and notice files](docs/DATA_SOURCES.md#debug-style-assets) in source and in the APK.

At `2684bc1` the owner reported a successful [step 2C.1 build and clean installation](docs/NOTES.md#debug-okhttp-checks). OkHttp 5.5.1 resolved on both debug classpaths and was absent from release runtime. [APK inspection](docs/DATA_SOURCES.md#debug-okhttp-dependency) confirmed the Startup initializer, unchanged permissions and all six map assets. Both device suites passed and settings persisted across reopening. Offline restoration and data retention across an in-place update remain unverified for this revision.

At `13b125a` the owner reported a successful step 2C.2 build and passing [offline resource policy checks](docs/NOTES.md#debug-map-resource-checks).

At `028f477` the owner reported a successful step 2C.3 build for the [debug HTTP client](docs/DATA_SOURCES.md#debug-map-http-client). Both [offline map checks](docs/NOTES.md#debug-map-http-checks) and both nearby checks passed. The local lint report showed only the three deferred warnings.

At `e50cc77` the owner reported a successful step 2C.4 build and all five [offline checks](docs/NOTES.md#debug-map-storage-review) passed. Local lint still showed the three deferred warnings. Keep the [scoped directory lookup](docs/DATA_SOURCES.md#debug-map-privacy-controls) before SDK initialization and reject legacy cache conflicts without removing files.

At `bd4999f` the owner reported a successful step 2C.5 build and passing [integrated offline session check](docs/NOTES.md#debug-map-session-checks).

At `63d7b12` the owner reported a successful step 2D build, a passing [expanded session check](docs/NOTES.md#debug-map-preview) and six matching assets in source and APK. The [original debug-only AndroidView preview](docs/SPEC.md#map) started at a public Arese reference point. Keep release navigation free of map UI and SDK dependencies.

During [step 2E device verification](docs/NOTES.md#debug-map-device-checks), the owner reported that the Settings and Room suites passed and the saved search and preferences survived the in-place update. The manual checks passed, but the owner found Dark hard to read. At `26cc538` the owner confirmed the build, all six assets and a light Liberty map in all three themes. Step 2E is complete.

The owner approved [step 3A](docs/NOTES.md#debug-map-search-results). The debug-only [map results function](docs/DATA_SOURCES.md#active-list-results-for-the-map) derives station data from the active list without a separate search or cache read. At `b00eace` the owner reported a successful build and passing `:app:checkMapSearchResults`.

In [step 3B](docs/NOTES.md#debug-map-camera) the debug preview frames the active station results after session acceptance. The [updated notice](docs/SPEC.md#map) explains that the viewed area can reveal the vicinity of a nearby search. With no usable results, leave MapLibre unloaded. At `8bff18a` the owner reported a passing build, expanded offline check and asset verification. Nearby framing and the empty state worked on device. The [municipality framing failure](docs/NOTES.md#debug-map-camera) led to steps 3B.1 and 3B.2.

The owner approved [temporary step 3B.1 diagnostics](docs/NOTES.md#temporary-map-diagnostics). The debug screen shows five categories for the station input and first view. At `8a1e4e5` the owner provided three device observations. Both centres aligned in every case. One result contained a zero pair. The strict build and expanded offline check for that revision remain unconfirmed. Do not collect logs, screenshots or locations.

The owner approved [step 3B.2](docs/NOTES.md#municipality-framing-checks). The debug map excludes exact zero pairs. The [initial municipality fit](docs/DATA_SOURCES.md#initial-municipality-fit) may omit one isolated station from the bounds. Keep all usable stations available through “Mostra tutti” and always use full bounds for nearby searches. At `2ae9670` the owner reported a passing build, `:app:checkMapSearchResults`, six verified assets, correct framing and working “Mostra tutti”. Step 3B is complete. Retain the temporary diagnostics through step 3C.2b. The owner confirmed the existing radius and framing rules.

The owner approved [step 3C](docs/NOTES.md#debug-map-price-markers). The debug map draws [local price labels](docs/DATA_SOURCES.md#local-station-prices) for the active results. Keep the full station set, even for a reduced initial view. At `917aa7a` the owner reported a successful build, passing `:app:checkMapSearchResults`, six verified assets, correct prices and a working map on the phone. The available lint report adds a ViewConstructor warning for MapPriceOverlay.

After [step 3C.1](docs/NOTES.md#municipality-membership-handoff) the owner approved requiring both MIMIT town membership and ISTAT containment. The radius remains exclusive to nearby search. [Step 3C.1b](docs/NOTES.md#municipal-compression-handoff) was analysis only. The owner approved all vertices on a 1 mm grid and the [step 3C.2 asset and checks](docs/NOTES.md#municipal-asset-handoff). The [17.02 MiB MCB1 asset](docs/DATA_SOURCES.md#packaged-municipal-boundaries) is bundled in main. Desktop regeneration, full source comparison, eight tests and the selective block replay on 23,882 points passed. At `4b9870e` the owner reported a successful build, passing checks and verified uncompressed APK packaging for MCB1. All six map assets matched.

At `f1711ea` the owner reported a successful build, passing [Kotlin boundary reader check](docs/NOTES.md#municipal-reader-handoff) and verified assets. The owner approved [step 3C.2a](docs/NOTES.md#municipal-filter-handoff). The [municipal filter](docs/DATA_SOURCES.md#municipal-result-filter) includes inside and exact boundary points after offer matching, reports outside and unavailable counts and rechecks saved rows offline. Preserve Room v3 and the previous snapshot on total exclusion or failure. A genuine empty result remains saveable. The owner reported a working map and nearby radius at `7874e88`. Full build and suite results remain unconfirmed. Wait for owner results and “avanti” before separating radius controls in step 3C.2b. Removal of the reduced fit, “Mostra tutti” and temporary diagnostics is approved for step 3C.2c. Price colours and station selection remain deferred.

Before step 3C.2b the owner requested [map usability fixes](docs/NOTES.md#map-usability-handoff) and approved an indicative interior municipal centre. The debug map now has full-width credits, a [short notice and optional remembered choice](docs/DATA_SOURCES.md#map-notice-preference) and [local reference markers](docs/DATA_SOURCES.md#map-reference-points). Keep the nearby origin in memory only for active results. Never reconstruct it on restore or start a location lookup on map entry. Require explicit session or remembered acceptance. Build, automated checks and device verification of these changes are pending.

The owner accepted the residual FreeType risk for the debug experiment only. **Before any public distribution of a build containing MapLibre, repeat the [native security review](docs/DATA_SOURCES.md#native-security-review) and obtain explicit owner approval.** Bundled styles reduce exposure to remote fonts without fixing native vulnerabilities. Show the [first-use privacy notice](docs/SPEC.md#map) before any map request.

- The owner reported successful build, tests and lint for the station-title change. On the phone, Chions showed Tamoil and Bono showed BORIS SERVICE, including offline. The owner also confirmed the separate address and the municipality hint for hamlets.
- Implemented and checked on the owner's phone: municipality search with four fuels and three service-mode filters, price list and station timestamps, station detail with per-offer validity, and directions. Room restores the last municipality search. Its offers remain visible offline in station detail and the owner confirmed that retry loads the full detail after reconnection. The owner reported successful build, tests and lint for this version.
- Nearby search has an offline area selector. The [offline boundary check](docs/DATA_SOURCES.md#offline-boundary-check-on-10-december-2026) matched the detailed ISTAT layers in 18 cases. The trial asset measured 3.74 MiB compressed. Of 110 ISTAT province/region pairs, 106 appeared in MIMIT's registry. In the [Sardinia regional check](docs/DATA_SOURCES.md#sardinia-regional-check-on-10-december-2026), all four fuel responses fit within 4 MiB. The regional searches returned all daily reference IDs for standard petrol, diesel and LPG, including those in the four unmatched provinces. The standard methane response was empty and had no positive daily reference. The owner approved [one regional request for Sardinia per nearby search](docs/DATA_SOURCES.md#approved-sardinia-coverage-policy) for the selected fuel. The [nearby area search](docs/DATA_SOURCES.md#nearby-area-requests) connects the selector to ospzApi and retains results from responding areas when coverage is partial. The owner ran `:app:checkNearbySearch` and confirmed 39 IDs for Arese, 34 with partial coverage when VA failed, and one regional request for Sardinia. The owner also reported successful build, tests and lint. The initial list offered an explicit approximate foreground location search, a 5–50 km radius selector and straight-line distances. The owner reported successful build, tests and lint. The first nearby petrol search worked, but later searches reported an unavailable or interrupted location before reaching MIMIT.
- After adding a [recent approximate position fallback](docs/DATA_SOURCES.md#nearby-area-requests), the owner reported successful build, tests and lint and confirmed that changing fuel and radius and searching again after a force stop worked on the test device. Initial location acquisition still felt slow.
- The owner reported successful build, tests and lint for `7566400` but repeated location failures with approximate access. At `2978e35`, all five recorded lookups selected a position. The last waited 30 seconds before using a fix already available at the start. The owner ruled out position reuse while driving. At `a6ba32f`, the owner recorded two timeouts with approximate access. Both providers supplied only fixes older than eight minutes. The owner approved precise foreground location. With precise access, nearby search requests GPS, fused and network updates concurrently where available. At `f8349bb`, the owner recorded two successful precise lookups in about five seconds each. Network supplied both new fixes. The owner approved retaining approximate access with a short explanation and a ten-minute age limit. The app offers this choice and displays the age of an approximate fix. The owner reported all tests passed at `9bbbefd` and observed that only municipality results were restored on relaunch. Commit `ad1853a` removed temporary location logging. See the [device handoff](docs/NOTES.md).
- The [Arese province comparison](docs/DATA_SOURCES.md#arese-province-union-on-10-december-2026) found identical 5 km petrol ID sets in the MI/MB/VA union and the Lombardia control (39 each). The Kotlin selector and its offline check are implemented. The [nearby station filter](docs/DATA_SOURCES.md#offline-nearby-station-filter) now merges eligible station IDs, filters by fuel and service mode and returns unrounded distances. An independent offline replay of the 11 December MI/MB/VA captures matched all 39 reference IDs. The owner reported a successful offline debug build, tests and lint for the station filter. The owner ran `:app:checkNearbyStations` and confirmed the expected 39 IDs within 5 km of Arese station 30892 (MI 34, MB 0, VA 5). The detailed geometry and asset checksum passed desktop reference checks. The owner reported that `:app:checkNearbyAreas`, build, tests and lint all passed.
- The owner approved [Settings](docs/SPEC.md#settings) in the bottom navigation bar and [Preferences DataStore 1.3.0](docs/DATA_SOURCES.md#preferences-datastore-review) (Apache-2.0). Save the four preferences automatically in `noBackupFilesDir`. Apply the theme immediately and use search defaults only for new searches. Preserve restored filters and Room v3. Handle read and write errors. Add no permissions, sensitive data or Tink module. The owner approved the [settings packages](docs/NOTES.md#settings-packages). At `0f0bc4e`, the owner installed the app but Gradle lost the device before test APK installation. The owner approved a [single instrumentation entry point](docs/NOTES.md#settings-repository-checks). The original Room command is unchanged. Use `-e suite settings` for DataStore. At `2fe4ce9` the local reports confirmed a successful build, tests and lint. The owner reported both device checks passed and the saved search remained available offline. At `d48c337` the owner reported a successful build, [settings repository and ViewModel checks](docs/NOTES.md#settings-viewmodel), Room check and offline search restoration. At `931a114`, the owner reported that the build and Room checks passed after switching test assets to `assets.directories.add("schemas")`. AGP 9.4.0 still called `Configuration.setVisible`. The owner approved [manual navigation and constructor injection](docs/NOTES.md#settings-navigation). At `f6329fc` local reports confirmed a successful build, tests and lint. The owner reported passing settings and Room instrumentation and manual navigation and settings checks. The owner approved applying the saved search defaults. The search ViewModels now use confirmed defaults for new searches, preserving manual choices, existing results and retries. At `2d9e751` the owner reported a successful build, both APK updates, passing settings and Room instrumentation and successful [manual checks of the search defaults](docs/NOTES.md#search-defaults), including preference persistence. The owner requested the warning fixes and “Informazioni” and approved AGP 9.5.3 with strict checksum verification. See the [build changes](docs/NOTES.md#android-build-warnings) at `615dbc6` and `9351898`. Settings now includes [app information](docs/NOTES.md#app-information). The owner's strict build at `63c18ca` stopped during classpath configuration on missing Bouncy Castle BOM 1.80.2 checksums. Both metadata files were verified against Maven Central and pinned. At `646ae78` the owner's strict build and both device suites passed. Neither targeted warning appeared. Lint skipped two Lifecycle checks. Both themes, preferences and offline restoration passed manual checks. The GNU link failed and now points to the project's LICENSE on GitHub. At `4f811d3` the owner confirmed that the replacement link works. The [debug lint review](docs/NOTES.md#debug-lint-review) identified six warnings and two skipped Lifecycle checks. See the [owner decisions](docs/NOTES.md#owner-decisions-after-the-lint-review). Commits `3475d29` and `75a3bf7` apply Core KTX to directions and mark the default strings as Italian for lint. The owner also approved Lifecycle 2.11.1. At `d57a52c` the [strict build and verification](docs/NOTES.md#lifecycle-verification) passed. The debug APK includes Lifecycle 2.11.1 and SavedState 1.4.0. All 34 new checksums matched the cache. Lint reported zero errors and only the three deferred warnings. The owner confirmed both instrumentation suites, offline restoration, preferences, rotation, navigation and directions. Keep Gradle 9.8.1 and AGP 9.5.3. Defer the Compose BOM and compile SDK upgrades and the launcher icon. Station overlays and visual refinement remain planned.
- The owner approved retaining only the last complete search, including empty results. Partial nearby results and warnings stay in memory. The [Room v3 migration](docs/DATA_SOURCES.md#approved-extension-to-nearby-searches) passed desktop SQLite checks. The owner reported successful installation and device cache instrumentation at `cf02ca5` using disposable v1 and v2 databases. At `687a8e0` the owner confirmed that the municipality search survived an in-place update. Keep the installed app and check saved data across updates. The owner reported success at `4437ade` for nearby saving and all tests passed at `b92b583` for offline restoration. Commit `023020e` added [ascending price or distance](docs/SPEC.md#sorting). [DA CONFERMARE] The owner acknowledged the change without specifying the checks run. At `1ca359b`, the owner generated the DataStore reports. Both runtime graphs matched the reviewed versions. The owner's strict build at `49c9b47` stopped on missing Collection KTX 1.4.2 metadata verification. After the checksum fix at `a5e9c7e`, D8 exhausted the Gradle daemon's 512 MiB Java heap during `mergeExtDexDebug`. All 37 additional cached files matched their checksums. At `4b481bc`, the owner reported a successful build, test task, lint and both nearby checks. The successful daemon used a 2 GiB heap. The project still specifies 512 MiB. At `b1092d4`, the owner reported that Room instrumentation and the manual offline checks passed. The saved nearby search survived the in-place update, including its filters, distances and timestamp. See the [handoff](docs/NOTES.md).
- For the proposed offline municipality picker, the [exception review](docs/DATA_SOURCES.md#municipality-catalogue-exceptions-on-10-december-2026) confirmed all eight normalized spellings. Of 13 further entries, eight have a single MIMIT key and five have two verified predecessor keys. This gives 7,889 single-key mappings out of 7,894 ISTAT municipalities. Petrol controls found address/coordinate discrepancies for Montagna and Popoli Terme. The owner approved [two requests for each predecessor pair](docs/DATA_SOURCES.md#approved-search-policy-for-the-five-predecessor-pairs), a union by station ID and a cache update only after both requests succeed, including an empty union. A failure offers “Riprova” and preserves the cache. The [offline catalogue](docs/DATA_SOURCES.md#packaged-offline-municipality-catalogue) and Kotlin code lookup are implemented. The source comparison covered all 7,894 codes and 7,899 assigned MIMIT keys. The owner reported that the catalogue check, build, tests and lint passed. The owner confirmed offline suggestions and homonym labels on the phone. The five paired searches now merge stations by ID and share one cache transaction after both responses succeed. Schema v2 records the selected ISTAT code and migrates existing searches. The owner reported successful build, tests, lint and device cache instrumentation. On the phone, the owner confirmed merged results for Setteville, retry for Castegnero Nanto and a saved empty search for Uggiate con Ronago.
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
- Request `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION` together only when the user activates “Vicino a me”. Respect the granted precision. With precise permission, use GPS, fused and network for a new fix measured since lookup start, with a 30-second deadline. With approximate permission, explain the tradeoff and accept fused or network fixes at most ten minutes old. If no eligible last known fix exists, wait up to six seconds for an eligible update. Stop listening on selection, cancellation or timeout. Never access location in the background. If permission is denied, municipality search must continue to work normally.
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
