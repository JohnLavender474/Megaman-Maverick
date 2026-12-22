#!/bin/sh
# Rebuild everything: sheets, room renders (before / after, no TMX edit), before/after sheets, pass sheets, check.
# Usage: scripts/rebuild.sh [pass tag]
cd "$(dirname "$0")/.." || exit 1
TMX=/home/claude/megaman-maverick/.worktrees/mega-refactor-078p-timber-mocking-section/assets/tiled_maps/tmx/TimberWoman_16x14_v4.tmx
ROOMS="room13 room14 boss_room room1 room2 room3 room4 room5 room6 room7 room8 room9 room10 room11 room12"
(cd scripts && python3 build.py) || exit 1
mkdir -p before after
for r in $ROOMS; do
  python3 scripts/render_room_wood.py $TMX $r before/$r.png > /dev/null
  python3 scripts/render_room_wood.py $TMX $r after/$r.png --wood > /dev/null
done
# the plank block left of room6 lies outside every room rectangle (tiles 169..180, 10..19)
python3 scripts/render_room_wood.py $TMX 169,10,12,10 before/annex_room5_6.png > /dev/null
python3 scripts/render_room_wood.py $TMX 169,10,12,10 after/annex_room5_6.png --wood > /dev/null
python3 scripts/renders.py
[ -n "$1" ] && python3 scripts/passes.py "$1"
(cd scripts && python3 check.py > /dev/null; tail -1 ../check_output.txt)
