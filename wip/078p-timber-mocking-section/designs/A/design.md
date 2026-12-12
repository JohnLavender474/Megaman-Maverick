# Design A: "Pecking Order"

**Pitch.** There is no new code: the nests are the level. Three bayou rooms take the MockingByte's own rules (the
8-tile wake, `rise`, the egg that hatches on the first block under the nest, "fly home to the free nest nearest the
player", the 2-alive cap) and make them a threat you can read and steer. The section ends when you lure the flock
into a LumberJoe's axes.

The idea in one line: **you don't place enemies, you place landing pads.** Two bytes follow you through each room,
nest to nest. Each empty nest is a turret that turns on only when a byte lands in it. Where the nest sits decides
where its egg hatches, and where its return positions sit decides where the byte comes from on its way home.

## Room flow

```
            room13b "The Snag" (16x28, one tall room)
           +--------+
           |      ->|--> room13c "The Rookery" (48x14) --> room14 (unchanged) --> boss_room
           |  climb |      [5b]  dud-nest pit   lure nest + LumberJoe deck   step down
room13 "Misty Hollow" (32x14)
[5] ladder from room12 -> sky nest -> skimmer stump -> fallen log ->|
```
Total: 32 + 16 + 48 = 96 tiles wide (76 today), plus one climb screen. Gates are LEFT/RIGHT only (the co-op rule in
`levels.md`). The only vertical gate is the existing ladder up from room12.

## Rules this design uses (all checked in code)

| Rule | Value | Where |
|---|---|---|
| Wake when a player overlaps a circle around the byte | `AWAKEN_RADIUS = 8f` | `MockingByte.kt` |
| Rise by the nest's `rise` (default 2). `RISE_DUR = 1 s` with eased speed 1-8 caps the real rise at about 3.7 tiles | `riseAmount`, `RISE_DUR` | `MockingByteNest.kt`, `MockingByte.kt` |
| Egg spawns 0.1 s into hover 1, 0.5 tile under the byte, with no x speed, so **it falls straight down the nest column** | `HOVER_DROP_EGG_*`, `dropEgg()` | `MockingByte.kt` |
| The egg hatches a MockingBit on any block or on the player | `hitBlock` / `onDamageInflictedTo` -> `explodeAndDie` | `MockingByteEgg.kt` |
| **One-way platforms do not stop eggs**: `CollideDownOnlyBlock` has `NO_PROJECTILE_COLLISION` | fixture label | `CollideDownOnlyBlock.kt`, `ProjectileRules.kt` |
| The bit flies straight at the player's position at spawn, 8 tiles/s, through blocks (ABSTRACT body) | `SPEED = 8f` | `MockingBit.kt` |
| The dive leaves the camera. After 1 s off camera the byte takes the **free nest nearest the player** (any nest in the room), then the **return position of that nest nearest the player**, and flies in a straight line to the nest. It hurts on contact the whole way | `findNewNest()`, `RETURN_TO_NEST` | `MockingByte.kt` |
| Max 2 bytes alive. A spawn that the cap rejects stays disarmed until its spawn rectangle leaves the view and comes back | `MAX_SPAWNED = 2`, `onSpawnRejected -> release` | `MockingByte.kt`, `Spawner.kt`, `SpawnerForBoundsEntered.kt` |
| Any `Axe` hurts bytes and bits. `DamageRule` asks for `canBeDamagedBy && canDamage`, and an axe's `canDamage` only skips its owner | `canBeDamagedBy` override | `MockingByte.kt`, `MockingBit.kt`, `IProjectileEntity.kt` |
| LumberJoe throws 3 axes, then a 1.75 s cooldown. Each axe lobs at the player's feet: vy = 20 + dy, gravity 56.25, so the arc peaks about 2-3 tiles over his head | `throwAxe()`, `AxeTrajectory.GRAVITY` | `LumberJoe.kt`, `AxeTrajectory.kt` |
| Enemies are culled at `BEGIN_ROOM_TRANS`, and nests are culled when their `spawn_room` is left, so each room starts with a new flock | `cullEventKeys` | `AbstractEnemy.kt`, `MockingByteNest.kt` |
| `hard_mode_only` (and `normal_mode_only`) works on any entity, nests included | `canSpawn` | `MegaGameEntity.kt` |

