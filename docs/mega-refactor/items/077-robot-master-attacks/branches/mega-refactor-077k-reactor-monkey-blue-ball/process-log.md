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
- Round 2 (owner: the monkey's explosion in his body colors). Fresh Fable art agent: `B8F818` to `F8B8F8`,
  `58D854` to `D800CC` in `ReactorMonkey3` `blast` (all cells) and `blow_apart` (cracks, arcs, glow, blast, sparks);
  the hair and eye greens of `blow_apart` cells 0 to 3 stay; the white core stays. 5 head areas of `blow_apart`
  gain 1 color (old art already over the limit in 226 areas). Scripts in `temp/reactor-blue/round2/`.
- `ReactorMonkey3` repacked (`Basic`, `.txt` unchanged); region check: only `blast` and `blow_apart` changed, each
  equal to its frame.
- Owner folded in the `TubeBeamerV2` overshoot (a read-only scan found the cause: the growth step was not clamped
  to the contact, so one more whole tile was drawn inside the block for one frame). Fix in the growth step; new
  `TubeBeamerV2Test` cases (normal and hard). `core:test` passes; mutation check (no clamp): both new cases fail.
  Decisions in `docs/NOTES.md`.
