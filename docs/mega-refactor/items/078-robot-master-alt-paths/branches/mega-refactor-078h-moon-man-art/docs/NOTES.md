# Notes: mega-refactor-078h-moon-man-art

## Decisions

- 2026-11-25 (owner): the art goes to a Claude Fable 5.2 art agent (`art.md`); the owner named the model.
- Art decisions of the first pass (Fable agent, 2026-11-25; details and drafts in `temp/moon-man-redraw/NOTES.md` of
  the worktree, which is not committed): the rock is 100% new pixels in the slots 25-28, 33-36, 41-44, 49-52 with
  shared edge stones so that any rock tile joins any other; metal, tech, ladder and hazard tiles keep their shapes
  and get the 2 px grid and NES colors; the transparency mask is kept, except 11 half-cut blocks in tile 55; the
  background layers are drawn at NES resolution (1 art px = 2 game px) like the old `Space.png`.
- Palettes (NES 2C02, backdrop `000000`): P1 rock/metal `004058 7C7C7C BCBCBC`; P2 tech `0058F8 3CBCFC F8F8F8`;
  P3 warm surface/moon `7C7C7C BCBCBC F0D0B0`; P4 sky greys `7C7C7C BCBCBC F8F8F8`; PX hazard tile 13
  `F8B800 A81000 F8F8F8` (not in the live map).
- Proposed layers and parallax (`temp/moon-man-redraw/out/backgrounds/WIRING.md`): `Space` stars 0.02/0.02,
  `MoonNebula` 0.04/0.04, `MoonSky` 0.05/0, `MoonComets` 0.12/0.08, `MoonRidge` 0.25/0.
- 2026-11-29, play test round 1 (owner): the ridge stands on the bottom view edge (`initPos`); the gray stars get
  color; the shooting stars fly (`MoonComets` is a 16-frame animation: 7 frames of 0.06 s per comet, then 1.4 s and
  2.3 s of clear sky); the milky way is one dark violet `4428BC` with 12 white twinkles in 4 frames of 0.3 s (a
  lighter core and 36 twinkles were too busy). Scripts: `temp/078h-moon-art/make_art.py` in the main checkout.
- 2026-11-29, look pass (owner took each recommendation; script `temp/078h-moon-art/round3.py` in the main
  checkout). The scope now also holds shared entity sprites, so the new look shows in every level that uses them:
  - Beams: the decoration beams (tiles 0 and 10) are one step darker; the solid beams (5, 6, 16-20, 24, 32, 40, 48)
    are one step brighter (`004058 7C7C7C BCBCBC` -> `7C7C7C BCBCBC F8F8F8`).
  - Crate: `MoonCrate` (`GravityBlock`) and tiles 3, 4, 11, 12 are grey steel `7C7C7C` with amber `F8B800` traces and
    `004058` shade. Rocket: `RocketPlatform_v2` is `BCBCBC`/`F8F8F8` with red `F83800` and `A81000`.
  - One red: `BunbyTank`, `BunbyRedRocket` and `Eyee` use `F83800`; the stars that were salmon are pale yellow
    `F8D878`. The frozen and `lab` frames stay.
  - Gravity turn: the `GravitySwitcharoo` DEFAULT frames are new: a grey steel frame with 3 amber chevrons whose
    brightest one steps up in 3 frames, an amber ring aura, and a teal "off" frame. The `LAB` skin stays.
- 2026-11-29, entity pass (owner: misfits plus NES snaps; orange asteroids; Moon Man colors for the gravity pulse;
  Moon Man snapped to `6844FC`). Scan reports in the main checkout `temp/078h-entity-scan/`; redraws by 3 Claude
  Fable 5.2 agents in `temp/078h-redraw/`; recolors by `temp/078h-moon-art/round4_recolor.py`; atlases repacked
  with TexturePacker and checked by `temp/078h-moon-art/repack_check.py` (no unchanged region moved a pixel).
  - Redraws (same draw size, scale 2): `SpaceSatellite` (steel dish on a blue lattice tower, amber beacon),
    `MoonHead` (56x48 frames, teal `004058 008888` / `00E8D8 F8F8F8`, readable while dark), `Asteroid` Regular
    (orange `FCA044 FCE0A8`) and Blue (`008888 00E8D8`) at 32x32, `AsteroidExplosion` (white and `F87858` burst,
    32x32 frames).
  - Recolors and snaps: `MoonMan` and his mugshot, `GravitySwitchAura` (Moon Man colors), `MoonEyeStone` (grey rock),
    `Starkner` and its trail, `AstroAssAssaulter`, its flag and lazer, `TellySaucer`, `SaucerRay`, `PopupCanon`,
    `BlueScrewie`, `Eyee` greys, `BunbyTank` grey, `Bullet`, `BulletResidual`, `GachappanBall`, `MoonScythe`,
    `SharpStar`, the star, ice and magma explosions, `PortalHopperV2`, `Gate` standard, `HeartTank`. `lab` frames stay.
  - Not done (code changes draw sizes): `BunbyTank` re-grid, `RocketPlatform` scale, flag and lazer scale, `Gate`
    vertical scale; `Eyee` lid and `PortalHopper` black core (shape changes).
