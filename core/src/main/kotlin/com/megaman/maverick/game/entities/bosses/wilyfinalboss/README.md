# Wily final boss parts

Parts of `WilyFinalBoss` (in `entities/bosses/`) that hold one concern each, so that each can be tested alone. The boss
owns the state machines and calls these parts; the parts never read the boss.

The history of the design is in item `077j` (its branch ticket and PR #511).

## The parts

```mermaid
flowchart LR
    Boss["WilyFinalBoss<br/>states, body, sprites"] --> Volleys["WilyPlasmaVolleys<br/>pellet directions of a volley"]
    Boss --> Motion["WilyShipMotion<br/>bob and recoil: one draw offset"]
    Boss --> Thrusters["WilyShipThrusters<br/>which flame each pod shows"]
    Boss --> Fx["WilyShipFlightFx<br/>boom, arc, streaks, afterimages"]
    Boss --> ShipLight["WilyShipLight<br/>thruster light on the hangar, phase 1"]
    Boss --> CapsuleLight["WilyCapsuleLight<br/>flickering glow on the hangar, phase 2"]
    Motion -. offsetY .-> Draw["ship draw center"]
    Draw --> Hull["hull sprite"]
    Draw --> Flames["2 flame sprites"]
```

## The ship draw in phase 1

- One function of the boss gives the ship draw center (body center, half a tile up, plus `WilyShipMotion.offsetY`). The
  hull, its overlays, the flames and the spawn points (mouth, missile holes, hatch, beam tops) all use it, so they move
  together. The body and its fixtures do not move with the offset.
- The flames are 2 sprites behind the hull, one per pod. `WilyShipThrusters` maps a `WilyShipThrusterCase` (which the
  boss derives from its state), the velocity, the flip, frozen, the phase and "ship hidden" to a strip, a tier, a flip
  and an anchor per pod. The anchors are art pixels of the 256 px ship frame; a flipped ship mirrors them.
- A fly-in shows the tilt pose and the retro flame from `FLY_IN_RETRO_LEAD` (0.5 s) before its slow-down: the boss
  compares the distance to the target with the slow-down distance plus the fly-in speed times the lead, so the lead is
  the same time at every fly-in speed (a shorter fly-in starts with the retro). One field, `flyInRetroBurn`, says that
  the tilt is drawn: the hull key, the thruster case and the fixtures (the hover set, as in the slow-down) all read it,
  so the hitboxes match the drawn hull (owner, 2026-12-11). The speed and the bob follow the slow-down itself
  (`flyInDecelerating`).
- A sprite pre-process and an animator run in no fixed order. So both call the same functions of the boss (ship
  hidden, ship flip, thruster case) on the current state; neither reads another sprite.

- `WilyShipFlightFx` holds the effects of the fast side flight. The arc and the streaks ride on the ship; the boom and
  the afterimages stay where they spawned. The pull-back before a fly-by is part of the ship draw center, so the body
  and the fixtures do not move with it.

## Rules a change must keep

- Every offset and anchor is a whole NES px (2 game px); 1 art px of the ship is 1 NES px.
- The ship frames keep the hull registered (top row 75, cols 5-251); art animates only local parts. Whole-hull motion
  comes from `WilyShipMotion`, never from the frames.
- Flames are decorative: no fixtures, no damage.
- The capsule light is several overlapping circles, so its count stays within `HangarLights.CAPACITY`. Phase 3 adds no
  light: one on the real capsule would show which ones are fake.
- Flame animation defs stay out of the boss's `animDefs`: its `init()` adds a `_frozen` def for each key there.
- Both pods take their flicker frame from one clock in the boss, the right pod one frame late, so a key change of one
  pod never puts them in step.
