# Search and settings handoff

## Current implementation

- On `feature/android-bootstrap`, precise access still requires a new fix from GPS, fused or network within 30 seconds. The owner approved a separate approximate path. After a short explanation, the app can use a fused or network fix up to ten minutes old. If none is available, it listens for up to six seconds. [Location selection and checks](DATA_SOURCES.md#nearby-area-requests)
- The owner reported successful build, tests and lint for the earlier strategy at `7566400`.
- Commit `ad1853a` removed the temporary location diagnostics from both build variants. The device timings below predate that cleanup.

## Device observations

The owner tested on LineageOS 24 with microG and reported using position.xyz as the location provider. “Ricerca della posizione approssimativa…” remained visible for about 30 seconds, followed by “Posizione non disponibile” and the two-minute recency requirement. A repeat produced the same error. The app did not reach “Ricerca in corso…” on these attempts.

The navigation app appeared to locate the phone immediately. Returning to “Vicino a me” still gave inconsistent results. Searches felt very fast once a position was available. After closing and reopening the app, a previous position sometimes appeared to be reused. Testing indoors and just outside the window made little difference.

On `2978e35`, the owner reported a slow search after switching to 50 km. All [five recorded lookups](DATA_SOURCES.md#nearby-area-requests) selected a position. In the last lookup a usable fix was already available, but the app waited 30 seconds for a newer one and then used the original fix. The trace ends before area selection.

On `a6ba32f`, two approximate lookups received only fixes older than eight minutes from fused and network. Both timed out. The owner approved precise access to investigate repeated lookups.

On `f8349bb`, the owner reported faster acquisition. With precise access, network supplied a new fix on both attempts. The lookups took 5,132 ms and 4,943 ms. All three subscriptions stopped on each attempt. [Device timings](DATA_SOURCES.md#nearby-area-requests)

On `9bbbefd`, the owner reported that all tests passed. After closing and reopening the app, the owner saw saved municipality results but no previous nearby results. This matches the [nearby search specification](SPEC.md#nearby-search). Room stores the last successful municipality search. Nearby results live only in the search ViewModel.

## Approved work still pending

1. Extend [saved searches](SPEC.md#saved-searches-approved-pending-implementation) to restore the last complete search across both modes, even offline. Mark restored results as saved and show the search time. Keep nearby filters, radius, stations, prices and calculated distances. Partial results and warnings stay in memory. Never store the user’s coordinates. Relaunch must not request location or refresh results automatically.
2. Offer ascending price or ascending distance for nearby results. Municipality search keeps ascending price order.
3. Add [settings](SPEC.md#settings) for system, light or dark theme, preferred fuel, default radius and service mode. Persist those preferences in DataStore. Show sources, attribution, license and version.

## Next step and open decisions

The owner reported a successful installation and `Last search cache check passed.` with code `-1` at `cf02ca5`. The [Room v3 migration](DATA_SOURCES.md#approved-extension-to-nearby-searches) ran against disposable v1 and v2 databases. The owner had uninstalled the earlier app, so the original cache was unavailable for an upgrade check.

- `NearbySearchResult` now distinguishes complete, partial and failed searches. Only a complete result qualifies for saving, including a valid empty result. The app still saves and restores municipality results only. Next, connect nearby saving and restoration to Room.
- [DA CONFERMARE] Before map implementation, agree on dependency injection, navigation, MapLibre integration and the map provider’s privacy implications.

## Checks for the current app

[DA CONFERMARE] Build, tests, lint, the extended nearby check and the in-place update are pending. Before updating, save a municipality search and note the filters, results and acquisition time. Keep the existing app and its data for each update.

```sh
./gradlew --offline --console=plain :app:assembleDebug :app:test :app:lint :app:checkNearbySearch &&
./gradlew --offline :app:installDebug :app:installDebugAndroidTest &&
adb shell am instrument -w -r com.dado.prezzicarburante.test/com.dado.prezzicarburante.data.cache.LastSearchCacheCheck
```

- Expect `Last search cache check passed.` and result code `-1`. Open the updated app offline before starting a new search and compare the saved municipality, filters, results and acquisition time. This update keeps schema v3.
- With precise permission, run two consecutive nearby searches. Distinguish the wait during “Ricerca della posizione…” from “Ricerca in corso…”.
- With approximate permission, check the explanation, the return to municipality search and the displayed position age after continuing. With location denied, check that municipality search still works.
- Reopen the current app offline after a successful municipality search and a subsequent nearby search. Expect only the municipality snapshot to return. Nearby restoration belongs to the planned change.
