# Nearby search handoff

## Current implementation

- On `feature/android-bootstrap`, precise access still requires a new fix from GPS, fused or network within 30 seconds. The owner approved a separate approximate path. After a short explanation, the app can use a fused or network fix up to ten minutes old. If none is available, it listens for up to six seconds. [Location selection and checks](DATA_SOURCES.md#nearby-area-requests)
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
- [DA CONFERMARE] Build, tests, lint, `:app:checkNearbySearch` and device behaviour for the new approximate path, including the six-second trial deadline when no eligible position is available.

## Next device check

From the repository root, run the checks and install the debug build on the connected phone.

```sh
./gradlew --offline --console=plain :app:assembleDebug :app:test :app:lint :app:checkNearbySearch
./gradlew --offline :app:installDebug
```

Start the filtered Logcat stream before tapping “Vicino a me”. Use the app’s system permissions to switch precision if necessary.

```sh
adb logcat -v raw -T 1 'PcLocation:D' '*:S'
```

Keep the app in the foreground with Benzina · Entrambi and 10 km.

1. Choose approximate access. Check that the dialog allows returning to municipality search. Try again, choose “Continua” and repeat the search. Check that the dialog stays closed after acceptance, the trace shows `permission=approximate` and GPS is skipped. Check the displayed age when a fix is selected.
2. Check immediate reuse with `last selected` if available. If no eligible fix exists, check that listener activity ends within about six seconds and no fix older than ten minutes is accepted.
3. Choose precise access. Confirm `permission=precise`, a new lookup for each tap, no age notice and cancellation of all subscriptions. Denying all location access should leave municipality search available.

Note separately any wait during “Ricerca in corso…”. Stop the stream with Ctrl+C. Share only the new blocks from `start` to `end`, without any other device logs.
