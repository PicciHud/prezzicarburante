# Nearby search handoff

## Completed

- On `feature/android-bootstrap`, revision `7566400` checks for an approximate fix younger than 30 seconds before requesting current locations from enabled Fused and Network providers in parallel. If neither supplies a fresh fix, the app accepts a fix up to 120 seconds old and displays its age. [Location selection and checks](DATA_SOURCES.md#nearby-area-requests)
- The owner reported successful build, tests and lint. On LineageOS 24 with microG, the owner reported that “Vicino a me” was very slow to obtain a location while a navigation app appeared instant.

## Outstanding checks and decisions

- [DA CONFERMARE] The separate result of the extended `:app:checkNearbySearch` task for `7566400`.
- [DA CONFERMARE] Time spent acquiring a position versus searching the selected areas, availability of a recent fix and provider response times. The comparison with the navigation app alone does not establish a cause.
- [DA CONFERMARE] Whether the timing observations justify a change to the location strategy. The owner has approved only the current thresholds and approximate foreground permission.

## Next device check

With permission already granted and location enabled, use Benzina · Entrambi and 10 km throughout. Try the first search after launching the app, repeat within 30 seconds, then try immediately after the navigation app displays a position.

1. Time the interval from tapping “Vicino a me” to “Ricerca in corso…”. If an intermediate message disappears too quickly to measure, record that observation.
2. Separately time the interval from “Ricerca in corso…” to results or an error. Record the displayed fallback age or the exact error text if present.
3. Report the timings and messages without coordinates or addresses.

## Commands

From the repository root, run the separate offline check if its output is missing.

```sh
./gradlew --offline --console=plain :app:checkNearbySearch
```

The owner already reported a successful build, tests and lint. To reproduce the build and install it on a connected phone if needed, run

```sh
./gradlew --offline :app:assembleDebug :app:test :app:lint
./gradlew --offline :app:installDebug
```
