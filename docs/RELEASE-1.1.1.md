# Prezzi Carburante 1.1.1 release record

[Version 1.1.1](https://github.com/PicciHud/prezzicarburante/releases/tag/v1.1.1) was published on 26 December 2026. The [changelog](../CHANGELOG.md#111) covers F-004, D-001, M-002 and M-003.

## Source and workflow

The [v1.1.0 run](https://github.com/PicciHud/prezzicarburante/actions/runs/52014918565) failed during source checks. Its commit lacked the versioned changelog heading and still defined version 1.0.3. The tag remains unchanged.

[PR #41](https://github.com/PicciHud/prezzicarburante/pull/41) merged as `fd7a8a49f6e64b77d57f79bcfe8a1884dfc4e977fa0409c1b18e9ed4883aa78b`. The annotated tag `v1.1.1` resolves to that commit. The owner reported successful local checks, including zero lint errors and two warnings per variant, and confirmed the pre-tag checks. [GitHub Actions run 52016438016](https://github.com/PicciHud/prezzicarburante/actions/runs/52016438016) succeeded.

## Public APK

The SHA-256 of the downloaded [PrezziCarburante-1.1.1.apk](https://github.com/PicciHud/prezzicarburante/releases/download/v1.1.1/PrezziCarburante-1.1.1.apk) matched both the release notes and GitHub asset metadata.

```text
7faa46219284df63b69928c4564be14c93b6ee03ccc84f764bdc99ec1b11271e
```

Android Build Tools 36.0.0 confirmed package `com.dado.prezzicarburante`, version `1.1.1` and code `1001001`. APK Signature Scheme v3 verification passed with one signer matching the [trusted certificate](../README.md#verify-the-download). The 16 KB alignment check passed. The digest above applies only to the signed public download.

## APK size

The universal APK is 66,906,897 bytes. The four MapLibre native libraries account for 42,050,020 stored bytes across arm64-v8a, armeabi-v7a, x86 and x86_64. [D-028](../ROADMAP.md#documentation-and-distribution) tracks the proposed comparison with separate APKs per ABI.

## Device installation

The owner reported a successful installation through Obtainium and confirmed the following checks on the installed release.

- **Impostazioni → Informazioni → Versione app** displayed `1.1.1`.
- The default municipality (F-004) worked as expected.
- The app restored the last complete search offline.
- The installed APK's SHA-256 matched the [public APK digest](#public-apk).
