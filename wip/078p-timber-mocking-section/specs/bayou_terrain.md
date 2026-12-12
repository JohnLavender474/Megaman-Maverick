# Bayou terrain: behavior spec (mud, sinking log, lily pad, CanonHopper on mud)

Branch 078p (#512). Owner direction: `BRIEF2.md`, the mud/log/lily pad/CanonHopper bullet. Paths below are under
`core/src/main/kotlin/com/megaman/maverick/game/`. Units: tiles (1 tile = `ConstVals.PPM` = 32 game px), seconds.
"New" marks a number that is not in the code yet, with the reason.

## Physics facts this spec builds on (real code)

- World step (`engine/.../WorldSystem.cycle`): `preProcess` → `process` (friction, then gravity, then clamp, then
  move) → contacts → collisions → `postProcess`. Fixed step `Performance.MEDIUM.fixedStep` = 1/150 s.
- Friction (`engine/.../Body.process`): `v *= exp(-frictionOnSelf * dt)` per axis, and `frictionOnSelf` is then reset
  to `defaultFrictionOnSelf`. Contact rules set it for the next step (e.g. `FeetSandRule` sets
  `SAND_FRICTION` = 1.15 x PPM = 36.8/s). Player default: `ConstVals.STANDARD_RESISTANCE_X` = 6,
  `STANDARD_RESISTANCE_Y` = 4 (`PlayerBody.kt`). The collision step adds the floor's `frictionToApply.x`
  (`Block.STANDARD_FRICTION_X` = 2.5, `MegaCollisionHandler`) after the contacts.
- Run (`movement/Run.kt`): adds `RUN_IMPULSE` = 40 t/s² (x ramp 0.75 / 0.9 / 1 on the ground only) while
  `|vx| <` max; steady speed is about impulse / friction. Max: `RUN_MAX_SPEED` = 6, x
  `WATER_RUN_MAX_SPEED_SCALAR` = 0.5 in water = 3.
- Water (`IWater`, `WaterRule`, `PlayerBody` water listener = the whole body): any overlap sets `IN_WATER`;
  on entry from dry `vy = 0`; gravity = `WATER_GRAVITY` -37.5 x `WATER_GRAVITY_SCALAR` 0.5 = -18.75 t/s²
  (used even while jumping); A = `SWIM` when the feet are off the ground (`PlayerAButton.aButtonTaskOnWater`);
  a stroke adds `SWIM_VEL_Y` = 18 t/s, one per press, behavior lasts `SWIM_TIMER` 0.25 s (`PlayerSwim.kt`); on the
  ground A is still `JUMP` (`JUMP_VEL` 25, set). Feet do not stick to moving blocks in water
  (`STICK_TO_BLOCK` receiver = `!IN_WATER`, `PlayerBody.kt`). Splash on entry and exit
  (`Splash.splashOnWaterSurface`, one per tile of body width; no sound today: TODO in `Splash.kt`).
- Water drawing (`Water.kt`): `surface_background` PLAYGROUND -10, `surface_foreground` and `under` FOREGROUND 10 at
  alpha 0.2, `surface_waves_outline` FOREGROUND 20. Translucent overlay, no shader. No `ShaderProgram` in core.
- QuickSand (`QuickSand.kt`, Desert Man `DesertMan_16x14_v4.tmx`: `fall` -0.5, `min` 2, `rise` 3, fixture label
  `no_projectile_collision`): opaque sand at PLAYGROUND 20 (hides what sinks), a private `FeetRiseSinkBlock` floor
  per body that sinks at 0.5 t/s, `FeetSandRule` friction 36.8/s on both axes, shots explode (`Bullet.hitSand`).
- Player sprite: PLAYGROUND 1 (`getMegamanSpritePriority`); `Bullet`/`ChargedShot` PLAYGROUND 10; enemies default
  PLAYGROUND 0. `Bullet`/`ChargedShot` pass through water (no `hitWater`); `Fireball.hitWater` puffs out.
- `game.addDrawable(IComparableDrawable<Batch>)` queues a one-frame drawable that is drawn after all sprite
  pre-processes (used by `BeamDown`).

## 1. Mud

### Decision: a new `Mud` entity that implements `IWater` (not a property on `Water`)

`Mud` reuses all water rules through `IWater` (swim, A button, gravity scalar, entry stop, splash, projectile rules,
enemies with a `WATER_LISTENER`). It is its own class because everything visible differs: `Water` is a translucent
overlay that shrinks its body to the camera, `Mud` is opaque, draws silhouettes, and spawns a skater surface.
Size: **large** (entity, silhouette drawable, IWater friction hook, `MudSurface`, new splash type, art).

### Swim + friction (no sinking floor)

The owner says "the player swims in it, but extra friction is applied". Chosen: water physics plus mud friction on
both axes, replaced every step while in mud (as `FeetSandRule` does). **No private sinking floor**: a quicksand floor
under the feet keeps `FEET_ON_GROUND`, so A stays `JUMP` and swim never starts; the two cannot mix. The "quicksand"
part is the friction, the slow sink (terminal speed) and the opaque body that hides you. Mud always has a block floor
under it, like water.

| Value | Water | Mud (new) | QuickSand |
|---|---|---|---|
| X friction while in it | 6 (+2.5 on floor) | `MUD_FRICTION_X` = 0.625 x PPM = **20** (+2.5 on floor) | 36.8 |
| Y friction | 4 | `MUD_FRICTION_Y` = 0.375 x PPM = **12** | 36.8 |
| Steady run / wade speed | 3 (cap) | 40/20 = **2.0** swimming, 40/22.5 = **1.8** on the floor | ~1.1 |
| Sink speed (terminal) | 18.75/4 = 4.7 | 18.75/12 = **1.56** | floor 0.5 |
| Rise of one stroke from rest | 2.2 tiles | **1.1 tiles** | none |
| Mashed strokes, 3 tiles deep to the surface | - | **0.6 s** | - |

Reasons: X 20 puts mud between water (3) and sand (1.1). Y 12 halves a stroke compared with water and makes the
sink about 3x the quicksand floor (you notice it, but strokes still win). Jump heights (feet above the mud surface at
the peak, A held; a 1/150 s integration of the step above, not yet checked in game):

| Feet when jumping | -1.0 | -0.75 | -0.5 | -0.25 | 0 (dry) |
|---|---|---|---|---|---|
| Peak of the feet above the surface | 0.98 | 1.49 | 2.12 | 2.72 | 3.40 |

Level rule from this: a bank next to mud is at most **1 tile** above the mud surface; mud that the player must cross
is **2-3 tiles** deep (swim) or **1 tile** deep (wade, waist-deep, legs in silhouette). Gravity must be `UP` in a mud
room (the silhouette clip is horizontal).

### Code changes (Mud)

- `entities/contracts/IWater.kt`: add `fun applyFriction(body: IBody) {}` (default none).
  `WaterRule.begin` and `continueContact` call `water.applyFriction(listenerFixture.getBody())`. Small.
- `entities/special/Mud.kt` (new): `IWater`; `applyFriction` sets `frictionOnSelf` to
  `(MUD_FRICTION_X, MUD_FRICTION_Y) * PPM` unless the body has property `take_friction_mud = false`;
  `getSplashType` = `SplashType.MUD`; `shouldSplash` and `doMakeSplashSound` as `Water`.
  Fixtures: `WATER` (bounds, clamped to the camera like `Water`), and a `CONSUMER` "silhouette sensor" over the
  bounds whose filter takes `BODY` and `PROJECTILE` fixtures, and the `BLOCK` fixture of a `SinkingLog`; it keeps the
  set of entities inside (BEGIN/CONTINUE add, END remove), like `QuickSand.sinkerArea`.
  Spawns one `MudSurface` (below) and destroys it on destroy.
- `entities/blocks/MudSurface.kt` (new, `Block`): bounds = the mud width x 0.25 tile, top = mud top; body label
  `COLLIDE_DOWN_ONLY`; fixture label `NO_PROJECTILE_COLLISION`; `BLOCK_FILTERS` = skip every entity that is not a
  skater, `BLOCK_CONTACT_FILTER` = only skaters (the `SharedSandFloor` pattern of `QuickSand.defineFloors`).
  Skater = has `MudReactionComponent(MudReaction.SKATE)` (new, `entities/state/`, same shape as
  `SandReactionComponent`). Only `CanonHopper` has it.
- `Splash.SplashType.MUD` (new): `(1f, PLAYGROUND, 22, 2f * PPM, "MudSplash")`, played like the others (5 frames x
  0.075 s, `Splash.kt` line 158). Priority 22: above the mud fill.

### Enemies and shots in mud

- An enemy with a `WATER_LISTENER` (e.g. `Met`, `SpikeBot`) gets the water rules plus mud friction. Others ignore
  mud physics and fall through it to its floor. All are drawn as silhouettes under the surface.
- `CanonHopper` stands on `MudSurface` (section 4).
- Shots pass through mud exactly as through water (no change to `Bullet`; `Fireball` still puffs). Their part under
  the surface is drawn as a silhouette. Reason: the player can fight waist-deep; QuickSand-style "shots explode"
  would make a waist-deep player's buster useless.

### Rendering: silhouette through the mud (NES-faithful, cheap)

Layers (PLAYGROUND section):

| Priority | What |
|---|---|
| 0 / 1 / 10 | enemies, logs / player / shots (unchanged) |
| **20** | mud fill: one opaque 32 px sprite per cell; top row = `surface` animation, other rows = `under` (as QuickSand) |
| **21** | `MudSilhouettes` drawable (one per Mud) |
| **22** | lily pads, `SplashType.MUD`, log ripple |

`MudSilhouettes : IComparableDrawable<Batch>` (priority PLAYGROUND 21). `Mud.update` queues it each frame with
`game.addDrawable` (as `BeamDown`). Its `draw(batch)` runs after every sprite pre-process, so it never lags a frame:

```kotlin
for (entity in inside) for (src in (entity as? ISpritesEntity)?.sprites?.values() ?: continue) {
    if (src.hidden || src.texture == null || src.priority.section != PLAYGROUND || src.priority.value >= 20) continue
    tmp.set(src); tmp.drawOffsetX = src.drawOffsetX; tmp.drawOffsetY = src.drawOffsetY
    val bottom = tmp.y + tmp.drawOffsetY
    val cut = floorTo2px(clipY - bottom)            // clipY = mud top - 4 px (trough of the surface art)
    if (cut <= 0f) continue
    if (cut < tmp.height) { tmp.setV(tmp.v2 - (tmp.v2 - tmp.v) * cut / tmp.height); tmp.setSize(tmp.width, cut) }
    tmp.setColor(0f, 0f, 0f, 1f); tmp.draw(batch)   // tint multiply by black = flat 000000, alpha kept
}
```

- Flat black `000000` (NES palette), one color, no shader, no frame buffer, no scissor flush: one extra quad per
  submerged sprite from the same texture, so no texture switch. `cut` snaps to 2 game px = 1 art px of a 2x sprite
  (`art.md` grid). Skip sprites with `rotation != 0` (mud needs gravity `UP`). Wrap rooms: not supported (say so in
  the class doc).
- Effect: the fill (20) hides the submerged part, the silhouette (21) redraws it as black below the trough line, the
  wave crest (top 4 px of the surface tile) stays brown over the body, so the edge reads as mud lapping at the waist.
- The mud's main fill color must be clearly lighter than black (art list).

### Tiled (`specials` layer)

`Mud` (rectangle, whole tiles): `surface` bool (default true, as `Water`), `skate_surface` bool (default true: spawn
`MudSurface`). Place it over a block floor, flush with the banks.

## 2. Sinking log

### Decision: `SinkingLog : FeetRiseSinkBlock` (extend, not a new mover)

`FeetRiseSinkBlock` already does sink-while-stood-on, rise-when-free, `min`/`max` clamps, and who counts as weight
(players and `PushableBlock`). `SinkingLog` adds the bob, its own defaults, a sprite, and the ripple.
Size: **medium** (`entities/blocks/SinkingLog.kt`).

### Behavior

- Size: Tiled object **3 x 0.5 tiles** (96 x 16 game px). Rest: object top = mud top + 0.25 tile (half the log
  above the mud). `maxY` = rest top (`max` 0).
- **BOB** on landing (feet set goes from empty to not empty): `BOB_DUR` = 0.3 s, displacement
  `d(t) = -BOB_DEPTH * sin(PI * t / BOB_DUR)`, `BOB_DEPTH` = 4 game px (new: 2 NES px, "slightly"); applied as
  `vy = d'(t)` in the `MOVE` pre-process so riders are carried. Peak bob speed 1.31 t/s. Starts again at each new
  landing, from the current height.
- **SINK** after the bob while feet remain: `fall` default **0.5** t/s (= Desert Man quicksand `fall`), down to
  `min` default **1** tile below rest (new: top ends 0.75 tile under the surface, so a 1.5 tile player is half under,
  head out). Time from rest to the bottom: 0.3 + 2.0 s.
- **SUNK**: stops at `min`. The player stands half in mud: `IN_WATER`, A still `JUMP` (feet on ground), wade
  1.8 t/s, jump peak 1.49 tiles above the surface (table above) instead of 3.4 at rest. Walking off = swimming.
- **RISE** when no feet: `rise` default **1** t/s (new: buoyant, slower than quicksand's 3 so the rise is visible,
  1 s for the full tile), clamps at rest. No bob on arrival.
- Riders: a player in mud is not carried (`STICK_TO_BLOCK` is false in water); water gravity follows the log because
  the mud terminal speed 1.56 > 0.5. Enemies do not weigh the log down (base `shouldListenToFeet`) but ride it
  (no `STICK_TO_BLOCK` receiver = carried). A rising log pushes a swimmer under it down (standard block push).
- Shots hit it as a block. Drawn at PLAYGROUND 0; its submerged part shows as a silhouette.
- Sprite y snaps down to a 2 game px multiple. Ripple sprite (PLAYGROUND 22) at the mud surface line across the log
  width while the log crosses the surface (`top > mud top - 0.5 tile`).

### Tiled (`blocks` layer, name `SinkingLog`)

`min` float (default 1), `fall` float (default 0.5), `rise` float (default 1), `feet_sound` bool (base, default false).

## 3. Lily pad

### Decision: `LilyPad` with `SpringBouncer`'s bounce rule (shared function)

Extract `SpringBouncer.bounce` into `fun springBounce(direction, fixture): VelocityAlteration` in `special/`, used by
both (no behavior change for `SpringBouncer`). Size: **small** (`entities/special/LilyPad.kt` + the extract).

- Size: Tiled object **2 x 0.5 tiles** (64 x 16); bottom = mud top. Not a block: you cannot stand on it.
- Bounce (from `SpringBouncer`): `vy` SET to `BOUNCE_IMPULSE` = 25 t/s, `vx` kept (ADD 0); UP held = x2 = 50,
  clamped by `CLAMP_Y` = 40. `DINK_SOUND` on a player bounce. `BouncerRule` runs the feet `RUNNABLE`: ends
  swim/slide/etc. (`PLAYER_BEHAVIORS_TO_END_ON_BOUNCE`) and sets A to `AIR_DASH`. After the bounce the player is not
  `JUMPING`, so gravity is `FALL_GRAVITY` -75: peak **2.2 tiles** (UP held: **4.5 tiles**), sim with y friction 4.
- Filter (new, differs from `SpringBouncer`): only a player's `FEET` fixture with `vy <= 0` (landing from above).
  Reasons: a pad is a trampoline, not a pinball; enemies do not bounce, because `CanonHopper` has no friction and 25
  t/s would throw it about 14 tiles up (25² / (2 x 22.5)). A swimmer who rises through a pad is not bounced (BEGIN
  happens with `vy > 0`); known edge, fine.
- A `SplashType.MUD` at the pad center on each bounce.
- Floats: no body motion. Idle animation of 2 frames (the rim ripple changes). Bounce animation 5 frames, played
  once (0.25 s, new: one flex; `SpringBouncer` loops its 5 x 0.05 s for `BOUNCE_DUR` 0.5).
- Sprite 64 x 32 game px, bottom 4 px below the object bottom (the pad's wet rim in the mud), PLAYGROUND 22.

### Tiled (`specials` layer, name `LilyPad`)

No properties (direction is always `UP`).

## 4. CanonHopper on mud

Size: **medium** (`entities/enemies/CanonHopper.kt`, frames). Current loop (`CanonHopper.kt`): `STAND` 1 s
(`STAND_DUR`), faces the player, shoots at 0.5 s (`SHOOT_TIME`, bullet 10 t/s) → `HOP` (`JUMP_X` 5, `JUMP_Y` 8,
`GRAVITY` -22.5, air 0.71 s, 3.56 tiles, 1.42 high) → lands → `STAND`. No friction; x is zeroed on landing.

New:

- `MudReactionComponent(SKATE)`: it collides with `MudSurface`, so it stands on the mud surface (`onMud` = a feet
  block is a `MudSurface`).
- **STAND on mud**: same timer, facing and shot; animation `mud_stand`. Gravity on mud = `GROUND_GRAVITY` (feet on
  ground). **HOP from mud**: same `JUMP_X`/`JUMP_Y`, same `hop` frame.
- **SKATE** (new state): a `HOP` that lands on mud does not zero x (the pre-process zeroes x only when not `onMud`).
  It glides on: `vx *= exp(-SKATE_FRICTION * dt)`, `SKATE_FRICTION` = 3/s (new: from 5 t/s it glides 1.67 tiles
  and is under 0.25 t/s after 1.0 s, a water-strider dart). Facing does not change. Ends → `STAND` when
  `|vx| < SKATE_STOP_SPEED` 0.25 t/s (new), when a side touches a block, or when it slides onto ground (the existing
  ground rule zeroes x). If the surface ends at a drop it falls and counts as `HOP` until it lands. A
  `SplashType.MUD` at its feet on each mud landing.
- Loop on mud: `STAND` (1 s) → `HOP` (0.71 s) → `SKATE` (≤ 1.0 s) → `STAND`. Cycle ≈ 2.7 s.
- Frozen on mud: as now (x = 0, `frozen` frame), stays on the surface.
- Sprite position: `STAND`, `SKATE`, frozen = bottom center; `HOP` = center (as now).
- Enum: `CanonHopperState { STAND, HOP, SKATE }`; the `Loop` becomes explicit transitions.

## 5. Test map: rooms in `RefactorTest078.tmx` (existing `REFACTOR_TEST_078`)

Built by a subagent with the `level-builder` skill, first plan step. Append to the right of the map (now 286 tiles
wide; walls at tiles 284-285), widen it to 418 tiles. Rooms on the same rows as the others (TMX y 160-608, 14 rows;
row 0 = room top). Tiles: paint the banks with `Anokolisa_Swamp_Tileset.tsx` (Timber Woman's live map); mud, logs and
pads draw themselves. Player spawns `8`-`11` (none near the origin). Render tiles + blocks to PNG before handover.

| Room (width) | Layout (tile x in the room) | Shows |
|---|---|---|
| `mud_swim` (28) | wall 0-1; bank 2-6 top row 9 (spawn `8` at 4); `Mud` 7-16 rows 9-11 (3 deep) on a floor; wading `Mud` 17-20 row 9 (1 deep); bank 21-25 top row 8 (1 above the surface); wall 26-27 | entry stop and splash, slow wade, slow sink, strokes, legs and full-body silhouette, exit onto a 1-tile bank |
| `mud_logs` (32) | bank 2-5 top row 9 (spawn `9`); `Mud` 6-27 rows 9-11; `SinkingLog` at 8, 14, 20 (top 8 px above the surface); bank 28-29 top row 8 | bob, sink, sunk (half under), rise, jump shrinks with depth, log silhouette |
| `mud_lily` (28) | bank 2-5 top row 9 (spawn `10`); `Mud` 6-23 rows 9-11; `LilyPad` at 9, 14, 19; ledge 22-23 top row 7 (2 above); ledge 24-25 top row 5 (4 above) | bounce 2.2 vs UP-held 4.5 (only UP reaches the high ledge), pad flex, splash |
| `mud_hopper` (44) | wall 0-1; bank 2-9 top row 9 (spawn `11` at 4); `Mud` 10-37 rows 9-11; `SinkingLog` at 14; `CanonHopper` on the surface at 28 and 33 (> 24 tiles from the wall: respawn); bank 38-41 top row 9 (flush) with a `CanonHopper` at 40 (control) | stand, shoot, hop from mud, skate glide and stop, slide onto the bank, frozen on mud |

Play checks (`gameplay.md`; worktree `cd` first; experimental before control):

- `./run-game-alpha.sh --level REFACTOR_TEST_078 --room mud_swim`: walk into the deep mud: a brown splash, you stop
  dead, sink slowly (slower than water), each A press lifts you about 1 tile, walking is slow; the part under the
  surface is a flat black silhouette that follows every animation frame; in the 1-deep strip you wade with black
  legs; jump out onto the right bank (1 tile up).
- `./run-game-alpha.sh --level REFACTOR_TEST_078 --room mud_logs`: land on a log: it dips 2 NES px and comes back,
  then sinks; stay until it stops half under (you are waist-deep, black legs, slow walk, short jump); jump at once
  from a fresh log and compare the height; step off: the log rises back in about 1 s.
- `./run-game-alpha.sh --level REFACTOR_TEST_078 --room mud_lily`: drop on a pad: it flexes, dinks, splashes, and you
  bounce about 2 tiles; hold UP to reach the high ledge (4 tiles); miss a pad and you land in the mud.
- `./run-game-alpha.sh --level REFACTOR_TEST_078 --room mud_hopper --weapons all`: the two hoppers stand on the mud,
  shoot, hop, and glide about 1.5 tiles after each landing (new frames), then stop and shoot; one glides onto the bank
  and stops at once; freeze one on the mud; the bank hopper behaves as before. Walk to the left wall and back to
  respawn them.
- Control: `./run-game-alpha.sh --level REFACTOR_TEST_060 --room water`: water entry, swim and run speed are as
  before (the `WaterRule` hook does nothing for `Water`).

Unit tests (final pass): `Mud.applyFriction` sets 20/12 and `Water` leaves friction; `MudSurface` filters non-skaters;
`SinkingLog` bob/sink/rise positions over time; `LilyPad` ignores non-feet and `vy > 0`; `CanonHopper` HOP→SKATE→STAND
on a `MudSurface`, HOP→STAND on ground.

## 6. Art list (for Fable; `art.md` rules: NES palette, 2 px grid, ≤ 3 colors + transparent per 8x8 sprite area, ≤ 2
sprite palettes per entity, background-tile rule for 32 px tiles)

| Asset (atlas/region) | Art px | Drawn at | Frames, timing | Must show |
|---|---|---|---|---|
| `Environs1/Mud/surface` | 16x16 per frame, strip 64x16 | 32x32 (2x) | 4, 0.2 s loop (new: twice `Water`'s 0.1 s, thick) | slow lazy wave; rows 0-1 = crest (may be transparent above it), rows 2-15 fully opaque; tiles seamlessly left-right |
| `Environs1/Mud/under` | 16x16 | 32x32 | 1 | opaque mud body: one main mid-brown (lighter than black, e.g. `AC7C00` or `887000`-range NES brown) + sparse darker speckle (`503000`); 3 colors + backdrop |
| `Environs1/MudSplash` | 32x32 per frame, strip 160x32 | 64x64 | 5, 0.075 s once | thick brown blob splash, slower-looking and heavier than `SandSplash` |
| `Specials1/SinkingLog/log` | 48x8 | 96x16 | 1 | round cypress log side view, bark rings at both ends; top art row = top of the body (feet stand on it) |
| `Specials1/SinkingLog/ripple` | 48x4 per frame | 96x8 | 2, 0.25 s loop | mud ripple rings hugging the log at the surface line |
| `Specials1/LilyPad/still` | 32x16 per frame | 64x32 | 2, 0.5 s loop | flat green pad with a notch, seen slightly from the side; rim ripple changes between frames; bottom 2 rows = wet rim |
| `Specials1/LilyPad/bounce` | 32x16 per frame | 64x32 | 5, 0.05 s once | squash deep, squash, flat, spring up (curled edges), settle |
| `Enemies1/CanonHopper/mud_stand` | 32x32 | 64x64 | 2, 0.2 s loop | the hopper (same palettes as `stand`) with splayed legs resting on the surface, dimples/rings under the feet |
| `Enemies1/CanonHopper/skate` | 32x32 | 64x64 | 2, 0.1 s loop | water-strider glide: legs spread wide and low, body forward, small V wake behind |

The silhouette needs no art (flat `000000` by tint). Credits per `art.md` when it goes in the game.

## 7. Sim contract (for the GIF kit)

Step dt = 1/150. Per step: friction `v *= exp(-f dt)`, then gravity, then clamp (x 16, y 40 t/s for the player), then
move. Inputs act before the step.

**Player in mud** (body 1 x 1.5 tiles; in mud = body overlaps mud)

| Item | Value |
|---|---|
| Entry (dry → mud) | `vy = 0`; `MudSplash` at the surface per tile of body width |
| Gravity | -18.75 t/s² (in mud, also while jumping); out: jump -30 (A held, `vy > 0`), else -75 |
| Friction | in mud (20, 12), + 2.5 on x when on the mud floor; out (6, 4), + 2.5 on a floor |
| Run | +40 t/s² x facing (x 0.75 first 0.1 s, 0.9 to 0.25 s, on ground only) while `|vx| < 3` (mud), `< 6` (dry) |
| A on ground | jump: `vy = 25` |
| A off ground in mud | stroke: `vy += 18`; next stroke only after 0.25 s and a new press |
| Exit (no overlap) | gravity/friction back to dry; `MudSplash`; A = air dash |
| Draw | part below `mud top - 4 px` = flat black, snapped to 2 px |

**SinkingLog**

| State | Enter | Motion | Exit |
|---|---|---|---|
| REST | spawn, or RISE reaches rest | none (top = mud top + 8 px) | player feet land → BOB |
| BOB | feet set empty → not empty | `y = y0 - 4px * sin(PI t / 0.3)` | t = 0.3 s → SINK if feet, else RISE |
| SINK | after BOB with feet | -0.5 t/s | reaches rest - 1 tile → SUNK; feet leave → RISE |
| SUNK | min depth | none | feet leave → RISE; a new landing → BOB (from here, clamped at min) |
| RISE | no feet, below rest | +1 t/s | reaches rest → REST; feet land → BOB |
| Collision | solid block 3 x 0.5; riders carried unless in mud (then fall with mud gravity, cap 1.56 t/s) | | |

**LilyPad**

| Item | Value |
|---|---|
| Trigger | player feet BEGIN overlap of the 2 x 0.5 area with `vy <= 0`; nothing else |
| Effect | `vy = 25` (UP held: 40 after clamp), `vx` kept; behaviors ended; gravity -75 after |
| Anim | `bounce` 5 x 0.05 s once, then `still` (2 x 0.5 s); splash at pad center |
| Collision | none (not a block) |

**CanonHopper**

| State | Enter | Motion | Exit |
|---|---|---|---|
| STAND (ground or mud) | landing / SKATE end | none; faces the player; shot at 0.5 s (10 t/s, from center + (0.75 x facing, 0.25)) | 1 s → HOP |
| HOP | STAND end | `v = (5 x facing, 8)`, gravity -22.5, no friction | feet on ground and `vy <= 0`: on mud → SKATE, else STAND (`vx = 0`) |
| SKATE | HOP lands on mud | `vx *= exp(-3 dt)`, `vy = 0` | `|vx| < 0.25`, side hits a block, or feet on ground (then `vx = 0`) → STAND; off the surface edge → HOP |
| Frozen | freeze | `vx = 0` | thaw → previous state |
| Collision | body 1.5 x 1; stands on `MudSurface` (top = mud top); player cannot | | |

**Mud** (static)

| Item | Value |
|---|---|
| Fill | opaque cells, top row `surface` anim (4 x 0.2 s), others `under` |
| Silhouettes | every sprite (priority < PLAYGROUND 20) of a body inside, black below `top - 4 px` |
| Shots | pass through, silhouetted below the line |
