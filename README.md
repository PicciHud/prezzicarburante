# Prezzi Carburante
An open-source Android app to find and compare fuel prices across Italy, using public data from the Italian Ministry of Enterprises and Made in Italy (MIMIT).

## Current features

Choose “Comune” or “Vicino a me” in “Lista”. Both forms use spare space below the header to bring the controls within reach. Fuel and service selectors show icons beside the selected values and stack when space is tight.

- **Municipality.** Search for petrol, diesel, LPG or methane. The list and debug map show stations returned by MIMIT with a position inside or on the selected [ISTAT boundary](docs/DATA_SOURCES.md#municipal-result-filter). The app reports missing or invalid coordinates. This search uses no radius and needs no location permission.
- **Nearby.** “Vicino a me” opens the filters, including a 5–50 km radius that can cross municipal borders. Only “Cerca entro … km” can request foreground location. Precise access requires a new fix. With approximate access the app can use a fix up to ten minutes old and shows its age. Distances are calculated locally. MIMIT receives areas and filters, which can reveal the vicinity. The phone’s coordinates and radius stay on the device.
- **Results.** “Lista” shows the area, station count and filters. Tap “Modifica” to edit the filters without starting a request. Results are ordered by lowest matching price. Nearby searches also support distance sorting. A star marks every offer tied for the lowest displayed price. With “Self + Servito”, [station cards](docs/SPEC.md#list-home-screen) show both prices when available.
- **Offline history.** Room restores the last complete search after the settings check. “Ultima ricerca” shows the original search time, while each card shows the station’s own last communication time when available. If settings cannot be read, start a new search or retry in “Impostazioni” to recover saved results. Opening the app does not refresh prices or request location.

## Station details

The lists, details and debug map share [eight bundled logos](docs/DATA_SOURCES.md#station-brand-logos) for IP, Q8, Esso, Tamoil, Eni, Giap, Vega and Costantin. Cards show a pump for independent or unrecognised stations. In “Impostazioni” → “Informazioni” → “Loghi dei distributori”, read the credits offline or follow the Wikimedia Commons links.

Tap a station to see its matching offers and communication time offline. Only “Carica dettaglio completo” and “Riprova” send the station ID to MIMIT. The [expanded detail](docs/SPEC.md#station-detail) keeps the header and close button visible while you scroll through all returned offers and their validity dates. “Riduci” and “Mostra tutti i carburanti” reuse the response until you close the sheet. “Indicazioni” opens the station coordinates in an external maps app.

## Debug map

The first release is intended to use the online map after review and testing. The [offline trials](docs/MAP_TRIALS.md) ended because the national data took too much space and the simplified map lacked detail. Release builds currently have no map tab. The offline municipality catalogue, boundary checks and saved results are independent of this decision.

“Mappa” shows the active results and prices on a light [MapLibre map](docs/SPEC.md#map). OpenFreeMap and its network see the IP address and can infer the viewed area and zoom. This may reveal the vicinity of a nearby search. Open the map for one session or choose “Apri e non mostrare più” to remember the choice on this installation. In “Impostazioni” → “Informazioni”, “Mappa online” shows the current choice. Expand it for the provider’s privacy policy and a visual guide to prices, markers and map controls. Tap “Richiedi conferma al prossimo accesso” to revoke it even when the row is collapsed.

In “Impostazioni” → “Informazioni”, expand “Attribuzioni della mappa” for full credits and the offline “Licenze” button. Compact OpenMapTiles and OpenStreetMap links sit beneath the floating search summary.

Rounded labels point to the station dots. A double border marks the selected price. Only that marker can show a logo, and only when it fits alongside the price. A star on dark green marks the lowest price in the mapped results, including ties. Higher prices progress from light green through yellow to orange. A dash on grey means the price is missing. The colours stay fixed as you move or zoom the map.

### Selecting a station

Tap a price or an isolated dot to open its station card. If several dots are within reach, “Scegli un distributore” lists them by lowest matching price with the service mode. A tap near a panel ignores dots covered by it. Visible prices remain selectable. Moving or resizing the map closes the chooser.

The card pairs each price with its service mode, cheapest first, using the map colours. “Entrambi” indicates that both modes are present. Tap “Dettagli” to see the search prices in chips matching the map scale. Closing the detail returns to the selected card at the same zoom. Resizing the live map preserves the selection and zoom while adjusting the margins.

Drag the card handle down or tap the close icon, the same station or empty space to clear the selection. With one card open, tap “Lista” or use Back to find the highlighted station in the current list.

### Returning to the map

If the connection drops, a red warning explains why parts of the map may be blank. The app tries to recover automatically when the connection returns. If the warning still offers “Ricarica mappa”, tap it to reload the map while keeping your view and selected station.

When you return from another app during the same visit, the map can redraw. It remembers the centre, zoom, rotation, tilt, selected station and open detail in memory. Loaded offers stay expanded or collapsed as you left them. If Android stops the screen during a detail request, the local detail stays open. Tap “Carica dettaglio completo” to request the full data again.

Leaving the map tab, changing the results, revoking consent or recreating the Activity ends the visit. The station chooser closes when Android stops the screen.

### Returning to the starting point

The lower-right target restores the initial zoom and north up without requesting a new location. Its destination depends on how you opened the map.

- **From a station in “Lista”.** Tap “Mappa” in the detail sheet when the station has a matching marker. The map centres it above its card. The target returns to that station throughout this visit, even after you close the card or select another station.
- **From the navigation bar.** The map starts without a selection and fits all usable stations. The target returns to the municipal centre (or the centre of the fitted bounds) or the nearby search position. A blue dot marks a precise fix and a ring marks an approximate one.

Restored nearby searches have no saved position. Direct entry therefore has no target button, but opening a station from “Lista” still gives you a target.

## Settings

In [“Impostazioni”](docs/SPEC.md#settings), choose “Segui il sistema”, “Chiaro” or “Scuro” directly under “Aspetto”. On compatible devices, the independent Material You switch applies device colours instead of the default green palette. Both choices persist across restarts. Under “Preferenze di ricerca”, “Raggio di ricerca vicino a me” sets the default radius for nearby searches only. You can also choose the preferred fuel and service mode. “Self + Servito” includes both modes.

Changing the preferred fuel, service mode or nearby radius clears both search forms, the results in List and Map and the last search saved for offline use. The new defaults apply immediately. The app waits for you to start another search.

Changing the theme or palette, resetting the map notice or selecting the same value preserves the search. Filters chosen in List apply to that search only. LPG has its own service preference, initially “Servito”. Petrol, diesel and methane share a separate preference.

[Preferences DataStore](docs/DATA_SOURCES.md#settings-storage) saves choices in private storage excluded from backup. In “Impostazioni” → “Informazioni”, expand “Privacy delle ricerche”, “Prezzi e impianti” or “Comuni e confini” to read the privacy and data source notes offline. “Comuni e confini” explains how ISTAT boundaries help select nearby search areas and filter municipal results, including stations exactly on the boundary. “Licenza” and “Codice sorgente” open the project license and repository in an external app.

See the [current handoff](docs/NOTES.md#current-handoff) for the latest merge, verification scope and deferred work.

## Android build

Build with JDK 17 and Android SDK Platform 37. The minimum device API is 35.
Gradle selects a locally installed JDK 17 for its daemon. The installation must
include `bin/javac`. On Linux, Gradle can discover JDKs installed under
`~/.jdks/`. Set `ANDROID_HOME` to the Android SDK directory, or set `sdk.dir`
to its absolute path in the untracked `local.properties` at the project root.

The Gradle Wrapper pins the distribution and its SHA-256 checksum. The version
catalog pins the Android Gradle plugin, Kotlin and the Compose compiler plugin.
Activity Compose hosts the screen, and Material 3 supplies its theme and text.
The Compose BOM aligns the Compose library versions. Gradle, the Android Gradle
plugin, Kotlin and these AndroidX libraries use the Apache License 2.0.

The Gradle daemon has a 2 GiB heap limit. Run `./gradlew :app:assembleRelease` to build the unsigned APK with R8 code and resource optimization. The [measured release build](docs/NOTES.md#current-handoff) at `3ec1229` was 23.76 MB, down from 50.48 MB before R8 and lossless compression of shared provincial boundaries. The [online map](#debug-map) remains exclusive to debug builds.

Use the [strict build and verification commands](docs/NOTES.md#verification-commands) for both debug APKs, the optimized release APK, tests, lint, standalone checks and asset inspection. The standalone checks run separately from the standard unit test task.

## Offline area and map checks

- `:app:checkNearbyAreas`, `:app:checkNearbyStations` and `:app:checkNearbySearch` exercise province selection, distance filtering, brand aliases, logo fallbacks, station offers, and simulated location providers.
- `:app:checkMunicipalityBoundaries`, `:app:checkMunicipalityBoundaryReader` and `:app:checkMunicipalityFilter` verify the [packaged geometry](docs/DATA_SOURCES.md#packaged-municipal-boundaries), decoding, station eligibility and coordinate warnings. Run `python3 -B tools/check_municipality_boundaries.py` for a separate offline reconstruction.
- `:app:checkMapSearchResults` covers active and unavailable results, framing, resized margins, recentring targets, prices, selected logos, covered dots, ambiguous taps, station cards and consent labels. Verify [live resizing and gestures](docs/SPEC.md#ui-verification) and [external directions](docs/NOTES.md#verification-commands) on a device.

## Offline ospzApi reader check

The reader uses JetBrains' kotlinx-serialization-json 1.13.0 (Apache-2.0) to
decode municipality searches and station details. To replay the two local
responses captured on 8 December 2026, pass their paths to the verification task:

```sh
./gradlew :app:checkOspzSamples -PospzAreaSample=/path/to/area -PospzStationSample=/path/to/station
```

The check uses the Arese search and station 15350 responses. The raw captures
are kept outside the public repository. This task reads local files only.

## Live municipality search check

Run `./gradlew :app:checkOspzHttps` to send one HTTPS search for Arese (MI)
from the development machine with the production Ktor Android transport and JSON
reader. The task prints the number of decoded stations. Results depend on the
current portal response. Regular builds and the offline sample check do not
perform this search.

## Device checks

The settings suite checks the repository and ViewModel using isolated test storage. The default Room suite uses disposable databases to check v1 and v2 migrations to v3, transaction rollback, empty results, failed refreshes and offline restoration. It also exercises search defaults and location cancellation with simulated inputs.

Follow the [in-place update and device commands](docs/NOTES.md#verification-commands) to preserve existing data. The helper stops on the first failure and reports a fixed category. Share only the summary. To repeat the sequence without reinstalling, run `python3 -B tools/check_map_device.py suites`.
