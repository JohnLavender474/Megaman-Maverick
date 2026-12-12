# Design C: The Mocking Snag

**Pitch.** The loggers are notching the bayou's last giant dead cypress, and the flock that lives in it fights back
the way its name says: by *mocking* Mega Man. Chicks copy his jumps and runs, bytes replay the path he just took, and
at the crown the Mother Mocking Byte sings his own moves back at him, until the camp's cut drops the snag as the road
to Timber Woman.

## Room flow

```
                 [room13_crown 16x14]  --->  [room13_felled 32x14] ---> room14 (6) ---> boss_room
                 (Mother, gates lock)          down the felled trunk,
                        ^                      logging camp
                        |  right gate, rows 8-10
                 [room13_snag 16x42]  climb up inside the hollow snag (checkpoint 7 at its foot)
                        ^
                        |  right gate rows 7-9 -> left gate rows 37-39
[room12] --ladder--> [room13_hollow 48x14]  (spawn 5)
```

Total: 48 + 16 + 16 + 32 = 112 tiles wide (the snag is also 42 tall: three screens of climb).

## Rooms

### 1. room13_hollow (48x14): "Follow the leader"
- **Purpose:** teach the two new "mocking" ideas one at a time, on flat ground, in the morning mist.
- **Beats.** (a) cols 4-18: two copycat chicks (`B`) hop out by an empty low nest. When Mega Man runs right, they run
  right too, at half his speed; when he jumps, they jump 0.2 s later. (b) cols 21-23: a 3-wide bramble pit. If the
  player just *walks*, the chicks walk into the brambles and pop; if he jumps early, they hop the pit with him and
  stay a problem. The lesson lands without text. (c) cols 27-31: a 2-high mound with one more chick on top; jumping
  onto the mound makes it jump into you, so slide under or shoot it. (d) cols 33-45: the first **mocking byte**
  (nest at col 34, rise 2). It does its 3 hovers, then *retraces the path Mega Man ran during those hovers*,
  feathers marking the line first. A second bramble pit (cols 37-39) makes the player choose a line he can leave.
- **Counter:** chicks: walk them into pits, slide, or one shot. Byte: during the 0.5 s tell it hangs still (free
  shot); otherwise step off your old line (jump or turn back).
- **Curve:** 1 idea, then 1 idea + pit, then both together. No damage is forced.
- **Hard:** Bats at (24,4) and (40,5); a 4th chick at (26,9) so the first pit lesson has a straggler.

### 2. room13_snag (16x42): "Inside the snag" (mid checkpoint 7)
- **Purpose:** the set piece climb. The player climbs three screens up inside the hollow trunk while the flock defends
  its nests, and sees the loggers at work.
- **Beats.** Floor -> ledge (rise 3) -> branch -> nest ledge with a sleeping byte (col 13, row 31) -> ladder on the
  left wall -> health -> a `LumberJoe` on a ledge (col 12, row 21) chopping a notch into the trunk -> branch with a
  second byte -> high ledge -> pass-through exit platform -> right gate into the crown. Every jump is 3 tiles or less.
- **Showcase: breakable nests.** Every nest in this room takes one shot (or one axe) and falls. A sleeping byte in a
  falling nest wakes at once; a byte that finds **no free nest** after its dive now **flees** off screen for good
  (today it would loop HOVER/DIVE forever). So the room asks: spend shots on the nests to thin the flock for good,
  or climb fast and let them chase you. Replays reward the planner.
- **Infighting:** `LumberJoe` throws `Axe`, and `MockingByte`/`MockingBit.canBeDamagedBy` accept *any* `Axe` (code
  confirmed). Bait a byte's mock path across Joe's throw line and the logger does your work: the camp vs the birds,
  told in play, not text.
- **Counter:** vertical mock paths are easy to leave sideways; ledges are 5-7 wide for that.
- **Curve:** one byte awake at a time on the lower screen; two (MAX_SPAWNED) plus Joe in the middle; the top screen is
  a breather before the arena.
