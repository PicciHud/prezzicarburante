# Prezzi Carburante
An open-source Android app to find and compare fuel prices across Italy, using public data from the Italian Ministry of Enterprises and Made in Italy (MIMIT).

## Current features

- **Municipality.** Search for petrol, diesel, LPG or methane. The list and debug map show stations returned by MIMIT with a position inside or on the selected [ISTAT boundary](docs/DATA_SOURCES.md#municipal-result-filter). The app reports missing or invalid coordinates. This search uses no radius and needs no location permission.
- **Nearby.** “Vicino a me” opens the filters, including a 5–50 km radius that can cross municipal borders. Only “Cerca entro … km” can request foreground location. Precise access requires a new fix. With approximate access the app can use a fix up to ten minutes old and shows its age. Distances are calculated locally. MIMIT receives areas and filters, which can reveal the vicinity. The phone’s coordinates and radius stay on the device.
- **Results.** The list shows the search area, station count and current filters. Tap “Modifica” to reopen the filters without starting a request. Sort by lowest matching price or, for nearby searches, by distance. A star marks every offer tied for the lowest displayed price. With “Self + Servito”, [station cards](docs/SPEC.md#list-home-screen) show both self-service and attended prices when available. “Ultima ricerca” shows the original time of the saved search. Each card shows the station’s own last communication time when available. Tap a station to see its search offers offline. Only “Carica dettaglio completo” and “Riprova” send its ID to MIMIT to fetch all offers and their available validity dates. “Indicazioni” opens the station coordinates in an external maps app. Room restores the last complete search offline with its original time and filters after the settings check. If settings cannot be read on startup, start a new search or retry in “Impostazioni” to recover saved results. Opening the app does not refresh prices or request location.

## Debug map

“Mappa” shows the active results and prices on a light [MapLibre map](docs/SPEC.md#map). OpenFreeMap and its network see the IP address and can infer the viewed area and zoom. This may reveal the vicinity of a nearby search. Open the map for one session or choose “Apri e non mostrare più” to remember the choice on this installation. In “Impostazioni” → “Informazioni”, “Mappa online” shows the current choice. Expand it for the provider’s privacy policy and a guide to prices and markers. Tap “Richiedi conferma al prossimo accesso” to revoke it even when the row is collapsed.

In “Impostazioni” → “Informazioni”, expand “Attribuzioni della mappa” for full credits and the offline “Licenze” button. Compact OpenMapTiles and OpenStreetMap links sit beneath the floating search summary.

Rounded labels point to the station dots. A double border marks the selected price. A star on dark green marks the lowest price in the mapped results, including ties. Higher prices progress from light green through yellow to orange. A dash on grey means the price is missing. The colours stay fixed as you move or zoom the map.

Each station has a small coloured dot. Tap a price or an isolated dot to see its station card. If a tap reaches several nearby dots, “Scegli un distributore” lists the stations by price with the lowest matching offer and service mode for each. Choose a row to open its card. Moving the map dismisses the chooser.

The station card shows the station, available address and last communication time. It pairs each price with its service mode, cheapest first, using the map colours. “Entrambi” indicates that both modes are present. Drag the handle down or tap the close icon, the same station or empty space to clear the selection. Tap “Dettagli” to open the same local detail sheet as in the list. Request all offers explicitly with “Carica dettaglio completo”. Closing the detail sheet returns to the selected card at the same zoom. Only “Indicazioni” sends the station coordinates to an external maps app.

With one station card open, tap “Lista” or use Back to find the highlighted station in the current list. Both the highlight and opening the list row work locally.

Both lists open a scrollable station sheet with the matching offers and communication time. “Carica dettaglio completo” and its privacy notice follow the offers. The expanded list shows all returned fuels and their individual validity dates below the search offers. “Riduci” and “Mostra tutti i carburanti” reuse the response until the sheet closes. In debug builds, “Mappa” appears when the station has a matching marker. It centres the marker above the station card, which shows the offers from the search.

Opening “Mappa” directly starts without a selection and fits all stations with usable positions around the municipal centre or nearby search position when available. Zoom in to separate overlapping prices. A blue dot or ring marks the precise or approximate position used for a nearby search. Tap the target at the bottom right to restore the initial zoom and return to the municipal view or nearby search position without requesting a new fix. Restored nearby searches have no position or target button. Release builds have no map tab.

## Settings

In [“Impostazioni”](docs/SPEC.md#settings), “Aspetto” lets you follow the system or choose light or dark mode. On compatible devices, turn on Material You to use device colors instead of the default green palette. Both choices persist across restarts. “Preferenze di ricerca” lists the nearby radius, preferred fuel and service mode. “Self + Servito” includes both modes.

Changing the preferred fuel, service mode or nearby radius clears both search forms, the results in List and Map and the last search saved for offline use. The new defaults apply immediately. The app waits for you to start another search.

Changing the theme or palette, resetting the map notice or selecting the same value preserves the search. Filters chosen in List apply to that search only. LPG has its own service preference, initially “Servito”. Petrol, diesel and methane share a separate preference.

[Preferences DataStore](docs/DATA_SOURCES.md#settings-storage) saves choices in private storage excluded from backup. In “Impostazioni” → “Informazioni”, expand “Privacy delle ricerche”, “Prezzi e impianti” or “Comuni e confini” to read the privacy and data source notes offline. “Licenza” and “Codice sorgente” open the project license and repository in an external app.

See the [current handoff](docs/NOTES.md#current-handoff) for the List and Settings updates, verification scope and deferred work.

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

Use the [strict build and verification commands](docs/NOTES.md#verification-commands) for both debug APKs, release Kotlin compilation, tests, lint, standalone checks and asset inspection. The standalone checks run separately from the standard unit test task.

## Offline area and map checks

- `:app:checkNearbyAreas`, `:app:checkNearbyStations` and `:app:checkNearbySearch` exercise province selection, distance filtering, station card initials and offers, and simulated location providers.
- `:app:checkMunicipalityBoundaries`, `:app:checkMunicipalityBoundaryReader` and `:app:checkMunicipalityFilter` verify the [packaged geometry](docs/DATA_SOURCES.md#packaged-municipal-boundaries), decoding, station eligibility and coordinate warnings. Run `python3 -B tools/check_municipality_boundaries.py` for a separate offline reconstruction.
- `:app:checkMapSearchResults` checks active results, framing, prices, ambiguous taps, marker selection, station card data and the Settings labels for each map consent state. Verify the [card layout and external directions](docs/NOTES.md#verification-commands) on a device.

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