- 2026-11-30, round 5 (owner): the round-4 `MoonHead` left the original sheet and did not look like Mega Man; the
  asteroids looked like cheese puffs, all the same and still.
  - `MoonHead` redrawn again by a Claude Fable 5.2 agent, traced from the original 32x27 frames at about 1.75x into
    the same 56x48 frames: the two-lobe brow, the sockets, the frown, the moon-phase awaken. Palettes
    `000000 008888 3CBCFC` and `000000 F8F8F8 3CBCFC` (owner chose `3CBCFC` over `00E8D8`; the `dark` frame stays a
    black disc).
  - `Asteroid`: 3 shapes per type, each a 4-frame tumble (`Regular` and `Blue` strips with region indexes 0-2); a
    spawn picks a shape and a start frame at random. `Blue` palettes `000000 008888 3CBCFC` and
    `000000 004058 008888`; `Regular` `000000 FCA044 FCE0A8` and `000000 E45C10 FCA044`.
  - `MoonHead` shots: the asteroid forms at the mouth center (`BlueForm` strips, 5 frames, 0.25 s, during the
    existing gap between shots), then launches at the player. The shot count per volley is unchanged.
  - Drafts and scripts: `temp/078h-round5/` of the worktree.
- 2026-11-30, round 6 (owner): the defeated `MoonHead` cracks for 0.25 s, then breaks into 8 `FallingPiece`s (Claude
  Fable 5.2 art) that drift out with no gravity (the fight is in space) at 1.75 and 2.5 tiles/s for 5 s, and blink
  every 0.05 s; 5 non-damaging `Explosion`s burst at the center and the diagonals. No stepped fade.
