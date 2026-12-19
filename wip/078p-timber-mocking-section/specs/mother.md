# Mother MockingByte: mini boss behavior spec (branch 078p, #512)

A robot mother bird of the MockingByte family who guards a one-screen nest arena in the bayou part of Timber Woman's
stage. She shoots **feather fans**, **screeches** (camera shake, stuns grounded players, and calls real MockingBytes
into the arena nests), **drops poop globs** that leave **sticky white-and-black puddles**, and cleans them up herself
with **wing gusts** and **landings**. Players can also splatter a puddle by jumping out of it a few times.
The fight teaches one lesson: *stay mobile, keep the floor clean, hit her when she comes low.*

Units: 1 tile = 32 game px = `ConstVals.PPM`. Speeds are in tiles/s and gravity in tiles/s². Physics step: 1/150 s
(`Performance.MEDIUM`, `state/Performance.kt`). "New" means invented here, and the reason follows. Paths are under
`core/src/main/kotlin/com/megaman/maverick/game/`. Ideas from design C kept here: the great nest, the perch nests and
a routed defeat. Ideas dropped (the owner did not pick them): the MOCK replay sweep and the egg arc.

## 1. Code patterns to follow

| Pattern | Copy from |
|---|---|
| Mini boss class: `AbstractBoss(services, dmgDuration = DEFAULT_MINI_BOSS_DMG_DURATION, size = Size.LARGE)` (0.5 s hit invulnerability) | `TimberWalker.kt:75`, `ReactorMonkey.kt:102`, `AbstractBoss.kt:63` |
| Map placement: boss object with `mini=true` and `boss_key`; room `event=boss` + `object` ref; exit `Gate` with `boss_key` + `mini_boss=true` | `GlacierMan_v2.tmx` objects 298, 303, 305 (`PenguinMiniBoss`) |
| Fight plan: `miniBossPlan` (no health bar fill, no music change, `UnlockGate` after `AwaitBossDefeatEnd`). Add `MotherMockingByte.TAG` to the `null`-music list in `FightPlans.find` | `fights/FightPlans.kt:36-46, 62-79` |
| Intro in `ENTRANCE` with `isReady() = introDone` | `TimberWalker.kt:289` |
| Places come from object refs (`ground`, `left_wall`, `right_wall`, ...), read with `!!` | `docs/ways-of-working/levels.md`, `TimberWalker.kt:263-269` |
| Own damage table (2 per buster shot, weakness bigger) | `ReactorMonkey.kt:319-351` |
| Bonus damage while she is exposed: `ceil(dmg * 1.5)` | `ReactorMonkey.kt:153, 597` (`STUNNED_DAMAGE_SCALAR`) |
| Children destroyed on defeat | `PenguinMiniBoss.kt` `triggerDefeat()` |
| Eased glide between two points (speed min -> max -> min by distance to the midpoint) | `MockingByte.getSmoothSpeedByMidpointDist`, `HOVER_MIN_SPEED 4`/`HOVER_MAX_SPEED 12` |
| Stun all grounded players + camera shake | `MoonHead.kt:434-452` (`STUN_PLAYER`, `STUN_BOUNCE_IF_ON_SURFACE`, `SLAM_STUN_DUR 0.5`), `TimberWoman.groundPound()` |
| Push field on players (`Receivers.VELOCITY_ALTERATION`) | `SandstormZone.kt:190, 466` (`STORM_PUSH_SPEED 5.5`, `weather/StormPush.kt`) |
| Sticky surface contact rule | `world/contacts/rules/FeetSandRule.kt` (`SAND_FRICTION 1.15`, `ContactValues.kt`) |
| Shatter pieces | `MockingByteEggShatter` (5 pieces, `IMPULSES`, gravity -22.5) |
| Hard mode | `services.gameState.hardMode` (`ReactorMonkey.kt:377`, `TimberWoman.kt:498`) |
| Contact damage to players: one tag entry each | `players/PlayerDamageNegotiator.kt` (`TimberWalker 4`, `TimberWalkerChipWave 2`, `TimberWalkerLog 3`) |

