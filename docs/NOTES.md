# Developer operations

## Current work and next steps

- **Verified.** [PR #27](https://github.com/PicciHud/prezzicarburante/pull/27) merged into `main` at `982cc7d`. The owner approved the [locally signed 1.0.0 candidate](RELEASE-1.0.0.md) after device checks. The first network interval included 52 unattributed outgoing bytes. Repeated notice openings and post-revocation checks showed no counter changes. Counts cannot identify destinations or payloads.
- **Decision.** Use the [three-VM workflow with two manual approvals](#future-signing-and-publication-requirements) starting with 1.0.0. No workflow is tracked and `v1.0.0` has not been created. The local APK approval cannot replace either GitHub approval.
- **[DA CONFERMARE]** Choose how to deliver the signed APK for testing before publication. [Workflow artifacts](https://docs.github.com/en/actions/how-tos/manage-workflow-runs/download-workflow-artifacts) in a public repository are accessible to signed-in readers. Confirm whether this is acceptable for both APKs or whether restricted delivery is required.
- **[DA CONFERMARE]** Confirm the manual run's tag selection, certificate fingerprint trust source, protected environment settings, owner-only tag creation policy and publication date. Existing tag rules allow creation. Blocking unauthorized jobs alone cannot prevent an unauthorized tag from being created.
- **Next step.** [PR #28](https://github.com/PicciHud/prezzicarburante/pull/28) merged the release workflow plan. Resolve the open decisions with the owner before implementing the workflow in a separate PR. Validate triggers, rejection paths, isolation and duplicate release prevention before tagging. The owner configures environments and secrets and runs the [approval procedure](SIGNING.md#maintainer-approvals).
- **Next version.** Review lint warnings and dependencies after publication under [M-002 and M-003](../ROADMAP.md#maintenance-and-security). Keep Activity Compose 1.13.0 and Ktor 3.6.2 for 1.0.0.

The owner can push this documentation branch with the following commands and open a pull request into `main`.

```sh
git status --short --branch
git push --set-upstream origin refactor/project-roadmap
```

Before the second approval, set `APK` to the signed workflow download and `BT` to the Android SDK Build Tools directory. Run `sha256sum "${APK:?}"` and the [signed candidate commands](#signed-candidate-checks). Follow the [release checklist](RELEASE-1.0.0.md) if the digest differs from the local candidate.

## Build configuration

Follow the [SDK setup](../README.md#run-locally). Run shell commands from the repository root.

- [Settings](../settings.gradle.kts) include only `:app`. The [application](../app/build.gradle.kts) uses namespace and base application ID `com.dado.prezzicarburante`, minimum API 35, compile and target API 37 and Java 17.
- Use the [Gradle 9.8.1 wrapper](../gradle/wrapper/gradle-wrapper.properties) with its distribution checksum, [daemon JDK 17](../gradle/gradle-daemon-jvm.properties) and [2 GiB heap](../gradle.properties). If discovery fails, verify that the local JDK includes `bin/javac`.
- Keep AGP 9.5.3 and Compose BOM 2026.09.00. Defer wrapper, BOM and compile SDK upgrades. Check the [version catalog](../gradle/libs.versions.toml) and [verification metadata](../gradle/verification-metadata.xml) together. Investigate checksum mismatches against trusted upstream artifacts before changing pins.
- Preserve the Lifecycle runtime constraint for lint compatibility. The KSP-only Guava constraint addresses CVE-2026-102554. Reassess when Room requests 33.7.2-jre or later. Review map OkHttp separately from Ktor.
- Build the optimized unsigned APK with `./gradlew --dependency-verification strict :app:assembleRelease`. R8 optimization applies only to release. Check `app/build/outputs/apk/release/app-release-unsigned.apk`. Use a separate test environment for differently signed builds to preserve installed data.

## Application IDs and versioning

The following values are the approved targets for the first release. Keep the namespace and Kotlin packages at `com.dado.prezzicarburante` for both variants.

| Variant | Application ID | Version name | Version code |
| --- | --- | --- | --- |
| Release | `com.dado.prezzicarburante` | `1.0.0` | `1000000` |
| Debug | `com.dado.prezzicarburante.debug` | `1.0.0-debug` | `1000000` |

- Define major, minor and patch once. Derive `versionName` as `X.Y.Z` and calculate `versionCode = X * 1_000_000 + Y * 1_000 + Z` automatically. Keep minor and patch in 0–999. Check the result using wide integer arithmetic before converting to a positive Android integer. Each published release must exceed the previous code.
- For example, `1.0.1` yields `1000001`, `1.1.0` yields `1001000` and `2.0.0` yields `2000000`. Use the release name for tag `vX.Y.Z` and asset `PrezziCarburante-X.Y.Z.apk`. The first pair is `v1.0.0` and `PrezziCarburante-1.0.0.apk`.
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
3. Switch LPG and general presets, try one-off filters and restart. Confirm search reset only for saved search changes. Check both themes, large text, narrow screens and rotation.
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

No GitHub Actions workflow or release signing configuration is tracked. The commands above produce local builds only.

- Check the APK, tag and asset against the [approved versioning rules](#application-ids-and-versioning) before publication. Keep the release ID stable for Android and Obtainium updates.
- Verify that `./gradlew --dependency-verification strict :app:dependencies --configuration releaseRuntimeClasspath` resolves MapLibre OpenGL 13.8.1 and OkHttp Android 5.5.1. Compare resolved components with the map notices. Check both APK manifests for `ACCESS_NETWORK_STATE` and the absence of `ACCESS_WIFI_STATE`.
- Before any public distribution containing MapLibre, repeat the [native security review](DATA_SOURCES.md#native-security-review), verify provider terms, privacy, notices, network and storage behaviour, test the signed optimized build and obtain explicit owner approval.
- Use active GitHub rulesets with empty bypass lists. Require pull requests for `main` with zero required approvals, block force pushes and restrict deletion. For `v*` tags, allow creation and restrict updates and deletion. Verify enforcement on GitHub separately.

## Future signing and publication requirements

The owner controls the production keystore and independent backups. Only the owner may provision the [signing secrets](SIGNING.md#future-github-actions-signing). The agent must never search for, read, copy or modify the keystore.

- Never store it in the repository, Git, shared folders, build artifacts, or debug APKs. Passwords must never appear in code or logs.
- The same key is required for every published version. Losing or replacing it prevents future updates.

### Approved workflow for 1.0.0 and later

Allow owner-initiated `workflow_dispatch` and owner pushes creating a release tag matching `vX.Y.Z`. A local tag alone starts nothing. Check the original repository, `github.actor` and `github.triggering_actor`, including reruns. Reject untrusted refs, ordinary branch pushes, tag changes, deletions, pull requests and forks. Verify the tag against the reviewed main commit and Gradle version. Both triggers must share one release per version.

Run each job on a fresh, separate GitHub-hosted Linux VM. A failed check or rejected approval must stop the release.

1. **Build.** Use read-only repository access without an environment or signing secrets. Check out the verified commit, run strict dependency verification, tests, lint and the optimized build. Pass only the unsigned APK to signing.
2. **Sign.** Pause for the owner's first manual approval in `release`. Accept only the unsigned artifact from this run. Never check out project code or run Gradle or repository scripts here. Restore the keystore temporarily, sign with `apksigner`, verify the single expected certificate and compute the signed APK SHA-256. Remove temporary key material even on failure. Make the signed file and digest available for owner verification.
3. **Publish.** Pause for the owner's second manual approval in `publish` after the [signed candidate checks](#signed-candidate-checks). Only this job receives `contents: write`. Give it no signing secrets. Verify the approved digest and certificate again. Publish the exact signed APK as the only uploaded release asset. Use the tagged [changelog](../CHANGELOG.md) entry and the actual APK checksum for the release notes.

Configure both environments with the owner as required reviewer and self-review permitted for this sole maintainer. Restrict deployment refs and check `github.ref` in the workflow. Review [environment protections](https://docs.github.com/en/actions/reference/workflows-and-actions/deployments-and-environments) before enabling signing.

- Never expose Secrets to workflows triggered by pull requests or forks. Never use `pull_request_target` with untrusted code.
- Apply minimum `permissions` at workflow and job level (`contents: read` by default).
- Pin third-party Actions to a verified full SHA, with a comment indicating the version.
- Never print credentials or keystore contents. Never upload the keystore as an artifact.
- Run once per version. Never duplicate or overwrite a release.
