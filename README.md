# Prezzi Carburante
An open-source Android app to find and compare fuel prices across Italy, using public data from the Italian Ministry of Enterprises and Made in Italy (MIMIT).

## Current features

Search for petrol, diesel, LPG and methane prices by Italian municipality or tap “Vicino a me” to search within 5–50 km. Only an explicit nearby search requests foreground location. With precise access, the app waits for a new position. With approximate access, you can accept a position up to ten minutes old. The app shows its age. The phone calculates distances locally. MIMIT receives the requested areas and filters, which can reveal the area of interest. The app does not send the phone’s coordinates or search radius to MIMIT.

The list orders stations by lowest matching price. Nearby results can also be ordered by distance, including offline. The app restores the last complete municipality or nearby search offline. Saved results show the original search time. Nearby distances refer to that search. Opening the app does not request location or refresh prices.

Tap a station for details. If coordinates are available, “Indicazioni” opens the station in an external maps app. Only the station coordinates are included in the directions request. The in-app map is planned.

## Settings

Open “Impostazioni” in the bottom bar to choose the system, light or dark theme. New searches default to petrol, 10 km and both service modes unless you change those preferences. A manual selection takes priority for that field. Returning to “Lista” preserves the open search and scroll position. Changing preferences leaves saved results, filters and timestamps intact.

[Preferences DataStore 1.3.0](docs/DATA_SOURCES.md#preferences-datastore-review) (Apache-2.0) saves the four preferences in the app’s private no-backup directory. Room stores the last complete search. “Informazioni” shows the installed version or a development label, the GPL-3.0-or-later license and credits for MIMIT and ISTAT. External links open only when tapped.

See the [product specification](docs/SPEC.md) and [verified build and deferred work](docs/NOTES.md#current-handoff).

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

The [verified debug build](docs/NOTES.md#lifecycle-verification) used Gradle 9.8.1, Android Gradle plugin 9.5.3 and Compose BOM 2026.09.00. The APK includes Lifecycle 2.11.1 and SavedState 1.4.0. To repeat the checks from the repository root, use the following command. The 2 GiB heap override applies to this invocation.

```sh
./gradlew '-Dorg.gradle.jvmargs=-Xmx2g -XX:MaxMetaspaceSize=1g -XX:+HeapDumpOnOutOfMemoryError -Dfile.encoding=UTF-8' \
  --dependency-verification strict --console=plain --warning-mode all \
  :app:assembleDebug :app:assembleDebugAndroidTest :app:test :app:lint \
  :app:checkNearbyStations :app:checkNearbySearch
```

The standard debug unit test task reported `NO-SOURCE` in that build. The two nearby checks run separately. The [device checks](#device-checks) exercise Room and settings.

## Offline area selection check

Run `./gradlew :app:checkNearbyAreas` to check the packaged ISTAT boundaries using public reference points, including Arese and a disk crossing several Sardinian provinces. The check runs on the JVM and requires no location or device connection.

For the separate municipal boundary asset, run `./gradlew :app:checkMunicipalityBoundaries` to verify its SHA-256 and `python3 -B tools/check_municipality_boundaries.py` to reconstruct the layer offline. See [generation and APK checks](docs/DATA_SOURCES.md#packaged-municipal-boundaries). Run `./gradlew :app:checkMunicipalityBoundaryReader` to exercise the [Kotlin reader](docs/DATA_SOURCES.md#kotlin-municipal-boundary-reader) offline against all catalogue codes and public reference points. The search still uses MIMIT town assignments without polygon filtering.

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

## Device checks

The settings suite checks the repository and ViewModel using isolated test storage. The default Room suite uses disposable databases to check v1 and v2 migrations to v3, transaction rollback, empty results, failed refreshes and offline restoration. It also exercises search defaults and location cancellation with simulated inputs.

After building both debug APKs, connect one device or emulator and update in place to preserve the saved search.

```sh
adb install -r -t app/build/outputs/apk/debug/app-debug.apk &&
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
runner=com.dado.prezzicarburante.test/com.dado.prezzicarburante.data.cache.LastSearchCacheCheck
adb shell am instrument -w -r -e suite settings "$runner"
adb shell am instrument -w -r "$runner"
```

The first run should report `Settings repository check passed.` and `Settings ViewModel check passed.` The second should report `Last search cache check passed.` Both should return code `-1`.
