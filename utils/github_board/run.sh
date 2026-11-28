#!/usr/bin/env bash
# Set the project board's Status column from the status labels (needs GraphQL: run on the laptop).
# One time first: gh auth refresh -s project
# Usage: ./run.sh --project <number> [--dry-run]
set -euo pipefail
cd "$(dirname "$0")"
exec python3 sync_status.py --owner JohnLavender474 "$@"
