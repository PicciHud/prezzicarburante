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
- [ ] System, light and dark themes, device colours and search preservation after restart.
- [ ] Search reset on changed preferences, preservation on unchanged values and one-off filters.
- [ ] Separate LPG and general service presets, nearby radius and persistence across restarts.
- [ ] Large text, narrow screens and rotation.
- [ ] Station details, retry and external directions.
- [ ] Map consent persistence and revocation across both variants, map controls, selection and recovery.
- [ ] Single detail sheet and licence navigation after [background restoration](NOTES.md#signed-candidate-checks).

## Before publication

- [ ] Complete the [release gates](NOTES.md#release-gates) and obtain owner approval.
- [ ] Recheck the final signed APK against the changelog checksum. If the file changed, repeat candidate verification and device checks.
- [ ] At publication, replace the unreleased marker with the release date and use tag `v1.0.0`.
