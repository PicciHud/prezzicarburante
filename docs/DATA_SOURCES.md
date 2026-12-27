# Implementation and data contracts

## Architecture

Start in [MainActivity](../app/src/main/java/com/dado/prezzicarburante/MainActivity.kt). It creates the ViewModel factory, connects settings to both searches and handles permission results. [AppNavigation](../app/src/main/java/com/dado/prezzicarburante/AppNavigation.kt) connects Compose destinations and station selection. Shared [MapTab](../app/src/main/java/com/dado/prezzicarburante/feature/map/MapTab.kt) registers the notice model and provides the map tab in both variants.

Packages below are relative to [com.dado.prezzicarburante](../app/src/main/java/com/dado/prezzicarburante/). Follow a change from the UI event through the ViewModel, suspend operation and state update. Use the [interface guide](SPEC.md) for user-visible outcomes.

| Package | Change here |
| --- | --- |
| [feature.search](../app/src/main/java/com/dado/prezzicarburante/feature/search/) | MunicipalitySearchViewModel and NearbySearchViewModel manage forms, requests and results. SearchFuel filters offers. StationCard and StationDetailDialog serve both lists. |
| [data.mimit](../app/src/main/java/com/dado/prezzicarburante/data/mimit/) | OspzHttpsTransport handles HTTP. OspzJsonReader validates JSON. OspzStation defines domain types. Inject OspzTransport for area replay. |
| [data.municipality](../app/src/main/java/com/dado/prezzicarburante/data/municipality/) and [data.nearby](../app/src/main/java/com/dado/prezzicarburante/data/nearby/) | Offline name lookup, geometry, area selection and foreground location |
| [data.cache](../app/src/main/java/com/dado/prezzicarburante/data/cache/) | LastSearchRepository, Room entities, DAO and migrations |
| [data.settings](../app/src/main/java/com/dado/prezzicarburante/data/settings/) and [feature.settings](../app/src/main/java/com/dado/prezzicarburante/feature/settings/) | Preferences, reset coordination, SettingsViewModel, controls and credits |
| [ui](../app/src/main/java/com/dado/prezzicarburante/ui/) | Shared selection sheet and Material 3 theme |
| [data.map](../app/src/main/java/com/dado/prezzicarburante/data/map/) and [feature.map](../app/src/main/java/com/dado/prezzicarburante/feature/map/) | Consent, transport, SDK guard, preview lifecycle and overlays |

## MIMIT service

