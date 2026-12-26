# Prezzi Carburante 1.0.3 release checklist

Use the [1.0.3 changelog entry](../CHANGELOG.md#103) for the first publication. Preserve the earlier tags and the [1.0.2 verification record](RELEASE-1.0.2.md). The owner chose the hosted build for this version. Previous device checks cover earlier APKs only.

## Before tagging

- [ ] The owner pushes the reviewed branch and merges the PR. Confirm the merged commit matches the reviewed changes.
- [ ] Review the [release gates](NOTES.md#release-gates), [tag rulesets](NOTES.md#release-tag-protection), [protected environment](NOTES.md#protected-release-environment) and [certificate fingerprint](../README.md#verify-the-download) against the trusted copy.
- [ ] The owner creates and pushes a new tag named `v1.0.3` at the reviewed tip of `main`.

## GitHub Actions release

- [ ] Verify the repository, actors, tag and commit. Check the [tag](NOTES.md#release-tag-verification) and [signer](NOTES.md#release-signer-verification) regression suites, strict Gradle build, tests, lint and packaged assets.
- [ ] Confirm the unsigned APK has ID `com.dado.prezzicarburante`, version `1.0.3` and code `1000003`. Compare its SHA-256 with the build summary before the owner's [single approval](SIGNING.md#maintainer-approval).
- [ ] Confirm the release job verifies the tag and artifact, signs the APK, verifies the single trusted signer (B-027) and checks alignment and the signed APK checksum.
- [ ] Check that the release notes include the signed APK checksum and the only uploaded asset is `PrezziCarburante-1.0.3.apk`.
- [ ] [Verify the public download](../README.md#verify-the-download) against the published checksum and trusted certificate fingerprint. Record its SHA-256 separately from the unsigned artifact.
