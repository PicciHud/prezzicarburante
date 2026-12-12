# Nearby search handoff

## Current implementation

- On `feature/android-bootstrap`, each tap requests a new approximate position in the foreground. The owner ruled out reuse while driving. The app accepts only fixes measured since this lookup started and stops after 30 seconds without a valid update. [Location selection and checks](DATA_SOURCES.md#nearby-area-requests)
- The owner reported successful build, tests and lint for the earlier strategy at `7566400`.
- The debug build retains temporary `PcLocation` diagnostics for the new update listeners.

## Device observations

The owner tested on LineageOS 24 with microG and reported using position.xyz as the location provider. “Ricerca della posizione approssimativa…” remained visible for about 30 seconds, followed by “Posizione non disponibile” and the two-minute recency requirement. A repeat produced the same error. The app did not reach “Ricerca in corso…” on these attempts.

The navigation app appeared to locate the phone immediately. Returning to “Vicino a me” still gave inconsistent results. Searches felt very fast once a position was available. After closing and reopening the app, a previous position sometimes appeared to be reused. Testing indoors and just outside the window made little difference.

On `2978e35`, the owner reported a slow search after switching to 50 km. All [five recorded lookups](DATA_SOURCES.md#nearby-area-requests) selected a position. In the last lookup a usable fix was already available, but the app waited 30 seconds for a newer one and then used the original fix. The trace ends before area selection.

## Outstanding checks and decisions

- [DA CONFERMARE] Build, tests, lint, `:app:checkNearbySearch` and device results for the new lookup strategy.
- [DA CONFERMARE] Why neither provider responded in the fifth lookup and why earlier attempts ended without a usable fix.
- [DA CONFERMARE] Whether both providers deliver new fixes on repeated searches on the owner’s phone. The earlier trace cannot predict this.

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

Keep the app in the foreground with Benzina · Entrambi and 10 km. Run two searches in quick succession, then change to 50 km and search again. Each tap should start a new lookup. Check for `updates requested`, any `rejected=before_request`, provider selection or timeout, and `updates stopped` for each subscription. Note separately any wait during “Ricerca in corso…”. Stop the stream with Ctrl+C. Share only the new blocks from `start` to `end`, without any other device logs.
