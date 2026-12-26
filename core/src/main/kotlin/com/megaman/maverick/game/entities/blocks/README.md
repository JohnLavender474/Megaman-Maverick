# Blocks: wall cracks and drillable blocks

Most blocks in this package are single classes. This file covers the one design that spans several files: walls that
a drilling enemy cracks or breaks, and that keep their damage for the level (item 078, ticket #484).

## Parts

```mermaid
flowchart LR
    Driller["driller<br/>(DrillTankXT)"] -- "drill(), crackAt()" --> Crackable["CrackableBlock<br/>crack-only wall"]
    Driller -- "drill(kind), endDrillBout()" --> Drillable["DrillableBlock<br/>one tile, breaks"]
    Crackable --> Cracks["WallCracks / WallCrack"]
    Drillable --> Damage["DrillableBlockDamage"]
    Cracks --> Store["LevelState.objectData<br/>&quot;$TAG/$mapObjectId&quot;"]
    Damage --> Store
    Crackable --> Art["WallCrackArt<br/>growth strips"]
    Drillable --> Art
    Driller -- "see-through pieces" --> Masks["CrackMasks<br/>open pixels per frame"]
```

- `CrackableBlock`: a wall of any size that only cracks. It needs a map-object id. It keeps a `WallCracks` list in
  world coordinates and draws the cracks inside its bounds.
- `DrillableBlock`: one tile. Each drill bout advances its crack one stage; after the bout of the last stage it breaks
  (it throws its own chunks, `DrillableBlock/chunk_*`, no rubble) and stays gone for the level: `canSpawn` refuses a
  broken tile, so its spawner cannot bring it back. It needs a map-object id. Its tile sprite is drawn by the entity, so the map paints no tile under it; the
  sprite is `DrillableBlock/a` where column + row is even and `DrillableBlock/b` where it is odd.
- `WallCrack`: one crack (face, floor, side, stage, growth). `shownFrame()` is the frame of the growth strip shown now.
- `WallCrackArt`: the growth strips, by region key. A `DrillableBlockCrackKind` names the strip of each crack role
  (the drilled cell, the cell above it that cracks from the vibration).
- `CrackMasks`: the open (black) pixels of each crack frame. The driller draws pieces of its drill only on those
  pixels, so it shows through the crack.

## A drill bout on drillable tiles

```mermaid
sequenceDiagram
    participant T as driller
    participant L as drilled cell (row 0)
    participant U as cell above (row 1)
    T->>L: drill(side, DRILL) at grind start
    T->>U: drill(side, VIBRATION)
    loop each frame of the grind
        T->>L: grow crack, drawShakeX
        T->>U: grow crack, drawShakeX
    end
    T->>L: endDrillBout(): stop growth and shake, break after the last stage
    T->>U: endDrillBout()
```

## Rules a change must keep

- Damage lives only in `LevelState.objectData`, through one typed accessor per feature (`wallCracksOf`,
  `drillableBlockDamageOf`). The level screen clears it at level start and at reset; it is not saved.
- The shake is draw only: a block body never moves. The see-through pieces move with the drilled cell's shake, so
  they stay on the crack pixels.
- The driller draws through the drilled cell's crack only, never through the vibration crack of the cell above.
- `CrackMasks` is made from the crack art. When the art changes, make the table again; `CrackMasksTest` fails until
  it matches.
- The seam fix (`MegaCollisionHandler`, for each `DrillableBlock`): a body is pushed out of the tile on the side
  where it was at the start of the physics step, so that it does not catch on the seam between two tiles. The sides
  are tried in the order top, bottom, left, right, so a body that hits an outer corner diagonally is pushed up or down
  (owner, 2026-12-07: a jump into the underside corner bumps the head). A side that another solid block lies against
  (a block with no one-way, press-up-fall-through (`PRESS_UP_FALL_THRU`), slope or ceiling label, and no block filter
  that lets the body through) does not push when that block spans the whole overlap of the body and the tile:
  the neighbour handles the body, so a body that slides or jumps along a wall of these tiles does not stop at a seam.
  When no side applies (the body overlapped the tile at the start of the step, or every side it came from is
  covered), the standard push runs, and it can push toward a covered side. The handler finds the neighbour in the
  world container of the step, so a broken tile stops covering at the next step. Plain blocks keep the standard push.

## Deferred idea: the stack topples

Today the last bout breaks both cells of the column. The idea (owner, 2026-12-07, play test 2): only the drilled cell
breaks; the cell above it and every drillable tile stacked on it fall in sequence and land one on top of the other.
Not planned yet. Facts from the scoping: with a driller on the floor, each tile of the stack drops exactly 1 row; a
fallen tile must keep its new row across a cull and respawn (for example `fallenRows` in `DrillableBlockDamage`), its
crack must move with it (`WallCrack.floorY` is fixed today), and its a/b tile art must come from the map position.

| Option | How | Trade-off |
|---|---|---|
| A. Scripted fall | Static bodies fall by a timer to the known row and snap there; bottom cell first, staggered. | Small, frame-rate safe. Misses culled cells in walls taller than the view. |
| B. Dynamic tiles | Like `GravityBlock`: a dynamic body with an inner static `Block`, landing by collision, then a snap. Always dynamic, or only while falling (a hand-off). | Falls of any distance. Two bodies per tile, resolved every frame; resting stacks press and get pushed out; no snap or persistence in `GravityBlock`; its crusher kills at once. |
| C. Parent grid | One wall entity owns the cell grid and merged-rect child `Block`s (the TODO at `DrillableBlock`). | No cull limit, fewer bodies. Largest change; a map edit. |

Open points for when it is picked up: when the fall starts (at the break, or after the drill pulls back), what a
drill does to a landed cell that has a stage-3 vibration crack, a player under a falling tile, the landing sound.