## 2. Arena (`mother_room`, 16x14, one screen, gates locked)

```
    col 0123456789012345
row  0  ################   canopy ceiling (solid)
     1  #r            r#   r = return_position points of both byte nests (byte re-entry)
     2  #              #
     3  #     (MM)     #   great nest (decoration, 4x1.5), `nest_point` = her perch, top of the nest
     4  #     ~~~~     #   nest branch (decor, not a block: 8 tiles above the floor, out of reach)
     5  #  - - - - -   #   `high_line`: y of her FAN / POOP / LAND-aim hover (body bottom)
     6  #              #
     7  #              #
     8  #n            n#   n = MockingByteNest (rise 2), at the OUTER end of each perch
     9  #===        ===#   perches: pass-through branches, 3 wide, top 3 tiles above the floor
    10  \  _ _ _ _ _   \   `low_line`: y of her GUST hover (body bottom 0.75 tiles above the floor)
    11  \              \   \ = gates (left entry, right exit; rows 9-11 open, 3 tall like GlacierMan_v2)
    12  ################   `ground` (floor top at row 12); interior floor cols 1-14 = 14 tiles
    13  ################
```

- **Floor:** plain wood/dirt, no mud, so the poop is the only sticky surface and it reads clearly. 14 tiles wide:
  2 puddles (6 tiles) leave 8 clean tiles; 3 in hard mode leave 5, plus the perches.
- **Perches** (one-way up, cols 1-3 and 12-14, top at row 9): 3 tiles up, a normal jump from clean floor reaches
  them; a jump from poop does not (section 5). Players use them to get out of the poop and to shoot her at the
  low line and in mid-fan. Nest at the wall end (col 1 / col 14), so a player can stand on cols 2-3 / 12-13.
  Sleeping bytes deal contact damage, and players can shoot them in the nest (a counter).
- **Map object refs on the boss** (levels.md rule): `ground`, `left_wall`, `right_wall` (blocks), `nest_point`,
  `high_line`, `low_line` (points), `nest_1`, `nest_2` (the two `MockingByteNest` objects). Her spawn rectangle sits
  above the top of the room (intro fly-in start).
- **Placement:** a room of its own in the bayou section (the level designer picks where; for example after the room
  that brings the bytes back). The room before it holds the checkpoint.

## 3. Body, sprite, health, damage

- **Body: 2 x 1.75 tiles, `BodyType.ABSTRACT`** (flies through blocks, like `MockingByte`), no gravity. New, between
  `MockingByte` (1 x 1, sprite 1.5) and `PenguinMiniBoss` (2.5 x 3). Fixtures: BODY = DAMAGEABLE = body;
  DAMAGER 1.75 x 1.5 (a little smaller, so near misses read as misses).
- **Sprite: 4 x 4 tiles, 64 x 64 art px** (2 game px per art px), bottom-center on the body, drawn facing left and
  flipped for right. She is 2.7x the byte's sprite, so she reads as "mother" at once.
- **HP 30** (`ConstVals.MAX_HEALTH`), `healthPhases = 1`, behavior phase 2 at **HP ≤ 15** (50%, like
  `TimberWalker.LOW_HEALTH_RATIO`).
