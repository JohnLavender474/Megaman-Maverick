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
    Boss --> Deck["WilyCapsuleAttackDeck<br/>next card of phase 2"]
    Boss --> Stage["WilyCapsuleHealthStage<br/>cards, rests, chains per stage"]
    Boss --> Gait["WilyCapsuleWalkGait<br/>where the walking feet go"]
    Boss --> Stations["WilyCapsuleStations<br/>where the capsule parks"]
    Boss --> Hull["WilyCapsuleHullMotion<br/>hop, bob, pull: the hull center"]
    Boss --> Tells["WilyCapsuleTells<br/>pose, face, sound per card"]
    Boss --> Breakup["WilyShipBreakup<br/>break-up and wreck tables, timeline"]
    Boss --> Field["WilyShipDebrisField<br/>flying parts and effects"]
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

## The break-up of the phase 1 ship

```mermaid
sequenceDiagram
    participant B as WilyFinalBoss
    participant D as WilyShipDebris
    participant W as WilyPlaneBody (wreck)
    B->>D: spawn at the phase 1 defeat
    B->>B: BREAKUP_EVENTS, 3 s: stages 1-4, bursts, pieces
    B->>B: fly-up with smoke
    B->>W: spawn above the room (debris, final-break runnable)
    W->>W: fall, land, LANDING_EVENTS, 1.25 s burn
    W->>D: final blast, 17 chunks, junk
    W->>B: final-break runnable; the wreck goes
    B->>B: capsule drops 0.35 s later, phase 2
    B->>D: release at the transition END; it goes when empty
```

- `WilyShipBreakup` holds the tables of the art handoff (`temp/mega-refactor-077j-wily-final-boss/breakup-art/`):
  the timelines, the pieces, the chunks, the junk, the flames and the hitboxes per stage, all in art px from the hull
  frame center. The stage and wreck frames are 256x112 with the center of the 256x256 hull frame.
- The stage strips pack as one indexed region (`breakup/stage`, index 1-4): the trailing `_N` of a frame name is an
  index for TexturePacker.
- Only the hull hurts. In the transition the phase 1 body turns off its hover set and shows the boxes of the drawn stage
  (`STAGE_BOXES`), so a part that flies off takes its box in the same frame; the wreck has `WRECK_BOXES`. Each box is
  the hover box cut to the opaque art; `WilyShipBreakupTest` checks the boxes against the frames.
- Pieces, chunks, junk, bursts and smoke live in one `WilyShipDebris` entity (a fixed sprite pool of
  `WilyShipDebrisField.CAPACITY`). It and the wreck go on a level reset; the boss destroys both in its own destroy.
- The phase 2 to 3 transition and the final defeat keep the blink and the explosion entities.

## The cycle of phase 2

```mermaid
stateDiagram-v2
    [*] --> HOVER
    HOVER --> FRENZY_ROAR: first hover of the frenzy
    FRENZY_ROAR --> HOVER
    HOVER --> REST: rest card
    HOVER --> COLLAPSE: collapse card
    HOVER --> PREPARE: attack card
    REST --> HOVER
    COLLAPSE --> HOVER
    PREPARE --> Attack: the card's attack
    Attack --> PREPARE: the stage chains the next card
    Attack --> HOVER
```

- The health bar (30 HP) has three stages (`WilyCapsuleHealthStage`): the probe (30-21), the brawl (20-11), the
  frenzy (10-0). A stage starts at the next hover start, never inside an attack; the deck then deals that stage's
  cards. The probe pins with one claw (the other one hangs). The brawl adds the walk. The frenzy roars once (angry
  face, alarm, hull and room shake), replaces the rest card with the collapse, which closes each round, and chains a
  second attack after the first (hard mode chains two claw attacks from the brawl). A chained attack gets its own
  tell and never chains again.
- Collapse: the hull sags over the room center, low over the floor; the claws hang limp with no drift, the face is
  `phase_2/collapse` and steam rises from two vents; then the hull rises a little and the next hover hops on. No
  gloat starts in a collapse.