## room13 "Misty Hollow" (32x14): learn the column

- **Purpose.** Teach the three facts: the egg falls straight down the nest column, the hatch height decides the
  bit's angle, and bytes re-nest ahead of you.
- **Beats.** (1) N1 at (13,3), `rise=3`, over open floor. Its egg hatches on the floor, so the bit flies flat at you:
  jump it or shoot it. (2) **The skimmer** N2 sits on a 1-tile stump at (20,8) with `rise=1`. It hovers low, and its
  egg hatches on the stump at point blank. Its *only* return position is r(30,8), at chest height just off the right
  edge, so each time it comes home it skims the floor at you: a horizontal strafe made only of a return position.
  (3) A fallen log (solid, row 7) with a one-way moss branch over it, and the empty nest n3 (25,2) on the branch.
  The egg drops through the branch and hatches on the log, so the bit comes down at an angle. n3 is the first
  landing pad ahead of you: after a dive, a byte moves there because it is now the free nest nearest you.
- **Curve.** One threat at a time, flat ground, 2 bytes.
- **Hard.** A `Bat` at (16,2). An extra empty nest at (6,3) over the ladder top (`hard_mode_only`): it pulls a byte
  back behind you while you fight the skimmer.

## room13b "The Snag" (16x28, one tall room): the flock comes up the shaft

- **Purpose.** In a vertical room, "the egg falls down the column" becomes the threat itself. Solid ledges are
  umbrellas (eggs hatch on them), and one-way branches are not.
- **Beats.** Climb floor 24 -> ledge 21 -> branch 18 -> ledge 15 -> ledge 12 -> exit ledge 10. Each jump is 3 rows up
  and at most 3 tiles across; wall jumps also work.
  Sa (12,20) sits on the first ledge, so its egg falls back onto that ledge and **seeds the step you need** with a
  bit. Sb (3,17) sits on the one-way branch over the open left shaft: its egg falls through the branch and past you,
  hatches on the floor, and **the bit comes up at you**. Counter: wait on a solid ledge, not on the branch.
  The empty nests Sc (13,14) and Sd (3,5) are ahead of you. Their return positions are **in the bramble pit at the
  bottom** (r row 24), so a byte that goes home flies straight up the shaft from below the screen. Sd's line runs up
  the left side through ledge 12: watch the bottom edge and step off columns 3-5.
- **Curve.** The climb is easy; the reading is what is hard. 2 bytes and 3 empty nests.
- **Hard.** Se (12,3) on the high branch gets a `hard_mode_only` MockingByte with its own `hard_mode_only` nest (so
  in normal mode no byte refers to a nest that does not exist). A `Bat` at (2,11).

## room13c "The Rookery" (48x14): steer the flock

- **Purpose.** The payoff: since you know where bytes land, you choose where they land.
- **Beats.** Mid checkpoint `5b` at (3,9). (1) **Dud nest.** A bottomless pit (cols 14-17, `Death` instant 1.5
  tiles under the room) with the empty nest n(16,3) above it. An egg from that nest falls out of the room and never
  hatches. Wait at the pit lip when a byte comes home and it takes the dud. R1 (22,4) on a one-way branch drops its
  egg onto your landing spot: cross the pit early or late, not just after it wakes. (2) **Lumber Lure.** LumberJoe
  (34,5) stands on a wooden deck and faces left. The lure nest n(28,5), `rise=2`, is inside the band where his axe
  arcs pass. Stand near the lure nest when a byte dives, and it homes there, rises into the arc and is chopped
  (infighting). The bits it hatches cross the same arc. R2 (39,2) behind the deck drops eggs on the deck stairs, and
  its bit comes over Joe's head. (3) A quiet step down to floor 12 and the gate into room14.
