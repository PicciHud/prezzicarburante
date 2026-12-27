# Using Prezzi Carburante

Navigation starts on **Lista**. **Mappa** appears before **Impostazioni**. Opening a form, changing filters or switching tabs never submits a search.

## Search

### Comune

New forms preselect the [default municipality](#settings) when available. The last complete search still opens first, including nearby searches and empty results. In municipal filters, **Usa predefinito** appears below the field when the current selection differs. It restores the default municipality and keeps the current fuel and service. Tap **Cerca prezzi** to submit.

To choose another municipality, type its name and select a suggestion. The offline catalogue checks Italian and alternate names, prioritizes exact matches and shows up to ten distinct choices. Use the displayed province to resolve homonyms. Select fuel and service, then tap **Cerca prezzi**. No radius or location permission applies.

Only returned stations inside or exactly on the ISTAT boundary qualify. A wrong reported position can exclude a valid address. The search cannot recover stations assigned elsewhere. Missing or invalid positions are counted in List and on the unavailable map screen. The live map omits this count. Outside counts stay internal.

### Vicino a me

Open the nearby form to choose fuel, service and radius. Manual municipality fuel and service edits take precedence independently over saved defaults. Back or **Comune** returns to the municipality search.

- **Cerca entro … km** requests foreground location. Precise access requires a fresh fix. With approximate access, review the explanation and choose **Continua** for this session or return to municipality search. The list shows the age of the approximate fix.
- If permission is denied or location is unavailable, retry explicitly or use municipality search. Rotation preserves a pending lookup. Leaving the app interrupts it.
- Distances are straight-line estimates in tenths of a kilometre. Switch between price and distance without another request. The radius can cross municipal borders.
- Partial coverage shows a warning even with no matches. A failed Sardinia request has its own warning. If all areas fail or none intersect, **Cerca entro … km** below the warning retries location and search with the current filters and sort.

## Results and history

- **Modifica** reopens filters. Form changes apply to the current search only. **Self + Servito** includes both modes. LPG uses its own preset when switching fuel groups.
- Each card shows all matching offers with service mode, a local logo or pump, and the station communication time when available. Prices use three decimal places in €/l, or €/kg for methane. Missing prices remain unknown. A star identifies every offer tied for the lowest displayed price. Reported prices can change.
- **Ultima ricerca** shows the original acquisition time of the last complete search, including an empty search. Offline restoration requires readable settings. A save error leaves current results visible with a warning. See the [replacement and fallback rules](DATA_SOURCES.md#persistence).

### Fill-up estimates

Set **Litri per il pieno** to see a cost estimate for each priced petrol, diesel or LPG offer in either list and in the search offers of the station detail. Estimates also work offline. Methane is priced per kilogram and is excluded. A rounded background highlights each estimated total in bold. Map markers still show unit prices.

From List or Map, the detail compares the estimate with the cheapest matching offer in the entire current list, including stations without a marker. A bold plus-prefixed amount shows any extra cost. **Simula un rifornimento** sits below the search offers and above the full detail action. It works even without a saved quantity. Both the saved quantity and the simulation use a bottom sheet. Dismissing the simulation editor returns to the detail without applying edits. **Modifica simulazione** lets you change or end it. Closing the detail discards the simulation. The list and saved quantity stay unchanged.

## Station detail

Tap a station to open its local offers. Only **Carica dettaglio completo** or **Riprova** sends the station ID to MIMIT. Keep the disclosure beside the request. The expanded sheet keeps its header and close control visible while scrolling through returned fuels and validity dates. **Riduci** and **Mostra tutti i carburanti** reuse the response until dismissal.

**Indicazioni** opens an external maps app with the station destination. Prefer usable detail coordinates, then the same station’s search coordinates. Reject an exact zero pair. Hide the action without a destination and show an error if no handler is available or Android denies the launch.

## Map

### Access and privacy

The map tab uses the active list, including partial coverage. With no usable result it explains the reason and offers a return to **Lista**. During a search it waits. Entering the map never starts a location lookup.

Before loading the map, the notice explains that OpenFreeMap and Cloudflare see the IP address and can infer area and zoom, potentially revealing location. **Privacy di OpenFreeMap** opens an external browser on demand without granting consent. Back or **Torna alla lista** exits without loading.

- **Apri per questa sessione** lasts for the activity ViewModel, including rotation.
- **Apri e non mostrare più** saves acceptance on this installation.
- In **Impostazioni → Informazioni → Mappa online**, review status, provider retention, policy and the local symbol guide. Errors and revocation remain accessible when collapsed. **Richiedi conferma al prossimo accesso** revokes access. If removal fails, retry before closing because the saved choice may remain.

### Camera and selection

The Liberty basemap stays light in both themes. Keep compact credits visible. Direct entry fits eligible stations and any reference. The municipal centre is invisible. A blue dot or hollow ring represents the precise or approximate nearby origin. Restored nearby searches have no origin.

- The lower-right target restores north up and the initial zoom at the original reference. For municipalities without a centre it uses the fitted bounds. Restored nearby results have no target unless entered from a station.
- From List detail, **Mappa** opens the uniquely matching mappable station after consent. Centre it once above the measured sheet. This entry station remains the target even after selection changes.
- Every station has a dot. Labels show the lowest matching offer. Larger green dots and starred labels mark tied minima. Other known prices progress from light green through yellow to orange. Missing prices are grey. The scale covers all mapped results, independent of viewport and sort order.
- Tap a visible price or isolated dot for a card without moving the camera. The selected label gains an outline and, when space permits, a known logo. Tap again or tap empty space to clear. Multiple exposed dots within 24 dp open a price-ordered chooser. Moving the map dismisses the chooser.
- Drag the map sheet handle down by at least 48 dp to dismiss. Shorter drags animate back and can be interrupted. Scroll the content independently.
- The card shows the matching offers and supports **Dettagli** and **Indicazioni**. **Dettagli** replaces the card with a single sheet and uses marker colours for search offers only. Dismissing it clears the selection and returns directly to the map. Returning to **Lista** with one selection highlights and scrolls to its row once. Without one selection, preserve scroll position.

### Recovery

Startup failure offers **Riprova** or return to List. During use, a red network warning takes priority over incomplete tiles. Once connectivity is validated, allow automatic recovery. **Ricarica mappa** retries unresolved tiles while preserving results, camera, selected card and original target.

If network monitoring is unavailable, tapping **Ricarica mappa** checks the current connection. If Android cannot confirm Internet access, the map stays open and you can retry.

Backgrounding can stop the native session. Returning during the same visit restores camera, selection and open detail from RAM. An interrupted detail request stays cancelled. Leaving the tab, replacing results, losing consent or recreating the Activity ends the visit.

## Settings

- **Aspetto** applies system, light or dark theme immediately. Device colours are independent and fall back to the green palette when unavailable.
- **Preferenze di ricerca** controls the default municipality, fuel, service for the selected fuel group and nearby radius. Changing one of those defaults clears both forms, current results and offline history. Appearance, notice changes, unchanged values and failed writes preserve searches.
- **Litri per il pieno** is optional. Enter 0.1–999.9 litres with a comma or point and at most one decimal place. **Salva** and **Rimuovi** update estimates without clearing either search. **Annulla** leaves the value unchanged.
- **Comune predefinito** offers offline suggestions with province and region. Selecting a municipality saves it immediately. With the input empty, choose **Nessuno** to clear it. Typing and dismissing the picker leave the preference unchanged. A missing municipality remains removable. No selection starts a search.
- **Informazioni → Versione app** displays the installed version name or **In sviluppo** when unavailable. See the [configured variant values](NOTES.md#application-ids-and-versioning).
- **Informazioni** provides offline search privacy, data source and logo credits, plus external licence and source links. It also includes map information, attribution and twelve offline documents. Open **Attribuzioni della mappa → Licenze**. The index stays visible while a document loads. The same dialog then shows the document. **Indice** or Back returns to the previous index position. **Chiudi** closes the dialog. Only explicit taps open external links.
