#!/bin/sh
# Rebuild everything of art/structures (the kit, sheets, renders, proofs, grids, check). No repo file is written.
cd "$(dirname "$0")" || exit 1
python3 build.py && python3 renders.py && python3 check.py > ../check_output.txt 2>&1
tail -1 ../check_output.txt
