# Nearby search handoff

## Completed

- On `feature/android-bootstrap`, revision `7566400` checks for an approximate fix younger than 30 seconds before requesting current locations from enabled Fused and Network providers in parallel. If neither supplies a fresh fix, the app accepts a fix up to 120 seconds old and displays its age. [Location selection and checks](DATA_SOURCES.md#nearby-area-requests)
- The owner reported successful build, tests and lint for `7566400`.
- The debug build now includes temporary [location diagnostics](DATA_SOURCES.md#nearby-area-requests) under the Logcat tag `PcLocation`. The selection thresholds and foreground permission are unchanged.

## Device observations

The owner tested on LineageOS 24 with microG and reported using position.xyz as the location provider. “Ricerca della posizione approssimativa…” remained visible for about 30 seconds, followed by “Posizione non disponibile” and the two-minute recency requirement. A repeat produced the same error. The app did not reach “Ricerca in corso…” on these attempts.

The navigation app appeared to locate the phone immediately. Returning to “Vicino a me” still gave inconsistent results. Searches felt very fast once a position was available. After closing and reopening the app, a previous position sometimes appeared to be reused. Testing indoors and just outside the window made little difference.

## Outstanding checks and decisions

- [DA CONFERMARE] Build, tests, lint, the extended `:app:checkNearbySearch` and device output for the diagnostic change. The separate check result for `7566400` was never reported.
- [DA CONFERMARE] Which Android providers were enabled, how long they took to respond and whether a previous fix was missing or expired during the wait. The navigation app comparison alone does not establish a cause.
- [DA CONFERMARE] Whether the timing observations justify a change to the location strategy. The owner has approved only the current thresholds and approximate foreground permission.

## Next device check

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
