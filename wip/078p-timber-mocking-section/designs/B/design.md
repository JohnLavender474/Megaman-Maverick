# Design B — "Gator Hollow"

**Pitch.** The old bayou fights back. The MockingBytes stop being birds that swoop at you on flat ground: you meet them
while the mud slows you down and halves your jump, while a lily pad sinks under your feet toward the brambles, and on a
log flume where every miss sends a byte to the next snag nest *ahead* of you.

## Room flow

```
 room12 (cave shaft)
    | ladder up (x2)
 [room13a  Mist Shallows 48x14] --gate rows 7-9--> [room13b  The Flume 60x14] --gate rows 7-9-->
 [room13c  Stilt Fort 32x14] --gate rows 9-11--> room14 (spawn 6) -> boss_room
   spawn 5 at x4, mid checkpoint at x44 of 13a          high route (stilts) / low route (bog) rejoin at the fort
```

Total 140 tiles wide (today: 76). Layout: `layout.txt`; renders: `renders/` and `renders/grid/`.

## How the birds really behave (the rules this design is built on)

From `MockingByte.kt`: wakes when a player is within `AWAKEN_RADIUS = 8` tiles; rise by the nest's `rise` in 1 s;
HOVER x`HOVER_TIMES_BEFORE_DIVE = 3` (0.5 s still, then glide to where the player *was*, 4-12 tiles/s; the egg drops
0.1 s into the 1st hover); DIVE: 0.5 s aim, then a straight line at 12 tiles/s; 1 s off camera, then `findNewNest()`
takes the free nest of the room **nearest the player** and the byte re-enters at that nest's return position nearest
the player. `MAX_SPAWNED = 2`. Egg: gravity -22.5, hatches a MockingBit on a block or on the player; the bit flies
straight at the player at 8 tiles/s. Axes (`Axe`) hurt bytes and bits whoever threw them.

From the set-piece code: `FeetRiseSinkBlock` sinks while a player's feet are on it (`fall`, `min`) and rises back
(`rise`, `max`) — a lily pad. `Cart` is a 2x1 block with gravity that speeds up (+8 tiles/s², max 8) while a player
stands on it, turns at a wall, and **kills any enemy it rams while moving** (`killEnemyIfMoving`) — a flume log.
Water halves run speed (`WATER_RUN_MAX_SPEED_SCALAR = 0.5`) and gives swim; mud is Water minus swim, with heavy gravity.

## room13a — Mist Shallows (48x14): learn the mud and the pads

- **Purpose:** teach each bayou rule with one byte at a time; morning mist.
- **Beat 1 (x0-13):** the ladder from room12 comes up at x2, spawn `5` at x4. The cypress nest at x13 is 9 tiles away,
  so the byte stays asleep until you walk. Dry ground: the plain byte pattern (rise, 3 hovers, egg, dive) once.
- **Beat 2 (x14-25), mud + dive:** a waist-deep mud pool (rows 10-11, floor row 12; a sunk stump at x21 is the 1-tile
  step out). The nest on the snag at x24 wakes while you wade at half speed with half a jump. The counter: wait on the
  bank until it has dropped its egg and dived (it aims where you are, so bait the dive from dry ground), then wade.
  An egg that lands in the mud floats there (tweak 3) and the bit pops out *low*, so you cannot jump high over it in
  mud: shoot it.
- **Beat 3 (x26-41), lily pond:** deep mud over brambles (row 13). Four 2-tile lily pads (`LilyPad`, sink 1 tile/s,
  `min` 2 tiles: in 2 s a pad you stand on is 2 tiles deep in the mud, where your half jump barely clears the next pad, one tile above the brambles). The empty nest `n` at x34 is where the
  byte of beat 2 hops after its dive (nearest free nest to you) — it comes back over the pond. Its egg hits a pad and
  hatches *on* your stepping stone. The counter: keep moving pad to pad; never stand under the hover point.
