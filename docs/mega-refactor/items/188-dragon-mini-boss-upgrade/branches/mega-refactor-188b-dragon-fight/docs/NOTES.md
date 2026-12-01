# Notes: mega-refactor-188b-dragon-fight

## Decisions

- **Feet above the floor, hit boxes on the art, fireball at set angles** (owner, play test round, 2026-12-01).
  - Owner: "When the mecha dragon is at the lowest allowed point in the air, his feet go into the level." Choices:
    `LeftChargeTarget2` and `RightChargeTarget2` up 3 tiles (`y` 1504 → 1408), `LeftHoverTarget3` and
    `RightHoverTarget3` up 0.5 tile (`y` 1440 → 1424), in `InfernoMan_16x14_v3.tmx`. The low charge flies higher.
  - Owner: "the dragon's legs do not damage the player". A fixture scan of every frame (agent report:
    `temp/188b-dragon-fixtures/REPORT.md` in the main checkout) gave the new parts in `MechaDragon.defineBodyComponent()`:
    head, crest, neck, body, legs, tail mid, tail tip, tail base and a turn box, each with DAMAGER, DAMAGEABLE, BODY
    (0.9 size) and SHIELD. Owner choices: legs damageable; crest and turn box damageable; a wing DAMAGER on only on
    the wing-up frames; the BODY copies follow their part (they stayed at x = 0 before); side parts off and the turn
    box on during `TURNING_AROUND`.
  - Lava: no change. `LavaRiver` has no fixture, and `AbstractBoss` sets `ENTITY_KILLED_BY_DEATH_FIXTURE` false, so
    the `InfernoDeath` sensors under the lava do not hurt the dragon.
  - Owner: redraw the fireballs to match "no rotated pixels". Choices: 11.25° steps (32 directions from 5 drawings
    and 90° turns and flips, as `ChargedShot` does with 45°); the flight snaps to the step; the volley spread is 1
    step (`SUBSEQUENT_FIRE_ANGLE_DIFF` 10 → 11.25). Art by Claude Fable 5.2 from the old `Projectiles2/SpitFireball`
    strip (original by Ansimuz, owner 2026-12-01; credited under "Inferno Dragon and its fireball"). Frames: `frames/MechaDragon/SpitFireball/`.
  - Tests: `MechaDragonFixturesTest`, `MechaDragonSpitTest`, `SpitFireballDirectionTest` (32 directions, with a
    pixel check against the preview mapping); each was checked to fail on a broken copy of the code.
  - Owner accepted the recommendations (2026-12-01): unused art deleted and the `MechaDragon` and `Projectiles2`
    atlases repacked (all other regions keep name and pixels, checked by script); README credit text of the removed
    art cut. Not done: the repack of `Bosses1` to drop its old `MechaDragon/...` regions, because the `Bosses1`
    frames folder has drifted from the packed atlas (a repack changed the regions of 6 other bosses); its 8 stale
    regions stay.
  - Owner (2026-12-01): an AI credit line ends at "directed by the developer", with no list of what changed. All
    "Updated by" lines of the README trimmed.

