# Process log: mega-refactor-077k-reactor-monkey-blue-ball

## Status

- State: active
- Ticket: #427
- Goal: the calm Reactor Monkey ball in Cherenkov blue (thrown ball, explosion, held ball), not green
- Done: recolor, atlases, region check
- Next: owner play test (PR)
- Blocked:

## Entries

## 2026-12-01

- Branch started from a player comment that the owner turned into an idea (ticket #427). Owner scope: only the
  balls the Reactor Monkey throws. Small branch: art only, no code change expected. Fable confirmed by the owner in
  the request.
- Fable art agent recolored the calm ball: `005800` to `0058F8`, `00A800` and `58D854` to `3CBCFC`, `B8F818` to
  `00FCFC`; the grey steel body, the black trefoil and the white glint stay. 15 frames: the ball 0 to 3, `explode`,
  and the held ball in `throw`, `tell_lob`, `tell_skip`, `tell_fake`, `skip_release` (and their `_damaged`
  versions). The monkey's body greens, its death blast and the red mad ball stay. Scripts and sheets in
  `temp/reactor-blue/` (main checkout).
- Repacked `Projectiles1` and `ReactorMonkey2` with TexturePacker (`Basic`); the `.txt` files did not change.
  `ReactorMonkey.tps` does not repack with `Basic` (known since `077i`, `ASSETS.md`), so the 2 changed frames were
  written into `ReactorMonkey.png` at their `xy` (same size, no layout change). Script check
  (`temp/reactor-blue/check_atlas.py`): every region keeps its name; only the 15 recolored regions changed, and each
  equals its frame.
