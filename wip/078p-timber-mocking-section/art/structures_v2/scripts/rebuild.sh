#!/bin/sh
# Rebuild everything of structures_v2. Writes only into this folder (no bytecode anywhere).
cd "$(dirname "$0")" && export PYTHONDONTWRITEBYTECODE=1 && python3 build.py "$1" && python3 rooms.py "$1" && python3 check.py