- **Legs art only; the fight as on `master`** (owner, play test, 2026-11-30): "get rid of the 'land on the ground'
  state too. The fight goes the same way as it did before this branch; only diff is now he has legs." Before that
  the owner said the breath flurry looked weird (it lands, then 3 shots back to back, with no change of the head).
  - `MechaDragon.kt` is the `master` file plus the art wiring: the regions from `TextureAsset.MECHA_DRAGON`, `fire1`
    cut as `AnimationDef(2, 5)` (10 cells; at 0.1 s per cell the strip ends at the 1 s fire time, as the old cut
    showed its first 10 cells), and the sprite 8x9 tiles with its bottom 5 tiles under the body center (art row 64
    of the 144-row cell is the body center, so the top edge stays where the old centered 8x8 sprite had it). The
    `master` fixtures stay: the drawn body does not move, and the dangling legs have no fixture.
  - Reverted to `master`: the ground states (`LAND`, `BREATH`, `TAKEOFF`), the stomp, the breath fireballs, the aim
    mix of the volley, the high-lane charge and its tell, panic, the hard rows, the `fireTimer` and `flyToTarget`
    allocation changes, the `PlayerDamageNegotiator` entry of `MechaDragon`, `ConstKeys.LAND`, the land points
    943 and 944 and their props in `InfernoMan_16x14_v3.tmx`, and `spawn-allocation-baseline.txt`.
  - Removed: the package `entities/bosses/mechadragon/` (`MechaDragonArt`, `MechaDragonDirector`,
    `MechaDragonTuning`, its README) and its tests (`MechaDragonArtTest`, `MechaDragonDirectorTest`,
    `MechaDragonTuningTest`). `MechaDragonAtlasTest` moved to the `bosses` test package with literal cell sizes.
  - No bug fix of `master` behavior was found on the way; nothing else is kept.
  - Art now unused, kept and not repacked: the ground strips `land`, `stand`, `breath_windup`, `breath_sweep`,
    `breath_end`, `chomp` in `frames/MechaDragon/MechaDragon/` and in the `MechaDragon` atlas; the flame puff
    `frames/MechaDragon/MechaDragonFlame.png` and its region; the copies in `frames/Bosses1/MechaDragon/`; the old
    `MechaDragon/...` regions in the packed `Bosses1` atlas.
  - The entries below describe the first version (ground fight), which is no longer in the code. They stay as the
    record.

Made by the implementation agent on 2026-11-26 within the approved design (the brief of the main session and
`temp/dragon-moves/IDEAS.md`).

- **Lava drips and chin chomp removed** (owner, play test, 2026-11-30): "The lava drops don't appear to come from
  anything other than from thin air" and "The dragon cranes his neck so low, it's like his neck got stretched out
  ... Let's just get rid of the first 2 listed attacks for now." The stomp keeps its sound and screen shake and
  spawns nothing. The `CHOMP` state, its tell rows, head boxes, mouth point, burst and the pocket check are gone.
  After a breath the dragon now breathes again on 30% (at most 2 breaths per ground cycle) or takes off. The
  `chomp.png` frame strip and its atlas region stay (the owner said "for now"); the code does not load the region.
  The entries below that describe the drips and the chomp are kept as the record of the first version.
