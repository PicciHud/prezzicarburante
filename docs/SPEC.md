# Features and Interface

Product specification. Development guidelines are defined in `AGENTS.md`, while data sources are documented in `DATA_SOURCES.md`.

## Search

- Precise or approximate device location (only upon explicit user request) or city/town.
- In the first version, no search by street address or postal code: this would require an external geocoding service (see `DATA_SOURCES.md`).
- Selectable radius for “Vicino a me” only: 5, 10, 15, 20, 50 km. The initial radius is 10 km and can be changed in [Settings](#settings).

### Single municipality field

The search form uses one “Cerca comune” field. The app bundles a versioned offline catalogue derived from ISTAT municipality records. Each entry carries its ISTAT code, official name, display province and region, and one or two verified MIMIT region, province and town combinations for submission.

Typing filters the packaged catalogue locally, including on first launch without connectivity. Up to ten suggestions match prefixes of official, Italian or other-language names. Exact matches come first. Matching ignores case, accents and apostrophe style. Each suggestion shows the official spelling, display province and region. Both Castro entries appear with their respective BG · Lombardia and LE · Puglia labels. Selecting an entry identifies the current municipality by its ISTAT code. Editing the text clears the selection. Only an explicit search on a selected entry submits the existing fuel and service-mode filters. Retain the hint about using the parent municipality for a hamlet.

For the five municipalities represented by two former municipalities in MIMIT, submitting the current name searches both registered towns with the selected fuel and service mode. Two successful responses produce one price-sorted list with each eligible station appearing once after the municipal check below. The app saves the search under the current municipality, including when both responses are empty. If either request fails, the screen indicates that the search is incomplete and offers “Riprova” to repeat the pair. The last saved search keeps its original acquisition time. [Approved policy and municipality list](DATA_SOURCES.md#approved-search-policy-for-the-five-predecessor-pairs)

Restore the existing last saved search on launch. Offline, matching municipality and filters can display that snapshot and its acquisition time, including a saved empty result. For any other combination, explain that prices are unavailable offline and preserve the previous snapshot. A catalogue suggestion indicates a municipality can be found locally, independently of local price availability.

### Proposed separation of search modes

**Current behaviour.** The municipality screen includes nearby controls. “Cerca” checks MIMIT town assignments against local ISTAT boundaries. The [public comparison](DATA_SOURCES.md#municipality-membership-review) found stations whose coordinates disagree with the assigned town.

Step 3C.2b will separate the controls so the municipality form shows only town, fuel and service criteria. Show the radius only in the nearby flow, before the explicit location request. Keep the saved nearby preference. Municipality search must continue to work without location permission.

**Municipality membership, step 3C.2a.** After applying the selected fuel and service filters, keep only stations returned for the selected municipality whose reported point lies inside or exactly on its [ISTAT boundary](DATA_SOURCES.md#municipal-result-filter). Apply no distance tolerance. Exclude outside points and missing or invalid coordinates, including a zero pair. The list, price comparison and debug map use the same eligible stations. A misplaced point can be excluded even if its address is correct. The check cannot recover stations assigned to another town. Nearby search continues across municipal borders.

Show separate counts for outside and unavailable positions in the list and on the map. Show only applicable counts, without a dialog. An empty set of matching offers retains the normal empty message. If geography excludes every candidate, show “Nessun impianto verificabile nel comune selezionato.” with the counts. Leave the map unloaded. A boundary error hides the rows and offers “Riprova” in the list.

**Last search.** Save the eligible rows or a genuine empty search. Keep the previous snapshot on total exclusion, read failure, cancellation or incomplete response. A failed write leaves eligible results and any counts visible with a save warning. Counts are temporary. Recheck saved municipality rows locally on launch and on fallback, even offline. Keep the original time and data on disk. A newly filtered snapshot contains only eligible rows, so earlier counts disappear on reopening. An older snapshot can still produce counts, including total exclusion. If the municipality cannot be identified reliably, hide its stations and ask the user to select a municipality for a new search.

### Nearby search

Choose the radius (5, 10, 15, 20 or 50 km, initially 10 km) and tap “Vicino a me”. Only that action can request foreground location permission and start a nearby search. Android lets the user choose precise or approximate access. If an earlier installation already has approximate access, the first nearby search can offer an upgrade to precise access. A new nearby search from the municipality screen uses the preferred fuel, service mode and radius, with explicit selections taking priority for each field. If the nearby filters differ from those displayed for a municipality result, a summary shows the fuel and service mode before submission. In the nearby list, changing a filter clears its results. Tap “Vicino a me” to search with the new filters. If permission is denied or Android cannot supply a position, the screen explains how to retry or return to municipality search.

With precise permission, each tap starts a new lookup. The app accepts only positions measured since the lookup began and waits up to 30 seconds.

With approximate permission alone, a short dialog explains that the position may be up to ten minutes old and that precise access can improve distance estimates while travelling. “Ricerca per comune” or dismissing the dialog returns to municipality search. “Continua” accepts approximate access for this session. The app immediately uses the newest eligible position available from Android. If none is available, it waits up to six seconds for an eligible update. The list shows how old the approximate position was when the search began.

If location is disabled or no eligible position is available, the app invites the user to retry. Rotating the screen keeps a pending request active. Leaving the app interrupts a pending location request.

“Ricerca della posizione…” indicates location acquisition. Once a position is selected, “Ricerca in corso…” covers area selection, MIMIT requests and local filtering. The [device timing check](NOTES.md) uses this transition to distinguish the two stages.

The list shows straight-line distances from the estimated position rounded to tenths of a kilometre and initially orders stations by lowest matching price. Tapping a station opens its detail. Partial coverage displays a warning alongside any available results, even when there are zero matches. If no area responds successfully or the search disk intersects no areas, the app offers a retry. The Sardinia warning below takes precedence. The ordinary empty message requires complete area responses. Back or “Ricerca per comune” returns to the previous municipality form and results. [Coverage design and validation plan](DATA_SOURCES.md#proposed-on-device-province-selection)

For Sardinia, the approved behaviour is one regional request for the selected fuel whenever the search disk touches the island’s administrative region. If the request fails or the response exceeds 4 MiB, show “Copertura della Sardegna non disponibile”, including when other areas return zero matches. [Sardinia coverage policy](DATA_SOURCES.md#approved-sardinia-coverage-policy)

### Saved searches

Room keeps one complete search across both modes, including a successful empty result. Partial results and coverage warnings remain visible for the current search only. Partial, failed or cancelled searches leave the saved search unchanged. “Vicino a me” is disabled while a municipality search is running to prevent overlapping writes.

The nearby list shows the acquisition time after a successful save. Returning to the previous municipality list then shows its results without a saved label. A failed write keeps the nearby results on screen and reports the error.

On launch, a saved nearby search opens “Vicino a me” with the original fuel, service mode, radius, stations, offers and distances. “Ricerca salvata il” shows the original date and time, including for a saved empty result. When stations are present, a notice explains that the estimated distances refer to the saved search and the user may have moved. The app stores no device coordinates. Restoration works offline without requesting permission, starting location acquisition or contacting MIMIT. A new search requires an explicit action. Back or “Ricerca per comune” opens the municipality form. [Persistence decisions](DATA_SOURCES.md#approved-extension-to-nearby-searches)

## Fuel Types

- Visible in the first version: Petrol, Diesel, LPG, CNG.
- The data model must be able to represent additional fuel types without structural changes. Do not discard source information if retaining it is useful. Mapping the source's fuel names to the four categories is subject to user approval (`DATA_SOURCES.md`).
- Selection through a compact dropdown menu, not a row of buttons.

## Fueling Mode

A compact dropdown offers Both (default), Self-service and Full-service for the selected fuel. Changing the mode clears previous results and preserves the municipality and fuel. Submitting the search lists stations with matching offers and orders them by the lowest matching price.

## Sorting

Municipality results always use ascending price. A nonempty nearby list offers “Ordina per prezzo crescente” (default) or “Ordina per distanza crescente” above the stations. Price order uses each station’s lowest matching offer, with missing prices last. Distance order uses unrounded distances and keeps price order for exact ties.

Sorting works locally on current, partial and restored lists. It preserves filters, coverage warnings, saved time and prices. The selection survives rotation and further searches in the same ViewModel. A fresh launch starts in price order. Sorting by price-to-distance ratio requires separate approval.

## Price Quality and Reliability

Cases to handle: missing prices, non-numeric or out-of-range values, duplicates by station/fuel type/fueling mode, prices reported a long time ago, stations no longer present in subsequent datasets, and unspecified fueling modes.

- Never invent prices, dates, or statuses. A missing field is not a price of zero.
- Do not present invalid prices as reliable. Clearly distinguish outdated, missing, or unverifiable data.
- Display the date and time when the price was reported, whenever provided by the source. Never display the download date instead.
- Older prices must be less prominent than recent ones. Do not claim that a price is still being charged by the station: the source does not guarantee this.
- The threshold for marking a price as "outdated" must only be defined after analysing the actual reporting frequency. Do not invent an official threshold.
- Never describe prices as "real-time".

## Interface

- Material Design 3, solid colors and opaque surfaces, rounded corners, clear visual hierarchy, and a green-based palette (final colors to be refined). Light, dark, and automatic themes.
- The owner deferred the launcher icon to visual refinement before release. Review an adaptive design, including a monochrome layer for themed icons, with the owner before implementation.
- Avoid: "Liquid Glass" effects, excessive transparency and blur, iOS aesthetics, and too many buttons or filters.
- The bottom navigation bar shows “Lista” and “Impostazioni”. Debug adds “Mappa” between them. The selected section survives rotation. Back from the map returns to the list.
- Back from Settings returns to the previous list. Switching tabs preserves filters, results, sorting and scroll position. Back closes an open station dialog first, then returns from nearby search to the municipality form. Back at the main list follows Android behaviour.
- Leaving the list interrupts pending location acquisition. Returning to the list starts no location lookup or new search.

### List (Home Screen)

The current Italian-language screen uses the single municipality field and searches for the selected fuel (petrol by default). After selecting a suggestion, the user submits the search with the search button. The keyboard’s Done action dismisses input. The screen shows progress, an empty result, retryable errors or stations sorted by their lowest available price for the selected fuel, with service modes and prices in EUR/litre or EUR/kg for CNG. Rotation retains the form and search state.

Search bar for city/town, GPS button with radius selector alongside it, fuel dropdown, Self-service / Full-service filter, sorting options, and results list.

The municipality field includes the hint “Per una frazione, inserisci il comune di appartenenza.”

Both list cards and station details show the brand as the title and the address on a separate line. A blank brand or a generic MIMIT label (“Pompe Bianche” or “Bandiera non selezionata”, including unspaced variants) falls back to the station name. If that name is also missing, the title uses the station ID. Each list item should also show the price prominently and include distance and price reporting time when available.

Each municipality result shows “Ultima comunicazione dell’impianto” once below the address, using the station-level `insertDate` in `Europe/Rome` time to the minute. If the timestamp is absent, the card shows “Data comunicazione non disponibile”.

Whenever a filter or sorting option changes, the List and Map must display the same results. This is already implied in the Map section, but making it explicit helps prevent implementations with separate states.

The list reads Room on launch and restores the filters and results of the last complete search in either mode, including an empty search. A search requires explicit submission to contact MIMIT. Editing the form preserves the saved search. The acquisition time is displayed separately from the MIMIT station communication time. An unsuccessful refresh keeps the saved data available under its original criteria. Station details are fetched on demand.

### Station detail

Tapping a result immediately displays its filtered offers under “Dati dell’ultima ricerca”, including when the list was restored offline. While the dialog is open, the app requests the full detail by station ID. If the request fails, the search offers and available directions remain visible and “Riprova” retries the detail request.

A successful response replaces the search offers with every offer returned for the station, including other fuels and service modes. The dialog shows the source fuel label, service mode, price and the offer’s own `validityDate` as “In vigore dal” in Italian local time (`Europe/Rome`), to the minute. Missing prices and validity dates in the full detail have separate unavailable labels. Fuels outside the verified unit mapping show the amount in euros. Closing the dialog returns to the same search results and scroll position.

“Indicazioni” appears when the station has valid coordinates. Tapping it opens the station in the user's maps app. If Android cannot find a compatible app, the dialog stays open and displays a message.

### Map

**Debug preview, step 3C.** “Mappa” opens a [MapLibre preview](DATA_SOURCES.md#station-camera) of the area covered by the active station results. The basemap uses the light Liberty style in every theme. The surrounding controls and the rest of the app follow the selected theme. The map makes no location request. It can reuse the position of the active nearby search in memory. Reopening or recreating the preview fits the current results again. “Indicazioni” continues to open an external maps app. Release builds have no map tab.

**First use.** The short notice explains that OpenFreeMap and its network see the IP address and can infer area and zoom. This may reveal the vicinity of a nearby search. “Torna alla lista” or Back leaves without loading. “Apri per questa sessione” lasts for the activity ViewModel, including rotation. “Apri e non mostrare più” explicitly remembers the choice on this installation. Require acceptance before the first provider request. “Impostazioni” keeps the explanation, price guide, provider policy and reset for the next opening. The notice omits search warnings, the price guide and temporary diagnostics. The map shows applicable exclusion counts after acceptance. A failed preference operation displays an error. See [storage and reset](DATA_SOURCES.md#map-notice-preference).

“Licenze” opens the bundled notices without needing a connection or acceptance. The preview displays linked credits for OpenFreeMap, © OpenMapTiles and © OpenStreetMap contributors. If the preview cannot start, offer “Riprova” and “Torna alla lista”. The list and external directions remain available. The original [build](NOTES.md#debug-map-preview) and [device checks](NOTES.md#debug-map-device-checks) passed. At `26cc538` the owner confirmed that the map stays light with light, dark and system themes.

**Requested colour scale, deferred.** Highlight all equal minima in green with a second visual cue. Progress toward yellow and orange as prices rise. Compare the same eligible results across the entire search so colours stay stable while panning and zooming. Keep missing prices neutral and out of the range. Check text contrast and handle a single price level. The current debug version uses one green for all known prices.

**Remaining station features.**

- When a station is selected: highlight it and display an information card (price, name, address, date) with a "Directions" button. The button opens the default navigation app with the station's coordinates as the destination. No built-in navigation.
- Clustering at low zoom levels or when markers overlap; individual markers at higher zoom levels. Choose the solution based on the capabilities of the selected MapLibre version. Do not add another library without first verifying that it is necessary.
- Consistent selection between Map and List. Proper handling of zoom, visible area, and search results.

**Shared results, step 3A.** The [debug results function](NOTES.md#debug-map-search-results) follows the active list, including its filtered offers, order and partial coverage warning. Municipal exclusions are counted before map selection. A separate map warning covers any remaining rows outside the supported projection.

**Search radius and map centre.** “Cerca” requests the stations assigned to the selected municipality by MIMIT and applies the fuel, service and municipal boundary checks. The radius selector only affects “Vicino a me”. That search measures straight-line distances from the device position used for the lookup, including across municipal boundaries. Both maps include the reference point in the initial fit alongside the stations selected for framing. Results still determine whether the map is available. The map need not show the entire search circle. No reference enters the station count, price order or minimum calculation.

- For an active nearby result a blue dot marks the position used at search time. A hollow blue ring identifies an approximate fix. Neither follows movement. When reopening a saved nearby result, indicate that the position was not saved. A new search is required for a new position.
- A purple diamond marks the approved [indicative municipal centre](DATA_SOURCES.md#map-reference-points). This is an interior point computed from the territory, independent of fuel prices and station distribution. It makes no claim to identify the town hall or the urban centre. The legend distinguishes it from the search position.

**Camera integration, step 3B.** While a search is pending, wait before loading the map. With no search, an empty result or no usable coordinates, explain the situation and offer a return to “Lista” without loading map resources. Preserve coverage warnings, including on an empty partial response. Indicate when some stations are visible only in the list.

After acceptance, fit the station area once per new view or changed bounds. Use initial zoom 14 for a single point or coincident stations. Panning and zooming remain free after the initial fit. Switching tabs or moving the map never requests location or repeats the fuel search. The original [device check](NOTES.md#debug-map-camera) found incorrect framing for municipality results. Nearby framing and the empty state worked in the reported cases.

**Temporary debug diagnostics, step 3B.1.** With a usable area, “Diagnostica” shows the station coordinate check and extent. The shortened first-use notice omits this temporary control. The requested centre, displayed centre and screen coverage are reported as categories when available. “Non rilevato” means the observation is unavailable. The [initial observation](NOTES.md#temporary-map-diagnostics) stays fixed during subsequent gestures. The dialog does not load the map, move it, store results or send a report. The [three device observations](DATA_SOURCES.md#municipality-framing-observations) showed alignment with the station bounds even when the town appeared off centre.

**Municipality framing, step 3B.2.** Step 3C.2a removes zero pairs from municipal results before framing. With at least five usable municipality results, the [initial fit](DATA_SOURCES.md#initial-municipality-fit) may leave one distant station outside the bounds if its omission reduces the larger projected span by more than 60%. This changes only the initial view. Nearby searches always fit all usable locations.

Removal of the reduced view, “Mostra tutti” and temporary diagnostics is approved for step 3C.2c. Until then a notice and “Mostra tutti” appear only for a reduced view of eligible stations. Tapping the button fits every usable station, hides the notice and refreshes the diagnostic. Changing results or reopening the tab restores the initial framing policy. The choice is transient. The owner [verified the corrected framing and “Mostra tutti”](NOTES.md#municipality-framing-checks) on the device.

**Price markers, step 3C.** The heading identifies the fuel and service choice. Each usable station has a dot. Its [price label](DATA_SOURCES.md#local-station-prices) shows the lowest available price for the selected fuel and service filter. With “Entrambi”, “Minimo per impianto” means the lowest matching offer at each station. Use three decimal places and €/kg for methane or €/l for the other fuels. A grey dash indicates a missing price. Prices belong to the displayed search, including restored results. Check dates and individual offers in “Lista”.

When space is limited, give the lowest prices priority. Pan or zoom in to separate nearby labels. Dots can overlap or sit underneath labels. Stations with identical coordinates can remain indistinguishable. “Mostra tutti” fits every usable location without guaranteeing room for every price. The overlay leaves gestures to the map. Individual markers have no tap action yet. See the [original price checks](NOTES.md#debug-map-price-markers) and [current device checks](NOTES.md#map-usability-handoff).

Keep linked credits for OpenFreeMap, © OpenMapTiles and © OpenStreetMap contributors centred in a full-width footer below the map, with the navigation surface colour in either theme, including when a station card is open. Provide offline access to the [style notices](../app/src/debug/assets/map/NOTICE.txt) from the map. Keep fuel data attribution separate. Make the same privacy information available in “Impostazioni”. If the basemap cannot load, explain the failure and keep the list, saved search and external directions available. [Privacy and network proposal](DATA_SOURCES.md#map-network-and-storage-proposal)

### Settings

“Impostazioni” groups the theme under “Aspetto” and the three search preferences under “Preferenze di ricerca”. Each row shows the saved value and opens a menu of choices.

| Preference | Choices | Initial default |
| --- | --- | --- |
| Theme | System, light, dark | System |
| Preferred fuel | Petrol, diesel, LPG, methane | Petrol |
| Nearby radius | 5, 10, 15, 20, 50 km | 10 km |
| Service mode | Both, self-service, full-service | Both |

Changes save automatically using [Preferences DataStore](DATA_SOURCES.md#settings-storage). The theme changes as soon as the save succeeds. A read failure offers “Riprova”. A write failure keeps the confirmed value and displays an error on that row. Selecting a value again retries the write. The app waits for the first settings read before offering a search. On a read error the initial defaults remain available and the user can retry in Settings.

- A fresh municipality form uses the preferred fuel and service mode. Editing the town after a search starts a new query. A manual selection on the pending form takes priority for that field, even when made before typing the town.
- A new “Vicino a me” search starts from the municipality screen. Returning there from nearby results resets the radius to the latest preference. The nearby sort order remains a session choice.
- Refreshing an open search or retrying it uses its displayed filters. A settings change never submits a request, starts a location lookup or overwrites Room. Current and restored results, including empty lists, retain their filters and acquisition time.

“Informazioni” appears below the preferences, including when a settings read fails. It shows the app name and installed version name, or “Versione di sviluppo” when unavailable, with links to the source repository and GPL-3.0-or-later license. It credits MIMIT for Osservaprezzi carburanti and the administrative registries, and ISTAT for the municipality catalogue and administrative boundaries. The descriptions are available offline. Tapping a link opens the external handler. If Android cannot open the link, the app displays a message. See the [MIMIT reuse findings](DATA_SOURCES.md#published-api-examples-and-current-portal-service) and the bundled [catalogue](../app/src/main/assets/municipalities/NOTICE.txt) and [boundary](../app/src/main/assets/nearby/NOTICE.txt) notices.

## UI Verification

The owner confirmed both themes and the [license link](NOTES.md#app-information). At `d57a52c`, the owner also confirmed offline restoration, persistent preferences, rotation, navigation and the destination opened by “Indicazioni”. The following checklist is for future UI changes.

Test light and dark themes, portrait and landscape orientations, small screens, insets and edge-to-edge display, gesture navigation, keyboard handling, Back button behavior, preservation of list position and state, screen rotation, and denied location permission.