- 2026-11-30, round 7, fight rework (owner, from the 12 ideas in `temp/078h-moonhead-fight/IDEAS.md`):
  - Set: phase tells (crescent = aimed volley, half = 3-way spread, full = slam), the attack chosen by the player's
    position with a 30% random part and no attack 3 times in a row, the slam with a camera shake and 3 blinking
    asteroids from the ceiling, and a phase 2 below 15 HP (faster wake and tell, 2 attacks per wake). Hard mode uses
    the phase-2 timings from the start.
  - Owner choices: the asteroid rain stays as it is; the slam stuns a grounded player for 0.5 s; phase 2 has its own
    palette (not only a flash).
  - Art (Claude Fable 5.2, `temp/078h-round7/`): `tell_crescent` and `tell_half` frames (the angry eyes glow in the
    shadow); phase-2 palette `blood_moon` `000000 A80020 F83800` and `000000 F8F8F8 F83800` on every frame and piece
    (`*_p2` regions; owner accepted the recommendation, 2026-11-30).
  - Play test 1 (owner): the sweep ran to the full face, then stepped back to the tell phase: clunky. Now the
    head picks its attack when it wakes, and the sweep stops at the tell phase (crescent 2 frames, half 3 frames, slam
    the full 10). The second attack of a chain wakes again from the dark disc.
  - Play test 2 (owner): the tells still looked clunky; removed entirely (state, frames, regions). The head wakes
    with the full sweep, holds the angry face 0.6 s (0.4 s in phase 2 and hard mode), then picks and starts its
    attack. The second attack of a chain follows after 0.3 s on the angry face.
  - Play test 3 (owner): the slam stopped early: the block-contact circle had a 1.5-tile radius, the drawn disc 1.25
    (40 art px tall at 2x). The `BODY` circle is now 1.25 tiles (also stops the charge at the drawn edge). On impact
    the head crumbles at once and the cycle goes on; a slam ends a phase-2 chain.
  - Owner: the damager and damageable circles shrink from 1.75 to 1.25 tiles too, to match the drawn disc.
  - Owner: two `MoonHead` asteroids do not explode each other (the spread launched 3 from one point, and they blew
    up at the mouth). The moon pieces are culled at the start of a room transition and after 1 s off screen
    (`FallingPieceDef.cullable`; the other piece kinds keep no culling).
    Follow-up #400 (owner): one fixed `CullablesComponent` that culls every piece kind, after this branch merges.
  - Owner: the slam asteroids overlapped. They now start at 6 `FallSpawn1`-`FallSpawn6` objects (children layer of
    `MoonMan_16x14_v5.tmx`, 2 tiles apart, 1 tile under the ceiling), which `MoonHead` reads by its `fall_spawn_*`
    references; each slam picks 3 different ones (4 in hard mode).
  - Owner: the moon pieces fly away much faster: 6 tiles/s (large) and 8 tiles/s (small), was 1.75 and 2.5.
  - Owner: the volley keeps 2 shots (normal) and 4 (hard), as before round 5.
  - Owner, play test: the moons jitter. Cause: the slow layer moves 1 whole screen px every ~8 frames (`Nearest`
    filter); lerping does not help. Kept after the play test (owner, 2026-11-30): `MoonSky` 0.05 -> 0.1, `MoonNebula` 0.04 -> 0.08.
  - Review before merge (owner): the slam asteroids stay ownerless (they still explode on the head and on its mouth
    asteroids), but the head removes them at its defeat. Phase 2 starts only outside the `AWAKEN` and `CRUMBLE`
    strips, so the wake sweep does not restart.
  - Owner: the fight ends when the head breaks apart. `breakApart()` destroys the head, so the fight steps (victory
    sound, gate unlock, level music) run at once, not at the end of the 3 s `AbstractBoss` defeat timer.
- 2026-11-30, final pass: the `TEST-DEBT.md` rules are tests in `MoonHeadTest` (41 cases, rig `MoonHeadRig`) and
  `FallingPieceTest` (moon blink and culling). Mutation checks, 5 batched runs, each mutation failed at least one
  case and the code was restored: wake hold (normal, fast), chain gap, far distance, random chance, same-attack limit,
  phase 2 health, hard-mode chain, spread angle, `Asteroid` owner skip, room-transition cull, moon blink, hard fall
  count, fall pick range, fall spawn minimum, slam chain end, damageable radius, hard volley time, explosion damager,
  off-camera cull time, crumble hit state, `dark` suffix, crack time, charge after attack, stun time, `destroy()` in
  `breakApart`, phase 2 piece keys, slam block sense. The volley count is 2 (normal) and 4 (hard), not 3 and 5 as
  the debt line said: see `TEST-DEBT.md`.

## Source record for credits

- Tileset: builds on the existing `MoonManTiles.png`, which SamuelX4 made (owner, 2026-11-25). Claude Fable 5.2
  redrew the rock tiles and recolored the rest to the NES palette.
- Backgrounds: the original `Space` background is by Capcom. All pixels of the new layers were made by a generator
  script in this branch, so the new background is original and needs no Capcom credit (owner, 2026-11-25). The star
  field follows the old one only in idea (sparse, 2-frame twinkling stars on black); no pixels copied.
- No outside art, pack or game sheet was followed.
- Proposed `CREDITS` lines (`#### Tilesets`, a new group for SamuelX4 with the link that the README already uses for
  him; check that no group for him exists yet), to add in this branch before the merge:

  ```markdown
  - [SamuelX4](https://www.deviantart.com/samuelx4)
    - Moon Man
      - Original by [SamuelX4](https://www.deviantart.com/samuelx4)
      - Updated by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer: the rock tiles and the NES palette
  - Moon Man Backgrounds (`Space`, `MoonNebula`, `MoonSky`, `MoonComets`, `MoonRidge`)
    - Made by Claude Fable 5.2, an AI model by [Anthropic](https://www.anthropic.com/claude), directed by the developer
  ```

## Overlap with other branches

See `SCOPE.md`.
