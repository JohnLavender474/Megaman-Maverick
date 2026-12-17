# Gator junk pieces

Single frames for `FallingPiece.throwDebris`, 1 art px = 1 NES px (drawn at 2 game px). Rebuild: `python3 build.py`.

| Frame | Piece | Size |
|---|---|---|
| `debris1` | back plate with its spike, torn lower edge | 15x13 |
| `debris2` | snout tip with nostril and fangs, red mouth lining at the break | 14x11 |
| `debris3` | snore stack, drawn at 45 degrees, torn pipe end | 14x14 |
| `debris4` | angry lens in its steel ring (the hub of `spin`) | 10x10 |

- **Atlas: `Enemies1`.** Copy to `assets/sprites/frames/Enemies1/Gator/`, repack, and call
  `FallingPiece.load(services, DEBRIS, TextureAsset.ENEMIES_1)`: the default is `ENEMIES_2`.
- Palette: the Gator's 9 colors, no new one. Up to 6 colors in an 8x8 cell (exception E1 of round 5).
- The pieces do not spin: `DEBRIS` has `spin = null`.
- `death_real_time.gif`: the values of `DEBRIS`, with its blink. `death_slow_no_blink.gif`: about 1/3 speed, no blink.
  The throws are picked so that no two pieces share a path. In the game two pieces can get the same speeds.
- The GIFs show one explosion (as `Junkroid`). The Gator has no explosion now: it uses the default `disintegrate`.
