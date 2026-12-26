# Prezzi Carburante 1.0.0 release checklist

Use the [1.0.0 changelog entry](../CHANGELOG.md) for the GitHub release body. Keep this checklist internal to the release process.

## Signed candidate

- [x] Verify the signed APK and match its checksum to the installed package.
- [x] Confirm launch, version 1.0.0, separate preferences and history, the first map consent prompt and isolation after a debug preference change.

## Functional checks

The owner reported passing all 134 numbered [device checks](NOTES.md#device-checks) across six phases and confirmed the additional conditional cases. Consent isolation was verified separately with both variants installed.

- [x] Municipality search, price display, service filters, paired municipality, offline restoration, failed refresh and retry.
- [x] Empty results and geographic exclusions.
- [x] Nearby search submission, permission denial, return to municipality search, approximate and precise access.
- [x] Nearby radius, fuel and service filters and switching between price and distance without refreshing.
- [x] Rotation during location lookup, interruption on backgrounding, offline failure and explicit retry.
- [x] Partial coverage, tied prices and unpriced rows when available.
- [x] System, light and dark themes, device colours and search preservation after restart.
- [x] Search reset on changed preferences, preservation on unchanged values and one-off filters.
- [x] Separate LPG and general service presets, nearby radius and persistence across restarts.
- [x] Large text, narrow screens and rotation.
- [x] Local station offers, request disclosure, offline failure and explicit retry.
- [x] Full detail, validity dates, scrolling, offline collapse and expansion, dismissal and reopening.
- [x] External directions and return to the app.
- [x] When available, check cancellation during loading, missing coordinates and missing map handlers.
- [x] Map notice, policy link, refusal, session access, remembered consent and revocation.
- [x] Verify consent isolation after revocation in debug with release consent remembered.
- [x] Direct and station entry, gestures, recentring, selection, single detail sheet and return to List.
- [x] Dense marker chooser and live resizing when available.
- [x] Map credits, symbol guide and offline licence navigation.
- [x] Offline map startup, return to List and startup retry.
- [x] Network warning and automatic recovery of unloaded areas without further gestures.
- [x] Manual reload with preserved camera, selection and original target if tiles remain incomplete.
- [x] Restore camera, selection and [one open detail sheet](NOTES.md#signed-candidate-checks) during the same visit.
- [x] If interrupted during loading, verify that the full detail request stays cancelled on return.

## Before publication

- [x] Verify signature, alignment, manifest permissions, all 20 source assets and the [changelog checksum](../CHANGELOG.md). The release runtime dependency report passed offline with strict verification. MapLibre OpenGL 13.8.1 and OkHttp Android 5.5.1 match the map notices.
- [x] Repeat the [native review](DATA_SOURCES.md#native-security-review). The signed APK matches the pinned AAR on all four ABIs. OSV returned the same seven native findings and no matches for the 106 Maven coordinates or RapidJSON. The accepted residual FreeType risk remains.
- [x] Compare the map disclosure and credits against [provider terms](https://openfreemap.org/tos/), [privacy policy](https://openfreemap.org/privacy/) and [attribution requirements](https://openfreemap.org/). Review consent, transport and cache controls in source.
- [x] Review the existing debug lint report. It lists zero errors, four update suggestions and four resource or UI warnings (VectorPath, IconMissingDensityFolder, ViewConstructor and UseKtx).
- [x] Before first map use on the matching debug APK, verify absence of the map directory and database and check the filtered sample for selected markers.
- [x] After first map use in debug, the [device check](NOTES.md#device-checks) found empty tiles, resources and regions tables and no selected markers in the filtered sample.
- [x] Compare aggregate Android network counters for the signed release. The first interval after a municipal search included 52 outgoing bytes and no incoming bytes. After settling, two further notice openings showed no change. Both counters increased with the map active and remained stable across two checks after revocation. These counters identify neither destinations nor payloads. The initial bytes remain unattributed.
- [x] Verify all three installed APKs against local files. Repeat Settings and Room on debug with the signed release installed. Both passed.
- [x] Run seven offline JVM checks against precompiled release classes using debug test drivers. Map HTTP, resource policy, session, search results, nearby search, nearby station filtering and municipality filtering passed.
- [x] Verify effective GitHub rules on `main`. Pull requests are required with zero approvals, force pushes are blocked and deletion is restricted.
- [x] Verify the active `v*` tag ruleset. It allows creation, restricts updates and deletion, and blocks force pushes.
- [x] The owner confirmed empty bypass lists for both rulesets in repository settings.
- [x] The owner approved distribution of the verified 1.0.0 APK after reviewing the [release gates](NOTES.md#release-gates) and the limits of the network observations.
- [x] Recheck the signed candidate against the changelog checksum, signature and alignment. Verify the exact upload file again at publication. If it changes, repeat candidate verification and device checks.
- [x] Set the changelog date to the planned publication date of 26 December 2026.
- [ ] Confirm the publication date, tag the merged commit on `main` as `v1.0.0` and publish the verified APK.
