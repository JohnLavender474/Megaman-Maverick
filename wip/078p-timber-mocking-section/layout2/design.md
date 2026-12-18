# Layout 2: the new end of Timber Woman (the muddy bayou, Mother MockingByte, the boss)

Owner direction: `../BRIEF2.md`. Element specs this layout uses: `../specs/bayou_terrain.md` (mud, `SinkingLog`,
`LilyPad`, CanonHopper on mud), `../specs/gator.md`, `../specs/mother.md`. Jump math: `jumps.md`. Grid:
`layout.txt` (`layout_slices.txt` = room14 cut into three readable parts). Renders: `renders/` and `renders/grid/`.

## Room flow

```
 room12 (cave shaft) --ladder--> room13 (76x14, live, LumberJoe removed, unchanged)
        |
        | gate rows 9-11 (as today)
        v
 room14  THE BAYOU  136x14 (was the 16x14 pre-boss hall)       spawn 6 at col 3, 7 at col 71, 8 at col 133
   S1 mud | S2 logs | S3 lily pads | S4 hopper on mud | 7 | S5 gator + vine | S6 bytes return | S7 the exam
                                                              upper branch: vine (104) -> canopy path -> rejoins at 115
        | gate rows 9-11
        v
 mother_room  16x14  Mother MockingByte mini boss (gates locked; exit opens on defeat)
        | gate rows 9-11
        v
 room15  16x14  pre-boss hall, spawn 9 (the old room14 shape)
        | gate rows 9-11
        v
 boss_room  16x14  Timber Woman (unchanged, moved right)
```

**One long room, not a chain.** The owner speaks of "this room" that first teaches and "later on reintroduces the
mocking bytes", so room14 stays one room that scrolls right: the player sees the bayou as one place, the lessons run
without a pan between them, and the hard part reuses the same ground rules. Two checkpoints split it (spawn `7` at
the middle, spawn `8` at the gate to Mother, the "room before" that `mother.md` section 2 asks to hold a checkpoint).
The arena is its own locked room (mini boss pattern of `GlacierMan_v2.tmx`, `mother.md` section 1), and the pre-boss
hall keeps today's role (spawn `9`, the checkpoint the owner asked for before `boss_room`).

## Map placement (TimberWoman_16x14_v4.tmx, worktree 078p)

All rooms keep the rows of today (y 35-49).

| Room | Today (x tiles) | New (x tiles) |
|---|---|---|
| room13 | 398-474 | 398-474 (unchanged) |
| room14 | 474-490 | 474-610 (136 wide) |
| mother_room | - | 610-626 |
| room15 (pre-boss hall) | - | 626-642 |
| boss_room | 490-506 | 642-658 (moves 152 tiles right) |

- **The map must grow from 550 to 660 tiles wide** (Tiled: Map > Resize Map, offset 0, so nothing shifts).
- Checked by script on the live TMX (all tile layers and all object layers): **no tile and no object at x >= 508**.
  Everything in x 474-507 belongs to room14 and boss_room today: blocks 394-400, 403, 514; gates 416, 417;
  `TimberWoman` (414) and `LeafSpawn` (415) of the boss room; decorations 393, 404, 405, 410-413; player spawn
  `6` (407); and a `temp` layer object named `0` at (483, 46) — the owner should say whether that temp spawn stays.
  Block 403 (x 458-490) is shared with room13: cut it at x 474. The boss room's objects (414, 415, 416, 514,
  396-399, the boss gate) move +152 tiles with it; room14's own blocks are replaced by the new layout.
- No spawn is near the world origin (levels.md rule): all are at x > 470.

## Hookups

- **room13 -> room14:** today's gate (rows 9-11, floor at row 12, object 417) stays. Room14 starts with the old hall's
  left wall above the gate (block 394) and the same floor height, so room13 does not change.
- **room14 -> mother_room:** the bayou steps down by stairs (cols 131-133) to the floor at row 12, so the gate rows
  9-11 match the arena of `mother.md` section 2 (floor top at row 12).
