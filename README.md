# prezzicarburante
An open-source Android app to find and compare fuel prices across Italy, using public data from the Italian Ministry of Enterprises and Made in Italy (MIMIT).

## Android bootstrap

The initial screen displays the app name using the system light or dark theme.
Build with JDK 17 and Android SDK Platform 37. The minimum device API is 35.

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
