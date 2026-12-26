# Prezzi Carburante 1.0.2 release checklist

Use the [1.0.2 changelog entry](../CHANGELOG.md#102) for the first publication. Keep the [1.0.0](RELEASE-1.0.0.md) and [1.0.1](RELEASE-1.0.1.md) tags and test records unchanged.

## Before tagging

The owner reported passing the local checks below on `8d664b2`. The unsigned release build still warned about native library stripping.

- [x] Run the [verification suite](NOTES.md#verification) with fresh Gradle caches and strict dependency verification. Check lint, packaged assets and the [offline tag test](NOTES.md#release-tag-verification).
- [x] Inspect the [variants](NOTES.md#variant-checks) before [device testing](NOTES.md#device-checks). Expect release 1.0.2 and debug 1.0.2-debug, both with code 1000002.
- [ ] Review the [release gates](NOTES.md#release-gates), including native libraries, provider terms, privacy and notices. Record the SHA-256 and results for any [locally signed candidate](SIGNING.md#sign-a-local-release-candidate).
- [ ] Verify the [tag rulesets](NOTES.md#release-tag-protection), [protected environment](NOTES.md#protected-release-environment) and [certificate fingerprint](../README.md#verify-the-download) against the owner's trusted copy.

## GitHub Actions release

- [ ] The owner merges the reviewed changes and pushes a new `v1.0.2` tag at the reviewed tip of `main`.
- [ ] Check the commit, actors, version, successful build and unsigned APK checksum before granting the [single approval](SIGNING.md#maintainer-approval) for signing and publication.
- [ ] Confirm the tag resolves to the triggering commit and that artifact, signature, certificate and alignment checks pass.
- [ ] Verify the release notes include the signed APK checksum and the only uploaded asset is `PrezziCarburante-1.0.2.apk`.
- [ ] Verify the [public download](../README.md#verify-the-download) against the release checksum and trusted certificate fingerprint. Record its SHA-256 separately from local results.
