# prezzicarburante
An open-source Android app to find and compare fuel prices across Italy, using public data from the Italian Ministry of Enterprises and Made in Italy (MIMIT).

## Android bootstrap

Search for petrol, diesel, LPG and methane prices by Italian municipality or tap “Vicino a me” to search within 5–50 km. The app requests approximate location only for nearby searches. It filters distances on the device and sends the selected administrative areas and fuel filters to MIMIT. The screen follows the system light or dark theme.

The owner reported very slow location acquisition on LineageOS 24 after the latest nearby search update. [Device observations and verification steps](docs/NOTES.md)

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

The Android instrumentation check exercises the generated DAO against a disposable SQLite
database. It verifies replacement, a duplicate offer that rolls back the entire write,
reopening the database, and replacing results with an empty search. It also exercises the search ViewModel with a local test transport to check offline restoration, empty results and failed refreshes under matching and different filters. With a single
emulator connected, run:

```sh
./gradlew :app:installDebug :app:installDebugAndroidTest
adb shell am instrument -w -r com.dado.prezzicarburante.test/com.dado.prezzicarburante.data.cache.LastSearchCacheCheck
```

Look for `Last search cache check passed.` and result code `-1`.
