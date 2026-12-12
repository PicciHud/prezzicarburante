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

The [Room v3 migration](DATA_SOURCES.md#approved-extension-to-nearby-searches) and instrumentation cases are ready for owner verification. The repository and UI still save and restore municipality results only.

- Next, distinguish complete, partial and failed requests in `NearbySearchResult` and test the distinction, including valid empty responses. Only complete searches may replace the snapshot. Then connect nearby saving and restoration.
- [DA CONFERMARE] Before map implementation, agree on dependency injection, navigation, MapLibre integration and the map provider’s privacy implications.

## Checks for the current app

The owner installed the debug app at `ec99a24` after uninstalling the previous version. The generated debug Room database matches the v3 schema identity. Compilation of the test APK failed on three mixed-type arrays. The existing test APK then called an obsolete constructor, so the migration tests did not run. The SQL bindings now use explicit nullable element types. Run instrumentation only after installation succeeds.

[DA CONFERMARE] The owner’s last confirmed successful test report applies to `9bbbefd`. Build, tests, lint, nearby checks and the corrected instrumentation still need confirmation.

```sh
./gradlew --offline --console=plain :app:assembleDebug :app:test :app:lint :app:checkNearbySearch
git diff -- app/schemas/
./gradlew --offline :app:installDebug :app:installDebugAndroidTest &&
adb shell am instrument -w -r com.dado.prezzicarburante.test/com.dado.prezzicarburante.data.cache.LastSearchCacheCheck
```

- Expect `Last search cache check passed.` and result code `-1`. The test creates its own v1 and v2 databases, including populated and empty searches. The previous installation’s cache is unavailable for a separate upgrade check.
- With precise permission, run two consecutive nearby searches. Distinguish the wait during “Ricerca della posizione…” from “Ricerca in corso…”.
- With approximate permission, check the explanation, the return to municipality search and the displayed position age after continuing. With location denied, check that municipality search still works.
- Reopen the current app offline after a successful municipality search and a subsequent nearby search. Expect only the municipality snapshot to return. Nearby restoration belongs to the planned change.
