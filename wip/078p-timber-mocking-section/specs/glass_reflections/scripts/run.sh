#!/usr/bin/env bash
# Render the glass reflection GIF: ./run.sh  -> ../glass_door.gif + .sources.md, frames in ../frames/
set -euo pipefail
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
UTIL=/home/claude/megaman-maverick/.worktrees/mega-refactor-078p-timber-mocking-section/utils/gameplay_gif
OUT="$HERE/.."
"$UTIL/.venv/bin/python" "$UTIL/gameplay_gif.py" "$HERE/scenarios/glass_door.py" "$OUT" --png-every "${PNG_EVERY:-0}"
mkdir -p "$OUT/frames"
for f in "$OUT"/glass_door_0*.png; do [ -e "$f" ] && mv "$f" "$OUT/frames/"; done
