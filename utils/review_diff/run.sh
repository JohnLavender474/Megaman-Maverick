#!/usr/bin/env bash
# Collects a diff for a code review (the `mega-code-review` skill).
#   `./run.sh [target]`
#       target: a pull request number or URL, a branch, a commit or a path; with none, the current branch against
#       `master` plus the uncommitted changes. Writes the diff, its changed lines and its unnamed Kotlin calls to
#       `temp/code-review/<target>/`, and prints a summary.
set -euo pipefail
exec python3 "$(dirname "$0")/review_diff.py" "$@"
