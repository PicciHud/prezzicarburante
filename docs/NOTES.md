# Nearby search handoff

## Current implementation

- On `feature/android-bootstrap`, precise access still requires a new fix from GPS, fused or network within 30 seconds. The owner approved a separate approximate path. After a short explanation, the app can use a fused or network fix up to ten minutes old. If none is available, it listens for up to six seconds. [Location selection and checks](DATA_SOURCES.md#nearby-area-requests)
- The owner reported successful build, tests and lint for the earlier strategy at `7566400`.
- Location lookups no longer write temporary provider events to Logcat. Earlier timing observations are retained below.

## Device observations

The owner tested on LineageOS 24 with microG and reported using position.xyz as the location provider. “Ricerca della posizione approssimativa…” remained visible for about 30 seconds, followed by “Posizione non disponibile” and the two-minute recency requirement. A repeat produced the same error. The app did not reach “Ricerca in corso…” on these attempts.

The navigation app appeared to locate the phone immediately. Returning to “Vicino a me” still gave inconsistent results. Searches felt very fast once a position was available. After closing and reopening the app, a previous position sometimes appeared to be reused. Testing indoors and just outside the window made little difference.

On `2978e35`, the owner reported a slow search after switching to 50 km. All [five recorded lookups](DATA_SOURCES.md#nearby-area-requests) selected a position. In the last lookup a usable fix was already available, but the app waited 30 seconds for a newer one and then used the original fix. The trace ends before area selection.

On `a6ba32f`, two approximate lookups received only fixes older than eight minutes from fused and network. Both timed out. The owner approved precise access to investigate repeated lookups.

On `f8349bb`, the owner reported faster acquisition. With precise access, network supplied a new fix on both attempts. The lookups took 5,132 ms and 4,943 ms. All three subscriptions stopped on each attempt. [Device timings](DATA_SOURCES.md#nearby-area-requests)

On `9bbbefd`, the owner reported that all tests passed. After closing and reopening the app, the owner saw saved municipality results but no previous nearby results. This matches the [nearby search specification](SPEC.md#nearby-search). Room stores the last successful municipality search. Nearby results live only in the search ViewModel.

## Verification after removing location logging

[DA CONFERMARE] The owner’s report applies to the revision before the logging cleanup. Run the following commands from the repository root.

```sh
./gradlew --offline --console=plain :app:assembleDebug :app:test :app:lint :app:checkNearbySearch
./gradlew --offline :app:installDebug
```

With precise permission, check two consecutive nearby searches. With approximate permission, check the explanation, the option to return to municipality search and the displayed position age after continuing. Use the transition from “Ricerca della posizione…” to “Ricerca in corso…” to separate location acquisition from area search time.