- **Breath fires `SpitFireball`s** (owner, play test, 2026-11-30): "The flurry of fire from his mouth is a bit cool,
  but the implementation leaves much to be desired: would be better to shoot more instances of the same flames he
  usually shoots." The breath keeps its windup, sweep (+30 to -45), hold, return sweep and end; along the sweep it
  spits a `SpitFireball` (the air volley's projectile, same spawn props, same fallback damage) along the current
  sweep angle from the mouth of the drawn cell. `MechaDragonFlame` and its test, damage entry and tag line are
  removed; its frame and atlas region stay, unused.
  - Numbers (`MechaDragonTuning`): one shot every 0.24 s in normal and 0.18 s in hard (panic keeps the gap), speed
    10 tiles/s in both (the volley's `FIRE_SPEED`).
  - Reason: the gap is the sweep duration over 5, so the head turns 15 degrees between 2 shots in every row: one
    shot per drawn angle (+30, +15, 0, -15, -30, -45). The old 0.05 s gap made a solid wall; a fireball is 1.25 x 1
    tile, so at 6 to 8 tiles from the mouth, 15 degrees leaves about 0.6 to 1.1 tile of open space between 2 shots,
    and 2.4 tiles (normal) or 1.8 tiles (hard) along a line between 2 shots. Hard keeps the same spacing in angle and
    fires faster because its sweep is faster. A faster ball or a smaller gap would close the openings.
  - Count: about 7 shots per sweep and hold (5 in the sweep, 2 at -45 in the 0.25 s hold), and about 5 more on the
    return sweep (hard and panic).
  - Changed on purpose: the old flames died after 0.5 s (about 5.5 tiles); a `SpitFireball` flies until a block, so
    the far ledge is no longer safe from the flat shots. To check at the play test.

- **Atlas: a new `MechaDragon` atlas, frames moved.** TexturePacker names a region by its path inside the packed
  folder, so the frames moved to `assets/sprites/frames/MechaDragon/MechaDragon/` (regions `MechaDragon/<strip>`) and
  `flame_puff.png` became `frames/MechaDragon/MechaDragonFlame.png` (region `MechaDragonFlame`, the `TAG` of the
  projectile; unused since 2026-11-30, see above). The `Bosses1.tps` entries of the moved files were removed. The packed `Bosses1` atlas still holds the
  old `MechaDragon/...` regions, unused (no other code reads them: `MechaDragon_OLD` is commented out); a repack of
  `Bosses1` on a laptop drops them.
- **Atlas method (no TexturePacker in the cloud).** `temp/dragon-code/make_atlas.py` writes `MechaDragon.txt` and
  `.png` in the format of the other atlases: libGDX text, `filter: Nearest, Nearest`, `Basic`-like shelf packing,
  no rotation, no trim, a 1 px extrude ring (2 px between regions, as `extrude 1` writes it), regions sorted by name.
  It is deterministic (two runs give the same bytes). `temp/dragon-code/check_atlas.py` reads the atlas back: every
  region equals its frame pixel for pixel, the extrude ring copies the edge, no overlap, one region per frame. Result:
  15 regions, 0 fails. `MechaDragon.tps` is `Bosses4.tps` with the data file, the folder and `allowRotation false`.
  The owner can repack it with TexturePacker; the layout will differ, the names and pixels not.
- **Ground center row 56.** The grounded cells draw the upper body 3 to 11 px higher than the airborne cells. With
  the airborne center row 64 and the grounded center row 56, the upper body stays in place when the pose changes at
  the same body center (fly to the hang pose, the takeoff crouch to fly).
- **Feet anchor art column 76** (the middle of the `stand` feet, art x 58 to 93) goes on the land point, the bottom
  edge of `LeftLandTarget` / `RightLandTarget` (the ledge tops, tile columns 3 and 13). The braced breath stance
  spans art x 52 to 104, so the back foot reaches into the wall and the front foot over the pit edge by under a tile.
- **Map points.** `LeftLandTarget` (943) and `RightLandTarget` (944) in `children`, 32x32, bottom edge on the ledge
  top; props `left_land_target`, `right_land_target` on `399`. New key `ConstKeys.LAND`.
- **Drips (removed 2026-11-30)** hung from the bottom edge of the `Max` object (the ceiling face, row 2), x clamped to 0.5 tile outside
  the two land points (so a drip never starts in a wall). A drip over the sealed entry hole hangs 1 tile under the
  seal. Drips that fall into a pit are destroyed when they pass the `Min` point (`LavaDrop` has no cull of its own);
  the dragon destroys its drips when it is destroyed. The telegraph is the hanging drip itself (as `LavaDropSupplier`
  does) for 0.5 s plus a `SmokePuff` at the ceiling.
- **Aim mix: `OrbAim` used as is** (current, lead 1 s, near), as `GlacierMan` does. Item `158` now has 3 callers.
  The volley keeps its 1/2/3 balls by health and its 75 degree clamp; the 10 degree spread is replaced by the mix.
- **Sweep range +30 to -45** (the drawn frames), not -50 as in IDEAS: the -45 frame is the last drawn angle.
- **Charge tell with existing frames:** the fast `charging` wing beat (it was already shown), a drift back at
  0.5 tile/s and the dragon roar during the old 1 to 2 s wait. High lane: the charge target with the greatest y of
  the other side (the low-lane objects stay in the map, unused).
- **Head fixtures follow the head box of the cell that the state timer gives** (`MechaDragonArt.cellAt`, the same
  frame rule as `Animation`), not the drawn frame: gameplay does not read the renderer (`O2-R7`).
- **Legs** hurt and take damage only in the ground layout (hang, drop, stand, breath, takeoff crouch). The
  dangling airborne legs have no fixture (as the old airborne fixtures).
- **Frozen or defeated on the ledge:** the airborne `frozen` / `defeated` pose stands on its lowest foot row (133 /
  135) at the ledge top.
- **Panic** (health at or below 25%, once, after the entry): the dragon roar; tells 20% shorter (breath, land hang,
  charge wait), the return sweep. (Before 2026-11-30 also the chomp tell, and chomp 100% in
  the pocket.) The volley is already 3 balls there.
- **Hard:** breath tell 0.6 s, sweep 0.9 s, land hang 0.4 s, charge wait 0.8 to 1.6 s (it was the
  same as normal before), return sweep always.
- **Move choice** (`MechaDragonDirector`): after a hover, land when 2 hovers are done; else charge by the old pity
  rule (`nextInt(0, 100) <= chance`, +35 per hover without a charge); else land on 50%; else hover again. After a
  breath: a second breath on 30% (at most 2); else take off. (Before 2026-11-30 a chomp came first: 70% with a
  live player 1 to 5 tiles ahead of the land point, 100% in panic, 15% with none.)
- **Sounds (existing only):** `MM2_MECHA_DRAGON_SOUND` (roar, breath inhale, charge tell, panic), `QUAKE_SOUND`
  (stomp), `FLAMETHROWER_SOUND` (sweep start), `WHOOSH_SOUND` (takeoff).
- **`fireTimer`** is made once (the spawn made a new `Timer` and runnable); the spit time is checked by crossing.
  So `MechaDragon.kt` leaves the spawn allocation baseline.

## Art round 4 (2026-11-30, art agent: Claude Fable 5.2): rigid legs

- **Owner feedback:** the legs change shape and place from frame to frame and look "wormy". The owner chose one fixed
  rigid leg pose per strip, with only a 1 to 2 px bob that follows the body.
- **Leg design (all strips):** blue hip joint (round), thigh plate with flat sides and a light panel, blue knee
  hinge, straight shin strut, ankle cuff (the cuff of the grounded feet), paw with 3 claws. The far leg is the same
  shape in plain dark green. The side-view leg of the airborne strips and of `stand` is the same drawing; only the
  foot differs (hanging paw, flat paw).
- **This replaces the leg text of the `188a` notes** (rounds 1 to 3: the sway per cell, the limp `defeated` legs, the
  lowest opaque rows). New lowest opaque rows: `fly`, `charging`, `fire2` 133, 134, 134, 133, 134, 134; `fire1` 134,
  134, 133, 134, 134, 133, 134, 134, 133, 134; `init`, `frozen` 133; `defeated` 135; `turning` 136 (was 138);
  grounded strips 127.
- **Bob:** the body below the wings does not move in the wing cycle, so the whole leg moves as one piece: 0 px with
  the wings up, 1 px lower in the 2 other wing poses.
- **Grounded strips:** the feet and cuffs are the old pixels. `land` and `chomp` now use the feet of `stand` at the
  same place in every cell (they slid by up to 3 px before). `stand`, `land` cells 1 and 4 and `chomp` cells 1, 2, 4
  share one leg drawing. The breath strips keep the braced wide stance: the rear leg bent, the front leg straight.
- **Moving legs kept on purpose:** `land` cells 2 and 3 (squat), `chomp` cell 3 (body 2 px lower), `turning` (3
  views). The thigh and the shin keep their lengths; the knee angle changes.
- **Method:** the airborne cells are rebuilt from the original legless cells (git `f1ef28b15^`, with the round-1
  palette snap). In the grounded cells the old legs are removed by a flood mask and the body behind them is filled
  from the same legless cells, shifted to the body. Outside the leg area no pixel changed (checked by script).
- **Checks** (`temp/dragon-legs/check.py`, `check_atlas.py`): sizes, alpha 0 or 255, no new color, changes only in
  the leg area, the legs equal across the cells listed above, mirrors of `turning`, the foot rows of the code.
- **Scripts and previews:** `temp/dragon-legs/` (`lib.py`, `rig.py`, `rig2.py`, `ground.py`, `build.py`;
  `previews/<strip>_before_after.png`, `previews/fly_after.gif`).

## Art round 5 (2026-11-30, art agent: Claude Fable 5.2): the old leg shape, held still

- **Owner feedback on round 4:** the thigh plate over a thin strut reads as a chicken drumstick; the shape of the
  older legs was better. Round 5 drops the round-4 design. The text of "Art round 4" on the leg design, the method of
  the leg drawing and the `turning` foot row no longer holds; its text on the legless cells and the planted feet does.
- **References (art before `9db0ca67c`):** air = old `fly` cell 1; `defeated` = old `defeated` cell 1; ground = old
  `stand` cell 1. Each is cut out as a layer (the pixels that differ from the legless cell) and pasted on the legless
  body of every target cell. The reference cells themselves come out equal to the old art, pixel for pixel.
- **Lowest opaque rows:** `fly`, `charging`, `fire2` 133, 134, 134, 133, 134, 134; `fire1` 134, 134, 133, 134, 134,
  133, 134, 134, 133, 134; `init`, `frozen` 133; `defeated` 135; `turning` 136, 138, 138, 138, 136; grounded 127.
- **Moving cells:** `land` cells 2 and 3 and `chomp` cell 3 are the old drawings of these cells above row 111, on the
  feet of `stand`. In `land` cell 3 the old feet were 2 px left and 1 px lower, so the short shins now meet the cuffs
  2 px off; the squat hides it. `chomp` cell 2: the neck stays in front of the far thigh, as in the old cell.
- **Scripts and previews:** `temp/dragon-legs/round5.py`, `check.py new5`; `previews/round5/<strip>_3col.png`
  (before round 4, round 4, round 5) and `previews/round5/fly_3versions.gif`.

## Art round 6 (2026-11-30, art agent: Claude Fable 5.2): fixed hips, segment sway

- **Owner feedback on round 5:** the whole leg bobs, also at the joint with the torso. Keep the joints still; let
  each part of the leg move a little and more naturally. This replaces the 0, 1, 1 px bob of round 5.
- **Strips:** `fly`, `charging` (a copy of `fly`), `fire2` (cell for cell as `fly`), `fire1` (cell `i` uses the legs
  of `fly` cell `i + 1`, as its wing poses do). All other strips are the round-5 files.
- **Parts and offsets** (px to the right of the reference pose, old `fly` cell 1, per `fly` cell 1 to 6). The parts
  are whole rows of one leg, moved sideways; no part changes its shape, and no row moves up or down.

  | Leg | Part (art rows) | Offsets |
  |---|---|---|
  | both | hip joint and upper thigh (up to 99) | 0, 0, 0, 0, 0, 0 |
  | near | lower thigh and knee (100 to 110) | 0, 1, 1, 1, 0, 0 |
  | near | shin, cuff and paw (111 to 128) | 0, 0, 1, 2, 1, 0 |
  | near | claw tips (129 to 133) | 0, 0, 0, 1, 2, 1 |
  | far | lower thigh and knee (100 to 109) | 0, 0, 1, 1, 1, 0 |
  | far | shin, cuff, paw and claws (110 to 131) | 0, 0, 0, 1, 2, 1 |

- The sway takes the 6 cells (2 wing beats). A sway per wing beat (3 cells) cannot have a lag between the parts with
  steps of 1 px.
- Where the far thigh moves right, the strip of it that the near thigh covered before is filled with its own green,
  so no gap opens between the thighs.
- **Checks** (in `temp/dragon-legs/round6.py`): rows 0 to 99 of each cell equal the round-5 reference pose on that
  cell's body; changes only in rows 100 and below, columns 50 to 95; lowest row 133; palette; alpha; cell 1 equals the
  reference pose.
- **Previews:** `temp/dragon-legs/previews/round6/` (`fly_round5_round6.gif`, `fire1_round5_round6.gif`,
  `<strip>_2col.png`, `debug_fixed_hip_pixels.png`: the fixed leg pixels in magenta).

## Art round 7 (2026-11-30, art agent: Claude Fable 5.2): 2 rigid parts per leg

- **Owner feedback on round 6:** the legs look "wavy" like water. The 3 moving bands per leg of round 6 are gone;
  the offsets table of "Art round 6" no longer holds. The fixed hips and the round-5 leg shape stay.
- **Parts:** per leg, the thigh with the hip (never moves) and the lower leg as one block (near leg: art rows 109 and
  below; far leg: rows 108 and below). The block is at rest or 1 px to the left (back). The direction is back
  because the thigh row above the seam is wider on that side, so the moved block stays under the thigh and the
  outline has no gap and no overhang; 1 px forward would stick out under the thigh.
- **Offsets** (px to the left, per `fly` cell 1 to 6; `fire2` the same; `fire1` cell `i` = `fly` cell `i + 1`):

  | Part | Offsets |
  |---|---|
  | thighs and hips (both legs) | 0, 0, 0, 0, 0, 0 |
  | near lower leg | 0, 1, 1, 1, 0, 0 |
  | far lower leg | 0, 0, 1, 1, 1, 0 |

- Where the moved block had its left outline in a body pixel of the same color (the tail edge), the outline pixel
  moves with the block.
- **Checks** (in `temp/dragon-legs/round7.py`): rows 0 to 107 equal the reference pose on each cell's body; a cell
  with both blocks at rest equals the reference pose; lowest row 133; palette; alpha.
- **Previews:** `temp/dragon-legs/previews/round7/` (`fly_round5_round6_round7.gif`,
  `fire1_round5_round6_round7.gif`, `<strip>_2col.png`).

## Art round 8 (2026-11-30, art agent: Claude Fable 5.2): ground feet in the air size

- **Owner feedback (play test):** on the ground the feet and claws do not have the size that they have in the air.
- **Sizes** (art px, outline included):

  | Foot | Paw | Claws | Cuff |
  |---|---|---|---|
  | Air (old `fly` cell 1) | 14 x 12 | 3, each 3 wide x 5 long, pointed | 11 x 7 |
  | Ground before (old `stand`, breath) | about 25 x 15 | 3, 9 / 6 / 6 wide x 6 high, wedges that point forward | 11 x 9 |
  | Ground now | 14 x 11 | 3, each 3 wide x 4 long, flat on the floor | 11 x 7 |

- **Ground foot:** the cuff and the paw of the air reference, pixel for pixel, with the claw tips cut flat at the
  floor row 127. The cuff covers the top row of the paw (2 rows in the breath strips, where the ankle is 1 px lower).
  Cuff centers as before: `stand`, `land`, `chomp` near 62, far 76; breath strips near 56, far 86.
- **Far foot:** lit on the ground, as the old ground feet and the far ground shin are; in the air the far leg and
  its paw are plain dark green (old art). The size and the design are the same.
- The feet no longer reach forward of the ankle, so the pair of feet spans art columns 55 to 82 in `stand` (before:
  56 to 94). `FEET_ANCHOR_X` (76) is not changed; it is the far ankle now.
- **Checks** (in `temp/dragon-legs/round8.py`): only rows 111 and below changed, lowest row 127, palette, alpha.
- **Previews:** `temp/dragon-legs/previews/round8/` (`paws_air_ground_before_after_x8.png`, `<strip>_2col.png`,
  `fly_land_stand_breath_round7_round8.gif`).

## For the play test

- The stomp shake strength (0.005 tile, as `D1000`) is a first guess.
- The front foot of the braced stance over the pit edge, and the pose pop between `fly` and the hang pose.
- With a standing player, the lead ball and the current ball fly on the same line.

## Overlap with other branches

None found (2026-11-26). `188a` is the parent (art only).

## Sources

- Art: `188a` (`ANCHORS.json`, the frames). Design: `temp/dragon-moves/IDEAS.md` (main checkout).
