import java.security.MessageDigest
import java.util.HexFormat

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ksp)
}

ksp {
    arg("room.schemaLocation", layout.projectDirectory.dir("schemas").asFile.path)
}

val versionMajor = 1
val versionMinor = 0
val versionPatch = 1
require(versionMajor >= 0 && versionMinor in 0..999 && versionPatch in 0..999)
val releaseCode = versionMajor * 1_000_000L + versionMinor * 1_000L + versionPatch
require(releaseCode in 1L..Int.MAX_VALUE.toLong())

android {
    namespace = "com.dado.prezzicarburante"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.dado.prezzicarburante"
        versionName = "$versionMajor.$versionMinor.$versionPatch"
        versionCode = releaseCode.toInt()
        minSdk = 35
        targetSdk = 37
    }

    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        getByName("release") {
            optimization {
                enable = true
            }
        }
    }

    sourceSets.getByName("androidTest").assets.directories.add("schemas")

    // The municipal boundary index addresses individually compressed blocks.
    androidResources {
        noCompress.add("mcb")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    constraints {
        // Lifecycle 2.9.4 ships two lint checks that AGP 9.5.3 skips.
        add("implementation", "androidx.lifecycle:lifecycle-runtime:2.11.1")

        // CVE-2026-102554: Room's processor requests an affected Guava. Use the fixed JRE build on KSP only.
        // TODO: Remove this constraint when Room requests Guava 33.7.2-jre or later.
        add("ksp", "com.google.guava:guava:33.7.2-jre")
    }
    implementation(libs.room.runtime)
    ksp(libs.room.compiler)
    implementation(libs.datastore.preferences)
    implementation(platform(libs.compose.bom))
    implementation(libs.activity.compose)
    implementation(libs.serialization.json)
    implementation(libs.ktor.client.android)
    implementation(libs.compose.material3)
    implementation(libs.maplibre.opengl)
    // MapLibre requests OkHttp 4.12.0 at runtime. Use the patched Android client on both variants.
    implementation(libs.okhttp)
}

// The standalone checks have their own JavaExec entry points.
tasks.withType<Test>().configureEach {
    include("**/*.class")
    exclude("**/OspzSampleCheckKt*.class")
    exclude("**/NearbyAreaCheckKt*.class")
    exclude("**/NearbyStationFilterCheckKt*.class")
    exclude("**/NearbySearchCheck*.class")
    exclude("**/MunicipalityCatalogueCheckKt*.class")
    exclude("**/MunicipalityBoundaryReaderCheck*.class")
    exclude("**/MunicipalityFilterCheck*.class")
    exclude("**/MapResourcePolicyCheckKt*.class")
    exclude("**/MapHttpClientCheck*.class")
    exclude("**/MapPrivacyCheck*.class")
    exclude("**/MapSessionCheck*.class")
    exclude("**/MapSearchResultsCheck*.class")
}

tasks.register<JavaExec>("checkMapSearchResults") {
    group = "verification"
    description = "Check map results against the active list using offline station fixtures."
    dependsOn("compileDebugUnitTestKotlin")
    classpath = tasks.named<Test>("testDebugUnitTest").get().classpath
    mainClass.set("com.dado.prezzicarburante.feature.map.MapSearchResultsCheck")
    val samples = layout.projectDirectory.dir("src/test/fixtures/nearby/arese")
    inputs.dir(samples)
    args(samples.asFile.absolutePath)
}

tasks.register<JavaExec>("checkMapSession") {
    group = "verification"
    description = "Check map session setup, isolation and cancellation using offline responses."
    dependsOn("compileDebugUnitTestKotlin")
    classpath = tasks.named<Test>("testDebugUnitTest").get().classpath
    mainClass.set("com.dado.prezzicarburante.data.map.MapSessionCheck")
    val styles = layout.projectDirectory.dir("src/main/assets/map")
    inputs.files(styles.file("liberty.json"), styles.file("dark.json"))
    args(styles.asFile.absolutePath)
}

tasks.register<JavaExec>("checkMapPrivacy") {
    group = "verification"
    description = "Check map storage and privacy setup offline using isolated fixtures and a simulated SDK."
    dependsOn("compileDebugUnitTestKotlin")
    classpath = tasks.named<Test>("testDebugUnitTest").get().classpath
    mainClass.set("com.dado.prezzicarburante.data.map.MapPrivacyCheck")
    args(temporaryDir.absolutePath)
}

tasks.register<JavaExec>("checkMapHttpClient") {
    group = "verification"
    description = "Exercise the map HTTP checks with in-memory requests and responses."
    dependsOn("compileDebugUnitTestKotlin")
    classpath = tasks.named<Test>("testDebugUnitTest").get().classpath
    mainClass.set("com.dado.prezzicarburante.data.map.MapHttpClientCheck")
}

tasks.register<JavaExec>("checkMapResourcePolicy") {
    group = "verification"
    description = "Check map resource rules and bundled notice formatting without network access."
    dependsOn("compileDebugUnitTestKotlin")
    classpath = tasks.named<Test>("testDebugUnitTest").get().classpath
    mainClass.set("com.dado.prezzicarburante.data.map.MapResourcePolicyCheckKt")
    val styles = layout.projectDirectory.dir("src/main/assets/map")
    inputs.files(styles.file("liberty.json"), styles.file("dark.json"))
    inputs.files(styles.file("NOTICE.txt"), styles.dir("licenses"))
    args(styles.asFile.absolutePath)
}

