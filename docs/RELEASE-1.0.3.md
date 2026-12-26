# Prezzi Carburante 1.0.3 release record

[Version 1.0.3](https://github.com/PicciHud/prezzicarburante/releases/tag/v1.0.3) was the first public release. The [changelog](../CHANGELOG.md#103) describes the app and the signer verification fix. Tags v1.0.0 through v1.0.2 remain unchanged.

## Before tagging

[PR #34](https://github.com/PicciHud/prezzicarburante/pull/34) merged as `3db4f773d9f81482ad4ae2d42598f0c107cadf42eb705b95b3288d6a887dc6a4`. The annotated tag `v1.0.3` resolved to that commit on main. The only change in the app module since 1.0.2 was the patch number. The owner chose the hosted build and skipped a local rebuild.

## GitHub Actions release

The [release run](https://github.com/PicciHud/prezzicarburante/actions/runs/51986231319) passed the offline regression tests, strict Gradle checks, lint, optimized build and version checks. The unsigned APK matched the reviewed map assets and municipal data. MapLibre libraries matched the pinned AAR for all four ABIs.

The owner confirmed the unsigned checksum before approval. The second job resolved the tag (B-026), signed the APK, verified the signer (B-027) and published one APK. The [previous attempt](RELEASE-1.0.2.md#signer-verification-regression) had stopped during signature verification.

| APK | SHA-256 |
| --- | --- |
| Unsigned build artifact | `fbe82bceec85cc5f5e8e94fa1b8167018eefc7d09aec14e64088366afa3cd120` |
| Published [PrezziCarburante-1.0.3.apk](https://github.com/PicciHud/prezzicarburante/releases/download/v1.0.3/PrezziCarburante-1.0.3.apk) | `76b8b164c99c01b921e1069ddc4f827b61bc7f04b4c42133814f2ec58c31fd96` |

The public download matched the release checksum. It contained `com.dado.prezzicarburante` version `1.0.3` (code `1000003`). APK Signature Scheme v3 verification passed with one signer matching the [trusted certificate fingerprint](../README.md#verify-the-download). The 16 KB alignment check passed. All 190 entries from the unsigned APK retained identical contents.

## Device update

The owner reported a successful update through Obtainium. The installed file's SHA-256 was not measured. The [earlier signed device tests](RELEASE-1.0.0.md#locally-signed-candidate) cover the local 1.0.0 candidate only.

## APK size

The universal APK is 66,849,553 bytes. MapLibre accounts for 42,050,020 bytes across arm64-v8a, armeabi-v7a, x86 and x86_64. The municipal boundary index accounts for 17,847,948 bytes. The DEX entry occupies 3,405,332 bytes and its R8 marker confirms a full-mode release build. No comparison build measured R8 savings. [D-028](../ROADMAP.md#documentation-and-distribution) tracks the evaluation of separate APKs by ABI.
