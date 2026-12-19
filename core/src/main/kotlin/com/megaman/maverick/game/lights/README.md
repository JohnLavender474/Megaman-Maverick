# Lights

This package holds the lights that entities shine into a darkness, and the parts of the darkness that need no game:
the tile grid and the room rules. The `Darkness` entity itself stays in `entities/special`, because the maps name it
by class and the resolver looks there (`EntityClassResolver`).

A light is four plain values: the darkness keys it shines into, a center, a radius in world units and a radiance. All
senders add their lights to one batch per frame, and the darkness reads that batch once per frame. So a light needs no
event, no object and no contract of its own on the sender.

The history of the design is in ticket #407 (per-frame allocations).

## The parts

```mermaid
flowchart LR
    Sender["a sender<br/>(any entity)"] -- "add(keys, center, radius, radiance)" --> Batch["LightSourceBatch<br/>services.lights"]
    Handoff["the game updatable<br/>(MegamanMaverickGame)"] -- "clear()" --> Batch
    Handoff -- "ADD_LIGHT_SOURCE,<br/>while a Darkness is live" --> Events["EventsManager"]
    Events -- "onEvent" --> Darkness["Darkness<br/>(entities/special)"]
    Darkness -- "forEachLight(LightConsumer)" --> Batch
    Darkness --> Grid["DarknessGrid<br/>tile alphas"]
    Darkness --> Rules["DarknessRoomRules<br/>dark or not"]
```

| Type | Job |
|---|---|
| `LightSourceBatch` | The frame's lights; copies each center at `add` into a payload it owns |
| `LightConsumer` | Reads one light without an object per light |
| `LightSourceUtils` | Reads the darkness keys of a sender from its map props |
| `DarknessGrid` | The tile alphas of one darkness: applies a light, steps the fade |
| `DarknessRoomRules` | Whether a darkness darkens, on player ready and on room transitions |

## The order in a frame

```mermaid
sequenceDiagram
    participant S as senders (engine update)
    participant B as services.lights
    participant V as EventsManager
    participant D as Darkness
    participant U as the game updatable
    Note over U,V: end of the previous frame: ADD_LIGHT_SOURCE submitted
    S->>B: add(...) in updatables and onSpawn
    V->>D: run(): ADD_LIGHT_SOURCE
    D->>B: forEachLight: copy each light of its key that the camera sees
    U->>B: clear()
    U->>V: submit ADD_LIGHT_SOURCE if a Darkness is live
    Note over D: next frame: the darkness update applies the copied lights
```

A light added in frame N is delivered in the `events.run()` of frame N, and the darkness applies it in its update of
frame N+1. While the game is paused, the senders add nothing, and the darkness keeps the lights it copied until its
update runs again.

## How to change it

- A new sender calls `services.lights.add(...)` each frame that it shines, with its own keys set and its tile radius
  multiplied by `ConstVals.PPM`. It needs no field for the batch and no interface.
- A new reader of the lights listens to `ADD_LIGHT_SOURCE` and reads `services.lights` in `onEvent`, with one
  `LightConsumer` kept as a field. If it can be live without a `Darkness`, the game updatable must submit the event
  for it too.

- One reader draws no darkness: `HangarBackground` (`drawables/backgrounds`) reads the batch in its update, which runs
  after the senders and before the clear, and lights its own art with the lights of its key. Their radiance is the
  brightest level that each light reaches.

## Rules a change must keep

- **Copy the center at add.** Senders pass a pool scratch or a field that moves; the batch keeps its own `Vector2`.
- **No add during `events.run()`.** The batch is cleared right after the run, so such a light is never delivered.
  Every add today runs inside the engine update.
- **Keys by reference.** The batch keeps the sender's keys set until the run. A sender must not change it between the
  add and the run of the same frame.
- **Clear after the run, submit after the clear.** The updatable runs first among the game updatables, so a light
  that a later updatable adds waits for the next run, as before.
- **The reader copies.** A reader keeps no reference into the batch after `onEvent`: the payloads are reused next
  frame.
