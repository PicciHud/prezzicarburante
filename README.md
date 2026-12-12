# prezzicarburante
An open-source Android app to find and compare fuel prices across Italy, using public data from the Italian Ministry of Enterprises and Made in Italy (MIMIT).

## Current features

Search for petrol, diesel, LPG and methane prices by Italian municipality or tap “Vicino a me” to search within 5–50 km. Only an explicit nearby search requests foreground location. With precise access, the app waits for a new position. With approximate access, you can accept a position up to ten minutes old. The app shows its age. The phone calculates distances locally. MIMIT receives the requested areas and filters, which can reveal the area of interest. The app does not send the phone’s coordinates or search radius to MIMIT.

The list orders stations by price. The app follows the system theme and saves the last complete search across both modes. A complete nearby search replaces the saved municipality search. This build restores municipality results offline and opens a blank form if the saved search is nearby.

## Approved next steps

1. Restore saved nearby results offline. Label restored results as saved, keep nearby distances as calculated at search time and never store the user’s coordinates or request a new location on launch.
2. Allow nearby results to be sorted by ascending price or distance.
3. Add settings for theme, preferred fuel, default radius and service mode, plus data sources, attribution, license and app version.

See the [product specification](docs/SPEC.md) and [handoff](docs/NOTES.md) for the scope and pending checks.

## Android build

Build with JDK 17 and Android SDK Platform 37. The minimum device API is 35.
Gradle selects a locally installed JDK 17 for its daemon. The installation must
include `bin/javac`. On Linux, Gradle can discover JDKs installed under
`~/.jdks/`. Set `ANDROID_HOME` to the Android SDK directory, or set `sdk.dir`
to its absolute path in the untracked `local.properties` at the project root.

The Gradle Wrapper pins the distribution and its SHA-256 checksum. The version
catalog pins the Android Gradle plugin, Kotlin and the Compose compiler plugin.
Activity Compose hosts the screen, and Material 3 supplies its theme and text.
The Compose BOM aligns the Compose library versions. Gradle, the Android Gradle
plugin, Kotlin and these AndroidX libraries use the Apache License 2.0.

Run the following checks from the repository root:

```sh
./gradlew --version
./gradlew assembleDebug test lint
```

## Offline area selection check

Run `./gradlew :app:checkNearbyAreas` to check the packaged ISTAT boundaries using public reference points, including Arese and a disk crossing several Sardinian provinces. The check runs on the JVM and requires no location or device connection.

Run `./gradlew --offline --console=plain :app:checkNearbySearch` to replay nearby searches and check location selection with simulated providers. Actual acquisition times require a phone.

## Offline ospzApi reader check

The reader uses JetBrains' kotlinx-serialization-json 1.13.0 (Apache-2.0) to
decode municipality searches and station details. To replay the two local
responses captured on 8 December 2026, pass their paths to the verification task:

```sh
./gradlew :app:checkOspzSamples -PospzAreaSample=/path/to/area -PospzStationSample=/path/to/station
```

The check uses the Arese search and station 15350 responses. The raw captures
are kept outside the public repository. This task reads local files only.

## Live municipality search check

Run `./gradlew :app:checkOspzHttps` to send one HTTPS search for Arese (MI)
from the development machine with the production Ktor Android transport and JSON
reader. The task prints the number of decoded stations. Results depend on the
current portal response. Regular builds and the offline sample check do not
perform this search.

## Room cache transaction check

The Android instrumentation check opens disposable SQLite databases from v1 and v2
and verifies the migration to v3 with absent, empty and populated searches. It also
checks nearby saving through the ViewModel with a simulated location and local responses, replacement, a duplicate offer that rolls back the entire write,
reopening the database, and replacing results with an empty search. It also exercises the search ViewModel with a local test transport to check offline restoration, empty results and failed refreshes under matching and different filters. With a single
emulator connected, run:

```sh
./gradlew :app:installDebug :app:installDebugAndroidTest &&
adb shell am instrument -w -r com.dado.prezzicarburante.test/com.dado.prezzicarburante.data.cache.LastSearchCacheCheck
```

Look for `Last search cache check passed.` and result code `-1`.
