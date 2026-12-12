# Nearby search handoff

## Current implementation

- On `feature/android-bootstrap`, each tap requests a new foreground position. With precise permission the app listens to GPS, fused and network when available. With approximate permission it listens to fused and network. The owner ruled out reuse while driving. The app accepts only fixes measured since this lookup started and stops after 30 seconds without a valid update. [Location selection and checks](DATA_SOURCES.md#nearby-area-requests)
- The owner reported successful build, tests and lint for the earlier strategy at `7566400`.
- The debug build retains temporary `PcLocation` diagnostics for the new update listeners.

## Device observations

The owner tested on LineageOS 24 with microG and reported using position.xyz as the location provider. “Ricerca della posizione approssimativa…” remained visible for about 30 seconds, followed by “Posizione non disponibile” and the two-minute recency requirement. A repeat produced the same error. The app did not reach “Ricerca in corso…” on these attempts.

The navigation app appeared to locate the phone immediately. Returning to “Vicino a me” still gave inconsistent results. Searches felt very fast once a position was available. After closing and reopening the app, a previous position sometimes appeared to be reused. Testing indoors and just outside the window made little difference.

On `2978e35`, the owner reported a slow search after switching to 50 km. All [five recorded lookups](DATA_SOURCES.md#nearby-area-requests) selected a position. In the last lookup a usable fix was already available, but the app waited 30 seconds for a newer one and then used the original fix. The trace ends before area selection.

On `a6ba32f`, two approximate lookups received only fixes older than eight minutes from fused and network. Both timed out. The owner approved precise access to investigate repeated lookups.

On `f8349bb`, the owner reported faster acquisition. With precise access, network supplied a new fix on both attempts. The lookups took 5,132 ms and 4,943 ms. All three subscriptions stopped on each attempt. [Device timings](DATA_SOURCES.md#nearby-area-requests)

## Outstanding checks and decisions

- [DA CONFERMARE] Explicit results for build, tests, lint and `:app:checkNearbySearch` for `f8349bb`.
- [DA CONFERMARE] Why neither provider responded in the fifth lookup and why earlier attempts ended without a usable fix.
- The owner is considering requiring precise access for “Vicino a me”. The app currently accepts either permission level. Android controls the permission dialog.

## Reproducing the device check

From the repository root, run the checks and install the debug build on the connected phone.

```sh
./gradlew --offline --console=plain :app:assembleDebug :app:test :app:lint :app:checkNearbySearch
./gradlew --offline :app:installDebug
```

Start the filtered Logcat stream before tapping “Vicino a me”. Choose precise access while using the app. If Android does not show the upgrade dialog, enable precise location in the app’s system permissions. Confirm `permission=precise` in the trace.

```sh
adb logcat -v raw -T 1 'PcLocation:D' '*:S'
```

Keep the app in the foreground with Benzina · Entrambi and 10 km. Run two searches in quick succession, then change to 50 km and search again. Each tap should start a new lookup. Check for `updates requested`, any `rejected=before_request`, provider selection or timeout, and `updates stopped` for each subscription. Note separately any wait during “Ricerca in corso…”. Also check that approximate access skips GPS and that denying access leaves municipality search available. Stop the stream with Ctrl+C. Share only the new blocks from `start` to `end`, without any other device logs.
