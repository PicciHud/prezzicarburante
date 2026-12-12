# Nearby search handoff

## Completed

- On `feature/android-bootstrap`, revision `7566400` checks for an approximate fix younger than 30 seconds before requesting current locations from enabled Fused and Network providers in parallel. If neither supplies a fresh fix, the app accepts a fix up to 120 seconds old and displays its age. [Location selection and checks](DATA_SOURCES.md#nearby-area-requests)
- The owner reported successful build, tests and lint for `7566400`.
- The debug build now includes temporary [location diagnostics](DATA_SOURCES.md#nearby-area-requests) under the Logcat tag `PcLocation`. The selection thresholds and foreground permission are unchanged.

## Device observations

The owner tested on LineageOS 24 with microG and reported using position.xyz as the location provider. “Ricerca della posizione approssimativa…” remained visible for about 30 seconds, followed by “Posizione non disponibile” and the two-minute recency requirement. A repeat produced the same error. The app did not reach “Ricerca in corso…” on these attempts.

The navigation app appeared to locate the phone immediately. Returning to “Vicino a me” still gave inconsistent results. Searches felt very fast once a position was available. After closing and reopening the app, a previous position sometimes appeared to be reused. Testing indoors and just outside the window made little difference.

On `2978e35`, the owner reported a slow search after switching to 50 km. All [five recorded lookups](DATA_SOURCES.md#nearby-area-requests) selected a position. In the last lookup a usable fix was already available, but the app waited 30 seconds for a newer one and then used the original fix. The trace ends before area selection.

## Outstanding checks and decisions

- [DA CONFERMARE] The owner supplied device logs. Explicit results for build, tests, lint and the extended `:app:checkNearbySearch` are pending.
- [DA CONFERMARE] Why neither provider responded in the fifth lookup and why earlier attempts ended without a usable fix.
- Pending owner approval, consider using the newest valid last known fix immediately up to 120 seconds old, with the existing age notice from 30 seconds onward. This would avoid the fifth wait but could use an older position while travelling. Keep the current acquisition procedure when no usable fix is available.

## Reproducing the device check

From the repository root, run the checks and install the debug build on the connected phone.

```sh
./gradlew --offline --console=plain :app:assembleDebug :app:test :app:lint :app:checkNearbySearch
./gradlew --offline :app:installDebug
```

Start the filtered Logcat stream before tapping “Vicino a me”.

```sh
adb logcat -v raw -T 1 'PcLocation:D' '*:S'
```

Keep the app in the foreground with Benzina · Entrambi and 10 km. Compare a failed lookup with a successful one if available. Stop the stream with Ctrl+C. Share only the new blocks from `start` to `end`, without any other device logs.
