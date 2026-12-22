# Starkner

This package holds the parts of the Starkner enemy (the star that turns blue, yellow and red, and ends as a black
hole). The entity itself, `Starkner`, stays one level up in `enemies/`, because the map spawner resolves a Tiled name
through the package of its layer (`EntityClassResolver`): an object named `Starkner` on an enemy layer must be
`entities.enemies.Starkner`. The other entities that a Starkner spawns (its flares, shards, glitter and trail
sprites) stay in the package of their entity type, as every entity does.

The work is ticket #481 (item `078j`).

## Parts

```mermaid
flowchart LR
    Starkner["Starkner<br/>(enemies/): phases, state,<br/>body, sprites, tunings"] --> Moves["move classes<br/>one per move"]
    Starkner --> Pure["pure functions<br/>telegraph look, turn frames,<br/>move lists, supernova aim,<br/>panic spot"]
    Moves --> Starkner
```

- **Move classes.** Each move of a stage is a small class with no services and no entity: `begin(...)` takes the start
  state, and `update(delta, ...)` advances one frame and returns true when the move ends. `Starkner` reads the
  position, the stage and the flags that it draws from them, and applies the body, the damage and the spawns itself.
- **Pure functions.** The telegraph look (poses, glints, flashes), the 16-direction turn frames, the parsing and
  picking of the move list and the supernova aim (`starknerSupernovaAim`, which takes the block checks as functions)
  are functions of time or input, so their specs need no engine.

## The black hole takes a player

A player whose center stays in the open core for `BLACKHOLE_TAKE_TIME` falls through Moon Man's library back to the
checkpoint. `Starkner` only asks for it, with `PLAYER_IN_BLACK_HOLE` for each player in the core, and closes the hole
when the level took one. The fall is in `screens/levels/blackhole/` (its README has the flow).

## Rules

- `Starkner` owns the tunings: the constants are in its companion object, and a part reads them through imports of
  `Starkner.Companion`. A part does not keep its own copy of a value.
- A part holds no services and no entity; what a move must reach in the world (the target, the landing spot, the camera
  edges) comes in as a parameter.
- A new move gets its own class here and an entry in `StarknerMove`.
