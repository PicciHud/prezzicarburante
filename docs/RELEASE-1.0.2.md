# Prezzi Carburante 1.0.2 release checklist

The [1.0.2 release attempt](../CHANGELOG.md#102) stopped before publication. Keep the [1.0.0](RELEASE-1.0.0.md) and [1.0.1](RELEASE-1.0.1.md) tags and test records unchanged.

## Before tagging

The owner reported passing the local checks below on `8d664b2`. The unsigned release build still warned about native library stripping.

- [x] Run the [verification suite](NOTES.md#verification) with fresh Gradle caches and strict dependency verification. Check lint, packaged assets and the [offline tag test](NOTES.md#release-tag-verification).
- [x] Inspect the [variants](NOTES.md#variant-checks) before [device testing](NOTES.md#device-checks). Expect release 1.0.2 and debug 1.0.2-debug, both with code 1000002.
- [x] Review the [release gates](NOTES.md#release-gates), including native libraries, provider terms, privacy and notices. Record the SHA-256 and results for any [locally signed candidate](SIGNING.md#sign-a-local-release-candidate).
- [x] Verify the [tag rulesets](NOTES.md#release-tag-protection), [protected environment](NOTES.md#protected-release-environment) and [certificate fingerprint](../README.md#verify-the-download) against the owner's trusted copy.

## GitHub Actions release

The owner pushed `v1.0.2` at `f8cd8e9` and approved [the run](https://github.com/PicciHud/prezzicarburante/actions/runs/51982247860) after checking the unsigned artifact. Its APK SHA-256 was `04b6c412d0f10a634c49409e00d053dc91da91e8737f9a06e7e2af26ab25f473`. The owner accepted the [1.0.0 signed candidate tests](RELEASE-1.0.0.md#locally-signed-candidate) for this attempt. No signed 1.0.2 APK was tested on a device.

The second job resolved the tag (B-026), checked the artifact and completed signing. The verification step exited with code 1. Publication was skipped. No signed APK checksum was recorded.

### Signer verification regression

B-027 was reproduced with an Android test APK. Build Tools 37 printed `V3.0 Signer:` where 36 printed `Signer #1`. The original extraction returned an empty digest with 37. The hosted error did not identify the failing command.

The [updated check](NOTES.md#release-signer-verification) passed with both reports at API 35 and both supported fingerprint formats. These replays used a test certificate and simulated alignment and checksum commands. The production certificate comparison remains unverified.
