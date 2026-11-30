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
