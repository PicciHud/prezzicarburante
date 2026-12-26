"""Owner-run debug checks. Return only fixed summaries, never Android output."""

import argparse
import shlex
import subprocess

NAMESPACE = "com.dado.prezzicarburante"
DEBUG_ID = f"{NAMESPACE}.debug"
TEST_ID = f"{DEBUG_ID}.test"
RUNNER = f"{TEST_ID}/{NAMESPACE}.data.cache.LastSearchCacheCheck"

# Inspect only map artifacts. Do not copy databases, list unrelated files or follow links.
STORAGE = r"""
set -eu
[ -d files ] && [ -d cache ] && [ -d no_backup ] || exit 1
for root in files cache no_backup no_backup/maplibre; do
    [ ! -L "$root" ] || { echo conflict; exit; }
    if [ -e "$root" ]; then
        [ -d "$root" ] && [ -r "$root" ] && [ -x "$root" ] || exit 1
    fi
    for name in mbgl-offline.db mbgl-cache.db; do
        for suffix in '' -wal -shm -journal; do
            file="$root/$name$suffix"
            [ ! -L "$file" ] || { echo conflict; exit; }
            [ -e "$file" ] || continue
            if [ "$root/$name" != no_backup/maplibre/mbgl-offline.db ] || [ ! -f "$file" ]; then
                echo conflict
                exit
            fi
        done
    done
    for file in "$root"/action_journal*; do
        if [ -e "$file" ] || [ -L "$file" ]; then echo conflict; exit; fi
    done
done
dir=no_backup/maplibre
if [ ! -d "$dir" ]; then echo absent; exit; fi
db=$dir/mbgl-offline.db
for file in "$dir"/* "$dir"/.[!.]* "$dir"/..?*; do
    [ -e "$file" ] || [ -L "$file" ] || continue
    case "$file" in
        "$db"|"$db-wal"|"$db-shm"|"$db-journal") ;;
        *) echo conflict; exit ;;
    esac
done
if [ ! -f "$db" ]; then echo directory; exit; fi
# A changing database cannot be treated as immutable. Skip SQL while sidecars exist.
for suffix in -wal -shm -journal; do
    if [ -e "$db$suffix" ]; then echo sidecars; exit; fi
done
command -v sqlite3 >/dev/null || { echo private; exit; }
query='SELECT EXISTS(SELECT 1 FROM tiles) OR EXISTS(SELECT 1 FROM resources) OR EXISTS(SELECT 1 FROM regions);'
rows=$(sqlite3 -readonly "file:$db?immutable=1" "$query") || { echo private; exit; }
case "$rows" in
    0) echo empty ;;
    1) echo populated ;;
    *) echo private ;;
esac
"""

# Filter the current process on the phone. No raw log lines are sent to the host.
LOGS = rf"""
set -o pipefail || exit 1
pid=$(pidof {DEBUG_ID}) || exit 1
case "$pid" in ''|*[!0-9]*) exit 1 ;; esac
logcat -b main -d --pid="$pid" -v raw | (
    status=unknown
    while IFS= read -r line; do
        case "$line" in
            '--------- beginning of '*) continue ;;
            *tiles.openfreemap.org*|*/planet/*|*/natural_earth/*|*/sprites/ofm_*|*/fonts/Noto*|*mbgl-offline.db*|*action_journal*) status=match ;;
            *) if [ "$status" = unknown ]; then status=clear; fi ;;
        esac
    done
    echo "$status"
)
"""


def device(script, *, sandbox=False, timeout=20):
    prefix = f"run-as {DEBUG_ID} " if sandbox else ""
    command = prefix + "sh -c " + shlex.quote(script) + " 2>/dev/null"
    try:
        result = subprocess.run(
            ["adb", "shell", command], stdout=subprocess.PIPE,
            stderr=subprocess.DEVNULL, timeout=timeout, check=False,
        )
    except subprocess.TimeoutExpired:
        return "timeout"
    except OSError:
        return "adb_unavailable"
    if result.returncode:
        return "shell_failed"
    return result.stdout.strip().decode("ascii", errors="replace")


SUITE_ERRORS = {
    "timeout": "ADB timed out after 120 seconds",
    "adb_unavailable": "could not start ADB",
    "shell_failed": "ADB connection or device shell failed",
    "target_missing": "Android could not find the app under test",
    "runner_missing": "Android could not find the test runner",
    "launch": "instrumentation failed to start",
    "aborted": "instrumentation aborted",
    "crash": "instrumentation process crashed",
    "command": "instrumentation command failed",
    "test_timeout": "test coroutine timed out",
    "assertion": "test assertion failed",
    "exception": "test raised an exception or error",
    "result": "unsuccessful instrumentation result",
    "incomplete": "missing final instrumentation code",
    "marker": "missing test success message",
}


def suite_script(suite, expected):
    # Keep exception messages and stack traces on the device, even on a nonzero exit.
    script = f'out=$(am instrument -w -r -e suite {suite} {RUNNER} 2>&1)\n'
    script += r'''
status=$?
case "$out" in
    *"Unable to find instrumentation target package:"*) echo target_missing; exit 0 ;;
    *"Unable to find instrumentation info for:"*) echo runner_missing; exit 0 ;;
    *"Process crashed"*) echo crash; exit 0 ;;
    *"INSTRUMENTATION_FAILED"*) echo launch; exit 0 ;;
    *"INSTRUMENTATION_ABORTED"*) echo aborted; exit 0 ;;
esac
if [ "$status" -ne 0 ]; then echo command; exit 0; fi
case "$out" in
    *TimeoutCancellationException*) echo test_timeout; exit 0 ;;
    *AssertionError*|*"IllegalStateException: Check failed."*) echo assertion; exit 0 ;;
    *Exception:*|*Error:*) echo exception; exit 0 ;;
    *"INSTRUMENTATION_CODE: -1") ;;
    *"INSTRUMENTATION_CODE:"*) echo result; exit 0 ;;
    *) echo incomplete; exit 0 ;;
esac
'''
    for marker in expected:
        script += f'case "$out" in *"{marker}"*) ;; *) echo marker; exit 0 ;; esac\n'
    return script + "echo passed"


def suites():
    checks = {
        "settings": ["Settings repository check passed.", "Settings ViewModel check passed."],
        "room": ["Last search cache check passed."],
    }
    for suite, expected in checks.items():
        outcome = device(suite_script(suite, expected), timeout=120)
        if outcome != "passed":
            reason = SUITE_ERRORS.get(outcome, "unrecognized device response")
            print(f"{suite}: {reason}. Stop before continuing.")
            return 1
        print(f"{suite}: passed")
    return 0


def inspect(phase):
    storage = device(STORAGE, sandbox=True)
    logs = device(LOGS)
    summary = {
        "absent": "no map directory or database detected",
        "directory": "private directory only, no main database detected",
        "empty": "private database, empty tiles, resources and regions",
        "private": "private database, row check unavailable",
        "sidecars": "private database with sidecars, row check skipped",
        "conflict": "unexpected map file, link, path or journal",
        "populated": "private database contains cached data or offline regions",
    }
    print("Storage:", summary.get(storage, "unavailable"))
    print("Log sample:", {
        "clear": "no selected map markers found",
        "match": "possible map data found",
    }.get(logs, "unavailable"))
    expected = {"absent"} if phase == "before" else {"private", "sidecars", "empty"}
    if storage not in expected or logs == "match":
        print("Review required. Stop before continuing.")
        return 1
    return 0


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("phase", choices=("suites", "before", "after"))
    phase = parser.parse_args().phase
    raise SystemExit(suites() if phase == "suites" else inspect(phase))
