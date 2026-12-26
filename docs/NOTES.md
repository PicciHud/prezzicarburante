# Developer operations

## Current work and next steps

- **Published version.** [1.0.3](RELEASE-1.0.3.md) is the first public release. Preserve the existing tags and universal APK. The owner reported a successful Obtainium update.
- **Verification baseline.** For [M-003](../CHANGELOG.md#unreleased), the owner confirmed normal and isolated builds with the Gradle 9.9.4 wrapper, tests and manual checks. Debug and release lint each report zero errors and two warnings (Compose BOM and icon density). The updated build has yet to run in the [release workflow](../.github/workflows/release.yml).
- **[F-004](../ROADMAP.md#features).** The owner confirmed phase A builds, tests, Settings, Room and manual checks with zero lint errors and two warnings per variant. Phase B adds the shared offline catalogue and [Settings picker](SPEC.md#settings). The owner will verify both variants and run the debug device checks. Wait for results and approval before adding form preselection and the filter shortcut in phase C.
- **Approved behaviour.** Restore the last complete search on startup. Preselect the default in new forms and offer a shortcut in the filters without submitting a search. Setting, changing or removing the default in Settings resets current and saved searches. Selecting the same default or editing the municipality in the search form does not trigger a reset.
- **Distribution.** [D-028](../ROADMAP.md#documentation-and-distribution) proposes evaluating APKs per ABI. No distribution change is approved.

## Build configuration

Follow the [SDK setup](../README.md#run-locally). Run shell commands from the repository root.

- [Settings](../settings.gradle.kts) include only `:app`. The [application](../app/build.gradle.kts) uses namespace and base application ID `com.dado.prezzicarburante`, minimum API 35, compile and target API 37 and Java 17.
- Use the [Gradle 9.9.4 wrapper](../gradle/wrapper/gradle-wrapper.properties) with its distribution checksum, [daemon JDK 17](../gradle/gradle-daemon-jvm.properties) and [2 GiB heap](../gradle.properties). If discovery fails, verify that the local JDK includes `bin/javac`.
- Keep AGP 9.5.3 and Compose BOM 2026.09.00. Defer BOM and compile SDK upgrades. Check the [version catalog](../gradle/libs.versions.toml) and [verification metadata](../gradle/verification-metadata.xml) together. Investigate checksum mismatches against trusted upstream artifacts before changing pins.
- Preserve the Lifecycle runtime constraint for lint compatibility. The KSP-only Guava constraint addresses CVE-2026-102554 and CVE-2026-118042. Reassess when Room requests 33.8.0-jre or later. Review map OkHttp separately from Ktor.
- Build the optimized unsigned APK with `./gradlew --dependency-verification strict :app:assembleRelease`. R8 optimization applies only to release. Check `app/build/outputs/apk/release/app-release-unsigned.apk`. Use a separate test environment for differently signed builds to preserve installed data.

## Application IDs and versioning

These values describe the first published version. Keep the namespace and Kotlin packages at `com.dado.prezzicarburante` for both variants.

| Variant | Application ID | Version name | Version code |
| --- | --- | --- | --- |
| Release | `com.dado.prezzicarburante` | `1.0.3` | `1000003` |
| Debug | `com.dado.prezzicarburante.debug` | `1.0.3-debug` | `1000003` |

- Define major, minor and patch once. Derive `versionName` as `X.Y.Z` and calculate `versionCode = X * 1_000_000 + Y * 1_000 + Z` automatically. Keep minor and patch in 0–999. Check the result using wide integer arithmetic before converting to a positive Android integer. Each published release must exceed the previous code.
- For example, `1.0.3` yields `1000003`, `1.1.0` yields `1001000` and `2.0.0` yields `2000000`. Use the release name for tag `vX.Y.Z` and asset `PrezziCarburante-X.Y.Z.apk`. The first published pair is `v1.0.3` and `PrezziCarburante-1.0.3.apk`.
- Apply `applicationIdSuffix` of `.debug` and `versionNameSuffix` of `-debug` only to debug. The new debug installation will have independent data, permissions and map consent. An existing debug installation with the original ID will retain that ID and may block installation of a differently signed release.
- Update the [instrumentation target](../app/src/androidTest/AndroidManifest.xml) and [device helper](../tools/check_map_device.py) together. Resolve the debug app and test APK IDs separately from the unchanged runner class name. Check the process filter and storage target. Preserve Room schema paths.

## Verification

Run the following after application changes. The standalone map checks run on the debug unit test classpath. Both variants compile the shared test sources. Inspect lint reports under `app/build/reports/` and investigate new warnings. The standard test task excludes the standalone entry points. Only the municipal asset digest is explicitly attached to `:app:check` among these custom checks.

```sh
./gradlew \
  --dependency-verification strict --console=plain --warning-mode all \
  :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleRelease :app:test :app:lint \
  :app:checkMunicipalityCatalogue :app:checkMunicipalityBoundaries \
  :app:checkMunicipalityBoundaryReader :app:checkMunicipalityFilter \
  :app:checkNearbyAreas :app:checkNearbyStations :app:checkNearbySearch \
  :app:checkMapResourcePolicy :app:checkMapHttpClient :app:checkMapPrivacy \
  :app:checkMapSession :app:checkMapSearchResults &&
python3 -B tools/check_municipality_boundaries.py --apk app/build/outputs/apk/debug/app-debug.apk &&
python3 -B tools/check_map_assets.py --apk app/build/outputs/apk/debug/app-debug.apk &&
python3 -B tools/check_municipality_boundaries.py --apk app/build/outputs/apk/release/app-release-unsigned.apk &&
python3 -B tools/check_map_assets.py --apk app/build/outputs/apk/release/app-release-unsigned.apk
```

| Standalone group | Coverage |
| --- | --- |
| Municipality | Catalogue aliases and pairs, MCB1 checksum, full decoding, inclusion rules and errors |
| Nearby | Area selection, distance, offers, brands, simulated providers and offline response replay |
| Map | URL and payload policies, notice formatting, simulated SDK and storage, cancellation, active results, camera and hit testing |

Run the Python checks without Gradle or a device. The asset scripts also support the APK checks above.

```sh
python3 -B tools/test_map_device.py &&
python3 -B tools/test_municipality_boundaries.py &&
python3 -B tools/check_municipality_boundaries.py &&
python3 -B tools/check_map_assets.py
```

For offline MIMIT parser replay, set `AREA` and `STATION` to the external Arese area and station 15350 sample files. The raw pair is outside Git.

```sh
./gradlew --dependency-verification strict :app:checkOspzSamples "-PospzAreaSample=$AREA" "-PospzStationSample=$STATION"
```

Only for an intentional live request, run `./gradlew --dependency-verification strict :app:checkOspzHttps`. This sends one Arese search to MIMIT. Do not assert a fixed station count.

## Variant checks

After building both variants, set `BT` to the Android SDK Build Tools directory. Inspect the built APKs before installing them.

```sh
"${BT:?}/aapt2" dump badging app/build/outputs/apk/debug/app-debug.apk | grep -E '^(package:|application-label:)'
"$BT/aapt2" dump badging app/build/outputs/apk/release/app-release-unsigned.apk | grep -E '^(package:|application-label:)'
"$BT/aapt2" dump badging app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk | grep '^package:'
"$BT/aapt2" dump xmltree app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk --file AndroidManifest.xml | grep -E 'targetPackage|LastSearchCacheCheck'
```

Compare the two app IDs, version names and codes with the [approved targets](#application-ids-and-versioning). Expect **Prezzi Carburante Debug** for debug and **Prezzi Carburante** for release. The instrumentation target must match the debug app ID. The test APK ID is `com.dado.prezzicarburante.debug.test`. Compare the test APK ID and runner class with the device helper before running the suites.

With debug and a signed release installed together, check **Impostazioni → Informazioni → Versione app** in each. Change a preference and revoke map consent in debug. Verify that release retains its own settings and consent. Run the debug suites with both apps installed.

## Device checks

Run the offline suites on debug only. Update an existing debug installation with the same application ID and signing key to keep its data.

```sh
adb install -r -t app/build/outputs/apk/debug/app-debug.apk &&
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk &&
python3 -B tools/check_map_device.py suites
```

To repeat just the sequence, run `python3 -B tools/check_map_device.py suites` without reinstalling. The [helper](../tools/check_map_device.py) checks Settings first, then Room. Each requires all expected messages and a final success code. It stops on the first failure without retrying. The device filters instrumentation output before returning a fixed category. Share only the summary. Test the filters offline with `python3 -B tools/test_map_device.py`.

If Android cannot find the target app but the test APK is present, repeat only `adb install -r -t app/build/outputs/apk/debug/app-debug.apk` and rerun the suites. The helper distinguishes a missing target from missing runner information when Android supplies the corresponding [startup reason](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/services/core/java/com/android/server/am/ActivityManagerService.java#14474). A generic launch failure alone does not establish either cause. Keep app data intact.

Use the single `LastSearchCacheCheck` instrumentation entry point. The helper runs `-e suite settings` followed by `-e suite room`. Omitting the suite selects Room. Settings covers isolated storage and ViewModel behaviour. Room covers migrations from v1 and v2, rollback, restoration, empty results and failed refreshes.

Manually verify the [interface](SPEC.md) on the target device.

1. Update over saved data. Launch offline and verify the original time, offers, filters and absence of location prompts. Exercise a paired municipality, empty results, exclusion and failed refresh.
2. Check nearby denial, approximate and precise access, cancellation, partial coverage and explicit retry. Compare price ties, service filters, distance order and unpriced rows.
3. Switch LPG and general presets, try one-off filters and restart. Try the offline municipality picker. Dismiss it or reselect the saved value to preserve history. Set, change and remove the default with **Nessuno**, checking the reset after each change. Check both themes, large text, narrow screens and rotation.
4. Verify local details, explicit loading and retry, collapse, external directions and missing handlers.
5. Test rejection, session access, remembered consent and revocation. Check credits and offline notices. Use a public area suitable for disclosure. Test both entry paths, dense markers, scrolling, live resizing, gestures and recentring.
6. Interrupt connectivity, pan to unloaded tiles and reconnect without panning again. Check automatic recovery, manual reload and background restoration with an open detail. Verify no automatic detail request.
7. For an authorized privacy check on a clean debug installation, use `python3 -B tools/check_map_device.py before` before first map use and `python3 -B tools/check_map_device.py after` after use. These inspect storage and filter a log sample on-device. Share only fixed summaries. Stop on conflicts. An unavailable row check cannot establish an empty cache.

### Signed candidate checks

The owner should use a separate test environment when the installed app has a different signature. Set `APK` to the exact signed candidate and `BT` to the Android SDK Build Tools directory. Run from the repository root with one test device connected.

```sh
"${BT:?}/apksigner" verify --verbose --print-certs "${APK:?}" &&
"${BT:?}/zipalign" -c -P 16 4 "$APK" &&
python3 -B tools/check_map_assets.py --apk "$APK" &&
python3 -B tools/check_municipality_boundaries.py --apk "$APK"
```

Compare the signer certificate fingerprint locally with the expected fingerprint. Stop on a mismatch. After a match, install the same file with `adb install -r "${APK:?}"`. Repeat manual checks 1–6 above, including the following cases.

- Open **Dettagli** from a marker. Verify that only one sheet is visible. Repeat after returning from the background. Closing once must return directly to the map.
- Open short and long documents under **Attribuzioni della mappa → Licenze**. Check for flicker and confirm **Indice** restores the previous scroll position.

## Release gates

The commands above produce local builds only. The [release workflow](../.github/workflows/release.yml) uses the hosted Ubuntu 24.04 image, JDK 17 and Android Build Tools 37.0.0. Gradle release builds remain unsigned.

- Check the APK, tag and asset against the [approved versioning rules](#application-ids-and-versioning) before publication. Keep the release ID stable for Android and Obtainium updates.
- Verify that `./gradlew --dependency-verification strict :app:dependencies --configuration releaseRuntimeClasspath` resolves MapLibre OpenGL 13.8.1 and OkHttp Android 5.5.1. Compare resolved components with the map notices. Check both APK manifests for `ACCESS_NETWORK_STATE` and the absence of `ACCESS_WIFI_STATE`.
- Before any public distribution containing MapLibre, repeat the [native security review](DATA_SOURCES.md#native-security-review), verify provider terms, privacy, notices, network and storage behaviour, test the signed optimized build and obtain explicit owner approval.
- Keep the active `main` ruleset with no bypass. Require pull requests with zero required approvals, block force pushes and restrict deletion. Verify enforcement on GitHub separately.

### Release tag protection

Apply two independent active [tag rulesets](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-rulesets/about-rulesets#about-rule-layering) to `v*`.

- Keep the existing ruleset unchanged. Restrict updates and deletions and block force pushes with an empty bypass list.
- Keep `Release tag creation` with only **Restrict creations** enabled. Grant **Always allow** only to the repository administrator role in this ruleset. Verify that only the owner qualifies. Reassess access if repository ownership changes.

## Signing and publication requirements

The owner controls the production keystore and independent backups. Only the owner may provision the [signing secrets](SIGNING.md#github-actions-signing). The agent must never search for, read, copy or modify the keystore.

- Never store it in the repository, Git, shared folders, build artifacts, or debug APKs. Passwords must never appear in code or logs.
- The same key is required for every published version. Losing or replacing it prevents future updates.

### Approved workflow for 1.0.0 and later

Only the owner may push release tags. Trigger only on a push creating a new `vX.Y.Z` tag. Disable manual dispatch. Reject branch pushes, tag updates or deletions, pull requests and forks. Require `PicciHud/prezzicarburante` and check both `github.actor` and `github.triggering_actor` against `PicciHud`, including on job reruns. Validate the entire numeric tag, the reviewed commit on `main` and the [Gradle version](#application-ids-and-versioning). Allow only one active run per version and reject existing releases, including on retries. Never overwrite a release.

Use two fresh GitHub-hosted Linux VMs. Pin external actions to verified full commit SHAs with version comments. Grant minimum permissions. Stop on any failed check or rejected approval.

1. **Build.** Use `contents: read` without an environment or signing credentials. Check out the verified commit. Run strict dependency verification, tests, lint and the optimized release build. Upload only the unsigned APK as a [workflow artifact](https://docs.github.com/en/actions/how-tos/manage-workflow-runs/download-workflow-artifacts) with one-day retention. Signed-in readers of this public repository can download it.
2. **Sign and publish.** Require the [owner's approval](SIGNING.md#maintainer-approval) in `release`. Only this job receives `contents: write` and access to signing secrets. Accept only the unsigned APK from this run. Never check out project code or run Gradle or repository scripts here. Sign with `apksigner`, verify the signature, single expected certificate and alignment, then compute the signed APK SHA-256. Remove temporary key material before publication and on failure. Never log credentials or upload the keystore.
   Recheck the signed APK checksum immediately before uploading it as the only release asset. Use the tagged [changelog](../CHANGELOG.md) entry as data and include the actual signed APK checksum in the release notes. GitHub Release supplies the publication date. There is no intermediate signed artifact, second approval or mandatory manual retest of the workflow APK.

### Release tag verification

In the second job, read the [Git reference](https://docs.github.com/en/rest/git/refs#get-a-reference) for the exact tag. Accept a direct commit or resolve one [annotated tag object](https://docs.github.com/en/rest/git/tags#get-a-tag) with the expected name and object ID. Reject nested tags, other object types and commits differing from `GITHUB_SHA`. Read the changelog at that commit as data. Run `python3 -B tools/test_release_tag.py` locally with Bash and jq to exercise the workflow step offline. Never execute repository tests in the signing job.

### Release signer verification

Run `python3 -B tools/test_release_signer.py` to exercise the [certificate checks](SIGNING.md#github-actions-signing) offline with simulated tool output. The build VM runs both release regression suites. The signing VM runs only the inline verification step with the real Android tools and the trusted fingerprint.

### Release retries

The build checks that the tag points to the current tip of `main`. Review the commit and unsigned APK checksum in the build summary before approval. A retry of the second job uses the original artifact ID and checks the APK digest again. If the artifact has expired, rerun all jobs while the tag still matches `main`. Each new build attempt uploads a distinct artifact.

[GitHub CLI](https://cli.github.com/manual/gh_release_create) uploads the APK to a draft before publishing. An interrupted upload can leave a draft. The release job stops if a draft or published release already exists for the tag. Have the owner inspect any draft before considering recovery. Never overwrite or automatically delete it.

### Protected release environment

Configure one [protected environment](https://docs.github.com/en/actions/reference/workflows-and-actions/deployments-and-environments), `release`. Set `PicciHud` as the sole required reviewer. Allow self-review, disable administrator bypass and leave the wait timer off. Select only the tag pattern `v*.*.*` and allow no branches. This pattern requires additional strict version validation in the workflow. Use five environment secrets and no environment variables. Never expose signing credentials to pull requests or forks or use `pull_request_target` with untrusted code.