- **Hard:** Bats at (8,26) and (6,14); a `CanonHopper` on the first ledge (12,36).

### 3. room13_crown (16x14): "The Mother" (mini boss)
- **Purpose:** the climax of the section: a short NES mid-boss in one screen, gates locked until she is routed.
- **Layout:** flat floor, two 3-wide perches (row 7), her great nest at center top, one sleeping byte on each perch.
- **Pattern loop:** CALL (wakes the perch bytes) -> EGG ARC (3 eggs, they hatch Bits) -> MOCK SWEEP (she replays your
  last 1.5 s of path at 1.5x, feathers mark it first) -> PANT on the nest (open beak, free hits). Below half HP she
  records 2.0 s and sweeps twice (the 2nd sweep replays where you dodged the 1st: you are dodging yourself).
- **Counter:** keep moving in a shape you can leave: run, jump to a perch, drop off the other side. Hit her in PANT.
- **Hard:** perches shrink to 2 tiles; CALL wakes both bytes at once; sweep at 1.75x.

### 4. room13_felled (32x14): "Timber!"
- **Purpose:** payoff and cool-down. After the rout, the camp's last cut drops the crown; the player runs down the
  felled trunk (wood planks) over a bramble floor, into the logging camp, then right into room14 (rows 9-11).
- **Beats:** chicks on the trunk (final exam of "walk them off the cut gap", cols 10-11); one mocking byte over the
  gap; the camp fort (wood pillar + `CannoHoney`/Scanner, kept from today's room13 as a nod), a `LumberJoe` and a
  `CanonHopper` at the gate.
- **Hard:** an `AxeJoe` on the fort top in place of the CannoHoney; a Bat at (11,4).

## New and changed behaviors

1. **MockingByte MOCK state** (`MockingByte.kt`, **medium**). Opt-in by a spawn property `mock=true` (other stages
   unchanged). New state between the 3rd HOVER and DIVE:
   - RECORD (during the hovers): sample `targetPlayer` center every 0.1 s into a ring buffer of 12 points (1.2 s).
   - MOCK_TELL 0.5 s: still, squawk frame; spawns a `MockingFeather` at every 2nd sample (the telegraph).
   - MOCK_FLY: fly to sample 0 at 12 tiles/s, then follow the samples at 1.25x the recorded speed (each 0.1 s segment
     in 0.08 s); then a straight exit at 12 tiles/s in the last segment's direction, into the existing
     off-screen -> nest-return logic. If the player did not move (< 1 tile total), skip to today's DIVE.
2. **Byte with no free nest flees** (`MockingByte.kt`, **small**): `DIVE -> HOVER` when `!hasNest()` becomes
   "destroy after `DIVE_OUT_OF_BOUNDS_DUR`" (no points/drops).
3. **Breakable MockingByteNest** (`MockingByteNest.kt`, **medium**): property `breakable=true`; add a body with a
   DAMAGEABLE fixture (1.5 x 0.75 tiles), 1 hit from any weapon or `Axe`; on hit: falls with gravity -22.5 (like the
   egg), shatters in the egg's 5-piece style on a block, wakes its sleeping owner (owner -> LEAVE_NEST), clears
   `owner`, and is gone from `findNewNest()`.
4. **BabyMockingByte "copycat chick"** (new enemy, `entities/enemies/BabyMockingByte.kt`, **medium**). Art exists
   (2 frames). Body 0.5 x 0.5 tiles, sprite 1.5 tiles, gravity -30, HP 1, contact damage 2. States: NESTLED (in a
   nest, 2-frame idle) -> HOP_DOWN (player within 6 tiles) -> MIMIC: reads the player 0.2 s late from a small input
   buffer: player starts JUMPING -> chick jumps (14 tiles/s, about 3.3 tiles high); player runs left/right -> chick
   runs the same way at 3 tiles/s; player stops or slides -> chick stops (crouch frame). Never turns to chase. Max 4.
5. **MotherMockingByte** (new mini boss, `entities/bosses/`, `AbstractBoss` with `mini=true` and `boss_key`, placed
   like `PenguinMiniBoss` in `GlacierMan_v2.tmx`; **large**). Body 2 x 2 tiles, sprite 4 tiles, HP 28 (the standard
   bar). States: PERCH (0.8 s), CALL (1.0 s; tells up to 2 nests of the room to wake their bytes), EGG_ARC (3
   `MockingByteEgg` with impulses aimed 3 tiles left, at, and 3 tiles right of the player), MOCK_TELL (0.6 s,
   feathers), MOCK_SWEEP (replays 15 samples = 1.5 s at 1.5x; below 14 HP: 20 samples, twice), RETURN (from the
   return position nearest the player, like today's RETURN_TO_NEST), PANT (1.2 s, beak open). Defeat: "routed" (flies
   off screen with a cry, no explosion), gates open. Reuses the byte's recorder as a shared helper (`MockRecorder`).
6. **MockingFeather** (new decoration, **small**): falls at 0.5 tiles/s with a 2-frame sway, gone after 1.5 s.

Total code size: **large** (2 new enemies/bosses, 1 decoration, 2 changed classes).

## Art needs (bayou "logging camp eats an old bayou" direction, NES palette, 2 px grid)
- MockingByte: a `mock` squawk frame (beak open, eyes flash), 2 frames of 24x24.
- BabyMockingByte: add jump and crouch frames (24x24 each) to the 2 existing frames.
- MotherMockingByte: 48x48 frames: perch (2), call (2), throw (2), sweep (2; one horizontal pose, flipped, so no
  free-angle turns), pant (2), routed (2). 2 sprite palettes: dusk-purple body, bone-white chest.
- MockingFeather: 8x8 NES px, 2 frames. Broken-nest pieces: reuse egg shatter style in nest brown.
- Snag interior tiles: hollow-trunk bark wall (inner side), split-wood ledges, the fresh axe notch with sawdust, the
  great nest (64x32). Felled trunk top (cut rings at each end) and the camp's cut stump face.

## Risks
- MOCK paths through walls: bytes are `BodyType.ABSTRACT`, so they pass through blocks; fine in open rooms, but in the
  snag a path can come from inside a wall. Mitigation: ledges stay open on one side; feathers show the line first.
- Chicks reading player input: must use Megaman behaviors (JUMPING) and run velocity, not raw keys, for co-op
  (`targetPlayer`). With 2 players each chick mimics its nearest player.
- A mini boss right before the stage boss may feel long: the crown fight is short (28 HP, ~40 s), and room14 is still
  the checkpoint.
- Breakable nests change nest-sharing code that the live map relies on; behind `breakable=true` only.

## Hooks
- **room12:** unchanged. Its top ladder (col 2 of room13 today) lands in `room13_hollow` col 2; spawn `5` at col 4.
- **room14:** unchanged. `room13_felled` right gate at rows 9-11 with floor row 12, same as today's room13 exit.

## Signature moment: art brief (for the NES mockup)
Single screen at the crown of a dead cypress at golden morning, mist under the branches. Center top: a huge woven nest
of twigs and logger's rope, and the Mother Mocking Byte (dusk-purple, bone-white chest, yellow eye, 4 tiles tall)
mid-sweep, wings swept back, flying low along a dotted line of falling pale-pink feathers that traces an arc from the
floor up to the left perch: the exact jump Mega Man made a second ago. Mega Man is in mid-air off the other side of the
perch, leaping clear of his own ghost path, buster aimed back at her. On each perch a small nest; a grey Mocking Byte
squawks awake on one, an egg cracking on the floor below. Far right, through the branches, a logger's axe bites into
the trunk, chips flying. NES palette only, black outlines, 2 px pixel grid, at most 4 background palettes.
