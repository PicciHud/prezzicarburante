# Prezzi Carburante 1.1.2 release record

[Version 1.1.2](https://github.com/PicciHud/prezzicarburante/releases/tag/v1.1.2) was published on 27 December 2026. [F-005](../CHANGELOG.md#112) adds fill-up estimates, price comparisons and temporary simulations.

## Source and workflow

[PR #45](https://github.com/PicciHud/prezzicarburante/pull/45) merged as `1e373fb30ce45311f4b0ee7f263e13b77849fa07bc406ba216b7ca28fc41a880`. The local and remote annotated tag `v1.1.2` resolved to this commit. Both the build and release jobs succeeded in [GitHub Actions run 52105612389](https://github.com/PicciHud/prezzicarburante/actions/runs/52105612389) for the same commit.

## Local checks

The owner reported successful builds, variant and permission checks, debug device tests, and signing and device checks on the optimized local candidate. Local lint reports showed zero errors and two warnings per variant (`GradleDependency` and `IconMissingDensityFolder`). The [native dependency review](DATA_SOURCES.md#native-security-review) covered the local unsigned APK. The owner accepted the documented residual FreeType risk under the existing mitigations. [M-013](../ROADMAP.md#maintenance-and-security) remains open.

## Public APK

The independently downloaded [PrezziCarburante-1.1.2.apk](https://github.com/PicciHud/prezzicarburante/releases/download/v1.1.2/PrezziCarburante-1.1.2.apk) was 66,931,473 bytes. Its SHA-256 matched both the release notes and GitHub asset metadata. This digest applies only to the signed public download.

```text
9f662683d49fdf64123201590e281b3641befc7e1f444d9ae129d11f2ffb7090
```

- Android Build Tools 36.0.0 confirmed package `com.dado.prezzicarburante`, version `1.1.2`, code `1001002`, minimum API 35 and target API 37.
- APK Signature Scheme v3 verification passed with one signer matching the [trusted certificate](../README.md#verify-the-download). The 16 KB alignment check passed.
- The APK requested `ACCESS_NETWORK_STATE` and omitted `ACCESS_WIFI_STATE`.
- All 14 map assets, the municipality catalogue, boundaries and notice matched the reviewed sources. The MCB1 file was stored without recompression.
- The four packaged `libmaplibre.so` files matched the pinned MapLibre OpenGL 13.8.1 AAR byte for byte across arm64-v8a, armeabi-v7a, x86 and x86_64. They accounted for 42,050,020 stored bytes.

## Device installation

The owner reported successful public APK checks and installation through Obtainium. The independent checks above cover the public download. The installed file was not independently inspected.
