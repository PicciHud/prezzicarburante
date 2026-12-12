# Nearby search handoff

## Completed

- On `feature/android-bootstrap`, revision `7566400` checks for an approximate fix younger than 30 seconds before requesting current locations from enabled Fused and Network providers in parallel. If neither supplies a fresh fix, the app accepts a fix up to 120 seconds old and displays its age. [Location selection and checks](DATA_SOURCES.md#nearby-area-requests)
- The owner reported successful build, tests and lint.

## Device observations

The owner tested on LineageOS 24 with microG and reported using position.xyz as the location provider. The first step appeared instantaneous, followed by an error after about 30 seconds. A repeat produced the same error. The exact messages during the wait and at failure are still needed to confirm which stage timed out, if any.

The navigation app appeared to locate the phone immediately. Returning to “Vicino a me” still gave inconsistent results. Searches felt very fast once a position was available. After closing and reopening the app, a previous position sometimes appeared to be reused. Testing indoors and just outside the window made little difference.

## Outstanding checks and decisions

- [DA CONFERMARE] The separate result of the extended `:app:checkNearbySearch` task for `7566400`.
- [DA CONFERMARE] Which stage failed, whether Android supplied a recent fix and which providers responded. The comparison with the navigation app alone does not establish a cause.
- [DA CONFERMARE] Whether the timing observations justify a change to the location strategy. The owner has approved only the current thresholds and approximate foreground permission.

## Next device check

For one failed attempt with Benzina · Entrambi and 10 km, report which message stayed visible during the wait (“Ricerca della posizione approssimativa…” or “Ricerca in corso…”) and the exact message that followed. Include any displayed fallback age. Omit coordinates and addresses.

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
