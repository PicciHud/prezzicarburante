# Prezzi Carburante 1.0.1 release checklist

Use the [1.0.1 changelog entry](../CHANGELOG.md#101) for the first publication. Keep the [1.0.0 test record](RELEASE-1.0.0.md) separate. No signed 1.0.1 APK has been verified yet.

## Before tagging

The owner reported passing the local checks below on `772feaf`, including the debug Settings and Room suites. The native strip warning persisted on the unsigned release.

- [x] Run the [verification suite](NOTES.md#verification) with fresh Gradle caches and strict dependency verification. Check lint and packaged assets.
- [x] Check the [variants](NOTES.md#variant-checks) before [device testing](NOTES.md#device-checks). Expect release 1.0.1 and debug 1.0.1-debug, both with code 1000001.
- [ ] Review the [release gates](NOTES.md#release-gates), including native libraries, provider terms, privacy and notices. Record the SHA-256 and results for any [locally signed candidate](SIGNING.md#sign-a-local-release-candidate).
- [ ] Verify the [tag rulesets](NOTES.md#release-tag-protection) and [protected environment](NOTES.md#protected-release-environment). Confirm the public certificate fingerprint against the owner's trusted copy.

## GitHub Actions release

- [ ] The owner merges the reviewed changes and pushes a new `v1.0.1` tag at the reviewed tip of `main`. Leave `v1.0.0` unchanged.
- [ ] Check the commit, actors, version, successful build and unsigned APK checksum before granting the [single approval](SIGNING.md#maintainer-approval) for signing and publication.
- [ ] Confirm automated signature, certificate and alignment checks passed. Verify the release notes include the signed APK checksum and the only uploaded asset is `PrezziCarburante-1.0.1.apk`.
- [ ] Check the [public download](../README.md#verify-the-download) against the release checksum and trusted certificate fingerprint. Record its SHA-256 separately from local results.
