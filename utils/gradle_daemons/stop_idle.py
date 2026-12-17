"""Stop the idle Gradle daemons of this machine, and only those.

`./gradlew --stop` stops every daemon, also the busy ones: a play test (`./run-game-*.sh` runs the game inside a
daemon) or a build of another session dies with "stop command received". An idle daemon runs no build, so stopping
it costs another session at most a cold start.

The list comes from `./gradlew --status` (the daemons of the wrapper's Gradle version). A daemon that turns busy
between the list and the signal is the one race left; the window is well under a second.
"""
import argparse
import os
import re
import signal
import subprocess
import sys
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[2]
IDLE_LINE = re.compile(r"^\s*(\d+)\s+IDLE\b")


def idle_pids(status_output):
    return [int(m.group(1)) for line in status_output.splitlines() if (m := IDLE_LINE.match(line))]


def is_gradle_daemon(pid):
    try:
        return b"GradleDaemon" in Path(f"/proc/{pid}/cmdline").read_bytes()
    except OSError:
        return False


def read_status():
    result = subprocess.run(
        ["./gradlew", "--status", "-q"], cwd=REPO_ROOT, capture_output=True, text=True, check=False
    )
    return result.stdout


def main(argv=None, status=read_status, is_daemon=is_gradle_daemon, kill=os.kill, out=print):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--dry-run", action="store_true", help="list the idle daemons, stop none")
    args = parser.parse_args(argv)

    stopped = 0
    for pid in idle_pids(status()):
        if not is_daemon(pid):
            continue
        if args.dry_run:
            out(f"idle daemon {pid}")
            continue
        try:
            kill(pid, signal.SIGTERM)
        except ProcessLookupError:
            continue
        out(f"stopped idle daemon {pid}")
        stopped += 1
    if not args.dry_run:
        out(f"{stopped} idle daemon(s) stopped; busy daemons left running")
    return 0


if __name__ == "__main__":
    sys.exit(main())