The app queries Osservaprezzi directly. It has no scheduled CSV import. The [portal legal notice](https://carburanti.mise.gov.it/documenti/NoteLegali.pdf) and dataset licence do not establish an API service guarantee. Automated reuse terms, quotas, pagination and completeness remain unconfirmed. Consult [MIMIT](https://carburanti.mise.gov.it/ospzSearch/contatti) before expanding request volume.

Base URL — `https://carburanti.mise.gov.it/ospzApi`

| Operation | Request and validation |
| --- | --- |
| Area | `POST /search/area` with JSON `region`, optional `province` and `town`, `fuelType` and `priceOrder` set to `desc`. Require `success=true` and a `results` array. |
| Full detail | `GET /registry/servicearea/{id}` for a positive station ID. Decode one station and verify its identity. Keep the response out of Room. |

Ktor Android disables redirects. Connect, socket and request timeouts are 10, 15 and 30 seconds. Require HTTP 200, JSON, valid UTF-8 and at most 4 MiB. Check declared length when present and bound the read independently. Propagate cancellation.

- Build `fuelType` as fuel ID, hyphen and service code from [settings storage](#settings-storage). Reapply the filter locally. Both modes include unknown service. A specific mode requires a matching boolean.
- Require station ID and fuels array. Treat invalid `location.lat` or `location.lng` as missing. Require a fuel ID and nonblank name. Match any `serviceAreaId` to the station ID. Parse timestamps with offsets. Keep station `insertDate`, offer validity and local fetch time distinct. No age threshold is defined.
- Convert positive decimal prices exactly to integer thousandths. Reject excess precision or overflow. Preserve offer order. Sort stations stably by minimum known matching price, with unpriced stations last.

## Municipality search

MunicipalityCatalogue searches normalized Italian names by binary search and checks alternate names in display order. Resolve the selection by six-digit ISTAT code. Display province and request province can differ, especially in Sardinia.

1. For a single town, OspzMunicipalitySearch retains the first station record per ID and removes only identical offers. Distinct prices for the same fuel and service survive.
2. For a predecessor pair, request both concurrently and require both responses. Flatten in request order. When IDs repeat, `mergeStationsById` keeps the first station and the first offer per fuel and service combination.
3. Apply MunicipalityFilter after offer matching, including on restore and fallback. Project valid nonzero-pair coordinates to the boundary grid. Include exact edges without a tolerance. Keep missing and outside counts separate. Never broaden a request to compensate for exclusions.

### Registry exceptions

Use the registered IDs verbatim. The first eight spelling differences resolve through normalization. The remaining thirteen are explicit in [the generator](../tools/generate_municipalities.py). A plus separates two requests.

| ISTAT code | ISTAT name | MIMIT region / province | Exact MIMIT town ID |
| --- | --- | --- | --- |
| 001199 | Pont Canavese | 13 / TO | Pont-Canavese |
| 007020 | Châtillon | 16 / AO | Chatillon |
| 007034 | Hône | 16 / AO | Hone |
| 007038 | Jovençan | 16 / AO | Jovencan |
| 007055 | Rhêmes-Notre-Dame | 16 / AO | Rhemes-Notre-Dame |
| 007056 | Rhêmes-Saint-Georges | 16 / AO | Rhemes-Saint-Georges |
| 032001 | Duino Aurisina-Devin Nabrežina | 15 / TS | Duino-Aurisina |
| 061094 | Trentola Ducenta | 8 / CE | Trentola-Ducenta |
| 005077 | Montemagno Monferrato | 13 / AT | Montemagno |
| 006113 | Murisengo Monferrato | 13 / AL | Murisengo |
| 017158 | Puegnago del Garda | 19 / BS | Puegnago sul Garda |
| 021053 | Montagna sulla strada del vino/Montan an der Weinstraße | 5 / BZ | Montagna |
| 068033 | Popoli Terme | 2 / PE | Popoli |
| 080053 | Montebello Jonico | 7 / RC | Montebello Ionico |
| 083100 | Tripi - Abakainon | 11 / ME | Tripi |
| 102017 | Jonadi | 7 / VV | Ionadi |
| 013256 | Uggiate con Ronago | 19 / CO | Ronago + Uggiate-Trevano |
| 018026 | Campospinoso Albaredo | 19 / PV | Albaredo Arnaboldi + Campospinoso |
| 024129 | Castegnero Nanto | 17 / VI | Castegnero + Nanto |
| 025075 | Setteville | 17 / BL | Alano di Piave + Quero Vas |
| 028108 | Santa Caterina d'Este | 17 / PD | Carceri + Vighizzolo d'Este |

ISTAT documents the five renamings and the five mergers or incorporations in its historical summary. For the other three single-key entries, the 1971 decree expressly connects both Puegnago names, the regional school register uses both spellings of Montebello, and the municipality of Jonadi confirms the administrative spelling with J and explains the recurring I variant. These independent sources also identify the municipality when the petrol query is empty. [ISTAT administrative changes, 2017–2026](https://www.istat.it/wp-content/uploads/2026/02/Novita-2026-2017-26febbraio2026.pdf) · [Puegnago decree](https://www.gazzettaufficiale.it/atto/vediMenuHTML?atto.codiceRedazionale=071U0455&atto.dataPubblicazioneGazzetta=1971-07-22&tipoSerie=serie_generale&tipoVigenza=originario) · [Regione Calabria school register](https://www.regione.calabria.it/website/organizzazione/dipartimento6/subsite/edilizia/scuole/anagrafeediliziascolastica/rc/) · [Jonadi municipal clarification](https://www.comune.jonadi.vv.it/novita/comunicati_stampa/novita_31.html)

## Nearby search

- Request coarse and fine permissions together only on submission. ApproximateLocation accepts precise GPS, fused or network fixes measured since lookup start within 30 seconds. With approximate permission use fused or network fixes up to ten minutes old, waiting up to six seconds if needed. Stop listeners on selection, cancellation or timeout. Keep the origin in RAM.
- NearbyAreaSelector intersects the local search disk with packaged province geometry. Project onto the tangent plane of the same sphere used for station distances and allow one metre for boundary rounding. NearbySearch queries selected areas sequentially. Use one regional request for Sardinia (region 10) whenever touched. Send neither radius nor device coordinates.
- NearbyStationFilter applies the inclusive radius per decoded response using haversine distance and a 6,371 km Earth radius. Keep the first distance per station. Merge across successful areas using the predecessor merge rule before offer filtering and final sorting.
- Prepare stable price and distance orders off the main thread for live and restored results. Store only price order in Room. A valid empty response counts as success. All selected areas must succeed for complete coverage. With mixed success keep available results and warnings in memory. Zero successful areas means failure.

## Persistence

LastSearchDatabase uses `noBackupFilesDir/last-search.db`. Room v3 stores one search, ordered stations and offers. Nearby snapshots include radius, station positions and distances. Never reconstruct the origin. Keep [exported schemas](../app/schemas/) for the automatic 1→2 and explicit 2→3 migrations.

Replace the snapshot transactionally only for a complete search, including genuine empty results. Keep it on partial coverage, total geographic exclusion, failure or cancellation. Preserve the acquisition time on restore. Recheck municipality membership without rewriting the saved rows. Hide rows if a legacy municipality cannot be uniquely identified. Only offer saved fallback for matching criteria after settings confirmation.

### Settings storage

`SettingsDataStore.open(context)` lazily creates one [Preferences DataStore](https://developer.android.com/reference/kotlin/androidx/datastore/preferences/core/PreferenceDataStoreFactory) for `settings.preferences_pb` directly in the application's `noBackupFilesDir`. The repository receives the store as a constructor argument. It has no dependency on the search UI or Room. Each setter writes its preference and any required reset flag in one edit.

| Key | Type | Stored values | Default |
| --- | --- | --- | --- |
| `theme` | String | `system`, `light`, `dark` | `system` |
| `use_device_colors` | Boolean | Use the system palette for the active theme | `false` |
| `fuel_id` | Long | Petrol 1, diesel 2, LPG 4, methane 3 | 1 |
| `radius_km` | Int | 5, 10, 15, 20, 50 | 10 |
| `service_mode` | String | Petrol, diesel and methane. Both `x`, self-service `1`, attended `0` | `x` |
| `lpg_service_mode` | String | LPG only. Both `x`, self-service `1`, attended `0` | `0` |
| `default_municipality_istat_code` | String | Six ASCII digits, including leading zeros | Absent |
| `fill_up_tenths` | Int | Tenths of a litre, 1–9999 | Absent |
| `search_reset_pending` | Boolean | True until the [search reset](#search-reset) completes | Absent |
| `openfreemap_notice_v1` | Boolean | Explicit [remembered map choice](#map-notice-preference) | Absent |

Missing, unknown or incorrectly typed values use the corresponding default in memory. Other fields are preserved. Reads never write defaults back. The radius setter rejects unsupported input before writing. A read I/O failure, including a corrupt file, emits `SettingsRead.ReadError` and ends that collection. Collect again to retry. A write I/O failure returns `SettingsWrite.WriteError`. Neither path resets the file. Coroutine cancellation propagates.

The default municipality setter checks the code format before writing. Passing `null` removes the key. The search and Settings models share a lazy offline catalogue loaded on the IO dispatcher. Settings resolves the confirmed code against this catalogue and accepts new codes only from the current suggestions. The query stays in memory. An unavailable catalogue or a missing entry leaves the saved code intact and allows explicit removal.

The municipality search model resolves the default ISTAT code after loading the catalogue and whenever confirmed defaults change. Preselect it only on a fresh form or reset. A restored municipality, including an unresolved legacy entry, takes precedence. A restored nearby search stays visible with the fresh municipal form behind it. The shortcut uses the normal edit path, preserves fuel and service and never submits a request or writes to storage. Missing codes leave manual selection available when the catalogue loads.

### Fill-up costs

Keep the optional quantity outside search defaults, reset keys, Room and network requests. Compute totals from matching search offers only. Multiply the exact thousandths of a euro per litre by the quantity in tenths of a litre and round once to cents with HALF_UP. Compare the displayed totals using the same quantity and the active list minimum, regardless of map eligibility or distance ordering. Show a positive difference only when the rounded totals differ. Identify tied minima by unit price. Skip missing prices, methane and unknown fuels. Keep simulation overrides local to the open detail. Cache totals by eligible unit price within one list or detail, with a new cache when quantity or comparison minimum changes.

### Search reset

[Startup coordination](../app/src/main/java/com/dado/prezzicarburante/MainActivity.kt) waits for the initial settings read. Only `Ready` enables [history access](../app/src/main/java/com/dado/prezzicarburante/feature/search/MunicipalitySearchViewModel.kt). On an initial read error the offline catalogue remains usable. Neither form restores a snapshot, the map has no previous rows and a failed municipality request cannot fall back to Room. The error itself leaves the saved search intact. New explicit searches follow the normal saving rules.

A successful settings retry without a pending reset can restore the snapshot once, provided the initial form remains untouched and nearby search is closed. Check access again before publishing a delayed read. A pending reset skips restoration and clears the saved slot, including any search completed before the retry.

Both search models remember the recovered defaults. When history becomes available again, the municipality draft uses its independent fuel and service edit flags. An unedited service field follows the resulting fuel's general or LPG preference. The nearby model keeps an open form intact and uses the recovered defaults for the next form. Recovering a draft leaves Room and DataStore unchanged.

1. `SettingsRepository` compares the decoded preferences before and after the edit. A change to fuel, either service mode or radius sets `search_reset_pending`. Setting, replacing or removing the default municipality also sets this flag in the same edit. Theme, device colors, map notice and same-value edits preserve the search and any pending reset. A failed preference write commits neither change.
2. Once observed, the flag keeps navigation in Settings through subsequent read errors and retries until DataStore confirms it is clear. `SettingsViewModel` serializes the reset with queued writes and reads the latest confirmed preferences. The search models wait for initial restoration, close station details and cancel and join active searches before clearing both forms, the nearby origin and the in-memory snapshot.
3. `LastSearchRepository.clear()` deletes the single Room v3 parent row. Foreign keys cascade to stations and offers. The repository clears its saved criteria. No schema migration is required.
4. Only then does DataStore remove the flag. The two stores have separate transactions. Repeating the deletion is safe if the app stops between them. A failure during clearing or acknowledgement offers “Riprova”.

## Offline asset maintenance

**Sources and reproduction.** Use the [ISTAT workbook](https://www.istat.it/storage/codici-unita-amministrative/Elenco-comuni-italiani.xlsx) from 21 February 2026 and the public MIMIT registries acquired on 11 December 2026. In one source directory save the workbook as `istat.xlsx`, the [region registry](https://carburanti.mise.gov.it/ospzApi/registry/region) as `region.json`, each `registry/province?regionId={id}` response as `region-{id}.json` and each `registry/town?province={code}` response as `{code}.json`. The offline generator checks the workbook checksum and a checksum of the region mapping and all 7,944 registered tuples. A new source edition requires reviewing the associations before updating these checksums.

Use Python 3.11 or later. Set `SOURCES` to that directory, `ARCHIVE` to the [detailed ISTAT ZIP](https://www.istat.it/storage/cartografia/confini_amministrativi/non_generalizzati/2026/Limiti01012026.zip) and `OUT` to an empty external directory. Province generation also imports pyshp and pyproj. Keep raw inputs and trial outputs outside Git.

```sh
python3 -B tools/generate_municipalities.py "$SOURCES" "$OUT/catalogue.json" &&
cmp "$OUT/catalogue.json" app/src/main/assets/municipalities/catalogue.json &&
python3 -B tools/generate_municipality_boundaries.py "$ARCHIVE" &&
python3 -B tools/check_municipality_boundaries.py --archive "$ARCHIVE" &&
python3 -B tools/generate_provinces.py "$ARCHIVE" "$OUT/provinces.bin" &&
cmp "$OUT/provinces.bin" app/src/main/assets/nearby/provinces.bin
```

- **MCB1** stores 7,894 municipalities and 25,040 shared arcs in individually compressed 32 KiB blocks. Preserve projected vertices rounded to millimetres. Keep Castegnero and Nanto under 024129, Lirio and Montalto Pavese under 018094. Keep `.mcb` uncompressed in APKs for positional access. Verify the index on every load. Avoid copying inflated blocks, single-block arcs and single-arc rings. Compressor versions may affect reproducibility.
- **PCB2** stores WGS84 microdegree deltas and exact reversed runs from completed rings. Stream through the 8 KiB buffer. Check 110 units, 552 rings, 1,354,858 points and at most 31,304 points per ring. Validate references, closure and end of input.
- For a new edition, review source licences, mappings, counts, bounds, geometry and digests before updating generators, readers, Gradle pins, fixtures and notices together. Run the [verification suite](NOTES.md#verification) including APK inspection.

## Map transport

### Map notice preference

MapSearchResults uses only the active list. Skip missing positions, zero pairs and points beyond Web Mercator limits. Require usable results and [consent](SPEC.md#access-and-privacy) before SDK setup or any provider request, including metadata. MapNoticeViewModel distinguishes session access from the explicit stored flag. Preserve `openfreemap_notice_v1`. Keep revocation available after a read error or a failed attempt to remember consent. Clear both choices on revocation. Block map access after a failed removal until retry succeeds.

Keep `ACCESS_NETWORK_STATE` and remove `ACCESS_WIFI_STATE` in the main manifest. Recheck the [provider terms](https://openfreemap.org/tos/) and [privacy policy](https://openfreemap.org/privacy/) against [the disclosure](../app/src/main/res/values/map.xml) when either changes.

- The terms dated 19 December 2026 require an adult with authority to integrate the service. This restriction does not apply to map viewers. The app displays online maps only. It offers no offline area downloads or automated data collection. The public service has no availability guarantee.
- The policy dated 17 December 2026 identifies OpenFreeMap as an independent controller and Cloudflare as its delivery processor. Tile requests reveal the viewed area and zoom. Ordinary access logs omit IP addresses and URLs. Error logs may contain both. Access and error logs are deleted after seven days. Incident IP logs may be kept for up to 30 days.

### Storage and network isolation

- MapPrivacyGuard serializes setup and checks SDK ownership. Verify storage before initialization. Keep MapLibrePrivacy’s scoped directory lookup, private `noBackupFilesDir/maplibre` and expected cache path. Reject legacy database conflicts, symlinks, inaccessible locations and offline regions without deleting files. Silence logging, disable the action journal and set the ambient cache limit to zero. Fail closed if controls cannot be applied.
- MapRequests denies rendering traffic outside the active session. Cancel tracked calls on teardown. A stale view must never detach a newer session.
- MapHttpClient uses OkHttp separately from Ktor. Limit asynchronous requests to four. Connect, read and call timeouts are 10, 15 and 30 seconds. Reject redirects, connection retries, unexpected headers, bodies, credentials, query strings and fragments. Rebuild allowed GETs with `PrezziCarburante-MapPreview`. Keep HTTP caching and logging off.
- MapResourcePolicy accepts only HTTPS at `tiles.openfreemap.org` on port 443. Only the metadata loader can request `/planet`. MapPayload requires TileJSON 3.0.0 with absent or xyz scheme, one template and integer zoom bounds within 0–14. Validate the original template before normalization. The version pattern is eight digits, underscore, six digits and `_pt`. Never fetch a remote style.

| Resource | Accepted paths and limits |
| --- | --- |
| Vector tiles | `/planet/{version}/{z}/{x}/{y}.pbf` for the selected version and validated zoom interval only |
| Liberty relief | `/natural_earth/ne2sr/{z}/{x}/{y}.png` at zoom 0–6, never for Dark |
| Sprites | `/sprites/ofm_f384/ofm` with optional `@2x` followed by `.json` or `.png` |
| Glyphs | `/fonts/{fontstack}/{range}.pbf` for Noto Sans Regular in both styles, plus Bold and Italic in Liberty. Spaces must be encoded as `%20`. |

Validate tile coordinates against zoom and glyph ranges in aligned blocks of 256. Reject complete font downloads. Require HTTP 200 at the requested URL. Bound decoded reads independently of declared length and reject length mismatches and residual encodings.

| Response | Required media type | Decoded limit | Additional checks |
| --- | --- | ---: | --- |
| TileJSON | `application/json` | 128 KiB | Session fields described above |
| [Sprite index](https://maplibre.org/maplibre-style-spec/sprite/) | `application/json` | 512 KiB | Nonempty index, coordinates and dimensions within 2048 pixels, scale 1 or 2 |
| Sprite or relief | `image/png` | 1 MiB | [PNG](https://www.w3.org/TR/png-3/) signature, chunk boundaries, CRCs, image data and end marker. Maximum side 2048 pixels for sprites and 1024 for relief |
| [Vector tile](https://github.com/mapbox/vector-tile-spec/blob/master/2.1/vector_tile.proto) | `application/vnd.mapbox-vector-tile` | 2 MiB | Length-delimited layer records |
| [Glyphs](https://github.com/mapbox/glyph-pbf-composite/blob/master/proto/glyphs.proto) | `application/x-protobuf` | 1 MiB | Length-delimited font stack records |

### Rendering and recovery

- MapPreview wraps the native MapView in AndroidView. Fit after measuring insets and reserve one tenth of the shorter usable dimension. Cap initial zoom at 14. MapVisitState keeps the original fit separate from current camera and selection. Restore only within the [same visit](SPEC.md#recovery).
- MapSearchResults indexes unique station IDs on first lookup. MapPriceOverlay considers only dots drawn in the current frame for labels, in reverse drawing order. It updates margins and tap targets on resize. Preserve marker order at shared label edges, prioritize visible labels, exclude covered dot centres and keep the blue reference out of hit testing. Resolve List entry by station ID before the first frame.
- MapTab supplies a detail sheet only for the selected station with an accepted notice. MapScreen hides the card and removes its control offset while the sheet is open. Dismissal clears the overlay selection or, if the renderer is restarting, the selection in MapVisitState. This closes the shared detail and cancels any pending request.
- Startup requires a validated vector tile and full render. Preserve the 30-second timeout and separate startup retry. MapConnectivity allows 1.5 seconds for handover. Delay native reconnection until Android validates the replacement network. Clear the override at session end. If callback registration is unavailable, check Internet and validation capabilities on each manual retry. Keep the renderer intact if the active network is absent, changes during the check or cannot be validated.
- MapTileObserver and MapRecovery track visible tile identities including wrap and overscaling. Allow 1.5 seconds for errors and ten seconds for pending requests. Ignore cancelled or offscreen tiles. Require load, parse and subsequent idle to clear a recovered tile. Manual reload has a 30-second deadline. Neither path repeats a station request.

### Native security review

The recorded assessment covers MapLibre Android OpenGL 13.8.1 and its [vendor sources](https://github.com/maplibre/maplibre-native/tree/android-v13.8.1/vendor). FreeType 2.13.3 (`42608f77`) and HarfBuzz 8.2.0 (`c1eb66d4`) are statically linked. Maven constraints cannot replace them. The restricted glyph path reduces exposure without proving the affected code unreachable. The [Maven Central metadata](https://repo.maven.apache.org/maven2/org/maplibre/gl/android-sdk-opengl/maven-metadata.xml) showed no newer stable 13.x version at review time.

**Standing decision for [M-013](../ROADMAP.md#maintenance-and-security).** The owner accepts the documented residual FreeType risk across releases while awaiting an upstream fix. Continue the technical review for every release. Do not request renewed acceptance when the findings, exposure and mitigations remain unchanged. Bring new findings or changes in exposure or mitigations to the owner. If a fix is delayed for an extended period, revisit alternatives with the owner. Release approval remains separate.

The local unsigned 1.1.2 APK contained byte-identical copies of the SDK AAR’s `libmaplibre.so` for arm64-v8a, armeabi-v7a, x86 and x86_64. The cached AAR matched both the Gradle pin and the [published SHA-256](https://repo.maven.apache.org/maven2/org/maplibre/gl/android-sdk-opengl/13.8.1/android-sdk-opengl-13.8.1.aar.sha256). [OSV](https://osv.dev/) returned no matches for the 109 Maven coordinates in the 1.1.2 release lint packaging model or RapidJSON commit `27c3a8dc`. Queries for the FreeType and HarfBuzz commits returned the seven entries below. These checks cover known reports for those inputs only.

| Advisories | Assessment for the reviewed Android configuration |
| --- | --- |
| [CVE-2026-23865](https://osv.dev/vulnerability/CVE-2026-23865), [CVE-2026-50811](https://osv.dev/vulnerability/CVE-2026-50811) | FreeType variable font handling. TrueType support is included and variable font support enabled. Potentially applicable when processing complete fonts. |
| [CVE-2026-95512](https://osv.dev/vulnerability/CVE-2026-95512) | FreeType CID font loading. The [FreeType build](https://github.com/maplibre/maplibre-native/blob/android-v13.8.1/vendor/freetype.cmake) includes the CID driver. Keep this risk open. |
| [CVE-2026-113679](https://osv.dev/vulnerability/CVE-2026-113679), [CVE-2026-113680](https://osv.dev/vulnerability/CVE-2026-113680) | HarfBuzz experimental WebAssembly support. The [build configuration](https://github.com/maplibre/maplibre-native/blob/android-v13.8.1/vendor/harfbuzz.cmake) shows no enabling flag or WebAssembly runtime. The included WebAssembly sources guard their code with `HAVE_WASM`. Unlikely to apply. |
| [CVE-2026-22693](https://github.com/harfbuzz/harfbuzz/security/advisories/GHSA-xvjr-f2r9-c7ww), [OSV-2023-930](https://osv.dev/vulnerability/OSV-2023-930) | HarfBuzz font subsetting. The target compiles `harfbuzz.cc` and omits the separate [subset library](https://github.com/harfbuzz/harfbuzz/blob/c1eb66d4159fec311334aee5c0a59384491d3989/src/harfbuzz-subset.cc). Unlikely to apply. |

Before distribution, compare the selected SDK with available fixes. Verify AAR checksums, packaged native libraries for every ABI, source revisions and build flags. Check advisories for Maven components and native commits including RapidJSON (`27c3a8dc`). Record reachability, mitigations and unresolved findings for the [release decision](NOTES.md#release-gates).

## Credits

- Credit the Ministry of Enterprises and Made in Italy, Osservaprezzi carburanti, for [fuel and station data](https://www.mimit.gov.it/it/open-data/elenco-dataset/carburanti-prezzi-praticati-e-anagrafica-degli-impianti) under [IODL 2.0](https://www.isprambiente.gov.it/++plone++ispra.gara/iodl2.pdf).
- Preserve ISTAT attribution, CC BY 4.0 links, source editions and adaptations in the [municipality](../app/src/main/assets/municipalities/NOTICE.txt) and [province](../app/src/main/assets/nearby/NOTICE.txt) notices. Keep [Settings resources](../app/src/main/res/values/about.xml) aligned.
- Keep Apache 2.0 notices for the AndroidX, Kotlin, Ktor and OkHttp components. Check resolved transitives and required notices on dependency changes.

### Map notices

[StyleNotices](../app/src/main/java/com/dado/prezzicarburante/feature/map/StyleNotices.kt) keeps one dialog and its index scroll state. It reads and formats the selected asset on the IO dispatcher. Keep the index visible until the document or read error is ready.

Keep visible links for [© OpenMapTiles](https://openmaptiles.org/) and [© OpenStreetMap](https://www.openstreetmap.org/copyright). See the [schema licence](https://github.com/openmaptiles/openmaptiles/blob/master/LICENSE.md) and [compact attribution guidance](https://osmfoundation.org/wiki/Licence/Attribution_Guidelines#Attribution_text). [OpenFreeMap](https://openfreemap.org/) makes its own on-map credit optional. Include OpenFreeMap and the full ODbL attribution in [map credits](../app/src/main/assets/map/NOTICE.txt). Preserve the Liberty, Dark and OpenFreeMap style notices alongside the eight library documents below. The [asset checker](../tools/check_map_assets.py) pins the exact set of 14 assets including both styles. Review changes against the upstream licences before updating hashes.

| Asset | Source and handling |
| --- | --- |
| `maplibre-android.txt` | Unchanged [Android 13.8.1 licence](https://github.com/maplibre/maplibre-native/blob/android-v13.8.1/platform/android/LICENSE.md). The first 28 sections of the [core list](https://github.com/maplibre/maplibre-native/blob/android-v13.8.1/LICENSES.core.md) appear together in this document. Keep the separate HarfBuzz notice. |
| `harfbuzz.txt` | Unchanged [HarfBuzz 8.2.0 COPYING](https://github.com/harfbuzz/harfbuzz/blob/c1eb66d4159fec311334aee5c0a59384491d3989/COPYING), also found in the core list. |
| `freetype-credit.txt` | Credit using the year in the [2.13.3 README](https://github.com/freetype/freetype/blob/42608f77f20749dd6ddc9e0536788eaad70ea4b5/README), followed by the original [FTL](https://github.com/freetype/freetype/blob/42608f77f20749dd6ddc9e0536788eaad70ea4b5/docs/FTL.TXT). The Android copy uses different FreeType URLs and retains the year placeholder. |
| `native-additional.txt` | Headings and pinned source URLs followed by the notices for Native Base, PMTiles, unordered_dense and jni.hpp. For [MapLibre Tile Specification](https://github.com/maplibre/maplibre-tile-spec/blob/751ebb1837e4fd03c9074b91fce24727013c1868/cpp/CMakeLists.txt), retain the 2024 copyright and refer to the shared Apache text. Its [LICENSE-APACHE](https://github.com/maplibre/maplibre-tile-spec/blob/751ebb1837e4fd03c9074b91fce24727013c1868/LICENSE-APACHE) differs from that text only in whitespace and the filled copyright template. |
| `gestures.txt` | Unchanged [Android Gestures 0.0.4 licence](https://github.com/maplibre/maplibre-gestures-android/blob/0.0.4/LICENSE.md), including the notices for derived code. |
| `maplibre-java.txt` | Project explanation, links to both 6.0.1 POMs and the original [MIT notice](https://github.com/maplibre/maplibre-java/blob/6.0.1/LICENSE). The POMs identify Apache 2.0. Retain both texts without assuming dual licensing. |
| `apache-2.0.txt` | Unchanged [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0.txt) shared by the listed components. |
| `android-components.txt` | Selected Android dependencies verified against both packaging models, plus the [OkHttp notice](https://github.com/square/okhttp/blob/parent-5.5.1/okhttp/src/jvmTest/resources/okhttp3/internal/publicsuffix/NOTICE) and [MPL 2.0](https://www.mozilla.org/media/MPL/2.0/index.815ca599c9df.txt) for the Public Suffix List. Trailing whitespace was removed. |

### Station brand logos

The result lists, shared station detail, map station card, chooser and selected price label resolve the optional MIMIT `brand` from live or restored rows using [StationBrandLogo.kt](../app/src/main/java/com/dado/prezzicarburante/feature/search/StationBrandLogo.kt). Match the entire trimmed value case-insensitively. Never infer a brand from the operator, name or address. Unmapped values use the local pump. No logo requests or new stored fields are needed.

Except for Costantin, the linked description revisions classify the artwork as public domain based on simple shapes or lettering. The [bundled notices](../app/src/main/assets/station-logos.txt) record sources, credits and conversions. Trademark rights remain separate. Use the marks only to identify stations, without implying endorsement. The MIMIT data licence covers a different source.

| Brand values | Commons file and page revision | Credited author | Source file SHA-256 |
| --- | --- | --- | --- |
| Api-Ip, IP | [IP_Logo.svg](https://commons.wikimedia.org/w/index.php?title=File:IP_Logo.svg&oldid=1189254738) | Anonima Petroli Italiana S.p.A. | `504d9abdf0a97b83eccb92b75c79b042a4b2f71f17b04db25ecec4d04fe510de` |
| Q8 | [Q8_logo.svg](https://commons.wikimedia.org/w/index.php?title=File:Q8_logo.svg&oldid=1120251842) | Kuwait Petroleum International | `9ad536a54d1469a17cb06cab0a4583d69182e8b3009690185055e7c38cc0b7d7` |
| Esso | [Esso_textlogo.svg](https://commons.wikimedia.org/w/index.php?title=File:Esso_textlogo.svg&oldid=1142159314) | ExxonMobil | `980c40440046cdaa32707a70a3129dfa9fb96dd3061798c8801edc386281f286` |
| Tamoil | [Tamoil.svg](https://commons.wikimedia.org/w/index.php?title=File:Tamoil.svg&oldid=849150906) | Unknown | `c8a4fb71543ae02573c64319bc6a53f2cd15b7b49bd17ea7d2388fdb4731e6e8` |
| Agip Eni, AgipEni, Eni | [Eni_wordmark.svg](https://commons.wikimedia.org/w/index.php?title=File:Eni_wordmark.svg&oldid=1235107881) | Eni S.p.A. | `657c0179ae046bb90848f30b5aff9cbe78386170d10b49c37f613e6630feda4b` |
| Giap | [Giap_logo.png](https://commons.wikimedia.org/w/index.php?title=File:Giap_logo.png&oldid=1272929945) | Giap – Gestione impianti autonomi petroli S.r.l. | `275be6aad1a73d423e760170ba1b54207d4603c7cf43ce82758d312894314844` |
| Vega | [Logo_VEGA_Carburanti.png](https://commons.wikimedia.org/w/index.php?title=File:Logo_VEGA_Carburanti.png&oldid=1211205899) | VEGA S.r.l. | `732f1e06219728ba7010ba83008226678fc268c10643e880c3cb2f6da75baf92` |
| Costantin | [Logo_Costantin.svg](https://commons.wikimedia.org/w/index.php?title=File:Logo_Costantin.svg&oldid=679167639) | Cosbormeca | `967066288609d26a1059f547e5e478575877a5d1b8fd7065cab9c832dfeba4ec` |

Commons credits Cosbormeca as the author of an original work. The uploader’s authority to license the company logo has not been independently confirmed. Preserve the [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) notice for the vector and credit the source and conversion separately from the app code.

Settings uses [localised credit resources](../app/src/main/res/values/station_logo_credits.xml) and the shared station tiles. Keep the names, author credits, changes, terms and pinned URLs in sync with the bundled notice and [credit rows](../app/src/main/java/com/dado/prezzicarburante/feature/settings/StationLogoCredits.kt). Expanding the section makes no requests. Only an explicit link tap invokes the external URI handler.

For manual updates, review the file history, terms and brand mapping before changing a pin. Compare the original file bytes with the hashes above. IP embeds a 241 × 295 PNG. Decode the image data URI directly into `drawable-nodpi/ic_brand_ip.png`. For Q8, Esso and Tamoil, preserve the SVG viewport, aspect ratio, path order and fill colours in Android vectors. Convert Tamoil's ellipse to two arcs and close the filled point lists. Compare the output against the originals at list size. For Eni, use only the Commons wordmark. Keep the path translation and apply the gradient transform to its endpoints. Both Compose and Canvas use the same fixed anthracite background. The Eni media kit is excluded. Crop Giap to 112 × 112 pixels at (4, 4) without resampling to isolate the left emblem. Keep the Vega PNG byte-for-byte. Preserve both Costantin paths and the even-odd fill, replacing the uniform gradient with its single colour.
