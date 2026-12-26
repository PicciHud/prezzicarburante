# Prezzi Carburante 1.0.1 release checklist

Historical record for the [1.0.1 attempt](../CHANGELOG.md#101). Keep the [1.0.0 test record](RELEASE-1.0.0.md) separate. No signed 1.0.1 APK has been verified yet.

## Before tagging

The owner reported passing the local checks below on `772feaf`, including the debug Settings and Room suites. The native strip warning persisted on the unsigned release.

- [x] Run the [verification suite](NOTES.md#verification) with fresh Gradle caches and strict dependency verification. Check lint and packaged assets.
- [x] Check the [variants](NOTES.md#variant-checks) before [device testing](NOTES.md#device-checks). Expect release 1.0.1 and debug 1.0.1-debug, both with code 1000001.
- [ ] Review the [release gates](NOTES.md#release-gates), including native libraries, provider terms, privacy and notices. Record the SHA-256 and results for any [locally signed candidate](SIGNING.md#sign-a-local-release-candidate).
- [x] Verify the [tag rulesets](NOTES.md#release-tag-protection) and [protected environment](NOTES.md#protected-release-environment). Confirm the public certificate fingerprint against the owner's trusted copy.

## GitHub Actions release

The owner merged PR #32, pushed `v1.0.1` at `53b5f7a` and approved the release job. The [hosted build](https://github.com/PicciHud/prezzicarburante/actions/runs/51975406236) passed strict verification and uploaded the unsigned APK. The second job failed at `commits/tags/v1.0.1` with HTTP 422. Artifact download, signing and publication were skipped. Keep the tag unchanged.

## Second job review

The B-026 fix was tested separately from the tagged workflow. The new lookup resolved both existing Git references and their annotated tag objects to the same commits as local Git. Replaying the public API responses with the workflow scripts extracted each version's notes from the matching changelog. Offline tests cover lightweight tags, mismatches and invalid responses.

A temporary harness ran 52 simulated Bash cases across both jobs, including duplicate releases, missing artifacts, signing and cleanup failures, signer mismatches and file changes before upload. Local Android Build Tools 36.0.0 checked alignment on the unsigned release and exercised certificate parsing on a debug APK. These checks did not test the hosted download, production key, runner Build Tools 37.0.0 or GitHub publication.