- **Curve.** The most enemies and the most choice. Killing a byte is optional: the flock is always two, and you
  choose whether it is the same two (the cap rejects later spawns while two are alive).
- **Hard.** A second LumberJoe on the ground at (10,9), before the pit. His axes also clear the dud nest. A `Bat`
  at (26,2).

## Code changes

**None.** Properties used: `MockingByteNest.rise` (float) and `return_position_N` (object refs), read in
`MockingByteNest.onSpawn`. `MockingByte.nest`, read in `MockingByte.onSpawn`. `spawn_room`/`spawn_type` on nests,
read by `SpawnersLayerBuilder`. `hard_mode_only`, read in `MegaGameEntity.canSpawn`. Blocks: plain blocks and
`CollideDownOnlyBlock` (one-way branches). `Death` (instant) for the pit and the brambles. `Ladder`, `Gate`, and
player spawns (`5b` sorts between `5` and `6` in `PlayerCheckpointManager`).

## Art needs (bayou direction, 078f)

- Moss-hung one-way branch tile (cypress limb, 2 px grid), 3-8 tiles long, left and right caps.
- A fallen cypress log with a root ball (3x2 decor + collision), and a 1-tile stump top for the skimmer perch.
- A dead snag trunk column for room13b (2 tiles wide, tileable, with knotholes behind the nests).
- A bramble pit tile (recessed) and a lumber deck/stairs tileset with plank edges for the LumberJoe deck.
- Optional: use the unused `Enemies1/MockingByte/nest.png` for perched nests on branches.

## Risks

- **Cap rejection.** A rejected byte spawn stays disarmed until it leaves the view. In room13c R2 may not appear if
  R1 and a room13c byte are both alive. That is by design (the flock stays two), but say it in the play check.
- **The lure depends on timing.** Joe's arcs aim at your feet, so the hit is likely but not certain. Tune it in Tiled
  by moving n(28,5) by ±1 column, or `rise` 1-3.
- Return positions in the pit (room13b) are on screen when you are low. That is fine (the bytes burst out of the
  brambles), but check that it reads.
- Eggs from the dud nest are culled out of the camera (default projectile culling). Check that none hatches on the
  `Death` sensor (sensors are not blocks).
- room13b goes 14 rows above room13, so room13c, room14 and boss_room move by (+20, -14) tiles. That area of the map
  is empty (checked: rooms at x 398-506, nothing above row 35). Move the background objects with them.

## Hooks

- **room12 -> room13:** unchanged. The ladder at col 2 comes up through the bottom gate, and spawn `5` is at (4,9).
- **room13c -> room14:** the floor steps down to row 12 and the gate is at rows 9-11, which match room14's left
  gate (rows 9-11, floor row 12). room14 and its spawn `6` are unchanged, only moved.

## Signature moment (art brief for Claude Fable)

NES-style mockup, one 16x14 screen of room13c at golden late afternoon in the old bayou. On the left, Mega Man is in
mid-jump over a small grey MockingBit that has just hatched from a cracked egg on the mossy ground. Shell shards fly
out in five pieces. In the middle, a moss-hung cypress limb holds an empty twig nest. Just above it, a white-and-grey
MockingByte bursts apart in a ring of white explosion puffs: a spinning double-headed axe has cut through it in
mid-hover. On the right, on a raised deck of fresh-cut logs, a LumberJoe in a red shirt and blue cap is in his
follow-through, faces left, and has no idea what he just did. Behind him, cypress trunks with hanging Spanish moss,
a dead snag with a second nest high up, and light mist at ground level. Palette: NES olive, moss green, plank
orange, sky deep blue-black. Every edge on a 2 px grid. The mood is "I set that up".