- **Damage taken** (own table, like `ReactorMonkey`): `Bullet`/`ProtoBuster` 2, `ChargedShot`/explosion 2 or 4
  when full, `PlayerSabreSlash` 2/4, **`Axe` 6 (weakness: Timber Woman's axe, `AXE_SWINGER`; 5 axes)**, and every
  other weapon in `BOSS_DMG_NEG` 2. During **PANT**: x1.5, rounded up (buster 3, charged 6, axe 9).
  Buster only: 15 hits (10 with PANT hits).
- **Damage dealt** (new `PlayerDamageNegotiator` entries): body 4 (= `TimberWalker`, `ReactorMonkey`),
  `MotherFeather` 2 (= `TimberWalkerChipWave`), `PoopGlob` 3 (= `TimberWalkerLog`). Bytes and bits keep their own.
  Puddles deal no damage.
- `canDamage` is off in `ENTRANCE` (AbstractBoss) and during the defeat.

## 4. States (full machine)

`glide(to)`: eased move from her center to the target center, speed 4 -> 12 -> 4 tiles/s (byte HOVER values).
In phase 2: 6 -> 14 (new, +2, faster without new art). The move ends when the center is within 0.25 tiles of the
target (the byte's epsilon). She always faces the targeted player (`FacingUtils.setFacingOf`), except in DROP.

| State | Pose (anim) | Duration / end | Motion | Effects |
|---|---|---|---|---|
| INTRO_FLY | `fly` | at `nest_point` | glide from her spawn (above the room) | none; controller off (mini plan) |
| INTRO_SCREECH | `screech_tell` 0.5 s, then `screech` 0.6 s | 1.1 s, then `introDone` | still | screech sound + shake at 0.5 s; **no stun**, no byte call |
| NEST_IDLE | `perch_idle` | 0.8 s (P2 0.5, `TimberWalker IDLE_DUR 0.7/0.45`) | still at `nest_point` | none |
| SCREECH_TELL | `screech_tell` | 0.7 s (hard 0.6) | still | chest puffs (the tell) |
| SCREECH | `screech` | 0.6 s | still | at start: `SHAKE_CAM` (0.5 s, interval 0.1, x 0.001, y 0.005 PPM = MoonHead slam), `STUN_PLAYER` `STUN_BOUNCE_IF_ON_SURFACE` 0.5 s, screech rings effect, **CALL** (section 6) |
| FAN_MOVE | `fly` | arrive | glide to (player x clamped to [left+2, right-2], `high_line`) | none |
| FAN_TELL | `fan_tell` | 0.5 s (hard 0.4; = byte `HOVER_DELAY`/`DIVE_DELAY`) | still | wings up, white flash frame |
| FAN | `fan_throw` | 0.3 s | still | spawn feathers at her center (section 7). P2: then `FAN_SHIFT` |
| FAN_SHIFT (P2) | `fly` | arrive | glide 3 tiles toward the room center | then FAN_TELL 0.3 s + FAN once more |
| POOP_MOVE | `fly` | arrive | glide to (player x, `high_line`) | skipped when puddles ≥ max |
| POOP_TELL | `poop_tell` | 0.4 s (hard 0.3) | still | tail up, squeeze |
| POOP | `poop_drop` | 0.3 s | still | spawn 1 `PoopGlob` at her bottom center. P2: second glob: POOP_MOVE again (re-aimed), tell 0.3, drop |
| GUST_MOVE | `fly` | arrive | glide to (x_g, `low_line`); x_g = center of the puddle nearest to her, else the room center, clamped to [left+2, right-2] | none |
| GUST_TELL | `gust` frame 1 held | 0.4 s | still | wings spread wide |
| GUST | `gust` | 1.2 s | still | push + sweep (section 8); `WHOOSH` per flap cycle |
| LAND_MOVE | `fly` | arrive | glide to (x_l, `high_line`); x_l = player x clamped to [left+1.25, right-1.25] | none |
| LAND_TELL | `land_tell` | 0.6 s (P2 0.4, hard -0.1) | still | legs and talons out, flashing |
| DROP | `drop` | touch `ground` | straight down at **14 tiles/s** (new: faster than `DIVE_SPEED 12` because it is vertical and has a long tell) | contact damage |
| LAND | `land` | 0.15 s | still on the floor | `THUMP` + small shake (as above); **splatter** every puddle that overlaps [x-1.5, x+1.5] |
| HOP (P2, once) | `takeoff` | 0.4 s | rise 3 tiles | re-aim x_l at the player, LAND_TELL 0.4 s, DROP, LAND |
| PANT | `pant` | 1.2 s (P2 0.9; hard 0.9/0.7) | still on the floor | x1.5 damage taken; contact damage stays on |
| RETURN | `takeoff` 0.2 s, then `fly` | arrive | glide to `nest_point` | none |

**Loop, phase 1 (HP 30-16), ~14 s:**
NEST_IDLE -> SCREECH_TELL/SCREECH -> FAN -> POOP -> FAN -> GUST -> LAND -> PANT -> RETURN -> (repeat).
**Phase 2 (HP ≤ 15), ~12 s:** the same order with faster glides, the double FAN (shift), the double POOP, and the
LAND + HOP + LAND before PANT. When HP crosses 15, she finishes the current state, then goes RETURN -> SCREECH
(the phase-change screech) and starts the P2 loop after it.

**Rules for fairness:** no new move starts while a `PoopGlob` falls; SCREECH never starts while a byte is in DIVE
(she waits in NEST_IDLE up to 1 s extra); the stun never comes with a projectile already in the air from her.
Each loop holds one GUST and one LAND, so the floor is cleaned at least once per loop.

**Hit windows per loop:** FAN tells (2 x 0.8 s at mid height: hit from a perch or with a jump shot), GUST (1.6 s
low: standing shots hit), PANT (1.2 s, x1.5). About 4.4 s per loop. Estimate for a first win with the buster: about
2.5 P1 loops + 2 P2 loops = **55-65 s**; with the axe about 25 s; a perfect buster run about 35 s.

## 5. Poop puddle system

Entities: `PoopGlob` (projectile) -> `PoopPuddle` (special). New contact rule `FeetStickyRule`.

**Glob.** Body 0.5 x 0.5 tiles (egg size), sprite 1 tile, gravity **-22.5** (`MockingByteEgg.GRAVITY`), start
velocity 0. Falls from `high_line` (about 7 tiles) in about 0.8 s; with the 0.4 s tell that is 1.2 s to step 1.5
tiles aside (0.25 s at a full run, 0.6 s in poop). It hits a player: 3 damage, splatter pieces, **no puddle**. It hits
`ground` (its bottom within 0.1 tiles of the floor top): becomes a puddle centered on its x. It hits any other block
(a perch): splatter, no puddle (puddles live only on `ground`, so the gust can always reach them).

**Puddle.**
- Sticky region: **3 x 0.25 tiles** on top of the floor (new: "large" = 3x Mega Man's 1-tile body; 0.25 = 4 NES px
  of goo). Sprite 3 x 0.75 tiles (frame 48 x 12 art px, the bottom 4 rows are the goo, the top rows hold bubbles
  and drips). Drawn **in front of** players, so the goo covers the boots (they read as stuck).
- Center clamped to [left+1.5, right-1.5]. A glob that lands on an existing puddle resets it to FULL
  and makes no new one.
- **Max puddles: 2** (hard 3). At the max, POOP is skipped.
- No lifetime: only the three clear-outs below (the owner's list) and her defeat remove a puddle.
- Affects **players only**: the rule filters to feet of player bodies. Bytes and bits fly (ABSTRACT, no ground
  contact); eggs fall through it (it is no block) and hatch on the floor as now; she splatters it when she lands.

**Stickiness** (its own constants in `ContactValues`, shared mechanics with the mud of `specs/bayou_terrain.md`,
written in parallel: if the mud spec adds a generic sticky fixture, the poop uses it with these values):

| Constant | Value | Meaning, compared with real code |
|---|---|---|
| `POOP_FRICTION_X` | **0.5** (x PPM = 16/s) | Ground: `STANDARD_RESISTANCE_X 6` + `Block.STANDARD_FRICTION_X 2.5` = 8.5/s. Sand: `SAND_FRICTION 1.15` x PPM = 36.8/s. With `RUN_IMPULSE 40` per 1/150 s step (`v_eq = a / (1 - e^(-f*dt))`): top run speed **about 2.6 tiles/s** in poop (sand about 1.2, normal 6 = `RUN_MAX_SPEED`). Set (not added), like the sand rule. |
| `POOP_FRICTION_Y` | 0 | No Y friction, so the jump effect does not depend on the step size. |
| `POOP_JUMP_SCALAR` | **0.7** | A jump that starts with feet in poop gets `JUMP_VEL 25` x 0.7 = 17.5. Height goes with v², so the jump is about **half height** (078: the mud has "about half the jump height"). New hook: `PlayerJump` init reads a body sense `FEET_ON_STICKY` + the scalar. It is enough to clear a 2-tile-tall threat and to be airborne for a screech, but not to reach a perch (3 tiles). |
| Ground slide | allowed | The same X friction, so the slide is short. Air dash leaves at full speed. |

**Splatter by jumps.** Each jump that **starts** in the puddle (any player; JUMPING begins while the feet touch it)
counts one. **`SPLAT_JUMPS = 3`** (hard 4). Look: FULL -> (1 jump) SPLASHED -> (2) THIN -> (3) SPLATTER. Each counted
jump spawns a small poop splash at the feet. New number: 3 jumps cost about 2 s, so this is a real option but slower
than waiting for her gust.

**Sweep by gust.** At 0.3 s into GUST, every puddle whose center is within **4.5 tiles** of her x goes SWEPT: no
longer sticky, slides away from her x at 5 tiles/s for 0.4 s while it blinks (0.05 s), then is gone.

**Splatter by landing.** At LAND, each puddle that overlaps [x-1.5, x+1.5] splatters at once.

**SPLATTER** (all causes): 0.24 s burst animation + 5 pieces with the `MockingByteEggShatter.IMPULSES` and gravity
-22.5 (harmless), `SPLASH_SOUND`; the stickiness stops on the first frame.

## 6. Screech and spawning the MockingBytes

- **Gameplay:** at release, every player whose feet are on a surface is stunned for 0.5 s and bounces back
  (`StunComponent`: `STUN_IMPULSE_X 2.5`, `STUN_IMPULSE_Y 2`). No damage. The counter is to be airborne at the
  release, after the 0.7 s chest-puff tell: the same rule as Timber Woman's ground pound in this stage, so the mini
  boss teaches it before the stage boss. From poop the half jump still gives about 0.5 s of air, so the counter
  works in poop too, but the timing is tighter (the poop and the screech work together, which is fair).
- **CALL (bytes):** she has the nests `nest_1`, `nest_2` (map `MockingByteNest`s, `rise 2`, `spawn_room` =
  `mother_room`, return positions at rows 1). On each SCREECH (not the intro one):
  1. A sleeping byte in a nest -> `call()` (wakes it: SLEEP -> AWAKEN 0.4 s -> LEAVE_NEST -> RISE -> 3 HOVERs with
     an egg on the 1st -> DIVE -> return to the nest nearest the player; today's behavior).
  2. Else an empty nest -> she spawns a new `MockingByte` there: `MegaEntityFactory.fetch(MockingByte::class)` with
     `BOUNDS` = the nest rect, `NEST` = the nest's `RectangleMapObject` (from her refs), `wake_on_call = true`, then
     `call()`. The nest pops a feather puff (spawn cue).
  3. Per screech: P1 up to **1** byte, P2 (and hard P1) up to **2**. `MockingByte.canSpawn` keeps the global
     `MAX_SPAWNED = 2`, so there are never more than 2 bytes alive. The arena starts with **no** bytes.
- **Small change to `MockingByte`:** spawn prop `wake_on_call` (bool, default false). When it is true, SLEEP ignores
  `AWAKEN_RADIUS 8` (in a 16-wide room every spot is within 8 tiles of a nest, so the bytes would never sleep) and
  wakes only by `call()`. Bytes that return to a nest sleep there and can be shot.
- Bytes and bits are culled on `GATE_INIT_OPENING` (`AbstractEnemy` cull events) anyway; at `triggerDefeat` she
  destroys every `MockingByte`, `MockingByteEgg`, `MockingBit`, `MotherFeather`, `PoopGlob` and splatters every
  puddle (Penguin pattern).

## 7. Feathers (`MotherFeather`, projectile)

- **Directions only in 45° steps** (art.md "No rotated pixels"). The aimed center = the one of 8 directions nearest to
  the vector from her to the targeted player. Fan = center, center ±45° (3 feathers). Hard mode P2: center ±45° ±90°
  (5). Directions that point up from `high_line` are dropped.
- Speed **8 tiles/s** (= `MockingBit.SPEED`). Body 0.5 x 0.5, sprite 1 tile (16 x 16 art). Damage 2.
- From `high_line` (7 tiles up) the S lane reaches the floor in 0.9 s, the diagonals in 1.2 s at ±7 tiles: there are
  wide safe gaps between the lanes; the P2 shift moves the lanes by 3 tiles.
- On a block: sticks for 0.5 s (no damage), blinks, then is gone. It leaves the camera: gone.
- Art: 3 drawn directions (E, SE, S); the others come from flips (H for W/SW, V for N/NE, both for NW).

## 8. Gust (wing flap)

- Push: a `VELOCITY_ALTERATION` fixture, 10 x 4 tiles centered on her x, from the floor up. It pushes players
  away from her x at **3 tiles/s** (new: about half of `STORM_PUSH_SPEED 5.5`, like the storm telegraph scale 0.5).
  A player who runs against it still moves (6 - 3).
- Sweep: section 5. Down-draft dust streaks on the floor at both sides (effect).
- She is low (body bottom 0.75 tiles above the floor), so standing buster shots hit her: this is the main safe
  window. Contact damage stays on.

## 9. Intro and defeat

- **Intro (ENTRANCE, controller off from the mini plan):** room locks -> she glides in from above to the great nest
  (about 1 s) -> INTRO_SCREECH 1.1 s (shake, no stun) -> `introDone` -> fight. About 2.2 s
  (`TimberWalker` intro: jump-in 1.1 + roar 1.2).
- **Defeat:** `spawnDefeatOrbs` is false (mini). `defeatDur = 2.5 s`: 1.0 s `defeat_fall` while she falls to the
  floor with `explodeOnDefeat` (as `TimberWalker DEFEAT_EXPLOSIONS_DUR 1`), a burst of 8 harmless feathers (one in
  each 45° direction, a decoration), then 1.5 s `routed`: a weak cry, she flaps up and off the top of the room, then
  `endDefeat()`. The mini plan then unlocks the gate. No item drop (AbstractBoss).

## 10. Hard mode (summary)

Max puddles 3; `SPLAT_JUMPS` 4; tells -0.1 s (FAN 0.4, POOP 0.3, LAND 0.5/0.3, SCREECH 0.6); PANT 0.9 (P1) / 0.7
(P2); the screech calls up to 2 bytes in P1 too; 5-feather fans in P2. HP and damage stay the same.

## 11. Sim contract (for the GIF kit)

| Entity / state | Start condition | Duration | Motion (tiles, tiles/s) | Spawns / effects | Next |
|---|---|---|---|---|---|
| Mother INTRO_FLY | room entered | to arrival | eased 4->12->4 from spawn to `nest_point` | - | INTRO_SCREECH |
| INTRO_SCREECH | arrived | 1.1 | 0 | t=0.5: shake | NEST_IDLE (fight) |
| NEST_IDLE | - | 0.8 (P2 0.5) | 0 | - | next in loop |
| SCREECH_TELL -> SCREECH | no glob falling, no byte in DIVE | 0.7 + 0.6 | 0 | t=0.7: shake 0.5 s; grounded players: stun 0.5 s, v=(2.5 away, 2); CALL 1 (P2: 2) byte(s) | FAN_MOVE |
| FAN_MOVE -> TELL -> FAN | - | glide + 0.5 + 0.3 | eased to (px clamped, high_line) | 3 feathers at 8, dirs = octant(player) ±45° | POOP_MOVE (P2: FAN_SHIFT, +3 tiles toward center, tell 0.3, fan) |
| POOP_MOVE -> TELL -> POOP | puddles < max | glide + 0.4 + 0.3 | eased to (px, high_line) | glob: v0=0, g=-22.5 (P2: x2, re-aimed, tell 0.3) | FAN, then GUST |
| GUST_MOVE -> TELL -> GUST | - | glide + 0.4 + 1.2 | eased to (x_g, low_line) | players in 10x4 box: +3 away; t=0.3: puddles within 4.5 -> SWEPT | LAND_MOVE |
| LAND_MOVE -> TELL -> DROP -> LAND | - | glide + 0.6 + fall + 0.15 | eased to (px clamped, high_line); fall straight down at 14 | at touch: thump shake; splatter puddles overlapping x±1.5 (P2: HOP 3 up in 0.4, tell 0.4, drop again) | PANT |
| PANT | landed | 1.2 (P2 0.9) | 0 | damage taken x1.5 | RETURN |
| RETURN | - | 0.2 + glide | eased to `nest_point` | - | NEST_IDLE |
| Phase change | HP ≤ 15 | - | - | finish state -> RETURN -> SCREECH | P2 loop |
| Defeat | HP 0 | 2.5 | fall 1.0 s, then fly up off screen | explosions 1 s; 8 feathers; clear all | gate opens |
| MotherFeather | FAN | until block/off screen | 8 tiles/s in its 45° direction | block: stick 0.5 s | gone |
| PoopGlob | POOP | until contact | g = -22.5 | player: 3 dmg, splatter; `ground`: PoopPuddle; other block: splatter | - |
| PoopPuddle | glob on `ground` | until cleared | 3 x 0.25 on the floor | players' feet: friction x 0.5*PPM (run ≈ 2.6), jump v x0.7; stages after 1/2/3 jumps | SWEPT (slide 5 tiles/s, 0.4 s) / SPLATTER (0.24 s + 5 pieces) |
| MockingByte (called) | CALL | today's cycle | AWAKEN 0.4, RISE 1 (rise 2), HOVER x3 (0.5 still + glide 4-12; egg on hover 1), DIVE 0.5 aim + 12 | egg g -22.5 -> MockingBit at 8 | sleeps in the nearest free nest until the next CALL |
| Player (reference) | - | - | run 6 (`RUN_MAX_SPEED`), jump v 25 (`JUMP_VEL`), body 1 x 1.5 | - | - |

Damage numbers: body 4, feather 2, glob 3; she takes 2 per shot (axe 6, full charge 4, x1.5 in PANT), 30 HP.

## 12. Art list (for Fable; NES palette, 2 sprite palettes per entity, drawn facing left, no rotation)

Family look: the MockingByte greys (black outline, dark grey, light grey, white) with a yellow eye and beak; robot
details (bolted wing joints, a visor brow, a steel tail fan). Second palette: the beak/eye/talon accent.

| Asset | Frames | Frame size (art px) | Timing | Content |
|---|---|---|---|---|
| `fly` | 4 | 64x64 | 0.08 loop | wing up, mid, down, mid |
| `perch_idle` | 2 | 64x64 | 0.3 loop | sitting in the nest, tail bob, blink |
| `screech_tell` | 2 | 64x64 | 0.15 loop | head back, chest puffed |
| `screech` | 2 | 64x64 | 0.08 loop | head forward, beak wide open, wings half open |
| `fan_tell` | 2 | 64x64 | 0.1 loop | wings raised high, 2nd frame white flash |
| `fan_throw` | 1 | 64x64 | 0.3 | wings swept forward and down |
| `poop_tell` | 2 | 64x64 | 0.1 loop | tail up, body squeeze |
| `poop_drop` | 1 | 64x64 | 0.3 | relieved face, tail down |
| `gust` | 3 | 64x64 | 0.06 loop | wings full spread, strong down-flap, low body |
| `land_tell` | 2 | 64x64 | 0.1 loop | legs and talons out, 2nd frame flash |
| `drop` | 1 | 64x64 | - | wings tucked, talons down |
| `land` | 1 | 64x64 | 0.15 | squash on impact |
| `pant` | 2 | 64x64 | 0.2 loop | sitting on the floor, beak open, steam puff from the vents |
| `takeoff` | 2 | 64x64 | 0.1 | crouch, push up |
| `defeat_fall` | 2 | 64x64 | 0.1 loop | ruffled, sparks, missing feathers |
| `routed` | 2 | 64x64 | 0.1 loop | clumsy flap, dazed eye |
| Great nest | 1 + front lip | 64x24 + 64x8 | - | huge woven nest of twigs and logger's rope; the lip is drawn over her feet |
| `MotherFeather` | 3 dirs x 2 | 16x16 | 0.1 loop | E, SE, S; flutter |
| Feather puff (spawn cue, defeat) | 3 | 16x16 | 0.06 | small burst of feathers |
| `PoopGlob` | 2 | 16x16 | 0.1 loop | white-and-black blob, wobble |
| `PoopPuddle` FULL / SPLASHED / THIN | 2 each | 48x12 | 0.25 loop | large white puddle with black swirls and a black outline; bubble frames; each stage thinner, with holes |
| Puddle SPLATTER | 4 | 48x24 | 0.06 | the puddle bursts up into blobs |
| Splatter pieces | 5 | 8x8 | - | white/black blobs (egg-shatter physics) |
| Jump splash | 3 | 24x16 | 0.06 | goo strands at the boots |
| Screech rings | 4 | 48x48 | 0.08 | 3 nested ")))" arcs that grow from the beak (flipped by facing) |
| Gust streaks | 2 | 32x16 | 0.06 loop | wind and dust lines along the floor, one at each side |

## 13. Sound list

| Event | Sound | Status |
|---|---|---|
| Screech (intro, SCREECH, phase change) | `mother_screech.ogg`: NES 2A03 squawk, rising then falling, ~0.6 s | **New** (nothing bird-like in `assets/sounds`). Stand-in until it exists: `MM2_MECHA_DRAGON_SOUND` (the roar of `TimberWalker`, `TimberWalker.kt:591`) |
| Defeat cry (routed) | the screech at a lower pitch, or a 2nd new short `mother_cry.ogg` | new (optional) |
| Feather fan | `ENEMY_BULLET_SOUND` | exists |
| Wing flaps (glide every 4th flap, gust each flap) | `WHOOSH_SOUND` | exists |
| Gust loop | `WIND_1_SOUND` | exists |
| Poop tell / drop | `BLOOPITY_SOUND` | exists |
| Glob lands -> puddle; splatter; jump splash | `SPLASH_SOUND` (splatter), `BRUSH_SOUND` (jump in poop, as sand splash) | exists |
| Landing | `THUMP_SOUND` | exists |
| Hit / defeat explosions | `ENEMY_DAMAGE_SOUND`, `EXPLOSION_2_SOUND` (AbstractBoss) | exists |

## 14. Work size

| Piece | Size |
|---|---|
| `bosses/MotherMockingByte.kt` (+ `FightPlans`, `PlayerDamageNegotiator` entries) | large |
| `projectiles/MotherFeather.kt`, `projectiles/PoopGlob.kt` | small each |
| `special/PoopPuddle.kt` + `FeetStickyRule` + `BodySense.FEET_ON_STICKY` + jump scalar in `PlayerJump` (shared with mud if possible) | medium |
| Decorations: screech rings, gust streaks, feather puff, splatter pieces, great nest | small |
| `MockingByte`: `wake_on_call` + `call()` | small |

**Risks:** the jump-scalar hook touches `PlayerJump`, which every player uses; keep it behind the sticky sense.
Stage bytes from earlier rooms are culled on `BEGIN_ROOM_TRANS`, so `MAX_SPAWNED` is free at the start of the fight
(check it in the play test). The byte's DIVE sprite turns freely (old art, kept as it is).
