#!/usr/bin/env bash
# Gradle daemon tools.
#   `./run.sh stop-idle [--dry-run]`
#       Stop the idle Gradle daemons only; busy ones (a play test, another session's build) keep running.
#       Use it in place of `./gradlew --stop`, which stops them all.
set -euo pipefail
here="$(dirname "$0")"
cmd="${1:-}"; shift || true
case "$cmd" in
  stop-idle) exec python3 "$here/stop_idle.py" "$@" ;;
  *) sed -n '2,5p' "$0"; exit 2 ;;
esac
