# Developer operations

## Current work and next steps

- **Published version.** [1.1.2](RELEASE-1.1.2.md) includes F-005. The public APK passed [independent verification](RELEASE-1.1.2.md#public-apk). The owner reported successful installation through Obtainium.
- **Current work.** The 1.1.3 candidate includes [audit items 01–10](AUDIT-BACKLOG.md). Run build, lint, variant, permission and debug device checks before merging. Before tagging the reviewed merge, complete the [release gates](#release-gates) and signed candidate checks. Hosted release order checks remain unverified.
- **MapLibre.** Apply the [standing M-013 decision](DATA_SOURCES.md#native-security-review) during each release review. Publication requires explicit owner approval.

## Build configuration

Follow the [SDK setup](../README.md#run-locally). Run shell commands from the repository root.

- [Settings](../settings.gradle.kts) include only `:app`. The [application](../app/build.gradle.kts) uses namespace and base application ID `com.dado.prezzicarburante`, minimum API 35, compile and target API 37 and Java 17.
- Use the [Gradle 9.9.4 wrapper](../gradle/wrapper/gradle-wrapper.properties) with its distribution checksum, [daemon JDK 17](../gradle/gradle-daemon-jvm.properties) and [2 GiB heap](../gradle.properties). If discovery fails, verify that the local JDK includes `bin/javac`.
- Keep AGP 9.5.3 and Compose BOM 2026.09.00. Defer BOM and compile SDK upgrades. Check the [version catalog](../gradle/libs.versions.toml) and [verification metadata](../gradle/verification-metadata.xml) together. Investigate checksum mismatches against trusted upstream artifacts before changing pins.
- Preserve the Lifecycle runtime constraint for lint compatibility. The KSP-only Guava constraint addresses CVE-2026-102554 and CVE-2026-118042. Reassess when Room requests 33.8.0-jre or later. Review map OkHttp separately from Ktor.
- Build the optimized unsigned APK with `./gradlew --dependency-verification strict :app:assembleRelease`. R8 optimization applies only to release. Check `app/build/outputs/apk/release/app-release-unsigned.apk`. Use a separate test environment for differently signed builds to preserve installed data.

## Application IDs and versioning

These values describe the 1.1.3 candidate. Keep the namespace and Kotlin packages at `com.dado.prezzicarburante` for both variants.

| Variant | Application ID | Version name | Version code |
| --- | --- | --- | --- |
| Release | `com.dado.prezzicarburante` | `1.1.3` | `1001003` |
| Debug | `com.dado.prezzicarburante.debug` | `1.1.3-debug` | `1001003` |

- Define major, minor and patch once. Derive `versionName` as `X.Y.Z` and calculate `versionCode = X * 1_000_000 + Y * 1_000 + Z` automatically. Keep minor and patch in 0–999. Check the result using wide integer arithmetic before converting to a positive Android integer. Each published release must exceed the previous code.
- For example, `1.0.3` yields `1000003`, `1.1.0` yields `1001000` and `2.0.0` yields `2000000`. Use the release name for tag `vX.Y.Z` and asset `PrezziCarburante-X.Y.Z.apk`. The published pair is `v1.1.2` and `PrezziCarburante-1.1.2.apk`.
- Apply `applicationIdSuffix` of `.debug` and `versionNameSuffix` of `-debug` only to debug. The new debug installation will have independent data, permissions and map consent. An existing debug installation with the original ID will retain that ID and may block installation of a differently signed release.
- Update the [instrumentation target](../app/src/androidTest/AndroidManifest.xml) and [device helper](../tools/check_map_device.py) together. Resolve the debug app and test APK IDs separately from the unchanged runner class name. Check the process filter and storage target. Preserve Room schema paths.

## Verification

Run the following sections in order from the repository root in one Bash terminal. Stop on any failure. A new terminal needs [Build Tools setup](#build-tools-setup) again. If the current APKs are already built, a missing tool alone does not require rebuilding them.

1. [Build, lint and offline tests](#build-lint-and-offline-tests)
2. [Release dependencies](#release-dependencies)
3. [Build Tools setup](#build-tools-setup)
4. [Variant checks](#variant-checks) and [APK permissions](#apk-permissions)
5. [Device checks](#device-checks) on debug
6. For distribution, complete the [release gates](#release-gates) and [signed candidate checks](#signed-candidate-checks).

### Build, lint and offline tests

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
| Nearby | Area selection, distance, offers, fill-up estimates, brands, simulated providers and offline response replay |
| Map | URL and payload policies, notice formatting, simulated SDK and storage, cancellation, active results, camera and hit testing |

Run the Python checks without Gradle or a device. The asset scripts also support the APK checks above.

```sh
python3 -B tools/test_map_device.py &&
python3 -B tools/test_municipality_boundaries.py &&
python3 -B tools/check_municipality_boundaries.py &&
python3 -B tools/check_map_assets.py
```

For a release, also exercise the workflow offline with Bash, jq and simulated inputs.

```bash
python3 -B tools/test_release_tag.py &&
python3 -B tools/test_release_signer.py
```

### Optional MIMIT checks

For offline MIMIT parser replay, set `AREA` and `STATION` to the external Arese area and station 15350 sample files. The raw pair is outside Git.

```sh
./gradlew --dependency-verification strict :app:checkOspzSamples "-PospzAreaSample=$AREA" "-PospzStationSample=$STATION"
```

Only for an intentional live request, run `./gradlew --dependency-verification strict :app:checkOspzHttps`. This sends one Arese search to MIMIT. Do not assert a fixed station count.

### Release dependencies

```bash
(
  set -eo pipefail
  ./gradlew --dependency-verification strict --console=plain \
    :app:dependencies --configuration releaseRuntimeClasspath |
    grep -E 'android-sdk-opengl|okhttp-android|FAILED'
)
```

Check the resolved versions after any arrows. Expect MapLibre OpenGL `13.8.1` and OkHttp Android `5.5.1`. Stop on any `FAILED` entry or unexpected version. Compare the components with the [map notices](DATA_SOURCES.md#map-notices).

### Build Tools setup

If Bash reports `/aapt2: No such file or directory`, `BT` is empty. Gradle can use `sdk.dir` even when `ANDROID_HOME` is unset. Run this entire block in Bash on Linux. It reads a plain absolute SDK path from the untracked `local.properties` without executing the file. It also checks environment variables, the default Linux SDK directory and PATH. It prefers Build Tools 37.0.0, then the newest installed stable version in the same SDK.

```bash
select_android_build_tools() {
  local sdk configured="" candidate executable
  if [[ -r local.properties ]]; then
    configured=$(sed -n 's/^[[:space:]]*sdk\.dir[[:space:]]*=[[:space:]]*//p' local.properties | tail -n 1)
    configured=${configured%$'\r'}
  fi
  if [[ -n ${BT:-} && -x "$BT/aapt2" ]]; then
    export BT
    return 0
  fi
  unset BT
  for sdk in "$configured" "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}" "$HOME/Android/Sdk"; do
    [[ "$sdk" == /* && -d "$sdk/build-tools" ]] || continue
    while IFS= read -r candidate; do
      if [[ -x "$candidate/aapt2" ]]; then
        export BT="$candidate"
        return 0
      fi
    done < <(
      printf '%s\n' "$sdk/build-tools/37.0.0"
      printf '%s\n' "$sdk"/build-tools/* | grep -E '/[0-9]+\.[0-9]+\.[0-9]+$' | sort -Vr
    )
  done
  if executable=$(type -P aapt2); then
    export BT="$(dirname "$executable")"
    return 0
  fi
  echo 'No executable aapt2 found. Check the SDK location and installed Build Tools.' >&2
  return 1
}
select_android_build_tools && "$BT/aapt2" version
```

If detection fails, check the installed Android SDK Build Tools in SDK Manager. Use the actual version directory containing `aapt2`, including for escaped paths in `local.properties`. Enter the absolute directory without quotes at the prompt. No shell profile changes are needed.

```bash
read -r -p 'Build Tools version directory: ' BT
export BT
"${BT:?Missing Build Tools directory}/aapt2" version
```

Continue only if the version command succeeds. Before signing, also check that the selected directory contains executable `apksigner` and `zipalign`.

## Variant checks

Inspect all three APKs in the same terminal before installing anything. If the APKs are missing, complete the [build](#build-lint-and-offline-tests) first.

```bash
(
  set -eo pipefail
  aapt="${BT:?Run Build Tools setup first}/aapt2"
  debug=app/build/outputs/apk/debug/app-debug.apk
  release=app/build/outputs/apk/release/app-release-unsigned.apk
  tests=app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
  "$aapt" dump badging "$debug" | grep -E '^(package:|application-label:)'
  "$aapt" dump badging "$release" | grep -E '^(package:|application-label:)'
  "$aapt" dump badging "$tests" | grep '^package:'
  "$aapt" dump xmltree "$tests" --file AndroidManifest.xml | grep -E 'targetPackage|LastSearchCacheCheck'
)
```

Compare the two app IDs, version names and codes with the [approved targets](#application-ids-and-versioning). Expect **Prezzi Carburante Debug** for debug and **Prezzi Carburante** for release. The instrumentation target must match the debug app ID. The test APK ID is `com.dado.prezzicarburante.debug.test`. Compare the test APK ID and runner class with the device helper before running the suites.

### APK permissions

Check both packaged manifests. Each APK must request `ACCESS_NETWORK_STATE` and omit `ACCESS_WIFI_STATE`. Expect one success line per APK.

```bash
(
  set -e
  for apk in app/build/outputs/apk/debug/app-debug.apk \
             app/build/outputs/apk/release/app-release-unsigned.apk; do
    permissions=$("${BT:?Run Build Tools setup first}/aapt2" dump permissions "$apk")
    if [[ "$permissions" != *android.permission.ACCESS_NETWORK_STATE* ||
          "$permissions" == *android.permission.ACCESS_WIFI_STATE* ]]; then
      echo "Unexpected network permissions in ${apk##*/}" >&2
      exit 1
    fi
    echo "${apk##*/} network permissions OK"
  done
)
```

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
3. Switch LPG and general presets, try one-off filters and restart. Try the offline municipality picker. Dismiss it or reselect the saved value to preserve history. Set, change and remove the default with **Nessuno**, checking the reset after each change. Restore a different saved municipality and a nearby search offline. In municipal filters, use **Usa predefinito** and verify that fuel and service remain unchanged until explicit edits. Check both themes, large text, narrow screens and rotation.
4. With a saved search, set **Litri per il pieno** to 45, change to 45.5 and remove it. Check the original results and time offline after restart. Compare self and served estimates, ties and methane exclusion. Simulate a different amount from List and Map, cancel or end the simulation and reopen the detail to confirm the saved setting is intact. Verify local details, explicit loading and retry, collapse, external directions and missing handlers.
5. Test rejection, session access, remembered consent and revocation. Check credits and offline notices. Use a public area suitable for disclosure. Test both entry paths, dense markers, scrolling, live resizing, gestures and recentring. Interrupt a short sheet return, dismiss with a longer drag and scroll the content separately.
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
- Confirm [release dependencies](#release-dependencies) and [APK permissions](#apk-permissions) for the candidate.
- Before any public distribution containing MapLibre, repeat the [native security review and apply the standing M-013 decision](DATA_SOURCES.md#native-security-review). Verify provider terms, privacy, notices, network and storage behaviour, test the signed optimized build and obtain explicit owner approval.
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

Before building and again before signing, fetch every page of GitHub releases. Derive codes from the canonical version tags using the [Gradle formula](#application-ids-and-versioning). Require the candidate to exceed every published code, including prereleases. Drafts block their own tag only. Stop if the published history is missing, malformed or unavailable. Queue the second jobs across versions so the final check and publication cannot overlap another publication from this workflow.

In the second job, read the [Git reference](https://docs.github.com/en/rest/git/refs#get-a-reference) for the exact tag. Accept a direct commit or resolve one [annotated tag object](https://docs.github.com/en/rest/git/tags#get-a-tag) with the expected name and object ID. Reject nested tags, other object types and commits differing from `GITHUB_SHA`. Read the changelog at that commit as data. Run the [offline tag test](#build-lint-and-offline-tests) locally with Bash and jq to exercise the workflow step offline. Never execute repository tests in the signing job.

### Release signer verification

Run the [offline signer test](#build-lint-and-offline-tests) to exercise the [certificate checks](SIGNING.md#github-actions-signing) offline with simulated tool output. The build VM runs both release regression suites. The signing VM runs only the inline verification step with the real Android tools and the trusted fingerprint.

### Release retries

The build checks that the tag points to the current tip of `main`. Review the commit and unsigned APK checksum in the build summary before approval. A retry of the second job uses the original artifact ID and checks the APK digest again. If the artifact has expired, rerun all jobs while the tag still matches `main`. Each new build attempt uploads a distinct artifact.

[GitHub CLI](https://cli.github.com/manual/gh_release_create) uploads the APK to a draft before publishing. An interrupted upload can leave a draft. The release job stops if a draft or published release already exists for the tag. Have the owner inspect any draft before considering recovery. Never overwrite or automatically delete it.

### Protected release environment

Configure one [protected environment](https://docs.github.com/en/actions/reference/workflows-and-actions/deployments-and-environments), `release`. Set `PicciHud` as the sole required reviewer. Allow self-review, disable administrator bypass and leave the wait timer off. Select only the tag pattern `v*.*.*` and allow no branches. This pattern requires additional strict version validation in the workflow. Use five environment secrets and no environment variables. Never expose signing credentials to pull requests or forks or use `pull_request_target` with untrusted code.