- **Bank (x42-47):** mid checkpoint at x44 (plain ground, x45 plain too for player 2).
- **Hard mode:** a `Bat` at x33 row 3 over the pond (`hard_mode_only`).

## room13b — The Flume (60x14): the chase

- **Purpose:** the signature ride. Speed versus birds that leapfrog.
- **Beat 1:** a wooden flume with a mud channel (row 9 upper, row 11 lower). The `FlumeLog` (a `Cart`) waits at x6-7
  against the back lip (x5). Stand on it and it speeds up to 8 tiles/s.
- **Beat 2, snags:** five snag nests along the flume (x13 N, x22 n, x31 N, x41 n, x49 n), all with `hovers = 1`
  (tweak 2): rise, one hover (egg), one glide, dive. A byte that misses goes off camera and, 1 s later, takes the free
  nest **nearest you** — which on a ride is a nest just ahead — and comes back in from a return point `r` in the
  canopy ahead. So two bytes keep chasing you down the whole flume with no new code. Eggs float on the channel
  (tweak 3) right in the path of the log: you hop the hatchling or shoot it.
- **Beat 3, the drop (x24):** the channel drops 2 tiles; the log falls (Cart gravity) and lands in the lower channel.
- **Beat 4:** `LumberJoe` on a cypress shelf (x35-38, row 6) throws axes across the flume; his axes also kill bytes in
  the crossfire. A `CanonHopper` sits in the lower channel at x44: stay on the log and it is rammed (Cart kill), or
  jump off into the mud and fight it slowly. A byte that dives into the front or back of a moving log dies the same way.
- **End:** the log hits the bank at x54 and stops; a 1-tile step up to the gate.
- **Counter play:** jump at the moment of the dive (the dive aims at where you are, the log carries your landing
  point forward). Falling off = wading in mud at half speed behind your log.
- **Hard mode:** `hard_mode_only` MockingBytes on the empty nests x22 and x41 (still at most 2 alive), a `Bat` at x26.

## room13c — Stilt Fort (32x14): the birds and the loggers

- **Purpose:** the finale: two routes over a waist-deep bog to the fort of the old section.
- **High route:** one-way stilt walkway (x7-9 row 7, x12-15 row 6) with `LumberJoe` on it: dry, full jump, but you
  fight LumberJoe while bytes from x10 and x17 dive at you. **Low route:** the bog (x5-18), slow, under the bytes,
  but LumberJoe's axes from above can hit the bytes for you. Both rejoin at the stump step (x19) into the fort.
- **Fort (x19-31):** `CannoHoney` (+ its `Scanner`) under the roof; crates at x28-29 as cover; gate rows 9-11.
- **Hard mode:** an `AxeJoe` on the fort floor at x24 (`hard_mode_only`).

## Difficulty curve

One byte on dry ground -> one byte while slowed -> a byte plus sinking footing -> checkpoint -> two bytes chasing on a
moving platform -> bytes plus loggers with a route choice -> pre-boss hall.

## Code changes

1. **Mud water** (medium, ~30 lines, 4 files). `Water.kt` onSpawn: `mud = spawnProps.getOrDefault("mud", false)`;
   `IWater`: `fun isMud() = false` (Water overrides). `PlayerBody.kt` water `BEGIN` (line ~190): if any contact water
   is mud, `player.gravityScalar = MUD_GRAVITY_SCALAR` (2f: jump height ∝ 1/gravity, so about half) instead of
   `waterGravityScalar`. `PlayerAButton.kt` (`offGroundAButtonTask`, `aButtonTaskOnWater`, `updateAButtonTask`): no
   `SWIM` while in mud. Slower run already comes from `maxRunSpeed` (x0.5). A `MUD` `SplashType` (or reuse `SAND`).
   `QuickSand` stays the hazard that sinks.
