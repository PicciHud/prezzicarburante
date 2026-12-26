"""Exercise the tagged workflow's verification step without signing credentials."""

from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory
import textwrap
import unittest


WORKFLOW = Path(__file__).resolve().parents[1] / ".github/workflows/release.yml"
FINGERPRINT = "ab12" * 16
COLONS = ":".join(["AB", "12"] * 16)
COUNT = "Number of signers: 1"
CERT = f"V3.0 Signer: certificate SHA-256 digest: {FINGERPRINT}"
REPORT = f"{COUNT}\n{CERT}"
STUBS = r"""
function /sdk/build-tools/37.0.0/apksigner() {
  [[ "$*" == "verify --verbose --print-certs test.apk" ]] || return 2
  printf '%s\n' "$REPORT"
  return "$VERIFY"
}
function /sdk/build-tools/37.0.0/zipalign() {
  [[ "$*" == "-c -P 16 4 test.apk" ]] || return 2
  return "$ALIGN"
}
sha256sum() {
  [[ "$*" == "test.apk" && "$HASH" == 0 ]] || return 1
  echo "$FILE_HASH  test.apk"
}
"""


class ReleaseSignerTest(unittest.TestCase):
    def check(self, report=REPORT, error=None, **options):
        step = WORKFLOW.read_text(encoding="utf-8").split("        id: verify_apk\n", 1)[1]
        script = step.split("        run: |\n", 1)[1].split("\n      - ", 1)[0]
        env = {
            "PATH": "/usr/bin:/bin", "ANDROID_HOME": "/sdk", "ASSET": "test.apk",
            "REPORT": report, "EXPECTED": COLONS, "VERIFY": "0", "ALIGN": "0",
            "HASH": "0", "FILE_HASH": "7" * 64, "GITHUB_OUTPUT": "/dev/stdout",
            "GITHUB_STEP_SUMMARY": "/dev/stdout", **options,
        }
        with TemporaryDirectory() as workdir:
            result = subprocess.run(
                ["bash", "--noprofile", "--norc", "-eo", "pipefail", "-c",
                 STUBS + textwrap.dedent(script)], env=env, capture_output=True,
                text=True, timeout=5, cwd=workdir,
            )
        for value in (FINGERPRINT, COLONS, env["EXPECTED"], "private diagnostic"):
            if value:
                self.assertNotIn(value, result.stdout + result.stderr)
        if error:
            self.assertNotEqual(result.returncode, 0)
            self.assertIn("::error::" + error, result.stderr)
            self.assertEqual(result.stdout, "")
        else:
            self.assertEqual(result.returncode, 0, result.stderr)
            self.assertIn("checksum=" + env["FILE_HASH"], result.stdout)

    def test_build_tools_36_and_37(self):
        for signer in ("Signer #1", "V2 Signer:", "V3.0 Signer:"):
            for expected in (FINGERPRINT, COLONS, FINGERPRINT.upper()):
                with self.subTest(signer=signer, separated=":" in expected):
                    self.check("Verifies\n" + REPORT.replace("V3.0 Signer:", signer)
                               + "\nSigner #1 public key SHA-256 digest: " + "f" * 64,
                               EXPECTED=expected)

    def test_signer_count(self):
        for count in ("", "Number of signers: 2", COUNT + "\n" + COUNT):
            self.check(count + "\n" + CERT, "Expected exactly one")

    def test_missing_unknown_malformed_or_ambiguous_digest(self):
        for line in ("", CERT[:-1], CERT + "0", CERT.replace("V3.0 Signer:", "Signer #2"),
                     CERT + "\n" + CERT, CERT + "\n" + CERT.replace("ab", "cd"),
                     CERT.replace("SHA-256", "SHA-1"), CERT.replace("V3.0", "V3x0")):
            self.check(COUNT + "\n" + line, "Missing, ambiguous")

    def test_expected_fingerprint(self):
        for value in ("", "SHA256:" + COLONS, COLONS + " ", ":" + COLONS, FINGERPRINT[:-1]):
            self.check(error="Invalid expected", EXPECTED=value)
        self.check(error="Signing certificate fingerprint mismatch", EXPECTED="0" * 64)

    def test_command_failures(self):
        self.check(REPORT + "\nprivate diagnostic", "APK signature verification failed", VERIFY="1")
        self.check(error="Signed APK alignment", ALIGN="1")
        self.check(error="Signed APK checksum", HASH="1")


if __name__ == "__main__":
    unittest.main()
