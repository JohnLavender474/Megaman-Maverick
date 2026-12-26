# updatables

`VisualUpdatesSystem` runs the `VisualUpdatesComponent` of each entity: the per-frame code that only the draw reads, or
that logic reads only at its own step. Examples: a flicker clock, a bob, a light that an entity shines into a darkness.
The engine `UpdatablesSystem` runs the logic of an entity; this system is the game's own second pass. Item 203 (#543)
added it for the boss health-bar fill.

```mermaid
flowchart LR
    Logic["UpdatablesSystem<br/>logic of every entity"] --> Visual["VisualUpdatesSystem<br/>visual updates of every entity"]
    Visual --> Draw["Fonts, Animations, Sprites"]
```

## Why a second system

The bar fill (`fights/README.md`, "The world skip of the bar fill") skips most entities in the logic systems, but the
room must look alive. The fill leaves this system alone, as it leaves the draw systems. Pause and the stats refills
still turn it off with every other system but `SpritesSystem`.

## Order in a frame

`MegamanMaverickGame` registers this system right after `UpdatablesSystem`. So all logic of the frame runs first, and
then all visual updates. A logic updatable that reads a value that a visual update writes reads the value of the frame
before (the D-1000 eye's idle glide moves its body here, and its shot logic reads that position).

## Rules for a visual update

- It changes only values that the draw reads, or that logic reads only at its own step. It plays no sound and changes
  no fixture.
- It copies the gates of the code it leaves (for example "not frozen").
- A visual that belongs to a gameplay timer (a damage blink, a beam on a timer, an explosion) stays logic, so it stops
  during the fill.
- An entity that moves its body here (the D-1000 eye) is an exception; it is named above.
- `WilyFinalBoss` runs its ship visuals here only in a frame whose logic did not run, and in its logic otherwise:
  moved after the logic, they changed their look outside the fill (item `077j`).