2. **Nest `hovers`** (small, 3 lines). `MockingByteNest.onSpawn`: `hovers = spawnProps.getOrDefault("hovers", 3, Int::class)`.
   `MockingByte.shouldDive()`: `hoverTimes >= (getNest()?.hovers ?: HOVER_TIMES_BEFORE_DIVE)`. The egg still drops on
   hover 1. A byte that nest-hops takes the hovers of its new nest.
3. **Egg floats** (small, ~15 lines). `MockingByteEgg`: add a `WATER_LISTENER` fixture; on water contact `BEGIN`, zero
   velocity and gravity, start `FLOAT_DUR = 0.5f`, bob the sprite 2 px; when it ends, `explodeAndDie()` (hatch). The
   bit then flies from the surface. `hitBlock` and `onDamageInflictedTo` stay as they are.
4. **LilyPad** (small-medium, ~60 lines). `LilyPad : FeetRiseSinkBlock` with a sprite, like `InfernoChainPlatform`;
   map props `fall`, `min`, `rise`, `max` (already read by the parent). Pads use `fall=-1 min=2 rise=2`.
5. **FlumeLog** (small, ~10 lines). Reuse `Cart`: property `type=log` picks the log region; optional `drift` (float)
   keeps a minimum speed with no rider. Body, gravity, turning and ramming stay as in `Cart`.

Total: **medium** (two small enemy tweaks, one new tiny entity, one Water property, one Cart skin).

## Art needs (bayou direction, NES palette, 2 px grid)

Mud water tiles (surface 2-frame ripple + body), mud splash; lily pad sprite (2 tiles, float + half-sunk with bubbles);
flume log sprite for `Cart` (3x1 tiles drawn, 2-frame bob) and flume plank/trough tiles; cypress knees, dead snags with
moss, hollow trunk; bramble floor under the mud; stilt walkway posts; morning mist background band in room13a.
Optional: `BabyMockingByte.png` and the unused `nest.png` as decoration in nests.

## Risks

- `Cart` falls at most 6 tiles/s (`MAX_VEL_Y`) while Mega Man falls faster: on the drop he must land back on the log.
  Play-check; else make the drop a 45° slope.
- `Cart` is culled out of camera and respawns at its spawn: a player who falls off and wades far may have to go back
  for it. Wading is slow, so keep the ride short (48 tiles of flume).
- `CanonHopper` may hop out of the channel; the ram is then a plain fight.
- Mud gravity must reset on `END` like water does now; check that ladders and air dash out of mud behave.
- Nest-hopping can stack both bytes ahead of a fast rider; `MAX_SPAWNED = 2` keeps it fair.

## Hooks

- **room12:** unchanged; its top gate at x2 enters room13a's bottom gate at x2 and ladder x2 (as today).
- **room14:** room13c's right gate (rows 9-11, floor row 12) matches room14's left gate. In the TMX, room13 becomes
  room13a and room13b/13c are added to its right; room14 and boss_room move 64 tiles right. Spawn 5 stays the
  section start; the mid checkpoint needs a name that sorts between `5` and `6` (e.g. `5b`), or renumber room14.

## Signature moment — art brief for the mockup

One NES screen (256x224, shown 2x) inside The Flume in gold morning light through mist. Mega Man crouches on a
round cypress log riding a brown mud channel in a wooden flume, a white wake behind the log. Above-right, a dead snag
wrapped in grey moss holds a twig nest; a MockingByte has just burst out of it, wings up, and a speckled egg falls
toward the channel in front of the log, where a second egg already bobs on the mud, cracking, a tiny MockingBit
spinning out of it. Behind Mega Man a second byte comes in low from the canopy, already turned into its straight-line
dive. Dark cypress trunks and hanging moss frame the top; the flume's planks and the bramble shadows fill the bottom.
Palette: mud browns (503000, AC7C00), moss greens (005800, 58D854), mist (BCBCBC), sky gold (F8B800) — max 4 background
palettes, 3 colors + transparent per sprite palette.