val checkMunicipalityBoundaries = tasks.register("checkMunicipalityBoundaries") {
    group = "verification"
    description = "Verify the reviewed offline ISTAT municipal boundary asset."
    val asset = layout.projectDirectory.file("src/main/assets/municipalities/boundaries.mcb").asFile
    inputs.file(asset)
    doLast {
        val digest = MessageDigest.getInstance("SHA-256")
        asset.inputStream().buffered().use { stream ->
            val buffer = ByteArray(32768)
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        val expected = "ebede1f3ba54fa99307cdd8a6b6a3e901491cf0199de1f44f1564a16e4614bf7"
        check(HexFormat.of().formatHex(digest.digest()) == expected) {
            "Unexpected municipal boundary asset. See docs/DATA_SOURCES.md."
        }
        logger.lifecycle("ISTAT municipal boundary asset checksum verified.")
    }
}

tasks.named("check") {
    dependsOn(checkMunicipalityBoundaries)
}

tasks.register<JavaExec>("checkMunicipalityBoundaryReader") {
    group = "verification"
    description = "Decode all MCB1 municipalities and check public station positions offline."
    dependsOn(checkMunicipalityBoundaries, "compileDebugUnitTestKotlin")
    classpath = tasks.named<Test>("testDebugUnitTest").get().classpath
    mainClass.set("com.dado.prezzicarburante.data.municipality.MunicipalityBoundaryReaderCheck")
    val assets = layout.projectDirectory.dir("src/main/assets/municipalities")
    inputs.dir(assets)
    args(assets.asFile.absolutePath)
}

tasks.register<JavaExec>("checkMunicipalityFilter") {
    group = "verification"
    description = "Check municipality membership, exclusions and boundary errors offline."
    dependsOn(checkMunicipalityBoundaries, "compileDebugUnitTestKotlin")
    classpath = tasks.named<Test>("testDebugUnitTest").get().classpath
    mainClass.set("com.dado.prezzicarburante.feature.search.MunicipalityFilterCheck")
    val assets = layout.projectDirectory.dir("src/main/assets/municipalities")
    val sample = layout.projectDirectory.file("src/test/fixtures/nearby/arese/MI.json")
    inputs.dir(assets)
    inputs.file(sample)
    args(assets.asFile.absolutePath, sample.asFile.absolutePath)
}

tasks.register<JavaExec>("checkMunicipalityCatalogue") {
    group = "verification"
    description = "Verify the bundled offline ISTAT to MIMIT municipality catalogue."
    dependsOn("compileDebugUnitTestKotlin")
    classpath = tasks.named<Test>("testDebugUnitTest").get().classpath
    mainClass.set("com.dado.prezzicarburante.data.municipality.MunicipalityCatalogueCheckKt")
    val catalogue = layout.projectDirectory.file("src/main/assets/municipalities/catalogue.json")
    inputs.file(catalogue)
    args(catalogue.asFile.absolutePath)
}

tasks.register<JavaExec>("checkNearbyAreas") {
    group = "verification"
    description = "Verify offline selection using the packaged Italian province boundaries."
    dependsOn("compileDebugUnitTestKotlin")
    classpath = tasks.named<Test>("testDebugUnitTest").get().classpath
    mainClass.set("com.dado.prezzicarburante.data.nearby.NearbyAreaCheckKt")
    val boundaries = layout.projectDirectory.file("src/main/assets/nearby/provinces.bin")
    inputs.file(boundaries)
    args(boundaries.asFile.absolutePath)
}

tasks.register<JavaExec>("checkNearbyStations") {
    group = "verification"
    description = "Check nearby station filtering against the recorded Arese petrol ID sets."
    dependsOn("compileDebugUnitTestKotlin")
    classpath = tasks.named<Test>("testDebugUnitTest").get().classpath
    mainClass.set("com.dado.prezzicarburante.feature.search.NearbyStationFilterCheckKt")
    val samples = layout.projectDirectory.dir("src/test/fixtures/nearby/arese")
    inputs.dir(samples)
    args(samples.asFile.absolutePath)
}

tasks.register<JavaExec>("checkNearbySearch") {
    group = "verification"
    description = "Replay province and Sardinia requests through the nearby search using an offline transport."
    dependsOn("compileDebugUnitTestKotlin")
    classpath = tasks.named<Test>("testDebugUnitTest").get().classpath
    mainClass.set("com.dado.prezzicarburante.feature.search.NearbySearchCheck")
    val boundaries = layout.projectDirectory.file("src/main/assets/nearby/provinces.bin")
    val samples = layout.projectDirectory.dir("src/test/fixtures/nearby/arese")
    inputs.file(boundaries)
    inputs.dir(samples)
    args(boundaries.asFile.absolutePath, samples.asFile.absolutePath)
}

tasks.register<JavaExec>("checkOspzSamples") {
    group = "verification"
    description = "Replay the captured municipality and station responses from local files."
    dependsOn("compileDebugUnitTestKotlin")
    classpath = tasks.named<Test>("testDebugUnitTest").get().classpath
    mainClass.set("com.dado.prezzicarburante.data.mimit.OspzSampleCheckKt")
    val area = providers.gradleProperty("ospzAreaSample")
    val station = providers.gradleProperty("ospzStationSample")
    if (area.isPresent && station.isPresent) {
        args(rootProject.file(area.get()), rootProject.file(station.get()))
    }
}

tasks.register<JavaExec>("checkOspzHttps") {
    group = "verification"
    description = "Send one live municipality search for Arese to the MIMIT portal."
    dependsOn("compileDebugUnitTestKotlin")
    classpath = tasks.named<Test>("testDebugUnitTest").get().classpath
    mainClass.set("com.dado.prezzicarburante.data.mimit.OspzSampleCheckKt")
    args("--live")
}
