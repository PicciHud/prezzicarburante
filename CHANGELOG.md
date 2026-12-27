# Changelog

## Unreleased

## 1.1.3

[Published on 27 December 2026](https://github.com/PicciHud/prezzicarburante/releases/tag/v1.1.3) · [APK verification](docs/RELEASE-1.1.3.md#public-apk)

### Fixes

- Audit 01 — Include nearby provinces at the edge of the search radius using the same distance model as station filtering.
- Audit 02, 06 — Keep map consent removal available after storage failures and allow a manual reload when network monitoring is unavailable.
- Audit 09 — Show the existing directions error if Android blocks the external maps app.
- Audit 10 — Let map sheets slide back after short drags and allow a new drag during the return.

### Performance

- Audit 03, 04, 05, 08 — Prepare nearby sort orders off the main thread, index map stations, reuse fill-up estimates and limit price label placement to visible markers.

### Release workflow

- Audit 07 — Check release order before building and signing. Queue publication across tags to prevent concurrent version checks from admitting a downgrade.

### Installation

Download **PrezziCarburante-1.1.3.apk** for Android 15 (API 35) or later. [Verify the download](https://github.com/PicciHud/prezzicarburante#verify-the-download) against the SHA-256 in the GitHub release notes before installing.

## 1.1.2

[Published on 27 December 2026](https://github.com/PicciHud/prezzicarburante/releases/tag/v1.1.2) · [APK verification](docs/RELEASE-1.1.2.md#public-apk)

### Features

- F-005 — Set **Litri per il pieno** in Settings to see estimated costs for petrol, diesel and LPG in both result lists, including offline results. Changing or removing the quantity preserves the current and saved searches. Open station details from List or Map to compare costs with the cheapest matching offer and simulate a different quantity without changing Settings. Methane is excluded because it is priced per kilogram.

### Installation

Download **PrezziCarburante-1.1.2.apk** for Android 15 (API 35) or later. [Verify the download](https://github.com/PicciHud/prezzicarburante#verify-the-download) against the SHA-256 in the GitHub release notes before installing.

## 1.1.1

[Published on 26 December 2026](https://github.com/PicciHud/prezzicarburante/releases/tag/v1.1.1) · [APK verification](docs/RELEASE-1.1.1.md#public-apk)

### Features

- F-004 — Choose a default municipality in Settings. New forms preselect it, and **Usa predefinito** restores it in the filters while keeping the current fuel and service. Tap **Cerca prezzi** to start a search. The last complete search still opens first. Setting, changing or removing the default clears current and saved searches.

### Documentation and distribution

- D-001 — Add clickable GitHub, Obtainium and Tern badges to the README, with a repository URL for manual setup.

### Maintenance

- M-002 — Use `Canvas.withTranslation` to position station logos on the map. Limit lint suppressions to the programmatically constructed map overlay and one Tamoil vector path. Preserve the artwork and keep the resource directory density warning visible.
- M-003 — Update Ktor to 3.6.3, Activity Compose to 1.13.1, KSP to 2.3.16 and the Gradle wrapper to 9.9.4. Set the KSP-only Guava constraint to 33.8.0-jre and add the Kotlin 2.4.21 checksums required for strict build verification.

### Installation

Download **PrezziCarburante-1.1.1.apk** for Android 15 (API 35) or later. [Verify the download](https://github.com/PicciHud/prezzicarburante#verify-the-download) against the SHA-256 in the GitHub release notes before installing.

## 1.0.3

Prezzi Carburante compares fuel prices across Italy using MIMIT Osservaprezzi data. The interface is in Italian.

### Features

- Search by municipality without sharing your location, or choose a nearby radius and sort stations by price or distance.
- Filter by fuel and service mode. A star marks every offer tied for the lowest displayed price.
- Open station details and get directions in an external maps app.
- Explore results on the optional online map after giving consent.
- Reopen the last complete search offline with its original time and prices.

### Release workflow

- B-027 — Verify a single trusted APK signer with Android Build Tools 36 and 37 and distinguish verification failures in the release job.

### Installation

Download **PrezziCarburante-1.0.3.apk** for Android 15 (API 35) or later.

### Verify the download

Compare the APK checksum with the SHA-256 in the GitHub release notes. Follow the [verification instructions](https://github.com/PicciHud/prezzicarburante#verify-the-download) to check the file and signing certificate before installation.

## 1.0.2

The build and signing steps succeeded. The release job stopped during signed APK verification. No APK was published.

### Release workflow

- B-026 — Resolve annotated and lightweight tags and check the target commit before signing.

## 1.0.1

The build succeeded, but the release job stopped during tag verification. No APK was signed or published.

### Build fixes

- B-025 — Added the missing Gradle checksums for build and Android lint metadata so strict dependency verification can run with a fresh cache.

## 1.0.0

The tagged build stopped during dependency verification. No APK was published.
