"""Exercise the device-side filters with synthetic instrumentation output, without ADB."""

from contextlib import redirect_stdout
from io import StringIO
import subprocess
import unittest
from unittest.mock import patch

import check_map_device as check


class SuiteTests(unittest.TestCase):
    def test_targets_debug_without_renaming_runner_class(self):
        debug_id = "com.dado.prezzicarburante.debug"
        runner = f"{debug_id}.test/com.dado.prezzicarburante.data.cache.LastSearchCacheCheck"
        self.assertIn(f" suite room {runner} ", check.suite_script("room", []))
        self.assertIn(f"pidof {debug_id})", check.LOGS)
        with patch.object(subprocess, "run", return_value=subprocess.CompletedProcess([], 0, b"")) as run:
            check.device(check.STORAGE, sandbox=True)
            self.assertTrue(run.call_args.args[0][2].startswith(f"run-as {debug_id} sh "))

    def classify(self, output, status=0):
        stub = 'am() { printf "%s\\n" "$REPLY_TEXT"; return "$REPLY_STATUS"; }\n'
        script = check.suite_script("room", ["Last search cache check passed."])
        result = subprocess.run(
            ["sh", "-c", stub + script], check=True, capture_output=True, text=True,
            env={"REPLY_TEXT": output, "REPLY_STATUS": str(status)},
        )
        self.assertEqual(result.stderr, "")
        return result.stdout.strip()

    def test_requires_both_markers_and_successful_command(self):
        message = "INSTRUMENTATION_RESULT: stream=Last search cache check passed.\n"
        code = "INSTRUMENTATION_CODE: -1"
        self.assertEqual(self.classify(message + code), "passed")
        self.assertEqual(self.classify(message + code, 1), "command")
        self.assertEqual(self.classify(message + code + "0"), "result")
        self.assertEqual(self.classify(message), "incomplete")
        self.assertEqual(self.classify(code), "marker")

    def test_distinguishes_target_from_runner_before_generic_failure(self):
        for detail, category in [("target package", "target_missing"), ("info for", "runner_missing")]:
            output = f"Unable to find instrumentation {detail}: withheld\nINSTRUMENTATION_FAILED: withheld"
            self.assertEqual(self.classify(output, 1), category)

    def test_device_returns_only_categories(self):
        for marker, category in [
            ("INSTRUMENTATION_FAILED", "launch"),
            ("INSTRUMENTATION_ABORTED", "aborted"),
            ("Process crashed", "crash"),
            ("TimeoutCancellationException:", "test_timeout"),
            ("IllegalStateException: Check failed.", "assertion"),
            ("AssertionError:", "assertion"),
            ("RuntimeException:", "exception"),
            ("INSTRUMENTATION_CODE: 0", "result"),
        ]:
            with self.subTest(category=category):
                self.assertEqual(self.classify(marker + " withheld"), category)

    def test_runner_stops_and_never_echoes_unknown_output(self):
        for responses in [["withheld"], ["passed", "withheld"], ["passed", "passed"]]:
            output = StringIO()
            with patch.object(check, "device", side_effect=responses) as device, redirect_stdout(output):
                self.assertEqual(check.suites(), int("withheld" in responses))
            self.assertEqual(device.call_count, len(responses))
            self.assertNotIn("withheld", output.getvalue())

    def test_transport_failures(self):
        for error, expected in [
            (OSError(), "adb_unavailable"),
            (subprocess.TimeoutExpired("adb", 120), "timeout"),
        ]:
            with patch.object(subprocess, "run", side_effect=error):
                self.assertEqual(check.device("unused"), expected)
        with patch.object(subprocess, "run", return_value=subprocess.CompletedProcess([], 1)):
            self.assertEqual(check.device("unused"), "shell_failed")


if __name__ == "__main__":
    unittest.main()
