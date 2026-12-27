# Prezzi Carburante 1.1.3 release record

[Version 1.1.3](https://github.com/PicciHud/prezzicarburante/releases/tag/v1.1.3) was published on 27 December 2026. It closes the [ten audit items](AUDIT-BACKLOG.md) listed in the [changelog](../CHANGELOG.md#113).

## Source and workflow

[PR #49](https://github.com/PicciHud/prezzicarburante/pull/49) merged as `9bb127f1b51918703d39fe025142ee34cc6176e9c51ce14ad5c566b25c7081b0`. The local and remote annotated tag `v1.1.3` resolved to this commit. Both build and release jobs succeeded in [GitHub Actions run 52115906032](https://github.com/PicciHud/prezzicarburante/actions/runs/52115906032) for the same commit.

## Local checks

The owner reported successful builds, tests and unsigned release checks. No separate local signed candidate result was confirmed. The offline checks passed 27 Python tests and verified the map and municipality assets.

## Public APK

The independently downloaded [PrezziCarburante-1.1.3.apk](https://github.com/PicciHud/prezzicarburante/releases/download/v1.1.3/PrezziCarburante-1.1.3.apk) was 66,931,473 bytes. Its SHA-256 matched both the release notes and GitHub asset metadata. This digest applies only to the signed public download.

```text
f775fd1b43e6b26a04b9283f332e5ec8cd1a9d00853c3204a008009ae8bb08b2
```

- Android Build Tools 36.0.0 confirmed package `com.dado.prezzicarburante`, version `1.1.3`, code `1001003`, minimum API 35 and target API 37.
- APK Signature Scheme v3 verification passed with one signer matching the [trusted certificate](../README.md#verify-the-download). The 16 KB alignment check passed.
- The APK requested `ACCESS_NETWORK_STATE` and omitted `ACCESS_WIFI_STATE`.
- All 14 map assets, the municipality catalogue, boundaries and notice matched the reviewed sources. The MCB1 file was stored without recompression.
- All four packaged `libmaplibre.so` files matched the pinned MapLibre OpenGL 13.8.1 AAR byte for byte. The AAR matched its Gradle SHA-256 pin. [M-013](../ROADMAP.md#maintenance-and-security) remains open under the [standing decision](DATA_SOURCES.md#native-security-review). The binary comparison does not update the 1.1.2 advisory review.

## Device installation

The owner reported successful installation through Obtainium. The installed file was not independently inspected.
