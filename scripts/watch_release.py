#!/usr/bin/env python3
"""Rebuild release JARs after repository input files change."""

import os
import subprocess
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
IGNORED_DIRS = {".git", ".gradle", "build", "__pycache__", ".idea"}
QUIET_SECONDS = 1.25
POLL_SECONDS = 0.5


def snapshot():
    result = {}
    for current, dirs, files in os.walk(str(ROOT)):
        dirs[:] = sorted(d for d in dirs if d not in IGNORED_DIRS)
        for name in files:
            path = Path(current, name)
            try:
                stat = path.stat()
            except OSError:
                continue
            relative = str(path.relative_to(ROOT))
            result[relative] = (stat.st_mtime_ns, stat.st_size)
    return result


def run_build():
    wrapper = ROOT / "gradlew"
    command = [str(wrapper), "assembleRelease", "--no-daemon"]
    if os.name == "nt":
        command = ["cmd", "/c", str(ROOT / "gradlew.bat"), "assembleRelease", "--no-daemon"]
    print("\n[release-watch] Building release JARs...", flush=True)
    completed = subprocess.call(command, cwd=str(ROOT))
    if completed == 0:
        print("[release-watch] Release build completed.", flush=True)
    else:
        print("[release-watch] Build failed with exit code {}.".format(completed), flush=True)


def main():
    print("[release-watch] Watching {} (Ctrl+C to stop).".format(ROOT), flush=True)
    current = snapshot()
    run_build()
    deadline = None
    try:
        while True:
            time.sleep(POLL_SECONDS)
            updated = snapshot()
            if updated != current:
                current = updated
                deadline = time.monotonic() + QUIET_SECONDS
            if deadline is not None and time.monotonic() >= deadline:
                run_build()
                updated = snapshot()
                if updated != current:
                    current = updated
                    deadline = time.monotonic() + QUIET_SECONDS
                else:
                    current = updated
                    deadline = None
    except KeyboardInterrupt:
        print("\n[release-watch] Stopped.", flush=True)
        return 0


if __name__ == "__main__":
    sys.exit(main())
