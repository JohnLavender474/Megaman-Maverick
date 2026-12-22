#!/usr/bin/env bash
# Render a gameplay GIF (and its .sources.md) from a scenario.
#
# Usage:
#   ./run.sh scenarios/jump_step.py /tmp/gifs
#   ./run.sh scenarios/mocking_byte_room13.py /tmp/gifs --png-every 10
#
# The venv is created on first run and reused. Re-run after editing
# requirements.txt to pick up new packages.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
VENV_DIR="$SCRIPT_DIR/.venv"
REQ_FILE="$SCRIPT_DIR/requirements.txt"

if [ ! -d "$VENV_DIR" ]; then
    echo "[run.sh] Creating virtual environment at $VENV_DIR …"
    python3 -m venv "$VENV_DIR"
fi

# shellcheck disable=SC1091
source "$VENV_DIR/bin/activate"

pip install --quiet --upgrade pip
pip install --quiet -r "$REQ_FILE"

python3 "$SCRIPT_DIR/gameplay_gif.py" "$@"
