# Prezzi Carburante 1.0.0 release checklist

Use the [1.0.0 changelog entry](../CHANGELOG.md) for the GitHub release body. Keep this checklist internal to the release process.

## Locally signed candidate

The completed checks below apply to the locally signed APK. Its SHA-256 is `6eca68031ae49aa95e173d4a6d57af9cf4a05f1165fad37c8df870d387cfa402`. Use it only to identify the tested file. Generate the published checksum from the signed workflow output.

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

- [x] Verify signature, alignment, manifest permissions, all 20 source assets and the local candidate checksum. The release runtime dependency report passed offline with strict verification. MapLibre OpenGL 13.8.1 and OkHttp Android 5.5.1 match the map notices.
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
- [x] Recheck the local candidate checksum, signature and alignment.

## Workflow review

The local review of `e46e14f` passed actionlint 1.7.12 and Bash syntax checks. The pinned action manifests support the configured inputs. Static checks covered permissions, job separation, concurrency and artifact handling. A local model checked the owner, rerun actor, repository and event conditions.

A temporary harness ran 44 Bash cases with synthetic data and simulated tools, including invalid versions, mismatched commits, existing releases, missing or altered artifacts, signing and cleanup failures, certificate mismatches and changelog extraction. The offline Python suites passed 14 tests and the source asset checks passed. These checks did not exercise hosted runners, real credentials, Gradle builds, Android signing or publication.

## GitHub Actions release

- [ ] Verify both [tag rulesets](NOTES.md#release-tag-protection) and the [protected environment](NOTES.md#protected-release-environment), including all five environment secrets.
- [x] Confirm the [public certificate fingerprint](../README.md#verify-the-download) matches the independently saved value. Check the version-only changelog heading.
- [x] Review the [workflow](NOTES.md#approved-workflow-for-100-and-later) locally, including rejected triggers, job isolation, reruns and duplicate prevention.
- [ ] Merge the reviewed workflow and confirm the tagged commit will contain it.
- [ ] As owner, push the new `v1.0.0` tag for the reviewed commit on `main`. Review the build and grant the [single approval](SIGNING.md#maintainer-approval) for signing and publication.
- [ ] Confirm automated signature, certificate and alignment checks passed. Verify the release notes include the signed APK checksum and the only uploaded asset is `PrezziCarburante-1.0.0.apk`.
- [ ] Download the published APK, compare its SHA-256 with the release notes and verify its signature and certificate against the trusted fingerprint. Record the published checksum separately from the local test results.
