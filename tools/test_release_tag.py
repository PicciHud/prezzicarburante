"""Exercise the tag and release order checks offline with Bash, jq and GitHub API stubs."""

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


class ReleaseOrderTest(unittest.TestCase):
    def check_order(self, tag, *pages, accepted=False, api_status=0):
        workflow = WORKFLOW.read_text(encoding="utf-8")
        build, release = workflow.split("\n  release:\n", 1)
        self.assertLess(build.index("- &release_order"), build.index("actions/checkout@"))
        self.assertLess(release.index("- *release_order"), release.index("actions/download-artifact@"))
        step = build.split("- &release_order\n", 1)[1]
        script = step.split("        run: |\n", 1)[1].split("\n      - ", 1)[0]
        stub = r"""
gh() {
  [[ "$*" == "api --paginate repos/example/project/releases?per_page=100" ]] || return 22
  printf '%s\n' "$PAGES"
  return "$API_STATUS"
}
"""
        env = {
            "PATH": "/usr/bin:/bin", "GITHUB_REPOSITORY": "example/project",
            "GITHUB_REF_NAME": tag, "API_STATUS": str(api_status),
            "PAGES": "\n".join(json.dumps(page) for page in pages),
        }
        result = subprocess.run(
            ["bash", "--noprofile", "--norc", "-eo", "pipefail", "-c",
             stub + textwrap.dedent(script)],
            env=env, capture_output=True, text=True, timeout=5,
        )
        self.assertEqual(result.returncode == 0, accepted, result.stderr)

    def test_numeric_order_across_pages(self):
        first = [{"tag_name": "v1.2.9", "draft": False}]
        second = [{"tag_name": "v1.10.0", "draft": False, "prerelease": True}]
        self.check_order("v1.2.10", first, accepted=True)
        self.check_order("v1.9.999", first, second)
        self.check_order("v1.10.0", second, first)
        self.check_order("v1.10.1", first, second, accepted=True)
        self.check_order("v2.0.0", second, first, accepted=True)

    def test_drafts_only_block_the_same_tag(self):
        page = [{"tag_name": "v1.0.0", "draft": False}, {"tag_name": "v2.0.0", "draft": True}]
        self.check_order("v2.0.0", page)
        self.check_order("v1.1.0", page, accepted=True)

    def test_invalid_or_unavailable_history(self):
        self.check_order(TAG)
        self.check_order(TAG, [])
        self.check_order(TAG, [{"tag_name": "v1.0.0", "draft": False}], api_status=22)
        for record in ({"tag_name": "v1.0.0"}, {"draft": False},
                       {"tag_name": "v1.01.0", "draft": False}):
            self.check_order(TAG, [record])

    def test_version_code_limits(self):
        page = [{"tag_name": "v0.0.1", "draft": False}]
        self.check_order("v2147.483.647", page, accepted=True)
        for tag in ("v2147.483.648", "v99999.0.0", "v1.1000.0", "v1.0.01", "v1.0.0\n"):
            self.check_order(tag, page)


if __name__ == "__main__":
    unittest.main()
