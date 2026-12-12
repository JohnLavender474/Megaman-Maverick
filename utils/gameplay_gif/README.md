# Gameplay GIF

Makes gameplay GIFs of Megaman Maverick from a Python port of the game's physics and enemy behaviors. A scenario
says what Mega Man does and when (a choreography); the port computes how it moves (run speed, jump arcs, landings)
and what the enemies do in answer (wake radius, timers, eased glides, egg fall, hatch). The art is the game's own
atlas regions at their in-game sizes. Each GIF comes with a sidecar that lists every constant it used, with its
Kotlin file, and every place where the GIF differs from the game.

```bash
./run.sh scenarios/jump_step.py /tmp/gifs                         # writes jump_step.gif + jump_step.sources.md
./run.sh scenarios/mocking_byte_room13.py /tmp/gifs --png-every 10  # also every 10th frame as PNG
./run.sh scenarios/jump_step.py /tmp/gifs --scale 0.5             # NES pixels (256 x 224)
```

Tests: `./run_tests.sh`. The game cannot run where this tool is used (no Gradle), so the port is the reference;
the tests keep it tied to the Kotlin code.

## Layout

| Path | Holds |
|---|---|
| `gameplay_gif.py` | The command line. |
| `gifkit/sources.py` | Every constant the sim uses, as `Src` (value, Kotlin file, name, units, note) or `Spec` records. |
| `gifkit/approximations.py` | Every simplification, as `Approx` records: the real code, what the sim does, the visible effect. |
| `gifkit/physics.py` | Port of `Body.process`, the collision handlers and the `WorldSystem` step clock. |
| `gifkit/world.py` | The frame loop (system order), the camera, the entity base class and registry, `Timer`. |
| `gifkit/assets.py` | libGDX atlas regions, the engine `Animation`/`Animator` timing, TMX rooms. |
| `gifkit/maps.py` | A TMX room or a text layout as blocks, tiles and spawns. |
| `gifkit/render.py` | Frame drawing and the GIF with one shared palette. |
| `gifkit/scene.py` | The scenario API, the run and the sidecar. |
| `gifkit/entities/` | One module per entity, each naming its Kotlin source. |
| `gifkit/spec_entity.py` | The base class for entities that exist only as a spec. |
| `scenarios/` | Example scenarios. |

## How a frame runs

The order of `MegamanMaverickGame.createGameEngine` at the default tier (`Performance.MEDIUM`, 60 fps):
spawn and destroy queues, the player's buttons (run, shoot), the jump behavior, 2 or 3 world steps of 1/150 s
(friction, gravity, clamp, move; contacts; collision resolution), culling, the updatables (the enemy state machines),
the camera, the animations. The GIF samples this 60 Hz sim at 25 fps (a 4 cs delay that GIF stores exactly).

## Write a scenario

A scenario is a Python file with a `build(scene)` function. Times are seconds from the start, positions are tiles
(room-local, x from the left edge, y from the bottom).

```python
NAME = 'my_gif'   # the output file name; default: the scenario file name

def build(s):
    s.tmx_room('assets/tiled_maps/tmx/TimberWoman_16x14_v4.tmx', 'room13')   # or s.layout(TEXT)
    mm = s.megaman(spawn='5')            # a player spawn of the map, or s.megaman(x=4.5, y=4)
    mm.run_to(23.5, at=0.3)              # hold right until the body center passes x = 23.5, then release
    mm.jump(at_x=8.4)                    # full jump when the center crosses x = 8.4 (A held to the apex)
    mm.jump(at=5.68, hold=0.1)           # short hop: A released after 0.1 s
    mm.run('left', at=6.0, until=6.5)    # hold a direction for a time
    mm.face('right', at=7.0)
    mm.hold('up', at=7.0, until=8.0)    # hold another button (UP doubles a SpringBouncer bounce)
    mm.shoot(at=7.1)                     # buster shot (cooldown 0.1 s)
    s.spawn('MockingByteNest', 4, 8, rise=3, id='n1', return_positions=[(128, 480)])  # Tiled-style props; points in game px
    s.camera(x=8, y=7)                   # pin the camera; default: follow Mega Man in the room
    s.caption('text under the frame', 0.0, 3.0)
    s.duration(13.6)
```

- With `tmx_room`, the room's blocks, tiles, background, player spawns and entities come from the map, with their
  Tiled properties (`rise`, `return_position_N`, `nest`, `spawn_type`). Enemies spawn when their rectangle enters
  the camera; `spawn_room` objects spawn at once; `hard_mode_only` objects are skipped (`hard_mode=True` keeps them).
- A text layout: one char per tile, first line = top row; `X` solid, `-` one-way, `M` Mega Man spawn.
- A newer `run`/`run_to` replaces an older one that is still going. A jump starts only on the ground (no buffered
  jump, as in the game), so a jump pressed in the air does nothing.
- Work out the times with a probe: run the scenario, read the event log in the sidecar (`land at x=..`,
  `SLEEP -> AWAKEN`, `drops an egg`, `hurt by ..`), adjust, run again. Enemies react to where Mega Man really is.
- Look at the frames (`--png-every`) before you share a GIF.

## The sidecar

