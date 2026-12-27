<img src="docs/assets/prezzi-carburante.svg" width="96" height="96" alt="">

# Prezzi Carburante

Compare fuel prices across Italy using the Ministry of Enterprises and Made in Italy (MIMIT) Osservaprezzi service. The Android app has an Italian interface, no accounts, ads or analytics.

- Choose **Comune** to search within an ISTAT municipal boundary without location permission.
- Set **Comune predefinito** in **Impostazioni** to preselect a municipality in new forms. **Usa predefinito** restores it in the filters without starting a search. Changing the default clears the current and saved searches.
- Choose **Vicino a me** to search across municipal borders. The phone calculates distances locally. MIMIT receives area identifiers and fuel filters that can reveal the vicinity.
- Compare matching offers, open station details and request directions. The last complete search is available offline. Starting the app does not refresh prices.
- Set **Litri per il pieno** to estimate costs for petrol, diesel and LPG, even offline. Open [station details](docs/SPEC.md#fill-up-estimates) to compare with the cheapest matching offer or simulate another quantity.
- Open **Mappa** to explore the current results. Map loading requires consent. OpenFreeMap and Cloudflare can infer the displayed area and zoom from requests.
- Tap a station and choose **Dettagli** to replace the card with its details. Close once to return to the map. Find offline map licences under **Impostazioni → Informazioni → Attribuzioni della mappa → Licenze**.

## Install

<a href="https://github.com/PicciHud/prezzicarburante/releases/latest"><img src="https://raw.githubusercontent.com/vadret/android/master/assets/get-github.png" height="50" alt="Get Prezzi Carburante on GitHub"></a>
<a href="https://apps.obtainium.imranr.dev/redirect.html?r=obtainium%3A%2F%2Fadd%2Fhttps%3A%2F%2Fgithub.com%2FPicciHud%2Fprezzicarburante"><img src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png" height="50" alt="Add Prezzi Carburante to Obtainium"></a>
<a href="https://tern.munzzyy.dev/add/#url=https://github.com/PicciHud/prezzicarburante"><img src="https://tern.munzzyy.dev/badge.png" height="50" alt="Add Prezzi Carburante to Tern"></a>

Prezzi Carburante requires Android 15 (API 35) or later. The universal APK supports arm64-v8a, armeabi-v7a, x86 and x86_64.

- **GitHub Releases** — Download the APK from the [latest release](https://github.com/PicciHud/prezzicarburante/releases/latest) and [verify it](#verify-the-download) before installing.
- **Obtainium or Tern** — Tap the corresponding badge on your Android device to add Prezzi Carburante and check for updates. If the link does not open the app, paste `https://github.com/PicciHud/prezzicarburante` into **Add App**.

The release uses `com.dado.prezzicarburante`. The [debug variant](docs/NOTES.md#application-ids-and-versioning) installs separately as `com.dado.prezzicarburante.debug`.

## Verify the download

**Signing certificate SHA-256**

```text
e1af4aeb4c80bbecfa5ab5346f00060390a0009575887238e2b32df35c7b1bff
```

In the download directory, run the command for your system. Replace `PrezziCarburante-1.1.3.apk` in the examples below with the name of the APK you downloaded.

| System | Command |
| --- | --- |
| Linux | `sha256sum PrezziCarburante-1.1.3.apk` |
| macOS | `shasum -a 256 PrezziCarburante-1.1.3.apk` |
| Windows PowerShell | `Get-FileHash -Algorithm SHA256 .\PrezziCarburante-1.1.3.apk` |

Compare the file checksum with the SHA-256 in the release notes for that version. To verify the signer, add Android SDK Build Tools to your PATH and run the following command.

```sh
apksigner verify --verbose --print-certs PrezziCarburante-1.1.3.apk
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
- [1.1.3 release verification](docs/RELEASE-1.1.3.md)
- [Roadmap and open issues](ROADMAP.md)
- [Search, station details, map and settings](docs/SPEC.md)
- [Architecture, data contracts, asset generation and credits](docs/DATA_SOURCES.md)
- [Builds, tests, troubleshooting and release requirements](docs/NOTES.md)
- [Release signing for maintainers](docs/SIGNING.md)
- [Repository instructions for agents](AGENTS.md)

Application code is licensed under [GPL-3.0-or-later](LICENSE). Data, brand artwork and map resources have separate [attribution requirements](docs/DATA_SOURCES.md#credits).
