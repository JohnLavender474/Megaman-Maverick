#!/usr/bin/env bash
# GitHub board tools.
#   ./run.sh new-item --name "..." --type feature --objectives O4,O9 [--folder <repo root>] ...
#       Create a mega-refactor item ticket with the next free item ID (REST: works on the laptop and the web).
#   ./run.sh sync --project <number> [--dry-run]
#       Set the board's Status column from the status labels (GraphQL: laptop only;
#       one time first: gh auth refresh -s project).
set -euo pipefail
here="$(dirname "$0")"
cmd="${1:-}"; shift || true
case "$cmd" in
  new-item) exec python3 "$here/new_item.py" "$@" ;;
  sync) exec python3 "$here/sync_status.py" --owner JohnLavender474 "$@" ;;
  *) sed -n '2,8p' "$0"; exit 2 ;;
esac
