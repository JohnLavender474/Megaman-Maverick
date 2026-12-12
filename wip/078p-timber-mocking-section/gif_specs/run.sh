#!/usr/bin/env bash
# Render the spec-plugin scenarios with the committed util: ./run.sh [scenario names...] (default: all)
# Output: $T/gifs2/<name>.gif + .sources.md, and sampled frames in $T/gifs2/frames/.
set -euo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
UTIL=/home/claude/megaman-maverick/.worktrees/mega-refactor-078p-timber-mocking-section/utils/gameplay_gif
OUT="$HERE/../gifs2"
names=("$@")
[ ${#names[@]} -eq 0 ] && names=(bayou_intro gator mother bytes_return)
for n in "${names[@]}"; do
  "$UTIL/.venv/bin/python" "$UTIL/gameplay_gif.py" "$HERE/scenarios/$n.py" "$OUT" --png-every "${PNG_EVERY:-0}"
  mkdir -p "$OUT/frames"
  for f in "$OUT/${n}"_0*.png; do [ -e "$f" ] && mv "$f" "$OUT/frames/"; done
done
