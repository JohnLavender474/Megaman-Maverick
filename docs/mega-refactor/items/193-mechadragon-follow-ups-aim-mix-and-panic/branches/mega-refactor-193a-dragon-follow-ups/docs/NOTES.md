# Notes: mega-refactor-193a-dragon-follow-ups

## Decisions

- 2026-12-01 (owner, before the brief; also in `ITEM.md`): merge directly into `master`; the panic attack is a
  charge with fire, fireballs "one at a time during this attack instead of a volley"; a strict NES pass by a Claude
  Fable 5.2 art agent (Fable confirmed for this item); the live `INFERNO_MAN` room, no test-map room.
- 2026-12-01 (owner, brief D1): the charge uses the high lane only (`ChargeTarget1`), as in `188b`.
- 2026-12-01 (owner, brief D2): the fire charge has its own strip `charge_fire` (wing beat, mouth open).

## Overlap with other branches

- `077k` (#427, 2026-12-01): recolors the Reactor Monkey frames in `Bosses1` and repacks it. This branch also repacks
  `Bosses1`. The branch that merges second merges `master` first and repacks `Bosses1` again from
  `frames/Bosses1/`; the region check script runs after it.

## Sources

- `188b` reverted code: commit `9d0b6d3e9` (PR #37 head, fetched as `origin/pr37`): `MechaDragon.kt`
  (`spitFireballs` aim mix, the charge tell, the high lane, panic), `mechadragon/MechaDragonDirector.kt`,
  `mechadragon/MechaDragonTuning.kt`.
- `188a` palette notes: `items/188-dragon-mini-boss-upgrade/branches/mega-refactor-188a-dragon-moves-art/docs/NOTES.md`
  ("Palette snap", "Palette rule not met").
- Scan scripts (main checkout): `temp/193-scan/compare_bosses1.py`, `temp/193-scan/palette.py`.
