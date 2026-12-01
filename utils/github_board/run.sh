#!/usr/bin/env bash
# GitHub board tools.
#   ./run.sh new-item --name "..." --type feature --objectives O4,O9 [--folder <repo root>] ...
#       Create a mega-refactor item ticket with the next free item ID (REST: works on the laptop and the web).
#   ./run.sh sync --project <number> [--dry-run]
#       Set the board's Status column from the status labels (GraphQL: laptop only;
#       one time first: gh auth refresh -s project).
#   ./run.sh ci-wait <pr-number | commit-sha> [--timeout <seconds>]
#       Wait for the CI runs of a PR or a commit, print each run and its failed jobs (REST).
#       Exit 0 pass, 1 fail or cancel, 2 usage error, 3 timeout. Run it in the background.
set -euo pipefail
here="$(dirname "$0")"
cmd="${1:-}"; shift || true
case "$cmd" in
  new-item) exec python3 "$here/new_item.py" "$@" ;;
  ci-wait) exec python3 "$here/ci_wait.py" "$@" ;;
  sync) exec python3 "$here/sync_status.py" --owner JohnLavender474 "$@" ;;
  *) sed -n '2,10p' "$0"; exit 2 ;;
esac