`<name>.sources.md` lists, for that run only: the sources touched (id, value, units, Kotlin file and name; a `Spec`
shows "SPEC, not in code yet" and its spec file), the approximations touched, the input timeline (the
choreography), the computed event log, and the map objects that were drawn still or not drawn.

## Sources and approximations

- A number in the sim comes from `S('<id>')`, and the id is a record in `gifkit/sources.py`. Do not write a game
  number into an entity module.
- `tests/test_sources_drift.py` opens each cited Kotlin file: a named constant (`val NAME = expr`) must evaluate to
  the recorded value; a `pattern` (for a literal inside an expression or an `AnimationDef(...)`) must still be in the
  file. When the game changes a value, this test fails and names the record.
- `tests/test_derived_facts.py` checks facts worked out from the constants and the engine's integration rules
  against the sim: the full jump apex (about 3.5 tiles) and air time, the jump cut on release, the ground run speed
  (about 4.4 tiles/s: friction holds it under `RUN_MAX_SPEED`), the stop on release, the egg fall time, the
  MockingByte state durations and rise height, the bit and bullet speeds (the bullet moves at its clamp, 10), the
  2/3 world steps per frame. `tests/test_ported_entities.py` does the same for water (entry stop, sink at the water
  terminal speed, one stroke per press, half run cap), the spring bounce peak, FeetRiseSinkBlock (sink, carry, rise),
  the CanonHopper hop (3.56 tiles) and shot time, the stun, and the camera shake.
- Each entity class lists the source ids it relies on in `SOURCES` and the approximation ids in `APPROX`. A run
  collects them for the sidecar. A new simplification gets a record in `approximations.py` with its kind
  (`simplified`, `choreographed` or `not ported`).

## Add an entity

1. Read the Kotlin class: its constants, body size and type (`ABSTRACT` bodies ignore blocks), its update and state
   machine, its sprite size, offsets and `AnimationDef`s, its draw priority.
2. Add its constants to `sources.py` (`src(...)`, with a `pattern` where there is no named constant).
3. Add `gifkit/entities/<name>.py` with a module docstring that names the Kotlin file, and a class
   `@register('<TiledName>')` that extends `Entity` (or `common.Enemy` for 30 hp, damage blink and death puff).
   Use the frame hooks in the order of the game: `controller`, `behaviors`, `pre_step`, `after_step` (contacts,
   per world step), `update` (the updatables, per frame), `draw` (returns `DrawItem`s). Read art with
   `assets.frames(atlas, region, rows, cols)`.
4. Import the module in `gifkit/entities/__init__.py`, and add a derived-fact test for its key timing or speed.

Entities of a map with no port draw one still frame if `maps.STATIC_LOOKS` has their look, else they are listed as
not drawn.

Hooks a new entity can use (Mega Man's port calls them; see `entities/megaman.py`):

- `is_water = True` with `water_rect()`, `apply_friction(body)`, `splash(body)`: an IWater (Water; a spec Mud).
- `affect_player(mm, step)`: called each world step after Mega Man's contacts, before his collisions; it may set
  `mm.body.fric_x/fric_y` (as a contact rule does) or `mm.jump_scalar` (read by his next jump start).
- A block with `owner` (`world.add_block` then `block.owner = self`): `owner.accepts(entity)` can refuse a body,
  `owner.hit_by_feet(state, entity)` gets BEGIN/CONTINUE/END, `owner.step_delta()` carries feet (FeetBlockRule).
- `DrawItem(custom=fn)`: a draw pass `fn(canvas, placed, to_screen)` at its priority, after the items drawn before
  it (`placed` = (item, image, x, y)); `DrawItem(tint=(r, g, b))` draws a flat color.
- `mm.bounce(vy, source)`, `mm.stun(duration)`, `world.camera.start_shake(duration, interval, x, y)`.

## Spec entities

For an entity that is only a design (a gator, a mother mini boss, mud, a sinking log, a lily pad), extend
`spec_entity.SpecEntity` and give its numbers as `spec(id, value, spec_file, units, note)` records. The sidecar marks
each one "SPEC, not in code yet" and lists the `SPEC_ENTITY` approximation. Use real `Src` records for the parts that
copy a shipped behavior (for example the water gravity scalar). `tests/test_spec_plugin.py` is a minimal example.
Draft art that is not in an atlas yet can be read with `spec_entity.strip_frames(png, w, h)`.

## Ported and not ported

Ported: the body physics and world step; Mega Man's run, jump (with the release cut), fall, land, uncharged buster,
hurt (knockback, damage time, flashing), swim in water (entry stop, water gravity, half run cap, the A-button
JUMP/SWIM task, one stroke per press), stun, spring bounce and riding moving blocks; static and one-way blocks;
Water and Splash; SpringBouncer; FeetRiseSinkBlock; CanonHopper (STAND, shot, HOP) and enemy Bullets;
MockingByteNest, MockingByte (the full state machine), MockingByteEgg and its shatter pieces, MockingBit; the enemy
death puff; the camera inside one room and the camera shake.

Not ported yet: slide, air dash, climb, wall slide and the other moves; QuickSand, GrowingVine and ladders,
LumberJoe and Axe; freezing; room transitions. See `approximations.py`.

Spec plugins that use these hooks (mud, sinking log, lily pad, CanonHopper on mud, the gator, Mother MockingByte) live
in the task's `temp/` folder, not here.
