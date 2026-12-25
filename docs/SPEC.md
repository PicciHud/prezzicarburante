# Features and Interface

Product specification. Development guidelines are defined in `AGENTS.md`, while data sources are documented in `DATA_SOURCES.md`.

## Search

- Precise or approximate device location (only upon explicit user request) or city/town.
- In the first version, no search by street address or postal code: this would require an external geocoding service (see `DATA_SOURCES.md`).
- Selectable radius for “Vicino a me” only: 5, 10, 15, 20, 50 km. The initial radius is 10 km and can be changed in [Settings](#settings).

### Single municipality field

The search form uses one “Scrivi un comune” field. The app bundles a versioned offline catalogue derived from ISTAT municipality records. Each entry carries its ISTAT code, official name, display province and region, and one or two verified MIMIT region, province and town combinations for submission.

Typing filters the packaged catalogue locally, including on first launch without connectivity. Up to ten suggestions match prefixes of official, Italian or other-language names. Exact matches come first. Matching ignores case, accents and apostrophe style. Each suggestion shows the official spelling, display province and region. Both Castro entries appear with their respective BG · Lombardia and LE · Puglia labels. Selecting an entry identifies the current municipality by its ISTAT code. Editing the text clears the selection. Only an explicit search on a selected entry submits the existing fuel and service-mode filters. Retain the hint about using the parent municipality for a hamlet.

For the five municipalities represented by two former municipalities in MIMIT, submitting the current name searches both registered towns with the selected fuel and service mode. Two successful responses produce one price-sorted list with each eligible station appearing once after the municipal check below. The app saves the search under the current municipality, including when both responses are empty. If either request fails, the screen indicates that the search is incomplete and offers “Riprova” to repeat the pair. The last saved search keeps its original acquisition time. [Approved policy and municipality list](DATA_SOURCES.md#approved-search-policy-for-the-five-predecessor-pairs)

Restore the existing last saved search on launch. Offline, matching municipality and filters can display that snapshot and its acquisition time, including a saved empty result. For any other combination, explain that prices are unavailable offline and preserve the previous snapshot. A catalogue suggestion indicates a municipality can be found locally, independently of local price availability.

When a municipality uses one MIMIT town, each station appears once. Identical offers appear once, while different prices for the same fuel and service remain visible. The same list is available after offline restoration.

### Separation of search modes

**Step 3C.2b.** The municipality form offers town, fuel and service mode. “Cerca prezzi” uses the selected municipality without a radius. “Vicino a me” opens a separate form without requesting permission, locating the device or starting a search. Back or “Comune” returns to the previous form and results.

**Municipality membership, step 3C.2a.** After applying the selected fuel and service filters, keep only stations returned for the selected municipality whose reported point lies inside or exactly on its [ISTAT boundary](DATA_SOURCES.md#municipal-result-filter). Apply no distance tolerance. Exclude outside points and missing or invalid coordinates, including a zero pair. The list, price comparison and debug map use the same eligible stations. A misplaced point can be excluded even if its address is correct. The check cannot recover stations assigned to another town. Nearby search continues across municipal borders.

Filter out stations beyond the municipality boundary silently. Keep the outside count internal. Only show the count of missing or invalid positions in the list and on the map when it is positive. An empty set of matching offers retains the normal empty message. If geography excludes every candidate, show “Nessun impianto verificabile nel comune selezionato.” Leave the map unloaded. A boundary error hides the rows and offers “Riprova” in the list.

**Last search.** Save the eligible rows or a genuine empty search. Keep the previous snapshot on total exclusion, read failure, cancellation or incomplete response. A failed write leaves eligible results and any missing-coordinate warning visible with a save warning. Counts are temporary. Recheck saved municipality rows locally on launch and on fallback, even offline. Keep the original time and data on disk. A newly filtered snapshot contains only eligible rows, so earlier counts disappear on reopening. An older snapshot can still produce counts, including total exclusion. If the municipality cannot be identified reliably, hide its stations and ask the user to select a municipality for a new search.

### Nearby search

The nearby form shows fuel, service mode and the preferred radius. Manual fuel and service choices on the municipality form take priority independently. Restored municipality filters alone do not override preferences. Changing a nearby filter clears the nearby results.

Tap “Cerca entro … km” (showing the selected radius) to submit the displayed filters or retry. Only this action can request foreground location. Android lets the user choose precise or approximate access. If an earlier installation already has approximate access, the first nearby search can offer an upgrade to precise access. On denial or location failure, the screen explains how to retry or return to municipality search.

If no area responds successfully or the search disk intersects no areas, “Cerca entro … km” appears directly below the warning in the results. Tapping it repeats the location and search steps with the same filters and sort order. “Modifica” still opens the form. Partial coverage and successful empty searches keep their usual results screen.

With precise permission, each tap starts a new lookup. The app accepts only positions measured since the lookup began and waits up to 30 seconds.

With approximate permission alone, a short dialog explains that the position may be up to ten minutes old and that precise access can improve distance estimates while travelling. “Ricerca per comune” or dismissing the dialog returns to municipality search. “Continua” accepts approximate access for this session. The app immediately uses the newest eligible position available from Android. If none is available, it waits up to six seconds for an eligible update. The list shows how old the approximate position was when the search began.

If location is disabled or no eligible position is available, the app invites the user to retry. Rotating the screen keeps a pending request active. Leaving the app interrupts a pending location request.

“Ricerca della posizione…” indicates location acquisition. Once a position is selected, “Ricerca in corso…” covers area selection, MIMIT requests and local filtering. The [device timing check](NOTES.md) uses this transition to distinguish the two stages.

The list shows straight-line distances from the estimated position rounded to tenths of a kilometre and initially orders stations by lowest matching price. Tapping a station opens its detail. Partial coverage displays a warning alongside any available results, even when there are zero matches. If no area responds successfully or the search disk intersects no areas, the app offers a retry. The Sardinia warning below takes precedence. The ordinary empty message requires complete area responses. Back or “Comune” returns to the previous municipality form and results. [Coverage design and validation plan](DATA_SOURCES.md#proposed-on-device-province-selection)

For Sardinia, the approved behaviour is one regional request for the selected fuel whenever the search disk touches the island’s administrative region. If the request fails or the response exceeds 4 MiB, show “Copertura della Sardegna non disponibile”, including when other areas return zero matches. [Sardinia coverage policy](DATA_SOURCES.md#approved-sardinia-coverage-policy)

### Saved searches

Room keeps one complete search across both modes, including a successful empty result. Partial results and coverage warnings remain visible for the current search only. Partial, failed or cancelled searches leave the saved search unchanged. “Vicino a me” is disabled while a municipality search is running to prevent overlapping writes.

The nearby list shows the acquisition time after a successful save. Returning to the previous municipality list then shows its results without a saved label. A failed write keeps the nearby results on screen and reports the error.

After the startup [settings check](#settings), a saved nearby search opens “Vicino a me” with the original fuel, service mode, radius, stations, offers and distances. “Ultima ricerca” shows the original date and time, including for a saved empty result. When stations are present, a notice explains that the estimated distances refer to the saved search and the user may have moved. The app stores no device coordinates. Restoration works offline without requesting permission, starting location acquisition or contacting MIMIT. A new search requires an explicit action. Back or “Comune” opens the municipality form. [Persistence decisions](DATA_SOURCES.md#approved-extension-to-nearby-searches)

## Fuel Types

- Visible in the first version: Petrol, Diesel, LPG, CNG.
- The data model must be able to represent additional fuel types without structural changes. Do not discard source information if retaining it is useful. Mapping the source's fuel names to the four categories is subject to user approval (`DATA_SOURCES.md`).
- Tap “Carburante” to select a fuel in a bottom sheet.

## Fueling Mode

The “Servizio” bottom sheet offers Both, Self-service and Full-service. Both is the general default. In either search form, starting with LPG or switching to LPG uses its own preferred mode, initially “Servito”. The [MIMIT snapshot](DATA_SOURCES.md#lpg-and-methane-service-modes) includes self-service prices for both LPG and methane, so all three choices remain available. Manually changing the LPG mode, choosing the same fuel again or editing the radius keeps the chosen mode. Switching away from LPG returns to the general service preference. Methane follows the same rules as petrol and diesel. Changing the mode clears previous results and preserves the municipality and fuel. Submitting the search lists stations with matching offers and orders them by the lowest matching price.

## Sorting

Municipality results always use ascending price. A nonempty nearby list offers “Ordina per prezzo crescente” (default) or “Ordina per distanza crescente” above the stations. Price order uses each station’s lowest matching offer, with missing prices last. Distance order uses unrounded distances and keeps price order for exact ties.

Sorting works locally on current, partial and restored lists. It preserves filters, coverage warnings, saved time and prices. The selection survives rotation and further searches in the same ViewModel. A fresh launch or a [search reset](#settings) starts in price order. Sorting by price-to-distance ratio requires separate approval.

## Price Quality and Reliability

Cases to handle: missing prices, non-numeric or out-of-range values, duplicates by station/fuel type/fueling mode, prices reported a long time ago, stations no longer present in subsequent datasets, and unspecified fueling modes.

- Never invent prices, dates, or statuses. A missing field is not a price of zero.
- Do not present invalid prices as reliable. Clearly distinguish outdated, missing, or unverifiable data.
- Display the date and time when the price was reported, whenever provided by the source. Never display the download date instead.
- Older prices must be less prominent than recent ones. Do not claim that a price is still being charged by the station: the source does not guarantee this.
- The threshold for marking a price as "outdated" must only be defined after analysing the actual reporting frequency. Do not invent an official threshold.
- Never describe prices as "real-time".

## Interface

- Material Design 3 with shared typography, rounded shapes and semantic color roles. The light palette uses ivory surfaces, forest green actions and mint accents. The dark palette uses deep green surfaces with lighter accents. System mode follows the device appearance.
- The [app icon source](assets/prezzi-carburante.svg) uses a green location pin, a white fuel pump and a pale green shadow on a square white background. The [header vector](../app/src/main/res/drawable/ic_search_brand.xml) uses the same artwork on a transparent background. The [adaptive launcher icon](../app/src/main/res/mipmap-anydpi/ic_launcher.xml) centres the same artwork on white. The launcher applies the mask and can tint the monochrome layer for themed icons. The pump and display are cutouts in the compound path.
- The [TV banner](../app/src/main/res/drawable-xhdpi/tv_banner.png) shows the logo on a rounded white square beside the two-line app name. The banner alone does not enable Android TV launcher discovery.
- Avoid: "Liquid Glass" effects, excessive transparency and blur, iOS aesthetics, and too many buttons or filters.
- The bottom navigation bar shows “Lista” and “Impostazioni”. Debug adds “Mappa” between them. The fixed bar shows a centred label below each icon. A rounded indicator behind the active icon and a heavier label mark the selection. The indicator uses mint in the light green palette and adapts to dark mode and device colors. The selected section survives rotation. Back from the map returns to the list.
- Back from Settings returns to the previous list. Switching tabs preserves filters, results, sorting and scroll position unless a [search preference changes](#settings). Returning with a [map card](#map) open may scroll to that station. Back closes an open station sheet first. Back from municipality results reopens the populated form. Another Back follows Android behaviour. Back after “Modifica” returns to the unchanged results. Back from nearby results returns to the previous municipality view.
- Leaving the list interrupts pending location acquisition. Returning to the list starts no location lookup or new search.

### List (Home Screen)

In “Lista”, a compact scrolling header precedes both search forms. The original logo displayed at 42 dp sits beside the “Prezzi Carburante” heading, which can wrap on narrow screens or with larger text. Both forms use spare height below the header to bring the controls within reach. The extra gap grows to 40 dp, stays there until 80 dp is free, then uses half the free space up to 64 dp. When the form needs to scroll, only the usual row spacing remains. Results keep their own layout. Under “Dove vuoi cercare?”, two equal-width tiles show “Comune” and “Vicino a me” with a building and a target. A check marks the active mode. The tiles expose a single selection to accessibility services. Switching modes does not submit a request.

“Scrivi un comune” spans the available width, followed by a hint or selected area and any offline suggestions. In nearby mode a full-width radius selector appears above “Raggio dalla posizione attuale”. “Carburante” and “Servizio” label the two filter buttons. A 20 dp drop precedes every fuel value and a 20 dp car precedes every service value. The arrow remains on the right. These controls have a minimum height of 56 dp. The filter pair stacks when width or text scale requires it. Both forms and Settings use “Self + Servito” for the combined service choice. The map retains “Entrambi”.

Fuel, service, nearby radius and nearby sorting use the same [scrollable selection sheet](../app/src/main/java/com/dado/prezzicarburante/ui/SelectionSheet.kt) as [Settings](#settings). Opening a selector clears input focus. The sheet has a heading, a labelled close button and rows at least 56 dp tall. The active row has a check mark, a distinct background and a selected state for accessibility. Closing without selecting leaves the value unchanged. Choosing an option closes the sheet and applies the choice locally. It neither changes saved preferences nor starts a search.

The full-width search button reads “Cerca prezzi” or “Cerca entro … km”. Municipality errors that allow a retry change “Cerca prezzi” to “Riprova”. Search privacy information is available in [Settings](#settings). The form and the results scroll separately. Petrol is the initial fuel unless a saved preference or restored search supplies another value. After selecting a suggestion, the user submits the search with the search button. The keyboard’s Done action dismisses input. The screen shows progress, an empty result, retryable errors or stations sorted by their lowest available price for the selected fuel, with service modes and prices in EUR/litre or EUR/kg for CNG. Rotation retains the form and search state.

The municipality field includes the hint “Per una frazione, inserisci il comune di appartenenza.”

Completed and restored searches, including empty results, open a separate list under the same app header. The summary shows the province and region or nearby radius, station count and municipality name or “Vicino a me”. The entire fuel and service row is a “Modifica” button. It reopens the current form without changing the filters, saving preferences, requesting location or contacting MIMIT. Choosing filters that match a saved search keeps the form open. A matching selection returned by the map opens the results even if the form was being edited.

Municipality rows appear under “Prezzo crescente”. Nearby results retain the [sorting selector](#sorting). Coverage warnings and missing coordinates remain visible on the results screen. Loading and errors without results appear with the form. When a failed municipality request leaves matching results available, the results screen shows the error and “Riprova” above the rows.

Both results screens show “Ultima ricerca · dd/MM/yyyy HH:mm” above the results when the displayed search has a saved acquisition time. The small secondary text and green clock are centred together without a background. The time uses Europe/Rome and stays unchanged on offline restoration. Partial nearby results and unsaved results have no timestamp row.

Both list cards and station details show the brand as the title and the address on a separate line. A blank brand or a generic MIMIT label (“Pompe Bianche” or “Bandiera non selezionata”, including unspaced variants) falls back to the station name. If that name is also missing, the title uses the station ID.

Both searches use the same compact, full-width rows with rounded outer corners and small gaps. A 40 dp tile with rounded corners beside the title shows the [bundled station logo](DATA_SOURCES.md#station-brand-logos) for IP, Q8, Esso, Tamoil, Eni (including “Agip Eni” and “AgipEni”), Giap, Vega or Costantin. The Eni wordmark uses an anthracite tile (#20242A) in every view. Other logos use white. Logos keep their colours in all palettes and fit within 32 dp. Independent stations and missing, generic or unmapped brands use a themed pump icon. The title still identifies the station for accessibility. Only nearby results include the approximate straight-line distance. The whole row opens the detail sheet.

Each row shows every offer matching the active fuel and service filters, including repeated modes. Self-service offers come first, followed by attended offers and then any offers of unknown mode. A single offer under a specific service filter uses the mode in the search summary. Mixed, repeated, unknown and stacked offers carry individual mode labels. Accessibility services receive the mode, amount and unit together for every offer. Prices retain three decimals and their own unit. Missing prices keep their text label. Offers move below station information on narrow screens or with larger text.

The primary container highlights every station with the lowest known matching price across the results. A labelled star identifies each offer at that price, including ties. Sorting by distance preserves the minimum. Missing prices never qualify. The separate map selection border and label remain visible.

The date below the address uses the station-level `insertDate` in Europe/Rome time to the minute, with an abbreviated Italian month. A missing timestamp shows “Data non disponibile”. Accessibility services receive the full station communication label. The last search time above the list is independent.

Whenever a filter or sorting option changes, the List and Map must display the same results. This is already implied in the Map section, but making it explicit helps prevent implementations with separate states.

Once Settings confirms that no reset is pending, the list reads Room and restores the filters and results of the last complete search in either mode, including an empty search. A search requires explicit submission to contact MIMIT. Editing filters in List preserves the saved search. Changing a search preference in [Settings](#settings) removes it. The acquisition time is displayed separately from the MIMIT station communication time. An unsuccessful refresh keeps the saved data available under its original criteria. Opening a station uses the current search results.

### Station detail

When opened from the debug map, the search panel uses a neutral surface. Only the amount and unit of each offer appear in a coloured chip matching the compact map card. Every minimum carries a star labelled “Prezzo più basso”. Unavailable prices use a grey chip. Device colours affect the surrounding surfaces. Details opened from List retain the theme highlight.

Tapping a municipality or nearby result opens a scrollable bottom sheet locally, including after offline restoration. The header shows the same 40 dp logo or pump as the list, a wrapping title and the tonal close button above the available address. Both the logo and title use the original search station even after loading full offers or opening the detail from the debug map. A highlighted panel shows every matching search offer in card order, with the fuel, service mode, price and unit together. The communication date below them comes from the station’s `insertDate` and uses the same local time as the list. Missing prices and dates have explicit labels. Reopening the same station restores this view even after a successful lookup.

“Carica dettaglio completo” requests all offers. This full-width secondary button follows the local panel. The accompanying notice explains that the request sends the station ID to MIMIT. During loading, a progress bar and message replace the button. If the request fails, the search offers and available actions remain visible. Only tapping “Riprova” sends another request.

A successful response keeps the original search panel visible and expands “Tutti i carburanti” below it. In both List and Map, the expanded detail keeps the station header and close button in place. The content below scrolls independently without edge stretch. While expanded, the sheet has no drag handle and swiping cannot dismiss it. The close button, Back and tapping the scrim remain available. Collapsing restores the handle and swipe dismissal. The grouped rows show every returned offer in source order, including repeated fuels and service modes. The price and unit wrap below the label when space is limited. The sheet shows the source fuel label, service mode, price and the offer’s own `validityDate` as “In vigore dal” in Italian local time (`Europe/Rome`), to the minute. Missing prices and validity dates in the full detail have separate unavailable labels. Fuels outside the verified unit mapping show the amount in euros.

“Riduci” hides the full list and returns to the top of the sheet. “Mostra tutti i carburanti” expands the same response without a new request. Both states survive rotation in List. Closing the sheet discards the response and returns to the same search results and scroll position.

“Indicazioni” uses valid coordinates from the full detail when available. If they are missing, invalid or both zero, it uses the selected station’s search coordinates. The button stays hidden when neither source provides a valid destination. Tapping it opens the station in the user's maps app. If Android cannot find a compatible app, the sheet stays open and displays a message.

**Debug only.** In List, “Mappa” has the accessible label “Mostra sulla mappa” and appears when the active search has one mappable result for this station with matching offers. The action closes the sheet and opens the [map](#map) through its usual privacy notice. It works before, during and after a detail request. The map and directions buttons share a row when space permits and stack on narrow screens or with larger text. A lone action uses the full width.

### Map

**First-release direction.** The owner chose the existing online experience after the [offline comparison](MAP_TRIALS.md). Preserve explicit consent and revocation, the active results, the light map in all themes, visible credits, and access to the list and external directions when the provider is unavailable. The descriptions below apply to debug today. Shipping this experience still requires security review, approval and release testing. The experimental offline style, disabled rotation and demo prices do not define product behaviour.

**Debug preview.** “Mappa” opens a [MapLibre preview](DATA_SOURCES.md#station-camera) of the area covered by the active station results. The basemap uses the light Liberty style in every theme. The surrounding controls and the rest of the app follow the selected theme. The map makes no location request. It can reuse the position of the active nearby search in memory. Reopening or recreating the preview fits the current results again. “Indicazioni” continues to open an external maps app. Release builds have no map tab.

The live map extends down to the shared navigation bar. A floating read-only summary shows the municipality or “Vicino a me” with radius, fuel and service choice. It wraps and scrolls when necessary and retains the search warnings. The lower-left legend explains the minimum star and the price unit, including €/kg for methane. For “Self + Servito” it also identifies the minimum per station. The legend and target stay above an open sheet. Search editing stays in List.

**Map states, step 9D.** A scrollable card with a heading and “Torna alla lista” distinguishes no search, search in progress, empty results, unusable coordinates, incomplete data and municipality verification failures. Keep the specific reasons and coverage warnings visible. The map shows separate progress text for reading or updating consent and loading the basemap. The loading indicator fits between the summary with credits and the lower controls. A preview failure offers “Riprova” and a return to the list.

**First use.** The scrollable notice names OpenFreeMap and Cloudflare. Opening or moving the map exposes the IP address and lets them infer the viewed area and zoom. A nearby search may reveal the user's location even though GPS coordinates stay on the device. Before the acceptance buttons, “Privacy di OpenFreeMap” opens the [provider policy](https://openfreemap.org/privacy/) externally on an explicit tap. Following the link leaves the choice unchanged. The notice explains that the saved choice can be revoked under “Impostazioni” → “Mappa online”. “Torna alla lista” or Back leaves without loading. “Apri per questa sessione” lasts for the activity ViewModel, including rotation. “Apri e non mostrare più” explicitly remembers the choice on this installation. Require acceptance before the first map resource request. The notice omits search warnings and the price guide. For municipal results, the map warns about missing or invalid coordinates and keeps the outside count internal. A failed preference operation displays an error in a separate panel. After a failed reset the only actions are retry and return to List.

**Map information in Settings.** Under “Impostazioni” → “Informazioni”, “Mappa online” shows “Conferma richiesta”, “Solo per la sessione” or “Consenso salvato” according to the current choice. Show progress during reads and writes. Keep errors and available actions visible when collapsed. Expand the row for the same disclosure, an offline summary of [OpenFreeMap log retention](DATA_SOURCES.md#mapping), the policy link and the “Come leggere la mappa” guide. Opening either map information row neither grants consent nor starts a map request.

“Come leggere la mappa” pairs non-interactive illustrations with short descriptions. It shows the starred minimum, colour progression, unavailable price and selected marker with a logo. The note for “Self + Servito” explains the minimum per station. “Vicino a me” distinguishes the precise dot and approximate ring. “Sulla mappa” covers nearby dots, recentring, details, directions and dismissal. Between “Dettagli” and “Indicazioni”, “Mappa” illustrates how to show a station on the internal map from List details. Narrow layouts and large fonts can place the illustration above its description.

**Revocation.** “Richiedi conferma al prossimo accesso” ends session access and removes any remembered choice. Keep it available after a read error because the device may still hold a saved choice. If saving acceptance fails, direct the user back to “Mappa”. If removal fails, the preview stays blocked in this session. Use “Riprova” before closing the app because the previous choice may still be saved. See [storage and reset](DATA_SOURCES.md#map-notice-preference).

Expand “Attribuzioni della mappa” for full linked credits for OpenFreeMap, © OpenMapTiles and © OpenStreetMap contributors. Each row of links is centred, including wrapped lines within a link. The “Licenze” button opens the offline “Licenze della mappa” index without map acceptance. “Dati e stili”, “Motore cartografico” and “Librerie Android” each contain four entries. Choosing one loads just that document in the same dialog. “Indice” or Back returns to the previous index position, including after a read error. Back from the index or “Chiudi” from either view closes the dialog.

The four original notices retain their formatted headings, paragraphs, lists and quotations. The eight [library notices](DATA_SOURCES.md#offline-map-library-notices) preserve the source wording and punctuation, including Markdown syntax. Text in these longer documents can be selected within each paragraph. Only tapping an underlined HTTPS address opens an external app. HTTP addresses remain plain text.

If the preview cannot start, offer “Riprova” and “Torna alla lista”. The list and external directions remain available. The original [build](NOTES.md#debug-map-preview) and [device checks](NOTES.md#debug-map-device-checks) passed. At `26cc538` the owner confirmed that the map stays light with light, dark and system themes.

**Price colours, step 3C.3.** A larger dark green dot and a white star on the label identify every lowest price in the mapped results. If all known prices are equal, all qualify. Higher prices progress from light green through yellow to orange according to their position in the search’s price range. Missing prices stay grey and do not affect that range. The [scale](DATA_SOURCES.md#local-station-prices) covers the entire result, including points outside the current view and labels hidden by overlap. Panning, zooming and sorting preserve colours. For partial coverage, the comparison includes only returned results. “Impostazioni” explains the symbols.

**Nearby dots, step 3F follow-up.** Each station keeps its own dot. Tap a visible price or an isolated dot to open its station card. Away from prices, if the tap reaches multiple exposed dot centres within 24 dp, the [scrollable chooser](DATA_SOURCES.md#map-station-clusters) opens. Taps near a panel edge exclude dots whose centres are hidden behind the panel. A visible price remains selectable even if its dot is hidden. There are no numbered circles or counts on the map.

The “Scegli un distributore” sheet shows the station count and price order. A borderless tonal close button remains at the upper right as the rows scroll. On very short screens both the chooser and station sheet reserve space beside the button so their content remains scrollable. Each tappable row shows a 32 dp logo or pump, the title, available address, lowest matching offer, service mode and a forward arrow. Prices move below the address on narrow screens and with large text. Rows use ascending price order, with missing prices last. Tap a row to open that station's card at its actual position without moving the camera. The chooser does not highlight a station until one is selected. Tap the same set of dots, tap empty space, use the close icon or drag the handle down to dismiss. Panning, zooming or resizing the map closes the chooser. An individual card remains open during pan and zoom. When the same map view changes size, the selected station and zoom remain in place. The labels and camera margins follow the resized controls. Recreating the preview still starts a fresh fit.

**Map to List.** With one station card open, tap “Lista” or use Back. The [matching row](DATA_SOURCES.md#map-to-list-selection) has a border and “Selezionato sulla mappa”. The list scrolls once if needed to show the card. Closing the map card before leaving or returning with the chooser open preserves the previous scroll position without highlighting a row. The detail sheet opens only when the user taps a row. The [full detail](#station-detail) requires a separate action.

The highlight follows the station when sorting nearby results. It lasts for the current visit to List and clears on a different station tap, a change of search mode or filters, a new search, a settings reset or activity recreation. Opening the “Mappa” tab directly starts with no selected station.

**List to Map.** After tapping “Mappa” in the detail sheet, the [requested station](DATA_SOURCES.md#list-to-map-selection) is highlighted and its sheet opens once the map is ready. Centre the station once in the visible area above the sheet, using the initial zoom of the search. Other stations can fall outside this view. The user can then pan and zoom freely. The sheet shows the matching search offers even if the full detail displayed other prices or fuels. Coincident stations open directly by identity. Closing the sheet clears the selection as usual. Declining the notice returns to List without reopening the dialog.

**Shared results, step 3A.** The [debug results function](NOTES.md#debug-map-search-results) follows the active list, including its filtered offers, order and partial coverage warning. Municipal exclusions are counted before map selection. A separate map warning covers any remaining rows outside the supported projection.

**Map references.** Opening the tab directly fits all eligible stations with usable positions and any reference. References never affect counts or prices. A map requires usable station results.

The lower-right target restores the initial zoom and north up. After entry from a List detail, it returns to that station even after closing the card or selecting another marker. It does not reopen the original card or change a single selection. Leaving Map or replacing the results clears the entry target. Ordinary tab entry uses the following search references.

- **Nearby.** A blue dot marks the precise position used for the search. A hollow blue ring marks an approximate fix. Neither tracks movement. A round target button at the bottom right returns to the search position and restores the zoom calculated for the initial fit, even after manual zooming. It sits above an open sheet. Its accessibility label distinguishes approximate fixes. No position legend appears above the live map. It closes a multi-station chooser. It does not update the position or repeat the search. A restored search has no saved position. Only entry from a List detail provides a target button in that case.
- **Municipality.** When available, the [indicative centre](DATA_SOURCES.md#map-reference-points) is the centre of the initial view. It has no marker or legend and reserves no space among price labels. The lower-right target button restores the ordinary municipal centre and zoom on direct tab entry. If the indicative centre is unavailable, the button restores the fitted station bounds centre. As in nearby search, the target respects the open station sheet and closes a chooser.

**Camera integration, step 3C.2c.** While a search is pending, wait before loading the map. With no search, an empty result or no usable coordinates, explain the situation and offer a return to “Lista” without loading map resources. Preserve coverage warnings, including on an empty partial response. Indicate when some stations are visible only in the list.

After acceptance, ordinary tab entry centres on the municipality or nearby search position. Without a reference, centre on the station bounds. Fit once per new view or changed bounds. Use initial zoom 14 for a single point or coincident stations. Panning and zooming remain free after the initial fit. Switching tabs or moving the map never requests location or repeats the fuel search. The original [device check](NOTES.md#debug-map-camera) found incorrect framing for municipality results. Nearby framing and the empty state worked in the reported cases.

Both searches use [one set of bounds](DATA_SOURCES.md#station-camera). A distant eligible station can widen the initial view. The municipal filter determines eligibility before the fit. There is no separate expansion action, isolated-station warning or diagnostic panel. Show coordinate and partial coverage warnings and the retry action when applicable.

**Price markers, step 9B.** The heading identifies the fuel and service choice. Every projected station in the viewport gets a dot at its actual position. Its [price label](DATA_SOURCES.md#local-station-prices) shows the lowest available price for the selected fuel and service filter. With the “Self + Servito” filter, “Minimo per impianto” means the lowest matching offer at each station. Rounded labels point to their dots. A dark outer border and white inner border mark the selected price. Show a bold amount with three decimal places and a smaller unit on the same baseline, €/kg for methane or €/l for other fuels. A white dash on grey indicates a missing price. Prices belong to the displayed search, including restored results. Open “Dettagli” on the selected station card to access full offers and validity dates.

When space is limited, give the selected label priority, then prefer lower prices. Pan or zoom in to separate nearby labels. Labels can hide other dots. Tap coincident dots to choose between stations, or use “Lista” if a marker is obscured. The initial view can contain more stations than there is room for price labels. See the [original price checks](NOTES.md#debug-map-price-markers) and [current device checks](NOTES.md#verification-commands).

**Station selection, step 3D.** Tap an individual price or an isolated station dot to select it. A navy and white outline highlights the label and a ring marks the point. Only the selected price label adds a 24 dp tile with the same brand background as the list for a known station logo. Unmapped brands and windows too narrow for the additional tile keep the compact price label. The price, colour, unit and any minimum star stay unchanged. Tapping the logo has the same effect as tapping that price. Tap another station to switch, or tap the selection again or empty space to clear it. A visible price takes precedence over dots beneath it. The blue position reference is never a station target. [Selection](DATA_SOURCES.md#map-station-selection) stays with the marker during pan and zoom and resets on replacement of the results or recreation of the preview. Back from the compact card returns to “Lista”.

**Station card, step 9C.** Selecting a station slides a [scrollable sheet](DATA_SOURCES.md#map-station-card) up from the bottom of the map just above navigation. The camera stays in place. The sheet can cover a low marker. Pan the exposed map or close the sheet to see it again. The sheet pairs the list title with the same 40 dp logo or pump. The available address follows below the heading. The sheet also shows the last station communication time. The tonal close button without an outline sits at the upper right beside the centred drag handle. Align the right edge of each price badge and its service label with the right edge of “Indicazioni”.

Show matching prices to the right of the station name and address in coloured badges with units and service labels, cheapest first. Move them below the address on narrow screens, with enlarged text or a missing price. The first uses the marker colour and minimum star. “Entrambi” appears only when the returned offers include both self-service and attended service. An unspecified service keeps its own label. Missing prices follow known ones and appear on grey. Use the same missing price and date messages as the list.

Drag the handle down or tap the close icon to clear selection. The original tap shortcuts still work. Switching stations replaces the sheet. “Dettagli” and “Indicazioni” share the bottom row and stack when space is limited. “Dettagli” opens the [station detail](#station-detail) directly above the map with the filtered offers and explicit MIMIT request. Omit the redundant “Mappa” action. Back, dismissal and the detail close button return to the same compact card, selection, camera position and zoom.

“Indicazioni” with an arrow opens an external app with the station coordinates. A missing handler shows the existing error. If Android stops the preview, returning starts a fresh preview without a selection.

Keep compact [linked credits](DATA_SOURCES.md#map-attribution) for © OpenMapTiles and © OpenStreetMap at the upper right edge of the map, including with a station sheet open. Allow wrapping with larger text. Provide offline access to the [style notices](../app/src/debug/assets/map/NOTICE.txt) from the map credits in Settings. Keep fuel data attribution separate. Make the same privacy information available in “Impostazioni”. If the basemap cannot load, explain the failure and keep the list, saved search and external directions available. [Privacy and network proposal](DATA_SOURCES.md#map-network-and-storage-proposal)

### Settings

“Impostazioni” has a compact fixed header on the current theme surface. The tonal back button and Android Back share the return action to List. Status bar icons contrast with the active surface. The bottom navigation stays in place.

Under “Aspetto”, “Tema” offers “Segui il sistema”, “Chiaro” and “Scuro” directly. The three options form an accessible single-choice group. A check mark and colour identify the saved choice. Stack the options when their labels and check marks cannot fit in one row. On compatible devices, “Usa i colori del dispositivo (Material You)” independently selects the system palette for the active light or dark mode. The switch starts off. If the palette is unavailable, hide the switch and use the green palette. Apply both preferences immediately after saving and restore them on restart without clearing the search.

“Preferenze di ricerca” lists “Raggio di ricerca vicino a me”, preferred fuel and service in that order. The Settings radius picker uses the same title as its row. The picker in the nearby search form keeps the shorter title “Raggio di ricerca”. Each full-width row has a tonal icon, a label above the bold selected value and a chevron. Rows grow to accommodate wrapped labels, values and write errors. The three search preferences open scrollable bottom sheets with a title, close button and options at least 56 dp tall. Highlight the active option with a check mark and color and expose its selected state to accessibility services. Selecting a value closes the sheet. Closing it without choosing leaves the preference unchanged.

| Preference | Choices | Initial default |
| --- | --- | --- |
| Theme | System, light, dark | System |
| Device colors | Off, on | Off |
| Nearby radius | 5, 10, 15, 20, 50 km | 10 km |
| Preferred fuel | Petrol, diesel, LPG, methane | Petrol |
| Service mode | Both, self-service, full-service | Both, except “Servito” for LPG |

The service sheet edits the LPG preference when the preferred fuel is LPG. It starts at “Servito”, including on existing installations. Selecting “Self-service” or “Self + Servito” here saves that choice for future LPG searches. Switching back to petrol, diesel or methane shows the separate general preference. A manual override in either search form affects only the search.

Changes save automatically using [Preferences DataStore](DATA_SOURCES.md#settings-storage). A compact notice below the search preferences explains automatic saving, search clearing and the separate LPG mode. It stays in place during a search reset. A progress bar appears in the gap above it only for resets lasting longer than 300 ms. The theme changes as soon as the save succeeds. A read failure offers “Riprova”. A write failure keeps the confirmed value and displays an error on that row. Selecting a value again retries the write. The app waits for the first settings read before offering a search. If the first read fails, the municipality form explains that the saved search is unavailable. The user can submit new searches with the initial defaults or tap “Riprova” in Settings. List and Map cannot show the previous search, even if an identical municipality search fails offline.

If the retry confirms that no reset is pending, restore the saved search when the initial form is untouched and the nearby form is closed. Keep an active search or draft in place. In a municipality draft, apply recovered preferences only to fuel and service fields the user has left unchanged. An open nearby form keeps its displayed fuel, service mode and radius. Reopening it uses the recovered preferences and any manual municipality choices. A confirmed pending reset takes priority and clears both forms and Room.

- Saving a different preferred fuel, service mode (including LPG) or nearby radius clears both forms, current results in List and Map, and the offline search, including an empty one. This also applies when changing the radius during a municipality search.
- The active form stays open with the new defaults. The municipality field is empty. Nearby search returns to price order with the preferred radius and no location reference. A new search or location lookup requires explicit submission.
- Changing the theme, device colors or map notice, reselecting a value or failing to save a preference preserves the search. A manual filter in List affects only that search.
- During the [reset](DATA_SOURCES.md#search-reset), Settings stays visible even if another preference read fails or the user retries it. If clearing fails, “Riprova” retries it. An interrupted reset resumes on startup before List or Map can show the previous results.

“Informazioni” remains available below the preferences even if reading Settings fails. Its grouped rows use tonal icons and allow values to wrap below their labels. Expandable rows show details inside the same surface. Only the header toggles expansion, leaving links and actions independently accessible. “Versione app” shows the installed version name or “In sviluppo” if unavailable. “Licenza” displays GPL-3.0-or-later. “Codice sorgente” shows the app name and follows the optional debug map entries. An outward arrow marks the license and repository links.

“Privacy delle ricerche”, “Prezzi e impianti” (MIMIT) and “Comuni e confini” (ISTAT) start collapsed. The ISTAT credit describes both [nearby area selection](DATA_SOURCES.md#nearby-area-requests) and [municipal filtering](DATA_SOURCES.md#municipal-result-filter), including stations on the boundary. The two [debug map rows](#map) also start collapsed. Each row expands independently, exposes its state to accessibility services and retains its state on rotation. Opening a row reveals local text. The MIMIT and ISTAT rows include the existing data and license links. Tapping a link opens the external handler. If Android cannot open the link, the app displays a message. See the [MIMIT reuse findings](DATA_SOURCES.md#published-api-examples-and-current-portal-service) and the bundled [catalogue](../app/src/main/assets/municipalities/NOTICE.txt) and [boundary](../app/src/main/assets/nearby/NOTICE.txt) notices.

“Loghi dei distributori” follows “Comuni e confini” in both builds. This independently expandable row starts collapsed and retains its state on rotation. It shows the eight local brand tiles, credited authors, terms and artwork changes offline. Each “Wikimedia Commons” button has an external link icon and opens the corresponding file revision. Its accessibility label identifies the brand. Costantin includes a separate CC BY-SA 4.0 link and the [source caveat](DATA_SOURCES.md#station-brand-logos).

“Privacy delle ricerche” explains offline suggestions, the locality or areas and filters sent to MIMIT, the possible inference of the nearby search area, local handling of coordinates and radius, and explicit station ID requests. Both search forms omit the inline disclosure. The [station detail notice](#station-detail) and [first-use map notice](#map) remain in place.

## UI Verification

Check each theme with device colors off and on. Change the system appearance while following the system and while forcing each mode. Restart offline with a saved search and verify both preferences, filters and saved time. Check the fallback where available. On a small screen with enlarged text, check switch labels, scrolling, checked options, dismissal, rotation and TalkBack. Verify that changing a search preference still clears the search.

At `6aebc55` the owner reported correct phone behaviour for the [debug licence index](#map). The owner confirmed both themes and the [license link](NOTES.md#app-information). At `d57a52c`, the owner also confirmed offline restoration, persistent preferences, rotation, navigation and the destination opened by “Indicazioni”. The following checklist is for future UI changes.

For both search modes, check that the controls remain readable with larger text, both prices fit when available and “Ultima ricerca” stays distinct from the station communication time. In the debug build, rotate with both map information rows expanded. Check offline licenses before acceptance and revoke both session and remembered access with “Mappa online” collapsed. The next visit with usable results should ask for confirmation again.

For the debug map, check the following on a device.

1. Pan station dots behind the summary, credits, legend, target and open sheet. Tap just outside each panel. Only exposed dots should appear in the chooser. Tap a visible price to confirm it still opens its station.
2. Zoom manually, then resize the same live view in multi-window. A chooser should close. A single station card should stay selected, with the zoom preserved and the margins updated. Repeat after entering from a List detail. A recreated preview starts a fresh fit.
3. Pan, zoom and rotate, then use the target. Verify north up and the initial zoom. After entry from List, close the card or select another station and check that the target still returns to the original station. After direct tab entry, check the municipal fit or nearby origin instead. Repeat with [restored results](NOTES.md#list-to-map-device-checks).
4. Open full details from both List and Map. Swipe repeatedly at each end of the offers. Check that the header stays visible and the sheet does not flicker. With large text and a long station name in landscape, verify that the last offer and “Riduci” are reachable.

Test light and dark themes, portrait and landscape orientations, small screens, insets and edge-to-edge display, gesture navigation, keyboard handling, Back button behavior, preservation of list position and state, screen rotation, and denied location permission.