- **mother_room -> room15 -> boss_room:** gates rows 9-11 everywhere; `boss_room` keeps its left gate and shape.
- **Sky:** room14 has no ceiling. Put an `AbstractBlock` (rule 17) along the room top where a jump can rise above the
  view: over the cliff (cols 84-90) and the canopy path (cols 104-114).
- **Backgrounds:** the stage's forest background runs on; the bayou look and its sunset change belong to the art
  pass (078f). If a background switch is wanted at the arena, put it at the room14 -> mother_room pan only with
  covering tiles (levels.md "Hide each background change").

## room14: the bayou (136 x 14)

Datum: rows 0-13, a surface "Lr" = the top of row r. The banks start at L12 (room13's floor) and climb to L11, L10,
L8 and L5, so the mud can be 2 tiles deep and still sit on a visible floor. Every pool is flush with its banks
(the terrain spec's rule: at most 1 tile up; flush gives the 0.98-tile mud jump a full tile of slack, `jumps.md`).

### S1, cols 0-25: mud, alone

- **Purpose:** what mud is: you sink to the waist (legs in silhouette), you are slow (wade 1.8, `bayou_terrain.md`),
  your jump is short. No enemy.
- **Beats:** spawn `6` at col 3 (col 4 plain for player 2). A 4-wide, 1-deep trench at cols 7-10: a full jump clears
  it (4.48), a player who walks in learns the slow wade with no risk. Then a step up (L11) and an 8-wide wade (cols
  15-22): too wide to jump, so everyone wades once and jumps out onto a flush bank.
- **Teaches:** mud is slow, not deadly; you get out of 1-deep mud with a short hop.

### S2, cols 23-40: sinking logs, alone

- **Purpose:** logs float, bob when you land, sink while you stay, rise when you leave.
- **Beats:** a 12-wide, 2-deep pit (cols 26-37, 1-deep steps at both ends). Two `SinkingLog`s (3 x 0.5, top 0.25
  above the mud): A at 27-29, B at 32-34. Gaps 1, 2, 3 tiles, all safe from a log at rest. Waiting on a log for
  2.3 s takes it 1 tile down (top 0.75 under): you are waist-deep, your jump drops from 3.4 to 1.49, and the 2-tile
  gap is no longer possible. You fall in, swim to a step: a cost, not a death.
- **Counter-play:** keep moving; land, then jump on.
- **Hard mode:** a `Bat` (col 32, row 3) over the pit.

### S3, cols 38-54: lily pads, alone (+ the UP secret)

- **Purpose:** pads bounce you (plain 2.25 tiles up, 4.6 with UP held); you cannot stand on them.
- **Beats:** a 14-wide, 2-deep pond (cols 41-54) with four `LilyPad`s (2 x 0.5) at cols 43, 46, 49 and 52 (centers 3
  apart; a plain bounce at run speed travels 2.96, `jumps.md` row 8). Bounce-bounce-bounce rhythm, then a bank.
- **Secret:** a one-way platform at row 7 (cols 46-48) with a health pickup over pad 2. Plain bounces pass under it
  (feet peak at y 8.25); hold UP on pad 2 and you rise 4.6 and land on it. No bank reaches it (+4 at 5-6 tiles).
  This teaches UP-on-pad for free before S6 relies on bounces.

### S4, cols 55-73: CanonHopper on mud, then the checkpoint

- **Purpose:** an enemy the player knows from room13 on the new ground: the hopper stands, hops and skates on the
  mud (`bayou_terrain.md` section 4) where the player sinks.
- **Beats:** a 10-wide, 1-deep lane (cols 59-68). A `CanonHopper` on the surface at col 64 (6 tiles from the bank:
  the walk-in rule). Its loop is STAND 1 s (shot at 0.5 s) -> HOP 3.56 -> SKATE 1.67: it closes about 5 tiles per
  2.7 s toward you while you wade at 1.8. The lane ends at a flush bank (col 69) and a 2-high step (cols 70-73)
  with spawn `7` at col 71 (72 plain).
- **Counter-play:** shoot it from the dry bank (cols 57-58) while it stands; or wade in, low, and shoot it as it
  skates in. Its bullet flies at about surface + 0.75, near the top of a waist-deep player (a near miss on paper;
  the GIF sim must check it).
- **Hard mode:** a second `CanonHopper` at col 67.

### S5, cols 74-90: the gator, alone (and the first vine)

- **Purpose:** meet the gator on dry land: `gator.md` sketch A ("make it spin, jump the wheel, shoot the belly").
- **Beats:** from the step (L8) you look down into a 10-wide dry pit (cols 74-83, L10) and see a sleeping gator
  (2 x 1, cols 80-81, facing left) snoring, Zzz over it. It is 7.5 tiles from the step's edge: outside its 4-tile
  wake circle, so the joke plays first. Drop in and walk to within 4 tiles: STARTLE (0.6 s, comic hop), CRAWL,
  SNAP if close, CURL and SPIN (8 tiles/s) if you keep 3+ tiles away. The wheel bounces off the step face (left)
  and the 5-high cliff (right, cols 84-90), then lies DIZZY 1 s: belly shots do double damage.
- **Teaches:** the snore is a warning and an opening (shooting a sleeper gives a free hit, then it wakes: `gator.md`
  wake trigger 3); you jump a wheel, you do not outrun it (8 > 6); the 2-high step is a safe spot (the wheel's
  bounce hop is 0.36 high).
- **The vine:** the only way up the cliff is the `GrowingVine` at col 83 (5 tiles, a jump cannot do it). A vine is a
  ladder the player knows from room12 and room13, so its first use is a plain climb, after the gator is dealt with
  (a wheel is 1.25 tall: once you climb above that, the gator cannot reach you).
- **Clear floor:** 6 tiles on the player's side (cols 74-79), as `gator.md` placement rules ask; no pit at the ends.

### S6, cols 91-104: the MockingBytes come back, with logs, a pad and a vine

- **Purpose:** the owner's "reintroduces the mocking bytes into the area with logs, springy lily pads, floating
  platforms and climbable vines". Two known elements at a time.
- **Beats:** from the cliff top (L5) the nest `N` on the cypress at col 92 (row 2) is 4.5 tiles away: the byte wakes
  (radius 8, `MockingByte.AWAKEN_RADIUS`) while you stand on safe high ground. Bait its cycle there (rise, 3 hovers
  with an egg on the first, dive), then cross the 2-deep pond: log (93-95) -> pad (98-99) -> log (101-103) -> bank
  (105). A byte that misses goes off camera and comes back from the return points `r` (cols 91, 95) to the free nest
  nearest you, so it can return while you are on a sinking log: the pressure of S2, plus a threat from above.
- **Branch up:** from the second log, jump to the vine at col 104 and climb to the canopy path (one-way platform,
  row 3, cols 105-113, a health pickup at col 109). The canopy is faster and passes close over the island nest of S7;
  it rejoins at the bank/stump (cols 115-116). No dead end.
- **Counter-play:** bait from the cliff; do not stop on a log under a hover point; shoot the egg or the hatchling
  (egg gravity -22.5, bit 8 tiles/s, `MockingByteEgg`, `MockingBit`).
- **Hard mode:** a second sleeping byte in a nest on the canopy path (col 112, row 2): the upper branch gets a byte
  that wakes right next to you.

### S7, cols 105-135: the exam (gator + byte + logs + pad), then the exit

- **Beats:** a 2-deep pond with one log (110-112), then a dry **island** (cols 117-125, L10) between two 2-high stumps
  (cols 116 and 126). A gator sleeps on it (cols 123-124, facing left) and a byte nest sits above it (col 120, row 2;
  it wakes when you stand on stump 116, 6.4 tiles away). Fight the gator on land as in S5 (the stumps are its walls
  and your safe spots) while the byte hovers and drops its egg. Then stump 126 -> pad (128-129) -> bank (131), or one
  long jump to the bank (4 tiles, -2: 5.24). Stairs down to the gate; spawn `8` at col 133 (134 plain).
- **Why the gator fights on land here:** a spin that rolls into mud turns into a lurker that leaps at players on
  logs and pads (`gator.md` section 4), a nasty surprise for a first test. The stumps keep the wheel on the island
  (its wall hop is 0.36 high), so the exam is S5's lesson plus a byte, not a new rule.
- **Counter-play:** shoot the sleeper from the stump (free hit), jump the wheel, stand on a stump while the byte dives
  past, shoot the bit.

### Spawns and their ground

`6` col 3 (L12), `7` col 71 (L8), `8` col 133 (L12): each on plain ground with the next tile plain for player 2.

## mother_room (16 x 14): Mother MockingByte

The shape is `mother.md` section 2, copied: solid canopy ceiling (row 0), walls cols 0 and 15, the great nest (`w`,
cols 6-9, row 3) with her perch, two `MockingByteNest`s at the outer ends of the perches (cols 1 and 14, row 8, return
points at row 1), two one-way perches 3 wide (cols 1-3 and 12-14, top at row 9: 3 tiles up), a plain 14-tile floor
with no mud (the poop is the only sticky floor), gates rows 9-11 (left entry, right exit with `boss_key` +
`mini_boss=true`). The `p` row in the render is an example puddle; puddles are dynamic (max 2, hard 3).

- **Purpose:** the bird family's finale: feathers, screech, called bytes, sticky poop; "stay mobile, keep the floor
  clean, hit her when she comes low".
- **Counter-play (from the spec):** be in the air at the screech; stand on a perch to escape poop and to shoot her at
  the fan tells; shoot her low during the gust and on the floor during PANT; jump 3 times in a puddle to splatter it.
- Entry: 4+ tiles of clean floor before any perch-side nest; she starts at the great nest and the arena starts with
  no bytes (spec).

## room15 (16 x 14): pre-boss hall

The old room14, unchanged in shape: ceiling, walls above the gates, flat floor, spawn `9` at col 8. A breather after
the mini boss and the checkpoint for Timber Woman.

## Teaching order (alone first, then combined)

| Element | Alone | First combination | Exam |
|---|---|---|---|
| Mud | S1 | S4 (with the hopper) | S6, S7 |
| Sinking log | S2 | S6 (with a byte) | S7 |
| Lily pad | S3 (+ UP secret) | S6 | S7 exit |
| CanonHopper on mud | S4 (known enemy) | - | - |
| Gator | S5 (dry pit) | S7 (with a byte) | - |
| Vine | S5 (plain climb) | S6 (from a log, to the canopy) | - |
| One-way platforms | S3 secret | S6 canopy path | mother_room perches |
| MockingByte | room13 | S6 (logs, pad, vine) | S7, Mother |

LumberJoe and his axes are nowhere in this layout (owner: "introduced in a later stage").

## Notes for the build

- Logs and pads are drawn in the renders as a full tile in the row above the mud; the real objects are `SinkingLog`
  3 x 0.5 with its top 0.25 above the surface and `LilyPad` 2 x 0.5 on the surface (`bayou_terrain.md`).
- `Mud` objects are whole-tile rectangles over block floors, flush with the banks; one `Mud` per pool.
- The gators' spawn objects: `asleep` true, `facing` left (`gator.md` section 7).
- Nests need `rise`, `return_position_N` refs and `spawn_room`; Mother's nests and points come from her refs
  (`mother.md` section 2).
- Blocks: one block per mass (rule 18): each bank and its column to the room bottom, each pool floor, the cliff
  (cols 84-90) as one block so its face is smooth for wall slides (rule 19).

## Open questions for the owner

1. The map grows from 550 to 660 tiles wide and boss_room moves 152 tiles right. Is that fine, or do you want the
   bayou kept inside today's map (then it must be shorter or go into the empty rows below)?
2. The two gators fight on dry ground (a pit and an island) so the spin always ends dizzy; the mud-lurker and leap
   moves of `gator.md` then show only when a wheel rolls into mud by chance. Do you want a third gator that lives in
   the mud (the "snoring log" sketch B) in S6, or keep the bayou's first visit to land gators?
3. room14 has three checkpoints in 136 tiles (start, middle, before Mother) plus the hall before the boss. Keep the
   one before Mother, or let a Mother retry start at spawn `7`?
