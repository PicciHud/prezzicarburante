# Prezzi Carburante 1.0.0 release checklist

Use the [1.0.0 changelog entry](../CHANGELOG.md) for the GitHub release body. Keep this checklist internal to the release process.

## Signed candidate

- [x] Verify the signed APK and match its checksum to the installed package.
- [x] Confirm launch, version 1.0.0, separate preferences and history, the first map consent prompt and isolation after a debug preference change.

## Functional checks

Run the [device checks](NOTES.md#device-checks) on the signed release. Keep unavailable cases open and report only anonymized outcomes.

- [x] Municipality search, price display, service filters, paired municipality, offline restoration, failed refresh and retry.
- [ ] Empty results and geographic exclusions.
- [x] Nearby search submission, permission denial, return to municipality search, approximate and precise access.
- [x] Nearby radius, fuel and service filters and switching between price and distance without refreshing.
- [x] Rotation during location lookup, interruption on backgrounding, offline failure and explicit retry.
- [ ] Partial coverage, tied prices and unpriced rows when available.
- [x] System, light and dark themes, device colours and search preservation after restart.
- [x] Search reset on changed preferences, preservation on unchanged values and one-off filters.
- [x] Separate LPG and general service presets, nearby radius and persistence across restarts.
- [x] Large text, narrow screens and rotation.
- [x] Local station offers, request disclosure, offline failure and explicit retry.
- [x] Full detail, validity dates, scrolling, offline collapse and expansion, dismissal and reopening.
- [x] External directions and return to the app.
- [ ] When available, check cancellation during loading, missing coordinates and missing map handlers.
- [x] Map notice, policy link, refusal, session access, remembered consent and revocation.
- [ ] Verify consent isolation after revocation in debug with release consent remembered. The initial functional tests covered map use only in the signed release.
- [x] Direct and station entry, gestures, recentring, selection, single detail sheet and return to List.
- [ ] Dense marker chooser and live resizing when available.
- [x] Map credits, symbol guide and offline licence navigation.
- [x] Offline map startup, return to List and startup retry.
- [x] Network warning and automatic recovery of unloaded areas without further gestures.
- [ ] Manual reload with preserved camera, selection and original target if tiles remain incomplete.
- [x] Restore camera, selection and [one open detail sheet](NOTES.md#signed-candidate-checks) during the same visit.
- [ ] If interrupted during loading, verify that the full detail request stays cancelled on return.

## Before publication

- [x] Verify signature, alignment, manifest permissions, all 20 source assets and the [changelog checksum](../CHANGELOG.md). The release runtime dependency report passed offline with strict verification. MapLibre OpenGL 13.8.1 and OkHttp Android 5.5.1 match the map notices.
- [x] Repeat the [native review](DATA_SOURCES.md#native-security-review). The signed APK matches the pinned AAR on all four ABIs. OSV returned the same seven native findings and no matches for the 106 Maven coordinates or RapidJSON. The accepted residual FreeType risk remains.
- [x] Compare the map disclosure and credits against [provider terms](https://openfreemap.org/tos/), [privacy policy](https://openfreemap.org/privacy/) and [attribution requirements](https://openfreemap.org/). Review consent, transport and cache controls in source.
- [x] Review the existing debug lint report. It lists zero errors, four update suggestions and four resource or UI warnings (VectorPath, IconMissingDensityFolder, ViewConstructor and UseKtx).
- [x] Before first map use on the matching debug APK, verify absence of the map directory and database and check the filtered sample for selected markers.
- [x] After first map use in debug, the [device check](NOTES.md#device-checks) found empty tiles, resources and regions tables and no selected markers in the filtered sample.
- [ ] Review runtime network behaviour separately. Filtered samples are not a traffic capture.
- [x] Verify effective GitHub rules on `main`. Pull requests are required with zero approvals, force pushes are blocked and deletion is restricted.
- [x] Verify the active `v*` tag ruleset. It allows creation, restricts updates and deletion, and blocks force pushes.
- [x] The owner confirmed empty bypass lists for both rulesets in repository settings.
- [ ] Review outstanding conditional cases and complete the [release gates](NOTES.md#release-gates) with owner approval.
- [ ] Recheck the final signed APK against the changelog checksum. If the file changed, repeat candidate verification and device checks.
- [ ] At publication, replace the unreleased marker with the release date and use tag `v1.0.0`.
