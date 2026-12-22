# Grains

This package simulates loose grains (sand) that a player can kick: each grain is a cell of a grid, one NES px wide,
until a kick throws it into the air; there it is a particle until it comes down and settles into the grid again.

One engine entity per grain is not possible: the collision handlers resolve only a moving body against a static one,
so grains could not stack, and a room holds hundreds of grains, each a broad-phase body. A grid costs nothing at rest,
and a falling-sand rule gives heaps with an angle of repose for free (the pattern of Noita). The research is in
item `078o` (PR #521).

The examples here are hypothetical. The tunings of the sand of the sandstorm stages are in
`entities/decorations/SandField.kt`.

## The parts

```mermaid
flowchart TD
    Entity["an entity, for example SandField<br/>owns the tunings, the body, the drawing"] --> Field["GrainField<br/>kicks, the settle clock"]
    Entity --> Builder["GrainPileBuilder<br/>a seeded pile shape and its shades"]
    Builder --> Grid
    Field --> Grid["GrainGrid<br/>settled grains, solid cells, woken chunks"]
    Field --> Particles["GrainParticles<br/>grains in flight"]
    Field --> Windows["GrainShadeWindows<br/>3 shades per 8 x 8 chunk"]
    Particles -- "settle where they land" --> Grid
```

| Type | Job |
|---|---|
| `GrainGrid` | Cells (empty, solid, or a grain of a shade), row 0 at the bottom; a settle tick moves a grain down or diagonally down, only in chunks woken by a change |
| `GrainParticles` | Grains in flight, in cells; they bounce off sides, stop under ceilings, settle where they land, and end only when they leave the grid |
| `GrainField` | One area: turns the grains under a toucher into particles, runs the settle clock and the flight |
| `GrainPileBuilder` | Fills a pile from a seed: mounds, lean, roughness, then the shades |
| `GrainShadeWindows` | The 3 neighbouring shades that each 8 x 8 chunk draws in (`docs/ways-of-working/art.md`) |
| `GrainPileDef`, `GrainKickDef`, `GrainFlightDef` | The tunings, which the owner of a field passes in |

## A frame

```mermaid
sequenceDiagram
    participant World as WorldSystem
    participant Entity as the field entity
    participant Field as GrainField
    World->>Entity: sensor contact with a block (begin)
    Entity->>Field: the block's cells become solid
    World->>Entity: sensor contact with a player's feet or body
    Entity->>Field: kick(the fixture's cells, its velocity)
    Note over Field: grains under it become particles
    Entity->>Field: update(delta, wind)
    Note over Field: settle ticks at a fixed clock, particles fly, shade windows follow
```

## Rules

- Mechanism only: no class here holds the tunings of one use. A new kind of grain field passes its own defs.
- No allocation per frame. Arrays grow at a reset only; a reset to the same or a smaller size reuses them.
- Deterministic: every random draw comes from the `GameRandom` that the owner passes in, so a field built from the
  same seeds and driven the same way gives the same grains. Tests drive these classes with no LibGDX natives.
- A grain never ends on a timer. It ends only when it leaves the grid (it falls through an open bottom or out at a
  side). So the grid of a field covers the whole room, and the solid cells under the grains must be known.
- A grid does not see blocks by itself. Its owner turns the cells of a block solid, for example at the begin of a
  sensor contact. A block that is culled out of the camera view ends its contact, so a solid cell stays solid for the
  life of the grid; a block that has never touched the sensor is not in the grid.
- Shades run from 0 (darkest) to the count of shades minus 1 (lightest). Code takes the count as a parameter, so
  that the art can change it.
