# Prezzi Carburante roadmap

This roadmap tracks future work. See [current work and next steps](docs/NOTES.md#current-work-and-next-steps) for the active release and the [changelog](CHANGELOG.md) for completed changes.

Each section lists items in order of increasing estimated complexity. Priority and delivery order are independent of complexity. The owner has scheduled the maintenance review for the next version. Other proposals have no assigned release.

- **Complexity** — Very low, Low, Medium, Medium-high, High.
- **Priority** — TBD, Low, Medium, High, Critical. TBD means the owner has yet to assign a priority.
- **Status** — Proposed, Planned, In progress, Blocked. Planned means the owner has agreed to schedule the work.

## Features

| ID | Feature | Scope | Complexity | Priority | Status |
| --- | --- | --- | --- | --- | --- |
| F-004 | Default municipality | Save a municipality in Settings and preselect it in a new search form. Wait for the user to start the search. | Low | TBD | Proposed |
| F-005 | Fill-up cost | Let users set the number of litres in Settings and compare estimated totals and savings by station. Handle fuels priced per kilogram separately. | Low | TBD | Proposed |
| F-018 | Favourite stations | Let users save and remove stations locally and find them quickly in search results. | Low | TBD | Proposed |
| F-008 | Guided first launch | Walk users through search options, initial preferences and privacy. Explain permissions in context and request location only when the user starts a nearby search. Keep map consent separate. | Medium | TBD | Proposed |
| F-010 | Friuli Venezia Giulia fuel card | Show the reported price, estimated discounted price and savings for eligible cardholders. Verify current regional rules and eligibility criteria before implementation. | Medium | TBD | Proposed |
| F-019 | Recent searches | Let users revisit several searches. Define retention and clearing rules before extending the [single saved search](docs/DATA_SOURCES.md#persistence). Never save the device location. | Medium | TBD | Proposed |
| F-022 | Backup and restore | Let users back up and restore settings and history. Validate the backup before replacing data and keep map consent specific to each installation. | Medium | TBD | Proposed |
| F-020 | Total cost including travel | Rank stations by estimated fill-up cost plus the fuel needed for the trip. Explain distance and consumption assumptions and calculate locally. Builds on F-005. | Medium-high | TBD | Proposed |
| F-021 | Vehicle profiles | Manage multiple vehicles with independent fuel, service and fill-up preferences. Let users switch the active vehicle. | Medium-high | TBD | Proposed |
| F-014 | Refuelling log | Record date, fuel, quantity, unit price, total paid and odometer reading for each fill-up. | High | TBD | Proposed |
| F-015 | Refuelling charts | Use F-014 to chart prices paid, spending, fuel quantities and consumption over time. Flag gaps that prevent reliable estimates. | High | TBD | Proposed |
| F-016 | Import from Autu Mandu | Map [Autu Mandu](https://github.com/juanro49/autu-mandu) CSV records to F-014. Preview duplicates and invalid rows before importing. | High | TBD | Proposed |
| F-017 | Automatic export | Offer opt-in periodic exports of F-014 in an open format to a user-selected destination. Make failures visible and allow retries. | High | TBD | Proposed |
| F-024 | Android home screen widget | Show fuel prices and their last update time at a glance. Define refresh behaviour without background location access. | High | TBD | Proposed |

## Enhancements

| ID | Enhancement | Scope | Complexity | Priority | Status |
| --- | --- | --- | --- | --- | --- |
| E-023 | Price freshness | Show the age of the station's reported prices, distinguish it from the search time and handle missing timestamps. | Low | TBD | Proposed |
| E-006 | English interface | Translate the interface, accessibility labels, privacy notices and errors into English. Keep Italian as the default. | Medium | TBD | Proposed |
| E-009 | Municipality boundary on the map | Outline the selected municipality and dim the area outside it. Keep prices, controls and attribution legible. | Medium | TBD | Proposed |
| E-012 | Tablets and foldables | Adapt the layout to available space, folding features and split-screen resizing. Explore a side-by-side list and map while preserving consent and selection. | Medium-high | TBD | Proposed |

## Bug fixes

For each new report, describe how to reproduce it, the expected result and the observed behaviour. Use anonymized examples.

| ID | Bug | Reproduction and expected behaviour | Complexity | Priority | Status |
| --- | --- | --- | --- | --- | --- |
| B-025 | Missing Gradle metadata checksums | The tagged 1.0.0 build failed strict verification. The local and hosted 1.0.1 builds passed with five additional checksums. Awaiting owner approval to retire this item. | Low | TBD | In progress |
| B-026 | Release tag lookup | The 1.0.1 release job returned HTTP 422 when looking up an annotated tag. Resolve the exact Git reference and verify its target commit before downloading the APK. The hosted 1.0.2 run passed this check. Awaiting owner approval to retire this item. | Low | TBD | In progress |
| B-027 | Release signer verification | Build Tools 37 changed the certificate label. The 1.0.2 workflow failed after signing. The [1.0.3 run](docs/RELEASE-1.0.3.md#github-actions-release) verified the single trusted signer and published the APK. Awaiting owner approval to retire this item. | Low | TBD | In progress |

## Maintenance and security

| ID | Task | Scope | Complexity | Priority | Status |
| --- | --- | --- | --- | --- | --- |
| M-002 | Android lint warnings | Review the remaining vector path, icon density, view constructor and Kotlin extension warnings. Preserve approved artwork and verify the resulting lint report. | Low | TBD | Planned |
| M-003 | Dependency and build tool review | Review Activity Compose, Ktor, Compose BOM, Gradle and other dependencies for the next release. Check compatibility, licences, advisories and verification metadata before approving upgrades. | Low | TBD | Planned |
| M-011 | Android 12 support | Assess lowering the minimum SDK from API 35 to API 31. Check platform APIs, dependencies, permissions and device behaviour across the expanded range. | Medium-high | TBD | Proposed |
| M-013 | MapLibre vulnerability mitigation | Track upstream fixes for the [native security findings](docs/DATA_SOURCES.md#native-security-review), including FreeType and HarfBuzz. Reassess exposure and verify mitigations in the packaged libraries for every supported ABI. | Medium-high | TBD | Proposed |

## Documentation and distribution

| ID | Task | Scope | Complexity | Priority | Status |
| --- | --- | --- | --- | --- | --- |
| D-001 | Obtainium and Tern badges | Add installation and update badges to the README following the [OpenStore example](https://github.com/PicciHud/openstore). Test both links against the published APK. | Very low | TBD | Proposed |
| D-007 | Italian documentation | Provide Italian versions of the README and main user guides alongside the English originals. Keep navigation and release instructions in sync. | Medium | TBD | Proposed |
| D-028 | APKs by CPU architecture | Compare the [universal 1.0.3 APK](docs/RELEASE-1.0.3.md#apk-size) with separate APKs per ABI. Measure download savings and assess device coverage, a universal fallback, Obtainium selection and upgrades from 1.0.3. Review signing, per-file checksums and release automation before deciding. | Medium | TBD | Proposed |
