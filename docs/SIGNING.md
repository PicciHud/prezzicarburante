# Release signing (maintainer only)

The production key for `com.dado.prezzicarburante` already exists. Use the same key for every release. If the working copy is lost, restore the original PKCS12 file from a verified encrypted backup. Generating a replacement would break the update path for existing installations.

The maintainer signed the first local 1.0.0 candidate using the procedure below. The trusted SHA-256 fingerprint of the **signing certificate** is in the maintainer's password manager. An APK checksum identifies a particular file and cannot identify the signing key.

## Original setup (reference only)

The maintainer generated a dedicated key with `keytool -genkeypair` outside the checkout. These settings identify the original setup. Repeating them would create a different key.

| Setting | Value |
| --- | --- |
| Keystore type | PKCS12 |
| Key algorithm and size | RSA, 4096 bits |
| Certificate signature algorithm | SHA256withRSA |
| Certificate subject | `CN=Prezzi Carburante` |
| Validity | 20,000 days |

Keep independent encrypted backups and verify that each can be opened. Keep the password, alias and trusted fingerprint in the password manager. Only the maintainer handles the keystore. Keep it out of Git, shared folders, build artifacts and logs.

## Verify the key before signing

Run the commands in the same private terminal from the repository root. Set `KS` to the absolute path of the existing keystore, `KEY_ALIAS` to the saved alias and `BT` to the Android SDK Build Tools directory. Enter passwords only at the tools' prompts.

```sh
keytool -list -v -storetype PKCS12 -keystore "${KS:?}" -alias "${KEY_ALIAS:?}"
```

Check for a `PrivateKeyEntry` and compare the certificate SHA-256 fingerprint with the saved value. Ignore case and colon separators. **Stop on any mismatch.** Check the alias and the original backup before continuing. Never replace the trusted fingerprint with a value from an unverified file.

## Sign a local release candidate

Complete the [build and tests](NOTES.md#verification) and [variant checks](NOTES.md#variant-checks) first. Use the optimized unsigned release APK. Set `RELEASE_DIR` to an existing private output directory outside the checkout. This example uses the [candidate release name](NOTES.md#application-ids-and-versioning). Keep local candidates separate from the [published APK](RELEASE-1.0.3.md#github-actions-release).

```sh
UNSIGNED=app/build/outputs/apk/release/app-release-unsigned.apk
APK="${RELEASE_DIR:?}/PrezziCarburante-1.1.1.apk"

if [ -e "$APK" ] || [ -L "$APK" ]; then
    echo "Stop. Output path already exists." >&2
    false
else
    "${BT:?}/zipalign" -c -P 16 4 "$UNSIGNED" &&
    "$BT/apksigner" sign --ks "${KS:?}" --ks-type PKCS12 \
        --ks-key-alias "${KEY_ALIAS:?}" --v4-signing-enabled false \
        --out "$APK" "$UNSIGNED" &&
    "$BT/apksigner" verify --verbose --print-certs "$APK"
fi
```

Continue only after successful signing and verification. Check that there is exactly one signer and compare the `certificate SHA-256 digest` for that signer (the prefix varies by Build Tools version) with the saved fingerprint. Stop if the signer count or fingerprint differs. Keep the signed file unchanged. Run the [signed candidate checks](NOTES.md#signed-candidate-checks) on that exact APK and complete the [release gates](NOTES.md#release-gates) before publication.

## GitHub Actions signing

The [two-VM workflow](NOTES.md#signing-and-publication-requirements) is implemented in [release.yml](../.github/workflows/release.yml). Only the owner provisions these secrets in the protected `release` environment. Keep all five out of repository-wide secrets.

| Environment secret | Source |
| --- | --- |
| `KEYSTORE_BASE64` | Existing PKCS12 file encoded as a single Base64 line |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Verified private key alias |
| `KEY_PASSWORD` | Private key password, using the store password if shared |
| `SIGNING_CERT_SHA256` | Trusted certificate SHA-256 from the maintainer’s password manager |

Treat the Base64 value as private key material. Never print secrets in a terminal or workflow log. Publish the independently verified public fingerprint in the [README](../README.md#verify-the-download) separately from provisioning the secret. Never export the secret into documentation.

The second job must verify the signed APK with `apksigner verify --verbose --print-certs` and compare the single signer’s certificate SHA-256 with `SIGNING_CERT_SHA256`. Provide 64 hexadecimal digits or 32 colon-separated byte pairs in either case. Accept exactly one certificate digest with the Build Tools 36 prefix `Signer #1` or the Build Tools 37 prefix `V2 Signer:` or `V3.0 Signer:`. Reject missing, ambiguous, malformed or mismatched values. Verify alignment and calculate the file checksum before publication.

## Maintainer approval

Before approving, check the repository, original and rerun actors, new tag, reviewed commit, version and successful build checks. Use GitHub's [deployment review controls](https://docs.github.com/en/actions/how-tos/deploy/configure-and-manage-deployments/review-deployments) to approve `release` once for both signing and publication. Reject the deployment on any mismatch. Never paste passwords or signing material into workflow inputs or review comments. The same VM handles signing credentials and publication access. Publication follows successful automated checks without a manual test of the workflow APK.

After publication, [verify the public download](../README.md#verify-the-download) and record its SHA-256 separately from the unsigned artifact and any local candidate.
