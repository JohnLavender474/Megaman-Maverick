#!/bin/sh
# Rebuild everything of structures_v3_1 (v3 + the redrawn generator meter) (writes only into this folder).  sh rebuild.sh [tag]
cd "$(dirname "$0")" && python3 -W ignore mud.py && python3 -W ignore build.py $1 && python3 -W ignore rooms.py $1 && python3 -W ignore sheets.py $1 && python3 -W ignore gifs.py && python3 -W ignore passes.py && python3 -W ignore meter_compare.py && python3 -W ignore validate_tsx.py && python3 -W ignore check.py | tail -3
