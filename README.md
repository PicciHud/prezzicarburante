<img src="docs/assets/prezzi-carburante.svg" width="96" height="96" alt="">

# Prezzi Carburante

Compare fuel prices across Italy using the Ministry of Enterprises and Made in Italy (MIMIT) Osservaprezzi service. The Android app has an Italian interface, no accounts, ads or analytics.

- Choose **Comune** to search within an ISTAT municipal boundary without location permission.
- Choose **Vicino a me** to search across municipal borders. The phone calculates distances locally. MIMIT receives area identifiers and fuel filters that can reveal the vicinity.
- Compare matching offers, open station details and request directions. The last complete search is available offline. Starting the app does not refresh prices.
- Open **Mappa** to explore the current results. Map loading requires consent. OpenFreeMap and Cloudflare can infer the displayed area and zoom from requests.
- Tap a station and choose **Dettagli** to replace the card with its details. Close once to return to the map. Find offline map licences under **Impostazioni → Informazioni → Attribuzioni della mappa → Licenze**.

## First release plan

The first planned release is `1.0.3` with application ID `com.dado.prezzicarburante`. Debug uses `com.dado.prezzicarburante.debug` and version `1.0.3-debug` for side-by-side testing. See [application IDs and versioning](docs/NOTES.md#application-ids-and-versioning).

The [approved release plan](docs/NOTES.md#future-signing-and-publication-requirements) uses one GitHub Actions VM for the build and a second for signing and publication after a single maintainer approval. The [workflow](.github/workflows/release.yml) publishes the verified APK and its checksum. The earlier tags `v1.0.0`, `v1.0.1` and `v1.0.2` have no published APKs.

## Verify the download

**Signing certificate SHA-256**

```text
e1af4aeb4c80bbecfa5ab5346f00060390a0009575887238e2b32df35c7b1bff
```

Download the APK from [GitHub Releases](https://github.com/PicciHud/prezzicarburante/releases). In the download directory, run the command for your system. These examples use version 1.0.3.

| System | Command |
| --- | --- |
| Linux | `sha256sum PrezziCarburante-1.0.3.apk` |
| macOS | `shasum -a 256 PrezziCarburante-1.0.3.apk` |
| Windows PowerShell | `Get-FileHash -Algorithm SHA256 .\PrezziCarburante-1.0.3.apk` |

Compare the file checksum with the SHA-256 in the release notes for that version. To verify the signer, add Android SDK Build Tools to your PATH and run the following command.

```sh
apksigner verify --verbose --print-certs PrezziCarburante-1.0.3.apk
```

Check that verification succeeds and there is exactly one signer. Compare the `certificate SHA-256 digest` for that signer (the prefix varies by Build Tools version) with the certificate fingerprint above, ignoring case and colons. Do not install the APK if either check fails or a reference value is missing.

## Run locally

Use a full JDK 17, Android SDK Platform 37 and a device or emulator running Android 15 (API 35) or later. Set `ANDROID_HOME` to the SDK directory or put its absolute path in `sdk.dir` in the untracked root `local.properties`. Run from the repository root with Android Platform Tools on PATH.

```sh
./gradlew --dependency-verification strict :app:assembleDebug
adb install -r -t app/build/outputs/apk/debug/app-debug.apk
```

If a differently signed build with the same ID is already installed, use another test device or emulator to preserve its data.

Open **Prezzi Carburante Debug** from the launcher. New searches require Internet access.

## Documentation

- [Changelog](CHANGELOG.md)
- [Roadmap and open issues](ROADMAP.md)
- [Search, station details, map and settings](docs/SPEC.md)
- [Architecture, data contracts, asset generation and credits](docs/DATA_SOURCES.md)
- [Builds, tests, troubleshooting and release requirements](docs/NOTES.md)
- [Release signing for maintainers](docs/SIGNING.md)
- [Repository instructions for agents](AGENTS.md)

Application code is licensed under [GPL-3.0-or-later](LICENSE). Data, brand artwork and map resources have separate [attribution requirements](docs/DATA_SOURCES.md#credits).
