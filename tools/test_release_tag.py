"""Run the workflow's tag check offline with Bash, jq and a strict GitHub API stub."""

import json
from pathlib import Path
import subprocess
import textwrap
import unittest


WORKFLOW = Path(__file__).resolve().parents[1] / ".github/workflows/release.yml"
TAG = "v1.2.3"
REF = f"refs/tags/{TAG}"
COMMIT = "a" * 64
OID = "b" * 64

# Only the two Git database routes are valid. Never fall through to a real CLI.
STUB = r"""
gh() {
  case "$*" in
    "api repos/example/project/git/ref/tags/v1.2.3") echo "$REF_RESPONSE" ;;
    "api repos/example/project/git/tags/$OID") echo "$TAG_RESPONSE" ;;
    *) return 22 ;;
  esac
}
"""


class ReleaseTagTest(unittest.TestCase):
    def check_tag(self, target, *, ref=REF, annotation=None, accepted=False, **overrides):
        step = WORKFLOW.read_text(encoding="utf-8").split("        id: verify_tag\n", 1)[1]
        script = step.split("        run: |\n", 1)[1].split("\n      - ", 1)[0]
        self.assertIn("GITHUB_SHA", script)
        env = {
            "PATH": "/usr/bin:/bin",
            "GITHUB_REPOSITORY": "example/project",
            "GITHUB_REF": REF,
            "GITHUB_REF_NAME": TAG,
            "GITHUB_SHA": COMMIT,
            "ARTIFACT_ID": "123",
            "REF_RESPONSE": json.dumps({"ref": ref, "object": target}),
            "TAG_RESPONSE": json.dumps(annotation),
            "OID": OID,
            **overrides,
        }
        result = subprocess.run(
            ["bash", "--noprofile", "--norc", "-eo", "pipefail", "-c",
             STUB + textwrap.dedent(script)],
            env=env, capture_output=True, text=True, timeout=5,
        )
        self.assertEqual(result.returncode == 0, accepted, result.stderr)

    def test_lightweight(self):
        self.check_tag({"type": "commit", "sha": COMMIT}, accepted=True)

    def test_annotated(self):
        for size in (40, 64):
            oid = OID[:size]
            target = {"type": "tag", "sha": oid}
            commit = {"type": "commit", "sha": COMMIT[:size]}
            annotation = {"tag": TAG, "sha": oid, "object": commit}
            self.check_tag(target, annotation=annotation, accepted=True,
                           OID=oid, GITHUB_SHA=COMMIT[:size])

    def test_reject_wrong_tag_or_commit(self):
        target = {"type": "tag", "sha": OID}
        commit = {"type": "commit", "sha": COMMIT}
        annotation = {"tag": TAG, "sha": OID, "object": commit}
        for change in ({"tag": "v1.2.4"}, {"sha": COMMIT}, {"object": target},
                       {"object": {"type": "commit", "sha": OID}}):
            self.check_tag(target, annotation=annotation | change)
        self.check_tag(commit, ref="refs/heads/main")
        self.check_tag(commit, GITHUB_SHA=OID)
        self.check_tag(commit, ARTIFACT_ID="123,456")

    def test_reject_invalid_objects_and_failed_lookup(self):
        self.check_tag({"type": "tree", "sha": COMMIT})
        self.check_tag({"type": "tag", "sha": "invalid"})
        self.check_tag({"type": "tag", "sha": "c" * 64})
        self.check_tag(None)


if __name__ == "__main__":
    unittest.main()