- Claw walk: the hull drops level over the lowest floor (`WilyCapsuleWalkGait.HULL_HEIGHT`) and both claws plant
  (`WilyCapsuleTentacle.plant`, `phase_2/scissors/plant`), clear of Mega Man. Each step, the claws in turn: the
  stepping claw rises straight up, tracks Mega Man at the hang height (`reachAndHold`), hangs still over him, chops
  twice, stamps where it hung, and the hull shifts over the middle of the feet. A lifted claw never sweeps low. The floor under a foot comes from the room's grounds
  (`lazor_ground_N`): a foot on a bump plants on the bump.
- The orb clock stops during a gloat, a walk, a collapse, a low sway, a dive and a charge. The orbs pause beside the
  platforms, never over one (`WilyCapsuleStations.orbPauseX`).
- Low sway: the tell spreads the claws above the platform heads. The hull gathers the claws to hang, drops at the
  room center, sweeps one sine period on the low line (x = center + amplitude · sin), and rises at the center with
  the claws tucked. The claws do not drift in the whole move. The low line is at most `LOW_SWAY_LINE_MAX_Y`, so the
  platforms stay above the hull's top cap all the way.

- A hover deals the next card from `WilyCapsuleAttackDeck`, hops to the station that the card needs
  (`WilyCapsuleStations`), then settles there. The hop reads ahead: the whoosh plays as the hull leans a little toward
  the station, then it hops; the claws hold still in the hover pose until the hop ends, and drift again at the
  settle. A rest card adds a rest at the station, where the hull drifts on a slow sine (toward the room center from a
  side station) and the claws hang; an attack card shows its tell in PREPARE (`WilyCapsuleTells`: a claw pose, a
  face, a sound), then attacks. So each attack starts from a station, except the second attack of a chain, which
  starts where the first one ended.
- A dealt card must fit where Mega Man is, or it becomes a lunge (a pin after a lunge): a dive and a walk only while
  he is below the platforms, a charge only from a station far enough from him. A charge's tell aims at him, leans
  the hull toward the aim and locks the aim just before the attack.
- `WilyCapsuleHullMotion` holds the hull anchor. Hops ease it; the attacks (dive, charge, low sway) move it
  directly; the boss sets the body center to its hull center each frame, so the fixtures move with the hull.
- A downward SIMPLE stab at a grounded Mega Man goes on to the floor; a claw that reaches it sticks there
  (`WilyCapsuleTentacle.STICK_DURATION`), and the hull is pulled down toward it: the punish window of a dodge.
- A new hit on Mega Man starts the gloat: the capsule holds still and laughs, the state timers and the orb clock
  stop, and no claw stays stuck. The orbs keep their own clock otherwise.

## Rules a change must keep

- Every offset and anchor is a whole NES px (2 game px); 1 art px of the ship is 1 NES px.
- The ship frames keep the hull registered (top row 75, cols 5-251); art animates only local parts. Whole-hull motion
  comes from `WilyShipMotion`, never from the frames.
- Flames are decorative: no fixtures, no damage. So are the break-up's pieces, chunks, junk and effects.
- A break-up hitbox covers only drawn art: a change of a stage or wreck frame updates `STAGE_BOXES` or `WRECK_BOXES`.
- The capsule light is several overlapping circles, so its count stays within `HangarLights.CAPACITY`. Phase 3 adds no
  light: one on the real capsule would show which ones are fake.
- Flame animation defs stay out of the boss's `animDefs`: its `init()` adds a `_frozen` def for each key there.
- Phase 2 keeps rest windows in both modes: hard mode shortens the hops, the rests and the walk's lifts and shifts,
  never the tells (also a step's hang and chops), the stamp speed or the punish windows (the stuck claw, the
  collapse).
- A tell is one entry per card in `WilyCapsuleTells`; a new card gets a pose, a face of the existing phase 2 frames
  and a sound there, and its own state in the boss. A tell's claw path never passes the space where Mega Man stands on
  a platform (`WilyCapsuleTells.tellPose`), and no rest or hover pose puts a tip there. The platforms' places are in
  `WilyCapsuleStations`. A new card joins the decks through the stage lists in
  `WilyCapsuleHealthStage`.
- A walking foot is a held move of the claw (`holding`), not a stuck claw: the gloat frees stuck claws only, and the
  stuck-claw pull of the hull ignores planted feet.
- Both pods take their flicker frame from one clock in the boss, the right pod one frame late, so a key change of one
  pod never puts them in step.
