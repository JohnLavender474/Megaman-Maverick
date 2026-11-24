# Notes: mega-refactor-178b-ground-pathfinding

## Decisions

- 2026-11-24, owner (brief): D1 strategy on the component; D2 perception to `178d`, with `TODO`s in the code;
  D3 new `--bot path`; D4 ground search on the main thread always.

## Overlap with other branches

- 2026-11-24: `fix/auto-perf-freeze` changes `MegamanMaverickGame.kt` (auto performance only). No other active
  branch touches pathfinding, bots or `RefactorTest178.tmx`.
