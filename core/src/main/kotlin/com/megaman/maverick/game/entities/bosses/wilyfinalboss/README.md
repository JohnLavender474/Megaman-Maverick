# Wily final boss parts

Parts of `WilyFinalBoss` (in `entities/bosses/`) that hold one concern each, so that each can be tested alone. The boss
owns the state machines and calls these parts; the parts never read the boss.

The history of the design is in item `077j` (its branch ticket and PR #511).

## The parts

```mermaid
flowchart LR
    Boss["WilyFinalBoss<br/>states, body, sprites"] --> Volleys["WilyPlasmaVolleys<br/>pellet directions of a volley"]
    Boss --> WarmUp["WilyVolleyWarmUp<br/>mouth glow and jaw before a volley"]
    Boss --> Motion["WilyShipMotion<br/>bob and recoil: one draw offset"]
    Boss --> Thrusters["WilyShipThrusters<br/>which flame each pod shows"]
    Boss --> Fx["WilyShipFlightFx<br/>boom, arc, streaks, afterimages"]
    Boss --> ShipLight["WilyShipLight<br/>thruster light on the hangar, phase 1"]
    Boss --> CapsuleLight["WilyCapsuleLight<br/>flickering glow on the hangar, phase 2"]
    Boss --> Pattern["WilyCapsuleAttackPattern<br/>next card of phase 2"]
    Boss --> Stage["WilyCapsuleHealthStage<br/>round, body cards, rests, chains per stage"]
    Boss --> Gait["WilyCapsuleWalkGait<br/>where the walking feet go"]
    Boss --> Stations["WilyCapsuleStations<br/>where the capsule parks"]
    Boss --> OrbSpots["WilyCapsuleOrbSpots<br/>where the capsule fires an orb volley"]
    Boss --> Hull["WilyCapsuleHullMotion<br/>hop, bob, pull: the hull center"]
    Boss --> Slingshot["WilyCapsuleSlingshot<br/>where a slingshot snap plants and stops"]
    Boss --> Tells["WilyCapsuleTells<br/>pose, face, sound per card"]
    Boss --> Cannons["WilyCapsuleCannons<br/>cannon holes, strip and frame"]
    Boss --> HitShapes["WilyCapsuleHitShapes<br/>phase 2 shields and damageable shapes, jaw plate shields"]
    Boss --> Barrels["WilyCapsuleBarrel (hazards)<br/>barrel: shields, damagers, health, break"]
    Boss --> CapsuleFx["WilyCapsuleFx<br/>capsule jets, hit spark, smoke, backfire"]
    Boss --> JetFlame["WilyCapsuleJetFlame<br/>damager boxes of the capsule's jet flames, phase 2"]
    Boss --> MechPattern["WilyMechAttackPattern<br/>next card of phase 3"]
    Boss --> PartTell["WilyMechPartTell<br/>tell of the fist or the mouth before an attack"]
    Boss --> MechStage["WilyMechHealthStage<br/>round, idles, counts, mouth patterns per stage"]
    Boss --> Respawn["WilyMechFistRespawn<br/>timeline of a new fist out of its socket"]
    Boss --> PowerOn["WilyMechFistPowerOn<br/>dormant look and power-on beat of a harmless fist"]
    Boss --> Ram["WilyMechFistRam<br/>line-up and course of a fist's ram"]
    Boss --> FistBlock["WilyMechFistBlock<br/>a fist's block: push, carry, squeeze, pass-through per player"]
    Boss --> FistHull["WilyMechFistHull, WilyMechFistFlame<br/>a fist's block, shields and damagers on its art"]
    Boss --> FistLook["WilyMechFistGlowLook<br/>the blue and the red look of a fist"]
    Boss --> Curves["WilyMechFistCurves, WilyMechFistReturn<br/>a fist's hover, wind-up, launch, impact, return"]
    Boss --> Impact["WilyMechFistImpact, WilyMechFistRubble (decorations)<br/>dust, chunks and rubble where a fist hits"]
    Boss --> Waves["WilyMechFistWave (projectiles), WilyMechFistWaveCourse<br/>red waves of a fist's crash, and their way"]
    Boss --> FistBlast["WilyMechFistBlast, WilyMechFistExplosion (decorations)<br/>crack, blast, embers and junk of a destroyed fist"]
    Boss --> Palm["WilyMechPalm, WilyMechPalmPose<br/>beats, hover and shots of the open palm; its art numbers"]
    Palm --> PalmOrb["WilyMechPalmOrb (projectiles)<br/>the orb of the eye in the palm"]
    Boss --> HeadFall["WilyMechHeadFall<br/>fall of the head at a defeat in its sortie"]
    Boss --> Breakup["WilyMechBreakup, WilyMechDestruction (decorations)<br/>break-up of the whole mech at the defeat"]
    Boss --> ArmBreakup["WilyCapsuleArmBreakup (decorations)<br/>the claw arms burst part by part as phase 2 ends"]
    Boss --> HeadFlame["WilyMechHeadFlame<br/>damager boxes of the flames under the flying head"]
    Boss --> MouthOrbs["WilyMechMouthOrbs<br/>clock and angles of the mouth patterns"]
    Boss --> Lobs["WilyMechLobs<br/>landings, wall bounces and arcs of the lobbed burst orbs"]
    MouthOrbs --> ElectricOrb["WilyMechElectricOrb (projectiles), WilyMechElectricAim<br/>electric orb and its pillar, where it hits"]
    Boss --> MouthBarrel["WilyMechMouthBarrel<br/>the barrel the mouth orbs leave from: rise, lock, recoil, stow"]
    Boss --> Cubes["WilyMechCube (projectiles), WilyMechCubeFormation<br/>cubes and where they form"]
    Cubes --> CubeJunk["WilyMechCubeDebris (decorations), WilyMechCubeJunkField<br/>glass shards (FallingPiece) and effects of a cube's break"]
    Boss --> Breakup["WilyShipBreakup<br/>break-up and wreck tables, timeline"]
    Boss --> Field["WilyShipDebrisField<br/>flying parts and effects"]
    Motion -. offsetY .-> Draw["ship draw center"]
    Draw --> Hull["hull sprite"]
    Draw --> Flames["2 flame sprites"]
```

## Start phase (test rooms)

- The optional int prop `start_phase` (`WilyFinalBoss.START_PHASE`) on the boss's spawner starts the fight at phase
  1 (the default), 2 or 3; any other value throws at spawn. Rooms `wily_phase2` and `wily_phase3` of
  `RefactorTest077.tmx` use it, so that a play test of phase 2 or 3 skips the phases before it: each is a copy of the
  arena `wily_room` of `WilyStage3_v4.tmx` with the entry shaft above it.
- A start at phase 2 builds only that phase: the capsule where the phase 1 transition lands it, with its claws, and
  the phase 2 bar. A start at phase 3 starts the phase 2 to 3 stand-up at its first second (owner, Q2): the capsule
  at the same place, no claws, the phase 2 bar empty; the fight follows as after a phase 2 kill. No phase 1 entity
  (lazors, flight arrow, warning signs) spawns; the room grounds load at spawn for every phase. The boss is ready when
  every player stands on the ground, also on the edge of a ledge with only his body over it (`playersLanded`), as the
  first swoop of phase 1 waits; its logic (also the stand-up) holds until then.
- The two test arenas share one `HangarBackground`, centered between them: backgrounds show and hide by name, so two
  objects of one name would both draw.

## The ship draw in phase 1

- One function of the boss gives the ship draw center (body center, half a tile up, plus `WilyShipMotion.offsetY`). The
  hull, its overlays, the flames and the spawn points (mouth, missile holes, hatch, beam tops) all use it, so they move
  together. The body and its fixtures do not move with the offset.
- The flames are 2 sprites behind the hull, one per pod. `WilyShipThrusters` maps a `WilyShipThrusterCase` (which the
  boss derives from its state; two cases are the phase 3 head's), the velocity, the flip, frozen, the phase and "ship
  hidden" to a strip, a tier, a flip and an anchor per pod. The anchors are art pixels of the 256 px ship frame; a
  flipped ship mirrors them.
- A fly-in shows the tilt pose and the retro flame from `FLY_IN_RETRO_LEAD` (0.5 s) before its slow-down: the boss
  compares the distance to the target with the slow-down distance plus the fly-in speed times the lead, so the lead is
  the same time at every fly-in speed (a shorter fly-in starts with the retro). One field, `flyInRetroBurn`, says that
  the tilt is drawn: the hull key, the thruster case and the fixtures (the tilt set, as in the slow-down) all read it,
  so the hitboxes match the drawn hull (owner, 2026-12-11). The speed and the bob follow the slow-down itself
  (`flyInDecelerating`).
- The hitboxes of the whole ship are the tables of `WilyShipHitboxes`: one per drawn pose (front view, tilt, side
  flight), mirrored with the drawn flip, never by the velocity (a frozen ship has none). Every box hurts; a shielded
  box also bounces shots. The horns, the chin and the tail fin of a front view hurt but let shots pass, and so do the
  horns and the front wing in side flight, so that shots still reach the skull; the purple parts behind the head
  bounce shots (owner, 2026-12-22). The chin box follows the frame of the drawn jaw, and a dropped jaw takes damage
  as the head does. A change of a phase 1 frame updates the tables.
- A sprite pre-process and an animator run in no fixed order. So both call the same functions of the boss (ship
  hidden, ship flip, thruster case) on the current state; neither reads another sprite.

- Every phase 1 pellet volley has a warm-up (`WilyVolleyWarmUp`): the mouth glow and the jaw (`phase_1/mouth_glow`, the
  frames of `open_mouth`, which the roar keeps) start together 0.6 s before the shot (`SHIP_LEAD`; owner, 2026-12-26:
  0.4 s was "still not enough time before the volley"), and the shot fires as glow frame 8 starts. The glow swells in
  pulses over the same strip, so that no frame stands still. The boss reads the warm-up time from what times the shots:
  the sway angle in the lazor attack, the end of each delay in the barrage. The glow sits on the pellet spawn point and
  hides when frozen, in a transition and when the attack ends. The mouth of phase 3 keeps its own 0.4 s (`LEAD`).
- Each volley of the lazor attack has its own place in the sway of the ship (`LAZOR_VOLLEYS`, `LAZOR_VOLLEYS_HARD`), so
  the time between two volleys varies. They fire only around the three turns at the walls (owner, 2026-12-26: some
  volleys asked for a very fast reaction, and one for a stand half off a ledge). With the fixed delay before, some fired
  as the ship crossed the room: the beams made Mega Man run and hop, and the gaps fell on the edges of the floor bumps.
  Hard mode fires three volleys at the last two turns, normal mode two.
- The last volley of a turn shuts the lane beside the ship (`PELLET_SPREAD_GAP_SWAP`; hard at all three turns, normal at
  the last two), so Mega Man steps toward the beam (owner, 2026-12-26: "toned down the difficulty just a tad too much").
  Without it, one place on the floor between the wall step and the bump was safe from every volley of a turn. The new
  lane is about 0.8 tiles wide, on the flat floor beside the bump.
- The pellets of a barrage volley fly 22.5 degrees apart (owner, 2026-12-26: "the pellets in the volley shots need to be
  more spread out"; 15 before), about 2.8 tiles at the floor below the ship. The spreads
  1 and 2 of the lazor volleys did not change with it: the owner wants them as they are.
- Every pellet of the fight, in phase 1 and out of the phase 3 mouth, flies at 7 tiles per second in both modes
  (`WilyPlasmaPellet.SPEED`; owner, 2026-12-25: "Make sure that the speed of pellets is the same across all 3 phases";
  before, 10 in phase 1, 7.5 or 9 in phase 3). In a lazor volley it is the speed down, so that all pellets of the volley
  land together: its diagonals fly at 7.8 to 9.9. Phase 2 has no pellets. The lazor volleys fire 8 to 20 degrees of the sway
  earlier than at 10, so that their pellets land while the beams are still slow. At 6.5 the fastest sway leaves no
  such place for three volleys at a turn.

- The boss health fill holds the logic, but the ship must not look still (`updatables/README.md`). So the flight
  effects, the hangar lights, the flame flicker, the capsule light clock and the hover bob also run in the boss's
  visual updates, but only in a frame whose logic did not run; in every other frame the logic runs them at their
  place, as before. Run after the logic, they would look different (a fly-by start flashed the arc for one frame).
  The bob keeps its gates there: phase 1, not frozen, not defeated, no phase transition. The thrusters stay part of
  the boss (owner, 2026-12-17).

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
  `WilyShipDebrisField.CAPACITY`). It and the wreck go on a level reset, and the debris also on a room change; the boss destroys
  both in its own destroy.
- The last hit of phase 1 blinks the breaking ship as any hit does (owner, 2026-12-22). The phase 2 to 3 transition and
  the final defeat keep the blink and the explosion entities (the defeat only until its ruptures start).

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
    Attack --> PREPARE: the frenzy chains a claw attack into a body attack
    Attack --> HOVER
```

- The attack pattern (`WilyCapsuleAttackPattern`) works like the phase 1 rolls, so that the fight reads as rounds a
  player can learn: each round deals its stage's slots in order, a claw attack and a body attack in turn, and one
  closing card (a short probe round: claw, body, rest; later rounds: claw, body, claw, body, then a rest or the
  collapse). A claw slot alternates a lunge and a pin over the whole fight. A body slot rolls the stage's body cards
  by weight: a dealt card drops back to the base weight, a card that waits gains weight, and the last body card never
  comes twice in a row while another one fits.
- The health bar (30 HP) has three stages (`WilyCapsuleHealthStage`): the probe (30-21), the brawl (20-11), the
  frenzy (10-0). A stage starts at the next hover start, never inside an attack; the pattern then deals that stage's
  rounds. The probe pins with one claw (the other one hangs). The brawl adds the walk, and the other claw of a pin
  stabs the same aim a moment after the pin. The frenzy roars once (angry face, alarm, hull and room shake), closes
  each round with the collapse, and can chain a claw attack into the body attack after it (a chance per stage and
  mode; no chains before the frenzy). A chained attack gets its own tell and never chains again.
- Collapse: the hull sags over the room center, low over the floor; the claws hang limp with no drift, the face is
  `phase_2/collapse` and steam rises from two vents; then the hull rises a little and the next hover hops on. No
  gloat starts in a collapse.
- Claw walk (owner, 2026-12-25: the walk covers the whole room and the walls; after the next play test: a Mega Man who
  ducked still beside a floor bump was never hit, and the walk now takes turns between "back off" and "attack"): back
  off, attack with 2 stamps, back off, attack with 1 stamp (`Phase2ConstVals.WALK_ATTACK_STAMPS`), about 6 to 9 s, hard
  5.5 to 7.7 s.
  - Back-off (`backOffSpot`): the capsule goes to the side of the room far from Mega Man's place at that moment. The claw
    of that wall plants on it, the other one on the floor 5.5 tiles from it, at least 3 tiles from him. The first
    back-off is the drop from the hover. The later one is quick steps with a 0.1 s hang and no chops, as they aim at no
    one. The hull leaves with the last step, so that the arm of a claw planted by him does not come down on him.
  - Attack (`stampSpot`): the claw that lands nearer him (`attacksWithLeftClaw`) goes straight away from its surface,
    follows him at the hang height (`reachAndHold`) for 0.6 s (hard 0.5 s) at most, hangs still over him for 0.3 s, chops
    for 0.4 s, and stamps where it hung (`plant`), while the hull comes after it. A second stamp is the other claw's, at
    least 3.5 tiles from the first one. A lifted claw never sweeps low.
  - The floor under a foot comes from the room's grounds (`lazor_ground_N`): a foot on a bump plants on the bump. When
    Mega Man is on the floor beside a bump, the foot goes beside the bump too (`besideHigherGround`): on the bump, its
    claw stops over the head of a ducking Mega Man.
  - Floor feet reach from wall step to wall step (2 tiles from each side), 3.5 to 9 tiles apart; beside a foot on the
    wall they may come as near as 1.5 tiles, and it sets no most gap, since its arm hangs over Mega Man's head.
  - When Mega Man is on a wall step or a wall, the claw of that side stamps on the wall at his height
    (`plantOnWall`), 4.25 to 5.25 tiles over the room's bottom: over the step, with its arm under the platforms. The hull
    is at the room's center then, so that the claw points at the wall. He drops to the floor to dodge: a wall foot passes
    over who stands there.
  - The hull stays 5.5 tiles from the sides. In an attack it is almost over the stamping claw (`attackHullX`), so that
    the arm comes down steeply and leaves the floor beside it free. It walks over the head of a Mega Man on a bump, 1
    tile higher with the bottom barrel of hard mode on (`HULL_HEIGHT_OVER_BARREL`).
- The cannon clock runs only in a hover, a rest and a tell (the tell since round 5, so that the shorter hovers keep
  about the old number of volleys a minute), never in an attack. Outside a volley hover it holds just before the
  charge-up art (80 % of the clock), so no volley flies out in a tell or an attack. A hover that starts with no orb out and the clock
  within one hover's length of the hold is a volley hover (owner, 2026-12-20: orbs fired from a spot where both hit a
  platform): it deals no card; the capsule picks an orb spot
  (`WilyCapsuleOrbSpots`), hops there with the claws tucked, with no bob. The charge-up runs in the hop's last part,
  timed to end as the hop ends (owner, 2026-12-20, round 5: the capsule waited at the spot for the clock): the clock
  skips to the hold if it is not there yet, then runs on: the charge-up art, the 1.1 s charge-up sound in the clock's
  last 1.1 s, and the volley, which flies out only once the capsule holds still at the spot. A charge-up longer than
  the hop ends at the spot. Then the same hover deals its card and hops on. No tell or attack ever cuts the charge-up
  off, and hard mode keeps the same clock rule.
- The orb spots are the room's `orb_spot_N` objects (Tiled, `children` of the boss; the boss's spawn props name
  them; `onSpawn` throws when there are none). A spot is a body center. Both test rooms and `WilyStage3_v4` use the
  same three spots, from the room's bottom left in tiles: (6.5, 11.5), (9.5, 11.5) and (8, 6). They came from a
  sim harness that ticks the real `WilyCapsuleOrb` against a dense grid of still and moving Mega Man places; spots
  between y 6.5 and 9 fly their orbs out into the platforms.
- The capsule picks the spot whose orbs (those of whole barrels) have the best paths to Mega Man's box now and to where
  he would be in 0.5 s (`WilyCapsuleOrbSpots.choose`). For each orb, a swept path from its pause point is SURE (clear of
  platforms and the floor), SAFE (clear of platforms), LIKELY (blocked, but the steer's detour round the first platform
  is clear) or RISK. The rank puts fewer RISK orbs first, then more SURE, more LIKELY, then pause points at least 3
  tiles from Mega Man, then a spot other than the last one; a tie goes to the spot nearest the capsule. The check is a
  few swept-box tests per spot, once per volley. Change a spot, the rank or the steer, and re-run the
  `WilyCapsuleOrbSpotsTest` pass-bar sample: a still Mega Man at any holdable place gets a hit and no platform crash.
- The orbs are `WilyCapsuleOrb`, their own entity (`BigAssMaverickRobotOrb` keeps its look for `GutsTank` and
  `BigAssMaverickRobot`). They spawn at the holes (`WilyCapsuleCannons`), with the launch muzzle over them. Once out,
  each orb flies to its pause point, pauses and launches at Mega Man on its own clock, whatever the capsule does: a
  tell, an attack, a collapse, a gloat or a freeze never holds an orb (owner, 2026-12-17: orbs sat still through an
  attack sequence). Both orbs of a volley launch together, a pause after the later arrival. The cannon clock starts
  again when both have launched or gone; an orb shot down before its launch counts as gone only at the time it would
  have launched, so shooting orbs down never brings the next volley sooner. When phase 2 ends, the orbs that have not
  launched pop where they are; launched orbs fly on. The orbs pause beside the platforms, never over one
  (`WilyCapsuleStations.orbPauseX`); the pause points keep their place from the cannon offsets, not from the holes. The
  orbs keep this volley geometry at every spot (`WilyCapsuleOrbSpots.plan`). A broken barrel's hole fires no orb and
  shows no cannon art; while every barrel is broken no volley hover comes (`WilyFinalBossPhase2BarrelTest`,
  `WilyCapsuleBarrelContactTest`). The hard-mode bottom orb flies 2.5 tiles straight down from the bottom barrel's
  mouth, or stops short of the first platform or ground box on that path (`WilyCapsuleOrbSpots.bottomPause`), and
  launches with the side orbs. The spot pick and the volley plan judge only the side orbs.
- The barrels (owner, 2026-12-21) are `WilyCapsuleBarrel` entities on the capsule, as the fists are in phase 3: one on
  each side, and in hard mode a third under the skirt that points down, on its mount (`WilyCapsuleBarrelMount`). The
  capsule frames of phases 2 and 3 no longer draw them. A barrel bounces shots off with `SHIELD` boxes fitted to its
  art, and a shot of Mega Man on a box also costs it health: 30 health in both modes, a full
  charged shot, a moon scythe and an axe cost 6 (6 hits break it with any other shot, 5 with these; owner, 2026-12-22:
  every cost is 2 above the old one, and 2026-12-26: 1 more, twice, so every cost is 4 above the old one), any other shot 5,
  and after a hit no shot costs health for 0.75 s, as
  `GutsTankFist` (owner, 2026-12-21). The touch of the needle spin costs 5, with the same pause
  (`WilyCapsuleBarrel.takeSpinHits`). The pause also keeps one shot that touches several boxes to one hit. The moon
  scythe and the axe cut through a barrel's shields and can go on to hit Wily for 1; they also pass a shield of the
  capsule's skull or skirt while they touch a shield box of a barrel, since those boxes meet the barrel's and a shot a
  tile wide touches both (`WilyCapsuleBarrel.cutsThrough`; owner, 2026-12-22). A charged shot, full or half, that
  touches a barrel bursts into its `ChargedShotExplosion` there instead of bouncing (the barrel takes its cost from the
  shot's own contact, the explosion has no `PROJECTILE` fixture and costs nothing more). Other shots still bounce off
  the barrel. Below half health it shows `damaged`; a collapse
  shows a whole barrel damaged, and a freeze shows `frozen` (`frozen_damaged` below half). At 0 it breaks: its boxes go,
  the `debris` strip plays once over the `broken` stub, which stays until the respawn (below), and that side is
  open to shots at Dr. Wily. A break costs the boss no health. It starts the break reaction (owner, 2026-12-21;
  `Phase2ConstVals.BREAK_REACTION_DURATION`, 1 s): Dr. Wily is scared for 0.4 s, then angry, and the state timers, the
  hull, the claws and the cannon clock hold, while orbs that are out fly on. A second break restarts it; a freeze ends
  it, and a defeated boss or a transition does not start it. A collapse keeps its own face. A barrel hurts Mega Man on
  contact through `DAMAGER` boxes fitted to its art, the same boxes as its shields; a broken barrel's damagers shrink to
  its stub (`WilyCapsuleBarrelContactTest`). The hull has no cannon damagers in phase 2 or 3, its skull damager stops
  above the barrels, and its body damagers follow the art down to the skirt's bottom corners
  (`WilyCapsuleHitShapes.placeHullDamager`). The bottom barrel stays out in a dive and a slingshot, and overlaps the
  floor for the moment of a slam (owner, 2026-12-21). The boss places the barrels each time it moves the body. A level
  reset or a respawn brings them back whole. No damage of phase 2 comes into the fight of phase 3 (owner, 2026-12-23:
  "The barrels should always become fixed at the beginning of a phase"): the stand-up takes it off, see the barrel
  respawn below. They are drawn on the docked head between the head damage and the jaw plate, which draws over every
  barrel in every plate state (owner, 2026-12-21). There a whole barrel takes hits as in phase 2 (owner, 2026-12-22:
  "the barrel on each side of the capsule doesn't appear to be damageable like in the phase 2 fight"): docked, in the
  sortie, with the plate open or closed, at the same costs, hit pause, blink, sound, `damaged` look, break and debris;
  its shields bounce shots (the axe and the moon scythe cut through, a charged shot bursts); in the stand-up it takes
  hits and breaks in the same way (owner, 2026-12-24), and a defeated boss takes no hit. A broken barrel's stub has no
  shield and its hole fires no orb, and once docked their damagers, whole or stub, are the head's cannon damagers (in
  the stand-up too). A break in phase 3 costs the boss no health and changes only Wily's face (scared 0.4 s, then angry,
  1 s in all; `Phase3Handler.startBreakFace`): the state machine, the fists, the cubes and the jaw plate run on. A
  volley that charges when a barrel breaks fires from the barrels that are whole when it flies out; when the last whole
  barrel breaks, the charge-up ends at once, and the plate opens for the aimed fan from the mouth.
- The barrel respawn, in phases 2 and 3 (owner, 2026-12-23: "blink in and respawn after being destroyed"): a barrel
  stays a stub for `WilyCapsuleBarrel.BROKEN_DURATION` (15 s, hard 10 s; a break takes 3 to 4 s of hits), then a new one
  blinks in over the stub for 1 s, faster in the last 0.4 s, and is whole with full health and a power-up sound
  (`WILY_BARREL_MEND_SOUND`), as often as it breaks. Until then it is `broken` in every way, and the blink is only
  drawn.
  The hole, the volley hovers and the spot pick ask `barrelBroken` each time, so they recover with it.
  - The broken time runs through every move, a gloat and a break reaction; it holds in a freeze and in both
    transitions. A defeated boss gets no barrel.
  - The stand-up mends the barrels (`WilyMechStandUp.BARRELS_BLINK_TIME`, 3.5 s, as the neck meets the capsule: the
    capsule has sat still at the dock since 2 s, the last heave's shake is over, and the lit mech and the smash come
    later). Each barrel that phase 2 broke blinks in with the blink above (1 s, whatever was left of the broken time,
    with no wait for a player: the blink warns, and nobody can stand at the docked capsule). At `BARRELS_MENDED_TIME`
    (4.5 s) the damage of phase 2 is gone from every barrel, one that was only damaged too, with one complete sound for
    all barrels (`PhaseTransitionHandler.updateBarrels`). The fight of phase 3 begins 3.3 s later. A phase 2 start, a
    level reset, a respawn and a direct start (`startPhase` 2 or 3) have whole barrels:
    `Phase2Handler.spawnBarrels` spawns them.
  - The hits of the stand-up itself stay (`WilyCapsuleBarrel.standUpDamage`): the mend gives back only what phase 2
    took, and a barrel that breaks in the stand-up, before or after the mend, is broken when the fight starts. Its
    broken time starts to run there. 6 hits break a whole barrel (5 with the 6-cost shots; 0.75 s apart, so 3.75 s of hits at least, or 3 s); one that phase 2 damaged can break sooner, until the
    mend.
  - The blink runs, and the barrel completes, only between moves that it would change
    (`WilyFinalBoss.capsuleBarrelsMayRespawn`). Phase 2: not in a dive, a charge, a slingshot, a walk or a collapse, nor
    from the start of a volley hover to the end of the launch muzzle. Phase 3: only while the jaw plate is closed (not
    in a cube print), and not from the start of a volley's charge-up until its plate opens, so a head window or a volley
    ends with the barrels that it started with. A hold shows the plain stub, and the blink then
    starts over.
  - It completes only with no player within 0.25 tiles of its boxes; until then it blinks on.
- A launched phase 2 orb steers (owner, 2026-12-19): each frame it tests its swept path (its body width, so a graze
  counts) to Mega Man against the live `WilyArenaPlatform`s. A clear path aims at him; a blocked one aims at the
  corner of the first platform in the way that gives the shortest way round. The heading turns at most
  `WilyCapsuleOrb.STEER_TURN_RATE` (100 deg/s) at the launch speed, so a dodge it cannot turn in time still hits the
  platform and explodes. It explodes in mid-air `STEER_LIFETIME` (3 s) after its launch. The first aim at the launch
  is unchanged. Phase 3 orbs fly straight, with no lifetime (`spawnCapsuleOrb(steersAroundPlatforms = false)`).
- An orb has 30 HP, and every attack of a player that hurts a normal enemy hurts it, in each state before its explosion
  (owner, 2026-12-26: a fighting chance for a cornered Mega Man): 1 full charged shot, 2 half charged shots or 3 buster
  shots. An attack costs twice its value in the `MEDIUM` table of `StandardDamageNegotiator`, at least 10, so no attack
  needs more than 3 hits (`WilyCapsuleOrb.damageFrom`). A shot that carries a shield destroys it at once (owner,
  2026-12-26): a precious gem, a shard of one, an axe or a moon scythe. Flames, blasts, a sabre and the touch of the
  needle spin count too. An attack counts once, also when it pierces, and a shot with its own blast is one hit; the
  blast can still hurt another orb, and each swing of a sabre chain counts. The area that takes hits reaches 0.25 tiles
  past the orb, so that a running Mega Man's shot does not start behind an orb that is about to touch him. A destroyed
  orb plays its explosion, which still hurts Mega Man.
- An orb explodes on a hit on Mega Man or a block, when a launched orb leaves the room after it was in it (a phase 3
  pause point can be outside the room), on a pop and at a defeat. The explosion plays 0.45 s and hurts only for its
  first 0.2 s. One looped hum plays while any launched orb flies, in phases 2 and 3; a defeat or a phase change stops
  it.
- The phase 2 to 3 transition is the stand-up (`WilyMechStandUp`, about 8 s): the capsule drifts to the dock, the jaw
  plate comes up and shuts over Dr. Wily, the mech
  rises in 3 heaves with a shake each, the neck meets the capsule and its broken barrels blink in whole (3.5 to
  4.5 s) while the mech stands still in its shadow, the light steps up (rim, half, lit) with the reactor's glow and one
  short white screen flash at lit, the fists smash the
  room flat and return to rest, and the fists power on; then the phase 3 bar starts and the
  fists are live. The boss is in phase 3 from the stand-up's start; no lock, no
  controller change, no music call (owner, 2026-12-18). The flash is a `FOREGROUND` sprite over
  the game camera's view.
- The claw arms break apart as the stand-up starts (`WilyCapsuleArmBreakup`; owner, 2026-12-25: "let's have a special
  animation for each tentacle joint blowing up and breaking apart into pieces"):
  - The arms go at the last hit of phase 2 (`Phase2Handler.breakArmsApart`), and one decoration with no body draws their
    parts from then on, so nothing of them hurts, blocks or stops a shot. It runs beside the stand-up and delays nothing.
  - Both arms burst in step from the hull to the claw, one part per 0.1 s: the joints at 0 to 0.3 s, the claw at 0.4 s.
    0.1 s into its burst a joint throws 4 pieces and a claw its two blades, which fly up and to both sides and blink.
    One explosion sound per step, for both arms.
  - A piece or a blade never goes in sight (owner, 2026-12-25: they "leave the screen before they're culled"). It falls
    past the floor and goes once it is wholly below the camera's view, or beside it and moving away; one that is over
    the view falls back in. The longest fall, a blade from the top of the room, ends at about 2.1 s, while the plate
    shuts (1.3 s), the second heave starts (1.5 s) and the capsule ends its drift (2 s).
  - A part that waits is drawn as the arm left it and follows the drifting hull until it bursts. When the claw is in a
    surface or holds its place in the room, it stays there, and the joints follow the hull less the nearer they are to it.
  - Only the end of phase 2 plays it. A start at phase 3 has no arms, and a level reset, a room change or the boss's end
    removes the arms or their parts at once, with no effect.
- The capsule in the stand-up (owner, 2026-12-24: "Let's make it so that the jaw is up, covering Wily, so that he's
  shielded, and the capsule remains a damager through the intro"):
  - The hull and the barrels hurt on contact from the end of phase 2 on, with no gap.
  - No shot costs Dr. Wily health. The barrels take hits, blink and break as in the fight, with the same costs and
    sounds; the axe and the moon scythe cut through them, and a charged shot bursts. The other shapes bounce shots. The
    jaw plate leaves the lying mech at 0.5 s, flies up to the drifting capsule and shuts over Dr. Wily at 1.3 s
    (`PLATE_SHUT_TIME`), with its bite sound. It flies up in the mech's shadow, and from the bite on it is lit as the
    capsule is, its shields cover him, and it stays shut into the fight. Its shields are on it from its first drawn
    frame (0.5 s), and fly up with it (`standUpPlateFromShut`). It hurts only from the bite on: it flies up from the
    floor in the dark, with no warning. Before the bite the bare capsule blinks, and
    shields on the enclosure and the skirt bounce the shots (`Phase3Handler.setStandUpFixtures`), also an axe or a moon
    scythe that has cut through a barrel. The `BODY` fixtures stay off, since a bullet is destroyed at the body of an
    entity that it cannot damage.
  - The contact is fair: the capsule goes to the middle of the room first (1.2 s, slower than Mega Man's run) and up or
    down to the dock from 0.7 to 2 s, both with a slow start. So it does not rise through a platform with him on it, and
    at the dock it is out of reach of the floor and the platforms except in a jump.
  - His face shows only until the plate shuts, scared.
- The smash (owner, 2026-12-23): phase 3 is fought in a perfect rectangle, a flat floor and straight walls. Both fists
  go in step: they rise knuckles down (from 5.6 s), fall through the two `WilyArenaPlatform`s (6.1 s) on down into the
  floor, where the bumps beside them break (6.24 s), hop over to the walls and come down there, where the wall steps
  break (6.81 s), and are back at rest at 7.31 s. The two ground hits have the dust, chunks and rubble of a slam and the
  mech's shake; the platform hit has none, because the level takes no shake while another one runs. Whoever stands on
  something that breaks drops to the floor unhurt.
  - The bumps and the wall steps are `WilyArenaGround` blocks, drawn as the map tiles that they replace. The map has the
    flat floor and the wall under and behind them, in art and in collision.
  - Each blow breaks what is live in the room at that moment (`updateSmash`); no block is kept, so a platform that is
    gone already changes nothing. At the first ground hit the boss also drops all but the floor from its grounds
    (`keepFloorGround`), which the fists read live and their rubble reads again (`WilyMechFist.readGrounds`).
  - After a death everything is back: the blocks' spawners bring them back once the room has been out of the camera, and
    the boss's next spawn fills its grounds from the map again. The fight restarts at the spawner's start phase.
- The fists of the stand-up are the fight's fists (owner, 2026-12-22: no swap): both
  `WilyMechFist`s spawn hidden at its start, and from the rise on
  the boss places them each tick of `STAND_UP` (`placeStandUpFists`:
  place, pose, the mech's light level). In that state a fist hurts nobody and takes no damage; `startFight` changes
  only the state, which holds the glow steady and turns the other fixtures on (the shields are on before it).
- A fist with no power looks dormant (owner, 2026-12-23: nothing told that the fists of the stand-up do not hurt;
  `WilyMechFistPowerOn`). Dormant is the lit fist in the dark navy and rust of the mech's background body, with dark
  knuckle gems and no glow (`fist/off`, `fist_down/off`, the `fist_piece` art, all made from the lit art by one
  palette map). A fist that looks dormant hurts nobody and is no block; the bright fist with a steady
  glow is solid. Shots bounce off the dormant fists of the stand-up too, from the rise on, where they show. The
  fists of the stand-up stay dormant in the lit mech and for the smash: the mech
  swings them as dead weights, so nobody is hit in the transition, on a block or under a fist. A replacement's pieces
  are dormant too.
- The power-on beat is the same for both: the power-on sound, and the rocket coughs (the short flame frames, a rattle of
  1 art px) while a white band sweeps from the rocket to the knuckles in 0.18 s and leaves the lit art behind it;
  then the glow sputters, and at the end of the beat it burns steadily and the fist is live. The fist is harmless for
  the whole beat. In the stand-up it runs for the last 0.5 s (7.31 to 7.81 s, both fists in
  step); a replacement's runs from 1.2 to 1.52 s, through its drop and recoil. The time at which a fist is live did
  not change.
- Phase 3: the capsule docks as the head of the mech (`WilyMechPose.dockedHeadCenter`) and leaves it only in a sortie
  and a fall at the defeat. The plate of a chained punch drops the jaw plate (`WilyMechJawPlate`): the head takes damage only while
  `openToShots` (in the cube print, below, and while the drawn plate is at frame 5 or lower: from frame 5 of the drop, and in the close until it is
  back above frame 5), and the plate's `SHIELD` boxes cover it the rest of the time. Those boxes
  (`WilyCapsuleHitShapes`) cover the whole drawn plate, its edges and its tapering chin (shut: art x 97 to 159, y 50 to
  113), and move with it as it parts, drops, hangs (art y 101 to 157) and rises. While the head is covered, a cap closes
  the gap over a dropped plate. While it is open, the top 9 art px of the plate's boxes are narrower than the damageable
  box (art y 54 to 94), so that a shot as tall as a tile that touches both reaches Wily first. The boxes stay at the
  dock with the plate. While the head is away from it in the sortie, they leave the rows of the open head free, with a
  tile over and under them: at the lowest point of the swing the head hangs in front of the plate, and a level shot at
  it crosses the plate. The hanging plate covers the bottom barrel of hard mode.
- The jaw plate hurts on contact (owner, 2026-12-24: "make sure the jaw is a damager and shield when the mouth opens"; an
  air dash went through the open plate, since the only damagers were those of the hull, down to art y 101). Its `DAMAGER`
  boxes are the shield boxes with no cap, no inset and no free rows: the whole drawn plate in every frame, also with the
  head away, and in the stand-up from the bite on.
  The skull's phase 2 shield boxes are on the head for the whole phase, in the sortie too, and so are
  the skirt's under the damageable box (frame y 96 to 103): they meet that box on an
  edge, so they never cover an open head.
- Draw order (owner, 2026-12-20): every part of the mech draws in `BACKGROUND`, so the tiles (drawn between `BACKGROUND`
  and `PLAYGROUND`) cover it, the ceiling, the walls and the floor included: the body and its overlays, the spikes (clear
  of the ceiling and the walls when the mech stands), the head (in phase 3 and in the whole stand-up), its damage, the jaw plate
  and its sparks, and the fists with their glow and flame. The values are in `WilyMechPose`
  (`*_DRAW_VALUE`), in the order body, spikes, head, head damage, the carried-over barrels, the mouth barrel, the printer light in its slot, jaw plate, then
  the fists (on the docked head the jaw plate draws over every barrel in every plate state, `WilyCapsuleBarrelContactTest`; in the swing of the sortie the plate and its sparks go under all of the head): a fist draws over
  the head and the jaw plate in every state (owner, 2026-12-20), its glow and flame just under it, so a punch, a slam's track or a move-away passes in front of the head, and no state change pops a
  fist from behind the head to in front of it. In front stay the cannons (their launch muzzle covers the orbs, and they
  show only at the docked head, clear of the tiles), the rubble of a fist's hit (`WilyMechFistRubble`: in front of the tiles, under Mega Man),
  the orbs and the screen flash. The stand-up's capsule drifts behind the tiles too.
- The mech's body and shoulder spikes are harmless background art. Nothing joins the head to the body (owner,
  2026-12-23: the tentacles and their tells were distracting). The reactor glow, which shows only in the stand-up, and
  the damage embers stay bright. A spike
  is 20 x 37 art px in its 32 x 56 cell: the standing mech's spikes keep 5 art px to the ceiling and 18 to the wall
  (2 to a wall-sliding Mega Man).
- Glass cubes (owner, 2026-12-24)
  > The cubes have a mad face on them. Remove this look. They should look like purple 'glassy' cubes that shatter on impact.

  The glass fills the middle 20 x 20 art px of a 24 x 24 cell in `phase_3/cube/`. The corners, grid, dithered trail
  and white-hot glass share `appear`. The finished print, hover and flight use `idle`. Two reflections sweep across
  `launch` during the draw-back. A white fracture in `break` opens into separate facets, then pinpoints of light.
  Each strip in `junk/` holds two shard shapes. The spawn angle selects one and the sprite never turns.
- Phase 3 has two rocket fists (`WilyMechFist`, in `entities/hazards/`), one per side, that float free with no arm
  joints (owner, 2026-12-22, as in MM3 and MMX5: a joint at the wall blocked wall jumps); `WilyMechFistMotion` holds
  their places in art px.
  The boss commands the fists; each fist runs its motion.
- A fist rests off its wall (so that the calm flame shows; `WilyMechFistMotion.REST_X`, cell x 14, 29
  art px from the wall to the block, 108 between the two resting blocks). A punch and a level ram still start at cell
  x 2 (`LAUNCH_X`): the fist draws back to its wall in the tell or the line-up, so no launch reaches a player sooner.
  There the block leaves 17 art px to the wall, and the wall covers the flare but for its first 2 art px. The
  wind-up closes that gap to 9, so it squeezes a player who is still in it: one hit, and it lets him out.
- The motion of a fist (`WilyMechFistCurves`; owner, 2026-12-23: the change from idle to flight needed polish) has no
  speed jump but at a hit. A fist that rests or waits hovers 1.5 art px up and down (2.2 s), the two against each
  other; the hover grows from 0. The end of each hold (a punch's tell, a slam's and a ram's hold) is a wind-up: the
  fist pulls back 8 art px against its course (a dive 20, below), and 0.1 s before the launch the rocket catches: the
  launch sound and the red look in place of the blue one (below). The launch leaves a burst of smoke, the fist speeds up
  in 0.15 s and trails smoke (`WilyMechFistSmoke`). A hit sinks 3 art px deeper and springs back, with a last puff from
  the rocket. A stuck fist rattles, twice as wide in the second half, before it pulls out with a scrape; its return
  (`WilyMechFistReturn`) speeds up for 0.5 s, cruises at 11 tiles per second and slows down. A fist that tracks or lines up
  follows its target as a damped spring, and closes the last few art px to the locked aim in its hold. A turn between
  side and down, or side and the slant of a dive, keeps the fist's top at its height (the dive's is 1 art px higher).
- The fist's own body tells where it goes next (owner, 2026-12-23: "Too often, I was hit by a fist quickly moving from
  one idle position to another"; then, of a blinking ghost of the fist at its next place: "weird", "something less
  gimmicky looking"). There is no marker at the next place.
  - An attack: the hold (the white blink, the flare, the wind-up against the course, then red).
  - Moving away, the way back from there, the line-up of a ram and the rise of a slam: the fist draws back 8 art px from
    its way (a quarter of a short way) in 0.3 s, hard 0.25 s (`WilyMechFist.drawBackFrom`), then starts slowly. The
    ceiling is 2 art px over a moved-away fist, so there it draws back off its wall. The draw-back of a resting fist
    stays over a standing Mega Man. The fist carries a rider along ("The rider of a fist", below).
  - The way home from a wall or the ground (`WilyMechFistReturn`): the stuck fist rattles for its last 0.4 s, climbs, crosses
    over the reach of a jump from the floor (its bottom at art y 118.5) and comes down at 45 degrees to its rest place,
    about 1.6 s in all across the room. When the next card starts from the moved-away place, it goes there instead: it
    rises at 45 degrees on its own side. From the ground it climbs straight up, from a wall at 45 degrees. The
    second fist of a double punch crosses under the ceiling, over the first one, and comes down along its wall. It
    takes a rider of the stuck fist along. Its sides and its underside push as those of any blue fist.
  - The blue flame burns in all of these moves (owner, 2026-12-26: "Let's make sure that the blue flames on the fists'
    propellers are always present except when the fist is stuck in a wall or the fist is glowing red. Even an idle fist
    should have the blue flames at the propellers."; before, the rocket was cut here). It stays at the nozzle, straight
    back from the knuckles, so on some moves it leads the fist, and it hurts there too ("Where the flame of a moving
    fist can hurt", below). The metal hurts only by a squeeze ("The rider of a fist", below).
- A hit on a wall or the ground shows (owner, 2026-12-23: a fist seemed to clip into the blocks, which looked cheap;
  `WilyMechFistImpact`, drawn by a `WilyMechFistRubble` per fist). The fist is behind the room's tiles, which cut its
  sunken edge in a straight line; the effects are in front of the tiles, on that line, and under Mega Man, so they never
  hide him or a rider. They never hurt or block, and the motion, the timings and the damage areas are as before.
  - The old impact did not show: its dust was one 32 px strip, most of it for 0.08 s, drawn in white over the white
    fist on a wall and 16 art px too low, inside the tiles, on the ground; and its shake moved the view by 1 art px
    for one frame, 4 times.
  - At the hit: 13 dust puffs in three sizes (28, 18 and 8 art px across; owner, 2026-12-23: the puffs must be large
    enough to hide the seam) that spread along the surface up to 55 art px to each side. A second wave comes 0.08 to
    0.12 s later, so the seam is covered for 0.75 s; a big puff lasts 0.63 s. 12 chunks in the colours of the room's
    tiles fly off the surface, fall, bounce twice and go (1.2 s at most), with a clang on a wall or a boom on the
    ground, and a shake
    along the course: the view jumps each frame by 3, then 2, then 1 art px, 0.28 s in all. The level takes no shake
    while another one runs, so each step ends before the next one starts.
  - While the fist is stuck: a collar of rubble lies on the line where the fist and the surface meet, and a haze
    hangs on it: a puff or a crumb trickles from it every 0.1 s (0.05 s in the rattle), 2 puffs of the middle or the
    small size per crumb. The haze is low (18 art px at most), so the fist over it stays readable.
  - At the pull-out: 2 big and 4 middle puffs, 5 chunks, the 1 art px shake, and the collar breaks up and leaves a
    crack mark that fades in 3 steps over 1.6 s.
  - The surface is known per part of the fist's edge, and each part gets the smashed look at its own height (owner,
    2026-12-23: on uneven ground only the part that stopped the fist had it). A ground hit cuts the ground within the
    collar's width (64 art px) where its height changes. The part that stops the fist has the collar. A lower part
    beside it (the floor beside a bump) has its own collar; under the fist that is a heap (`impact_heap`), at least
    9 art px high, which fills the 6 art px between the knuckles and the floor, with one more big puff. A higher part
    that the fist goes behind (a bump or a wall step beside the hit) has a collar on its top, only where the fist
    overlaps it. The stand-up flattens the room before the first launch, so in play each ground hit has one part. A
    hit on a wall has one collar, which ends at the floor.
  - Each fist has its own rubble entity, so the hits of two fists never take each other's slots. It runs on its own
    clock, also in a freeze of the boss; it goes on a level reset, and after its fist is gone (destroyed, defeat,
    player death) once its last piece has gone. The art turns only in quarter turns.
- The red waves of a crash (owner, 2026-12-24: "When the red fist crashes, it should spawn red waves that run along the
  walls and floor similar to the waves spawned by Reactor Man"; `WilyMechFist.throwWaves`, `WilyMechFistWave`,
  `WilyMechFistWaveCourse`). They are Reactor Man's shockwave with a red palette, at his size: 32 art px off the surface
  and 24 along it, so a jump from the floor (56) clears one. As his, a wave turns one corner at most, no shot destroys it,
  and it ends in the harmless dissipation. It follows a way in the flat room, not contacts, since the arena's walls let a
  boss's shots pass; it passes the fists and hurts players only.
  - Each wave first grows, harmless, as the dissipation played backward; then it runs at 10 tiles per second (hard 13).

    | Wave | Harmless for | Way | Gone after the crash, at most |
    |---|---|---|---|
    | Up the wall | 0.3 s (hard 0.2 s) | from the fist's top to the ceiling | 0.95 s (0.7 s) |
    | Down the wall | 0.45 to 0.6 s (0.35 to 0.46 s), as far as it is under the fist | around the corner and along the floor, to the other wall at most | 1.75 s (1.35 s) |
    | Left and right on the ground | 0.45 s (0.35 s) | to the wall and up it, 13 tiles in all | 1.75 s (1.35 s) |

  - Under a stuck low fist he has only room to duck, and the way to duck the low fist can end there. So the wave that
    comes down hurts only from the fist's rocket end on: the place under the fist is as safe as its top. Who hangs on the
    rocket end of a low fist, less than 32 art px over the floor, is in the wave's way and has to jump on. The wave up the wall has
    left the top before he can jump there from the floor.
  - The way out: a jump over a wave, or, beside a slam or a dive, the top of the stuck fist (40 art px over the floor). A
    player on the wall over a level ram leaves it before the crash.
  - Two waves of different crashes that touch each other both dissipate where they meet, harmless from that frame on
    (owner, 2026-12-25: "Make sure that if two red waves run into each other, then they both dissipate."). It holds
    head on, one behind the other and in a corner alike. `WilyMechFistWave.meetOthers` checks each running wave's body
    against the live waves (`live`) every frame, since the waves place themselves and no contact reaches them: the
    bodies need several frames to pass (0.43 tiles a frame head on at 60 fps in hard mode, against 3 tiles of body), so
    none slips through. The waves of one crash share a token (`WilyMechFistWave.CRASH`, from `newCrash`, set in
    `WilyMechFist.throwWaves`) and never cancel each other. A growing wave takes part (it is drawn and on its way); a
    dissipating one does not, so it cancels nobody. A change of a reach or a start place keeps that no wave of a card
    meets another by its own design (the rows below): a meeting ends both.
  - A hit never ends, stops or slows a wave: it runs on through Mega Man to the end of its way (owner, 2026-12-24: "When
    Mega Man is hit by a red shock wave (spawned from the red fist), the shock wave should continue moving instead of
    dissipating."). Nothing in the code ended it at a hit; the wave down a wall used to end in the middle of the floor,
    just behind most players that it hit, which looked the same. So it runs as far as its card leaves the floor free
    (`Phase3Handler.fistWaveFloorReach`), its front in art px from its wall:

    | Card | Reach | Gone after its crash (hard) | Why no farther |
    |---|---|---|---|
    | Rams, punch and plate | 248, the other wall | 1.75 s (1.35 s) at most | |
    | Double punch, the first fist | 160 | 1.05 s (0.8 s) | gone before the second wave leaves its fist, so the two never meet (if they did, both would dissipate) |
    | Double punch, the second fist | 192 | 1.35 s (1.05 s) | the first fist is still stuck there, and he may duck under it |
    | Sortie | 192 | 1.25 s (0.95 s) | gone before the head leaves its dock (1.32 s), so none runs under the flying head |
    | Slam + punch | 124, the middle | 0.8 s (0.65 s) | the slam's wave runs the same way just ahead: no jump clears both |

    The fade at the end takes 0.3 s more and is harmless.
  - With less than 48 art px of floor between the fist and a wall there is no wave to that side: a player who dodged into
    that corner would be inside it. With less than 96 the wave ends at the wall, so that a jump in the corner clears it.
  - A slam beside a punch throws only the wave away from the punched wall; the punch throws its own there. A slam before
    cubes has a reach of 7 tiles: its waves are gone 1.15 s (hard 0.9 s) after the crash, as the second cube flies.
  - The sound is Reactor Man's shockwave, about 11 dB under the peak of the crash. The fists of the stand-up are not red and throw
    no waves.
- The punch cards: the
  punch before a plate moves the resting fist of the target wall up and out first, then tells (the lane locks), flies
  the high lane across, and holds stuck in the far wall until the plate closes. Its side alternates.
  When that fist is destroyed before it sticks, the plate (or the sortie) opens as soon as the other fist is off its
  wall, so good play never costs the head window.
- The open, docked head is reached from the walls, or from the top of the stuck fist. The enclosure is art y 54
  to 94, and whole side barrels cover it down to y 79, so a buster shot from the side needs its center at y 82 to 96
  (57 to 96 with a broken barrel, which lasts until its respawn, but never ends inside a window). A jump from the floor
  rises 3.5 tiles and its shot is at y 141, one wall jump (2.5 tiles) brings it to y 101: both too low. The second wall
  jump passes the height and a shot in it hits, about 0.8 s after the jump from the floor. The top of the fist that
  sticks in the wall on the high lane is at y 132, one wall jump over the floor: a shot from there is too low (y 121),
  and one in a jump from there hits. The top on the overhead lane is at y 94, two wall jumps up the fist's
  own free end ("The climb of a stuck side fist", below): a shot from there is at y 83 and hits with no jump. The top of one that sticks on the
  low lane is at y 144, a jump and one wall jump from the floor: a shot from there is at y 133, and one
  in a jump from there goes up to y 77, so it passes the open height near the top of the jump, on the way up and down.
  So in each card that opens the plate over
  the docked head no fist that hurts or is solid blocks a wall: the punch and plate has one stuck (harmless) and one
  moved away, a taunt inside a ram or a punch card has one or two stuck, and the mouth orbs and a taunt on its own move
  both away. The moved-away place leaves 26 art px free at the wall (10 in the sortie, 25 to the block), and its
  bottom (y 63) is over that line of fire.
- The rams (`PUNCH`, `DIVE_PUNCH`; owner, 2026-12-22; `WilyMechFistRam`): the fist on the side away from Mega Man (the
  other one if that one is missing) draws back, follows him to its line-up place for 0.9 s at up to 10 tiles per
  second, holds with
  its aim locked and blinks (the warning of the red fist, below), and rams. A level ram flies across at his height, between a center at art
  y 112.5 and the low lane.
- A dive lines up at the upper corner, 18 art px lower than a moved-away fist, pulls back 20 art px along its course in
  the last 0.5 s of its hold, eased (its top stays under the ceiling), and goes in one straight diagonal into
  the ground under Mega Man's x at the lock (`WilyMechFistRam.diveLandingX`), also when he is in the air or on a wall.
  It goes at least 48 art px sideways and stays inside the far wall; the ground is found as a slam finds it. At the lock
  the fist turns to a slant of 45 degrees (`WilyMechFistPose.DIVE`, `fist_dive/`), harmless for 0.08 s (`TURN_DUR`), and
  keeps it to the hit. It hits as a slam does and sticks upright, for the stuck times
  of a ram. Its return goes over his head, as each return from the ground does.
  - The course is 36 (to the far wall) to 69 degrees steep (48 art px sideways), and 61 or less when Mega Man stays in the
    far half of the room, where he is as a dive of the far fist starts. The art does not turn with it, as no pixels are rotated
    here: it is up to 24 degrees off in the steepest dive. A least way of 73 art px would keep the course under 60
    degrees, but would leave a free place at the fist's own wall.
  - The change to the upright stuck pose: both poses have the same center, and their knuckles are 28 and 29 art px under
    it, so nothing jumps. The block and the shields change at the hit; the picture keeps its slant for 0.1 s more
    (`DIVE_LANDING_DUR`), first in a white flash of 0.04 s, while it sinks in, and changes under the dust.
- In every ram the other fist moves away. A level card has 1 ram in stages 1 and 2 and 2 in stage 3; a dive card has 2,
  a dive and then a level ram. Hard mode adds one to each. A ram sticks 0.4 s when another one follows, the last one
  0.8 s. The next ram starts once the last fist is on its own side of the room (`Phase3ConstVals.CROSSING_DONE_DUR`)
  and the fist away from Mega Man is free; the last one goes to its moved-away place, off the wall that the next one hits.
  Else it starts when the last fist is home.
- A ram never lines up on top of Mega Man: when only the fist on his side is there and he is within 44 art px of its
  launch place, it slams in place of the ram, and the card ends with the slam; the other fist moves away if one is at
  rest.
- The cubes (`CUBES`, `CUBES_SLAM`; `WilyMechCube`): the mouth prints them in the air at places 3.5 tiles or more
  from Mega Man (`WilyMechCubeFormation`; harmless, and no shot hits an unfinished one), they hover, then one by one lock
  on him, flash and draw back 6 art px for 0.3 s, and speed up in 0.1 s on a straight course. They
  break on him, on a block, out of the room, or by 3 buster shots (any other shot, and the touch of the needle spin, at once). In a cube card both fists
  move away from the start of its tell and stay away until the last cube has gone (owner, 2026-12-24: the cubes flew
  through solid fists that rested in their way); no place is on a moved-away fist. A cube still passes through a fist
  that it meets. Behind a slam, 2 cubes hang
  until the fist has landed. A cube runs on its own clock, so it always ends; a freeze of the boss holds the ones that
  have not flown.
- A cube breaks as its edge touches a wall, the ceiling or the floor (owner, 2026-12-24: it went halfway into a wall
  first). The walls (`BossArenaWall`) and the middle of the ceiling (`AbstractBlock`) let a boss's shots pass, so no
  contact rule reports them: the cube looks for a solid itself after each world step, and goes back to the point of
  contact before it breaks. The edge of the room is only the fallback.
- A breaking cube throws glass shards (`WilyMechCubeBurst`). On a wall, ceiling or floor, the shards start along
  the contact edge, each one inset by half its cell. The fan follows part of the reflected course and points away
  from the surface even on a glancing hit. Glass dust sprays from the surface. The camera shakes briefly and the heavy
  shatter starts with a thump. Keep both under the weight of a fist hit.
  A shot throws fewer shards along the shot with a lighter shatter and fine splinters. A break on Mega Man or
  outside the room follows the cube's course, and a break at the mech's defeat goes upward. A nonlethal shot
  flashes the cube white, nudges its sprite and knocks off two chips. The launch leaves a glint behind the cube.
- The shards blink, fall through the floor and leave the screen without a collision. They outlive the cube and
  do no damage. For each burst, `WilyMechCubeDebris` throws the pieces as `FallingPiece`s with the
  `FallingPieceDef.WILY_CUBE_JUNK` settings and draws the effects in a fixed pool of
  `WilyMechCubeJunkField.CAPACITY` sprites. The entity goes when its last effect ends, or at once on a level
  reset, a room change or a gate. A piece ends after 2 s, on a room change or after 1 s off camera. These effects
  leave the cube's body, speeds, health and timings unchanged.
- The cube print (`WilyMechCubePrinter`): in the 0.6 s tell of the card, the plate parts to frame 4
  (0.16 s), the mouth barrel rises out of it (0.17 s) and its slot fills with light, with the printer sound (owner,
  2026-12-24: the light and the lines came "directly over Wily"). The slot (art 128, 82) is under Dr. Wily (his art ends
  at y 70, the barrel starts at y 75), and the light and the lines to every place of a cube stay under him. The barrel
  covers his console. Dr. Wily is in view, so he takes damage while the plate stands at frame 4
  (`WilyMechJawPlate.openForPrint`), and only the plate and the barrel bounce shots: the damageable box is art y 54 to 75
  (to 85 before the barrel is up). A buster shot from the side needs its center at y 57 to 72, and a whole side barrel
  covers all of that height, so level shots reach him only on a side whose barrel is broken; no barrel respawns in it. He
  is open from 0.16 s into the tell to 0.1 s after the last cube is done: 1.64 s with 3 cubes, 1.89 s with 4 (hard: 1.39 s
  with 4, 1.54 s with 5), and behind a slam 1.39 s (hard 1.24 s). A hit stops no print; at the defeat the unfinished cubes
  go, the light goes out, the barrel sinks and the plate keeps its frame. The parted plate's chin is at art y 141, 67 over the floor (open: 51, overshoot 50; Mega Man
  stands 24 high and jumps 56), so he walks and stands under it and hits it in a high jump. The boss
  previews the card each tick with `WilyMechAttackPattern.deal`. A changed card starts a fresh tell, including when
  a lost fist makes it a cube card. Then the corners of every place show at once, and the cubes print one after
  another, each in 0.6 s, 0.25 s apart (hard 0.4 s, 0.15 s), so that the last one is done before the first one flies.
  Each cube draws its own print and beam (`WilyMechCubePrintSprite`: 5 layers from the bottom, whole art px, no alpha),
  so a cube that goes takes its beam with it, and an unfinished cube goes at once, with no break. The print tick and
  the light last until no cube prints; then the barrel sinks and the plate closes over it (0.26 s in all). A freeze holds the print and turns the light and the
  beams off.
- The sounds of phase 3 (owner, 2026-12-23: "unique sound effects for the SFX in this fight"): no attack plays a stock
  sound; only the hit on a cube, barrel or orb (`ENEMY_DAMAGE_SOUND`) and the shield ding are shared with the game.
  Each family has its timbre, so that a player knows the source without a look: fists steel and rocket
  (`WILY_FIST_*`), cubes digital steps and shattering glass (`WILY_CUBE_*`), the mouth a low growl (`WILY_MOUTH_*`), the lobbed and the
  skull orbs electric (`WILY_*LOB_*`, `CAPSULE_ORB_*`), the electric orbs a charged burst (`WILY_ELECTRIC_*`), the open palm's eye a wobble (`WILY_EYE_*`). Keep it so for a
  new sound. A fist's wall hit rings and its floor hit booms with no ring.
  - One sound per volley or per step of both fists: equal requests of one tick play once. A sound that repeats fast (a
    sweep's pellet, a print tick) is short and quiet. A fist's explosion is the loudest, then its hits, then a cube's
    crash.
  - `MegaAudioManager` cuts a sound at the seconds of its `SoundAsset`: keep them at least as long as the file.
  - The skull orbs and the barrels sound the same in phase 2.
- The mouth orbs (`MOUTH_ORBS`; `WilyMechMouthOrbs`): the fists move away from the start of the card's tell, so that they
  are off the walls when the head opens; the plate opens with no punch, and the mouth shoots phase 1
  pellets behind the orange barrel flame, 1 s after the plate's tell starts: an aimed fan whose every other volley has
  its gap on Mega Man (stage 1), a fixed curtain with alternating gaps (from stage 2), a stream that sweeps from the
  side away from him (stage 3; in hard mode it comes back between the first orbs). A pattern holds the plate
  open until 0.3 s after its last shot (`WilyMechMouthOrbs.openDuration`) when the stage's window is shorter. While every barrel is broken, the punch and plate fires the aimed fan in place of the barrel orbs.
  - A mouth pellet bursts on a side wall as on the floor (owner, 2026-12-24: it passed through the walls). The walls
    (`BossArenaWall`) let a boss's shots pass and the pellet flies through blocks, so `WilyFinalBoss.arenaWalls` hands it
    the two wall faces (art x 4 and 252) as `ConstKeys.WALLS`; the phase 1 volleys pass the same walls (owner,
    2026-12-24; the faces of the phase 1 room are the same, 8 px inside the room's edges).
  - Every pellet, of phase 1 too, bursts on the wooden shield that Mega Man holds with the Axe Swinger, with the shield
    ding (owner, 2026-12-25). It is up in front of him the whole time that he has the weapon, as tall as he is; a pellet
    from behind or onto his head still hurts. The other shields of the players let pellets pass.
- The lobbed burst orbs (owner, 2026-12-23: "lobbed orb balls that explode and break into smaller pieces that fly out";
  `WilyMechBurstOrb`, `WilyMechBurstPiece`, `WilyMechLobs`; art `phase_3/burst_orb/`): mouth patterns of the same card
  and clock, in turn with the pellets, a lob first (`WilyMechHealthStage.mouthPatterns`). They bounce across the room, and
  each pattern ends with shots at both walls at once (owner, 2026-12-24: more bounces, and danger for who hugs the top of
  a wall). Times are normal, then hard.
  - Stage 1 `LOB_PAIR`: one orb on Mega Man and one on the other side of the room, which cross; then 1 (2) wall shots.
    Stage 2 `LOB_WALK`: a train of 3 (4) orbs, 0.42 s (0.33 s) apart, from the wall away from him; then 1 (2) wall shots.
    Stage 3 `LOB_SPLITTER`: a big orb on him that breaks into 2 orbs, 64 art px to each side (hard: also an aimed orb
    0.55 s later); then 2 wall shots. Each wall shot is two orbs, one at each wall.
  - One rule for all medium orbs (owner, 2026-12-25, after a play test: "The bouncing orbs are too fast. The ones that land
    on the floor bounce a lot while the ones that hit the wall burst more quickly, which reads as kind of off."): an orb
    rebounds off whatever it meets first, makes 3 arcs from there, rests on the floor and bursts. All arcs of medium orbs
    take 0.7 s (0.6 s) and are 62 art px long, so all move at one pace.
  - A floor orb comes down after 1.15 s (1 s) and bounces on toward the farther wall in 3 equal arcs, 48 art px high: 186
    art px in all, so it turns back at a wall when it lands more than 52 art px from the one it leaves. It lives 3.55 s
    (3.05 s) to its burst. The big one makes 1 arc of 80 by 56 art px in 0.84 s (0.7 s). Its two orbs leap out of it
    (their first arc, 34 high) and make 2 more arcs. A wall reflects the arc and changes neither its height nor its time.
    Nothing steers after the throw. All orbs of a walk bounce in the same places.
  - A wall orb flies 1 s (0.88 s) to its wall, at Mega Man's height at the shot, kept between art y 84 and 110: so it
    passes under a fist that has moved away. The wall hit is its first bounce: it goes 8 art px up, falls to the floor 62
    art px from its place at the wall, and makes 2 floor arcs into the room. It lives 3.4 s (2.93 s) to its burst. So no
    place on the wall above the reach of a floor orb is safe for the whole card. The way out is to drop off the wall:
    the orb falls away from it. The walls are free of these orbs for the first 2.8 s of the open plate or longer.
  - Wall orbs come back into the room from both sides, always over the same places: art x 76 and 180, then 138 and 118,
    then their rest at 200 and 56. So that they do not bounce there together with the floor orbs, the first wall shot
    leaves 1.85 s (1.6 s) after the last floor shot, for the splitter 2.85 s (1.9 s): they come down as the last floor orb
    bursts. A second wall shot comes two arcs later, 1.4 s (1.2 s), so all wall orbs touch the floor at the same moments.
    A change of the flights, arcs or fuses changes these delays too (`WilyMechMouthOrbs`).
  - The way through: under an arc's middle (14 art px wide for a standing Mega Man, 20 for a crouch), or a jump over an
    orb near the floor. Among wall orbs: the middle (100 to 156) while they come down at 76 and 180, then either side of it
    (up to 94, or from 162) while they pass 118 and 138, with a hop over the skimming pieces.
  - The look is rigid (owner, 2026-12-24: "The skull balls that bounce across the room 'jiggle' too much. Remove this
    look."): once out of the slot, a ball of any kind keeps one outline, with the skull in one place in it, in the
    flight, in each bounce and at rest. It has no pulse and no squash, and it is drawn on the pixel grid of 2 game px.
  - The fuse look, a change of color only: an orb blinks white all through its last arc, lands, and blinks on for its rest
    (0.3 s, hard 0.25 s; the big one 0.25 s and 0.2 s, its two orbs 0.2 s). Then it bursts. It hurts from
    0.1 s after the shot; its burst hurts for 0.15 s, 13 art px around it (20 for the big one).
  - The pieces: two skim the floor to both sides for 84 art px (to jump), and two fly an arc that goes over a standing
    Mega Man and lands 62 art px out.
  - Every attack of a player hurts an orb, always: in the slot too, in the air, at a wall, at rest until its burst
    (owner, 2026-12-25: "Make sure that bouncy orbs are always damaged by charged shots, bullets, and other projectiles
    from Mega Man."). This replaces the iron orb that let shots pass in the air and bounced them off at rest. So an orb
    can stop a shot at Wily's head.
    - A big orb has 20 health and a medium one 10; any hit ends a piece. A hit costs what the attack does to a medium
      enemy (`StandardDamageNegotiator`), at least 5: a bullet 5, a half charge or Proto Man's shot 10
      (`WilyMechBurstOrb.damageFrom`). A full charge, an axe, a moon scythe, a big reactor shot and a sabre slash of full
      strength break any orb at once.
    - Each attack counts once per orb, also one that pierces, a swing of the sabre, and a shot with its own blast
      (`CountedPlayerAttacks`, shared with the orbs of phase 2).
    - A hit that does not break the orb makes the enemy damage sound, and the orb blinks out and in for 0.15 s. The shot
      ends as on an enemy. A charged shot flies on through an orb that it breaks, as through an enemy that it kills.
  - An orb whose health runs out breaks where it is, in the air, at a wall or at rest (owner, 2026-12-25, after a play test
    in hard mode: "the attacks can pile up and become way too much for the player to dodge"). It goes with the harmless
    spark, not with its burst, whose art is flat for the floor. What comes out starts at the orb's center.
    - The big orb breaks into 2 medium orbs (`SPLIT`), which land 64 art px to each side, both on the open side near a
      wall, and go on as after its own burst: 2 more arcs, rest, burst.
    - A medium orb breaks into 2 pieces, in place of 4 with a burst. They rise 30 art px and come down 40 art px to each
      side, with no bounce and no skimming piece.
    - A piece, also one of a normal burst, goes for good.
    - The way of what comes out: it rises first, so it goes over a Mega Man near the orb, and falls no faster than after
      a burst on the floor: from higher up its arc takes longer (medium orbs 0.7 to 1.05 s, hard 0.6 to 0.9 s; pieces
      0.8 to 1.3 s). Its landing keeps clear of the shooter's place at the hit (`WilyMechLobs.clearLandingX`): a medium orb
      by half a bounce (31 art px), short of him, so that its next arc goes over him; a piece by 24.
    - What comes out ignores every attack that hit the orb it comes from (its `CountedPlayerAttacks` as
      `ConstKeys.SOURCE`), and the blast of that shot. The small shots of a burst reactor shot are new shots. Any other
      attack hurts what comes out from its first frame.
    - A broken orb never lives on longer than one that is left alone, so the card's end below needs no rule of its own:
      it can only come earlier, and never before the plate has closed after the pattern's last shot.
  - The wooden shield of Mega Man (the Axe Swinger's; no other shield) throws an orb of any size back, in the air or at
    rest, with the shield ding (owner, 2026-12-25, after a play test: "should protect against pellets (they dissipate on
    contact with the shield) and should bounce the bouncy skull orbs back").
    - The new arc starts at the contact, goes away from Mega Man for the length of a bounce (62 art px, the big one 80),
      and comes down on the floor. It rises to the height of a floor bounce, and at least 16 art px, under the ceiling;
      a wall reflects it. From the floor on, the orb bounces on that way.
    - The bounce counts as one of the orb's bounces, so it lives no longer than one that is left alone. In its last arc
      or at rest it gets one arc more, once, which adds up to 1.1 s (hard 0.9 s) to its life: when the card has ended by
      then, the orb bursts into the start of the next one. After that the shield puts it out with the harmless spark
      (a big one too, with no split), so nobody can hold the card open.
    - The orb hurts nobody for 0.35 s after the bounce, and then hurts again as before. It never hurts Wily.
    - Its burst, and so its blast, passes the shield. A piece fizzles on it.
    - A pellet, an orb or a piece that meets shield and body in the same step does not hurt (`touchesAxeShieldOf`).
  - The orbs and the pieces pass through blocks and through every fist, solid or not: a bounce never starts on a fist, and
    a fist's top is no shelter. From its first touchdown an orb draws over the fists, so that none hides it. A piece ends on
    the floor, at a wall or on a hit. The orbs run on their own clock, also in a freeze of the boss.
  - The orbs share one bounce sound: at most one each 0.2 s. The big orb's thud always sounds.
  - Orbs of the last shots end after the plate has closed. The card ends, and the moved fists can return, once each orb
    is in its last arc and bursts within 0.8 s (`WilyMechBurstOrb.endsWithin`, `Phase3ConstVals.MOUTH_CARD_BURST_LEAD`):
    it blinks there, Mega Man sees where it bursts, and that is before a fist is back at a wall (0.85 s or more) and
    before the next card strikes. The orb of a taunt has 1.6 s (`TAUNT_CARD_BURST_LEAD`): the next card strikes 1.7 s after
    its first sign at the earliest, and an idle comes before that sign.
  - At the mech's defeat an orb pops with a harmless spark and no pieces, and a piece fizzles.
- The electric orbs (owner, 2026-12-24: "electric orbs that when they hit a surface create a huge electric pillar",
  in turn with a "volley" in the same attack; card `ELECTRIC_ORBS`, state `MOUTH_ORBS`; `WilyMechElectricOrb`,
  `WilyMechElectricAim`; art `phase_3/electric_orb/`): the plate opens as for the mouth orbs, and an electric orb and a volley
  of an aimed fan take turns, an orb first.
  - Shots in all: 3, 4 and 4 by stage (hard one more, at most 4: `ELECTRIC_SHOTS_HARD_MAX`). A card has two pillars at
    most, and with 4 shots it ends on a volley: orb, volley, orb, volley (owner, 2026-12-25, after a play test: "pillar
    -> volley -> pillar -> volley -> pillar. The last pillar needs to be removed.").
  - A volley leaves 1.8, 1.8 and 1.7 s after its orb by stage (hard 1.75, 1.75 and 1.65 s), and the next orb 1.35, 1.35
    and 1.15 s after the volley (hard 1.15, 1.15 and 1.05 s). The owner asked for more delay in three play tests:
    2026-12-24, and twice 2026-12-25 on hard mode ("the attacks can pile up and become way too much for the player to dodge
    [...] tone down the volleys that follow electric pillars: a bit more delay, a bit more spread out and dodge-able", then
    "Slightly reduce the speed of the pellets. Add a bit more delay between each pellet volley and pillar orb").
  - The fan has its own step, 24 degrees (hard 28) in place of 20, with the same 3 and 4 pellets in turn (hard 5 and 6):
    the first one is on Mega Man, the second has its gap on him. The fan of the mouth orbs keeps its 20 degrees.
    The last of its pellets is gone 1.45 s after its shot, before the next pillar can burn (2.1 s).
  - The plate is open as for every mouth pattern (`WilyMechMouthOrbs.openDuration`, nothing caps it): 3.9, 5.7 and 5.3 s
    (hard 5.4, 5.4 and 5.1 s). Wily is open to hits all along. It passes the 3.4 s that the owner earlier wanted as the
    most in normal mode; the later wishes for more delay win, and the shot counts stay.
  - The orb (18 art px) flies straight at 12 tiles per second (hard 14.5), 0.5 to 0.75 s, and hurts. At the surface a
    thin line crackles over the pillar's whole length for 0.85 s (hard 0.8 s), harmless: it is the only warning (owner,
    2026-12-25: 0.5 and 0.4 s were too short to escape). Then the pillar burns for 0.5 s and fades for 0.2 s,
    harmless again. Two pillars never burn at once. The next orb leaves after
    the last pillar has burned out, in every stage and mode, also at the longest flight (0.75 s, hard 0.62 s): the two
    delays together (at least 2.85 s, hard 2.7 s) are more than the flight, warning and burn of a pillar, at most 2.1 s
    (hard 1.92 s). A pillar has also burned out before the pellets of its volley come down to a standing Mega Man, at
    least 0.74 s after their shot.
  - A pillar is drawn 46 art px thick and hurts over 40. From the floor or the ceiling it covers the full height, from a
    wall the full width. The direction alternates: Mega Man down low gets one out of the floor at his place, then one
    across; high on a wall (center over art y 136) he gets the one across at his height, then one out of the ceiling
    down his wall.
  - The way out: a pillar beside a wall touches it or leaves at least 48 art px, and the rest of the room is free. One
    across ends at art y 179 or higher, so who stands or slides on the floor (184) is safe under it; it is too thick to
    jump over. After 0.3 s to react to the line, a run out of a pillar takes 0.33 s from its middle and 0.49 s from the
    corner beside a wall; a drop off the wall out of one across takes 0.27 s at most. The volley after it leaves a
    place 1.6 times Mega Man's width (hard 2 times) between two pellets on the floor under the mouth, and more to the
    sides.
  - It draws over the mech, the plate and the fists, and passes through them; both fists are away in this card. It meets
    no shot, and it never hurts Wily, a barrel or a fist.
  - The card ends when the plate closes and the last pillar burns (`electricOrbsCome`). Only a card that keeps both
    fists away starts its warning before that pillar is gone, 0.7 s later; no fist acts or returns until then
    (`electricOrbsLeft`). Orb and pillar are one entity on its own clock, also in a freeze of the boss. At the defeat an orb pops and a
    pillar fades at once.
  - An electric orb has its own green charge in the slot of the mouth barrel, on the clock of the pellets' glow, which
    keeps its orange for the volleys (`glowsForElectricOrb`). So the mouth shows which shot comes.
  - The strips: every frame lasts 0.05 s. `crackle` ends with 2 frames of swell (0.1 s); before them, frames 3 to
    7 repeat after the splash of the hit (0 to 2) for as long as the warning lasts. The shaft
    (`crackle`, `burn`, `fade`) shows the bottom rows of its cell, as long as the pillar reaches; the line shoots out in 0.1 s. `contact` is the splash on the surface, and turned round on the opposite one, with one
    frame per frame of the three shafts. In `PLAYGROUND`: shaft 4, charge 5, contact 7, orb 8, all in front of the plate
    and the mouth barrel. The orb is no contact for the plate: it flies past it to its surface.
- The mouth barrel (owner, 2026-12-23: the glow and the pellets came "from seemingly just mid-air";
  `WilyMechMouthBarrel`, `jaw_plate/barrel`): a block with a wide slot muzzle that rides on the jaw plate, behind its
  teeth. It shows for a mouth pattern and for the cube print (above). For a pattern it rises as the plate reaches frame 5 (0.17 s, a step each 1/30 s, 1 art
  px past its place), locks its lugs on the plate's rails, and sinks back 0.1 s after the pattern's last orb, so it is
  down before the plate closes; if the plate moves first, the barrel rides with it and the plate covers it. The middle
  of the slot is the mouth (art 128, 98): the orbs spawn where they did, so no pattern, angle or gap changed. The slot
  is as wide as the glow and faces the room, so it does not turn. The orange flame uses the ship's glow art
  at 0.025 s per step. It builds for 0.2 s and flickers for the rest of the 0.4 s warning. The pattern clock keeps
  the flicker moving through a sweep or walk. Each shot briefly replaces it with a burst (frames 8 and 7 in turn).
  The slot follows the flame and flashes white as the barrel kicks 2 art px down. The glow rides with it and goes
  dark 0.075 s after the last shot. The green electric warning keeps its own 0.05 s steps. The barrel orbs of the punch and plate and the sortie show no barrel. It sets no clock, and has a shield only in the
  cube print;
  its top is at art y 91, under the cockpit, and the head's damageable box (to y 94) is as it was. A freeze holds it
  dark, the defeat sinks it into the open plate, and `Phase3Handler.init` and `reset` stow it at once. In hard mode it
  draws over the mount of the bottom barrel.
- Every live fist is solid on all sides, in each state (owner, 2026-12-24, over the one-way top of a stuck side fist and
  the palm hand that was no block: "When a fist is stuck in the wall, Mega Man should be able to jump on it and wall-scale
  it. A moving fist should be the same way. Pretty much, Mega Man should ALWAYS stand/collide with a fist EXCEPT when
  he's crushed, in which case he's pushed out as should already be the case."; `WilyMechFist.solid`). Only the dormant
  fists of the stand-up, the pieces of a replacement and an exploding fist are no block.
- The rule of the two colors (owner, 2026-12-23, over the glow rule of 2026-12-18): a live fist is solid in both colors,
  and red hurts. "The collision and contact logic shouldn't change when the fist goes to RED": only the damager comes
  on. The rocket flame hurts in both colors (owner, 2026-12-23, as `RocketPlatform`'s flame does).

  | Fist | Solid (`solid`) | Body hurts (`hurts`) | Flame hurts | Bounces shots |
  |---|---|---|---|---|
  | Blue at rest: rest, moved away, tells and holds until the ignition | all sides | no, only by a squeeze | yes | yes |
  | Blue on a move: moving away, line-up, a slam's rise and track, return | all sides | no, only by a squeeze | yes | yes |
  | Red: from the ignition, 0.1 s before the launch, until it sticks | all sides | each touch, its top too | yes | yes |
  | Stuck in a wall | all sides | no | no flame | yes |
  | Stuck in the floor | all sides | no | no flame | yes |
  | Stand-up (its rocket coughs and sputters at the end) | no | no | no | yes, from the half light on |
  | 0.08 s turn as a fist comes out of the floor | all sides | no, only by a squeeze | no, but it is drawn | no |
  | 0.08 s turn to a slam or a dive | all sides | no, only by a squeeze | yes | no |
  | Replacement before it rests (its rocket coughs and sputters too) | no | no | no | no |
  | Upright, in the palm attack, its turns and its way out too (blue) | all sides | no, only by a squeeze with no way out | yes | yes, but at the open eye, and not in the turns |

  A player's precious gem, in orbit or released, is hurt by each solid fist, blue, red or stuck, and by the open eye
  (owner, 2026-12-26; `WilyMechFist.hurtGems`): 6 of its 30 health per hit and at most one hit each 0.1 s, so the 5th
  one shatters it. This is a direct check on the gems and no damager fixture, so a blue fist still hurts no player.

  A stuck fist rattles for its last 0.4 s, so that the return does not start with no warning. A stuck punch that holds
  for no head window stays 0.8 s (`STUCK_DUR`), but the first one of a double punch until the second one has left; a held one, also a ram held for a taunt, stays until the plate closes. A slam fist (stuck 1 s) turns
  from down to side in place before its return, blinking: it has the block of the new pose from the start of the turn,
  and its top goes to the new height in the turn.
- Where the flame of a moving fist can hurt, and the way out (2026-12-26, with the flame that always burns). The top of
  a side fist and of the upright hand is safe on every move. Each move starts with a sign: the draw-back (0.3 s, hard
  0.25 s), the rattle (0.4 s) or the stir of a palm (0.9 s, hard 0.8 s), and then a slow start.
  - A climber on the fist's own wall: the flame sweeps the wall as the fist moves away, rises for a slam, lines up, or
    comes home. He jumps off, onto the fist's top or to the floor. On the floor he is under it.
  - Who falls or slips off the rocket end falls through it, as at rest.
  - Who slides on the free end of a fist stuck in a wall, as it pulls out: he jumps on or drops off in the rattle.
  - The top of a down fist: its flame stands on the middle. So a slam does not turn while it is ridden, but 0.3 s into
    the blink of its hold (`WilyMechFist.RIDDEN_SLAM_TURN_DELAY`): the rider jumps off in the blink. In a slam + punch
    the fist still goes aside with him: the head can hold him back, and he falls off the rocket end.
  - A fist that comes out of the floor turns with its flame beside it, at the height of a Mega Man who stands there. In
    that turn (0.08 s) the flame is drawn and does not hurt (`WilyMechFist.comesOutOfFloor`), the one exception to the
    rule, and the fist rises 6 art px (`FLOOR_PULL_OUT_RISE`), so that the flame is over him when it starts to hurt.
  - Who stands under the hover place of a palm: the hand stops with its flame over him and then lowers itself ("The
    hover", below), so he walks off.
- The block of a live fist (owner, 2026-12-23: a player who walked to the flame "would appear to stand on the blue
  flame itself which is wrong, and it would not damage the player"; `WilyMechFistHull`) is the wide body only, in art
  px of the cell (left fist; the right fist is mirrored):

  | Fixture | Side (x, y to x, y) | Down |
  |---|---|---|
  | Block | 19, 2 to 60, 45 | 2, 18 to 40, 60 |
  | Block while stuck (in a wall; in the floor) | 10, 2 to 60, 45 | 2, 10 to 40, 60 |
  | Shield and red damager: hand | 18, 2 to 60, 40 | 2, 18 to 40, 60 |
  | Shield and red damager: thumb | 28, 40 to 57, 45 | 40, 28 to 45, 57 |
  | Shield and red damager: cuff | 10, 5 to 18, 37 | 5, 10 to 37, 18 |
  | Shield and red damager: nozzle | 4, 11 to 10, 31 | 11, 4 to 31, 10 |

  It is one box, so no edge catches a player's feet, head or side. The cuff and the nozzle of a flying fist are not solid: a player who
  steps off the block at the rocket end falls past them, through the flame. A stuck fist has no flame, so its cuff is
  solid too (`WilyMechFistHull.CUFF_REACH`). In a wall the cuff draws in over the last 0.3 s of the rattle, before the
  flame is back. The side block starts 1 art px inside the
  hand, so that a fist at its launch place leaves 17 art px to its wall (29 at rest): Mega Man (16) falls through and is
  not wedged. The thumb of a down fist is under the line of its top, so it is no block, or he would stand on air over it.
- The boxes of a dive fist, in art px of its 112 x 112 cell with the center at 56, 56 (left fist; the right one is
  mirrored). Its metal is slanted and a block is not, so the block is a compromise of the size of a down fist's: it has
  at most 6 art px of air in its corners, and the corners of the metal stick out of it by 8 to 13 and are not solid. The
  other boxes cover them:

  | Fixture | x, y to x, y |
  |---|---|
  | Block; shield, and red damager with its reach of 2 | 39, 38 to 76, 74 |
  | Shield and red damager: rocket end | 41, 30 to 61, 38 |
  | Shield and red damager: cuff corner | 33, 37 to 39, 56 |
  | Shield and red damager: upper knuckle | 76, 51 to 87, 64 |
  | Shield and red damager: lower knuckle | 51, 74 to 68, 84 |
- A fist stuck in the floor, after a slam or a dive, is a block too (owner, 2026-12-24; `WilyMechFistHull.STUCK_DOWN_BLOCK`;
  before, Mega Man walked through it): 2, 10 to 40, 60 of the cell. In art px:
  - Its top is the top of the cuff, 40 over the floor, and a jump rises 56, so he gets on it and over it from the floor.
    It is 8 higher than the top of the flying down fist, whose flame burns there; who stands on the fist as it sticks is
    set on the new top. Only the nozzle (6) sticks out of it. The thumb (5) is left out, as on the flying fist.
  - The gap to a wall is from 1 (left wall) and 6 (right wall) up. Where he (16) fits in, the way out is the jump; where he
    does not, he can only be inside the fist from the hit, and then it moves him out at the nearest free side.
  - It never hurts, not by a squeeze either (`WilyMechFist.crush`). As it pulls out it takes a rider up.
  - Cubes behind a slam pass through it, as through every fist, and it stands while the first one flies (hard: the first two): beside it, a jump is
    the dodge. No ram of a dive card flies while the fist of the last one is stuck.
- The shields (owner, 2026-12-23: "get rid of the existing damageable fixtures on the fists and replace them with
  shield fixtures"; `WilyMechFist.shieldFixtures`) are on all the drawn metal of a blue, red, stuck or stand-up fist (a stuck one
  only out to the surface it is in). They bounce Mega Man's shots as the other shields do, and meet no other shot. A
  charged shot, a moon scythe and an axe bounce too. A shot at the metal costs a fist nothing. The upright hand of
  the palm attack has its own boxes (`WilyMechPalmPose`), which leave its open eye free.
- The flame damager (owner, 2026-12-23: "the booster-flame part of each fist should always damage the player", and
  "the red parts of the flame should also be damagers too"; `WilyMechFist.flameFixtures`, `WilyMechFistFlame`) is a set
  of up to 6 `DAMAGER` fixtures that are on exactly while a steady flame is drawn: the blue glow or the red jet. A rocket
  that coughs or sputters in the power-on beat is harmless, and so is the flame in the 0.08 s turn out of the floor.
  They are no block, no push and no target, and they hurt with the fist's normal contact damage and invulnerability, in
  either color, also while a squeezed player passes through the fist. The boxes are traced from `fist/glow` (the calm
  frames and the flare frames of a hold, each with its own boxes) and the steady frames of `fist/jet`; a new flame
  frame needs them traced again:

  | Box | Side (x, y to x, y) | Down |
  |---|---|---|
  | Calm glow, root | -2, 14 to 6, 28 | 14, -2 to 28, 6 |
  | Calm glow, tongue | -5, 16 to -2, 26 | 16, -5 to 26, -2 |
  | Flare, root | -6, 13 to 6, 29 | 13, -6 to 29, 6 |
  | Flare, tongues | -14, 16 to -6, 25 | 17, -14 to 26, -6 |
  | Jet nozzle | -14, 9 to 4, 40 | 8, -14 to 39, 4 |
  | Jet body | -26, 16 to -14, 32 | 16, -26 to 32, -14 |
  | Jet tongue | -38, 22 to -26, 26 | 22, -38 to 26, -26 |

  A hand halfway through its turn upright has the calm dive glow upside down on its nozzle, with its own 3 boxes
  (`WilyMechFistFlame.halfTurnedCalm`). A dive fist itself shows no calm glow. Its boxes, in its own cell, go
  down the slant of the flame in steps:

  | Box | Dive (x, y to x, y) |
  |---|---|
  | Flare, root | 30, 26 to 44, 38 |
  | Flare, tongues | 27, 22 to 36, 30 |
  | Flare, low corner of the nozzle | 34, 38 to 40, 41 |
  | Jet body | 22, 18 to 46, 40 |
  | Jet, low corner of the nozzle | 31, 32 to 42, 42 |
  | Jet edges | 46, 22 to 49, 28 and 26, 34 to 32, 45 |
  | Jet tongue | 18, 14 to 32, 19 and 13, 9 to 19, 14 |

  The whole top of a blue side fist is safe: the flame is under its line. A player who walks off the rocket end leaves
  the block and falls past the cuff into the flame, 12 art px lower; the glow's boxes reach 2 art px into the nozzle, so
  they also catch one who falls along the block's edge. All flame ends over the block's bottom, so the clearance of
  each lane holds. A down fist's flame stands on the middle of its top: he is unhurt there only at the shoulders, beside
  the flame (center x up to 6 or from 36 in calm). The calm tongue ends at x 21 of the room on a moved-away fist, clear
  of a climber on the wall. The boxes leave out the loose sparks, the single pixels of the tip, the flicker of the
  glow and the 2 burst frames of the jet's ignition (0.06 s).
- The damagers of a red fist's body are a box that reaches 2 art px past each face of its block (`DAMAGER_REACH`),
  because the block keeps a player out of the fist itself, and the metal that is no block. The reach is as far as his
  feet and his head touch a block, so it hurts who stands on the
  fist, leans on it or bumps it from below. After the hit he has the usual knockback and invulnerability: until that
  ends he lands on a red fist, stands on it and is pushed by it unhurt, and then the next touch hurts.
- The warning of the red fist (owner, 2026-12-23: no free ride on a red fist, and a blink with "just enough time for the
  player to notice and jump off"; `WilyMechFist.holdDuration`): each hold before a launch (a punch's tell, a
  slam's and a ram's hold) blinks for 0.6 s, in hard mode 0.45 s, then the fist turns red, and it launches 0.1 s later.
  - The flash comes each 0.18 s, and in the last 0.24 s each 0.08 s, so the moment of the change can be read. In a
    punch's tell the fist goes to its lane in the first 0.4 s.
  - A rider who still stands on it is hurt, and the block stays under him. No side of a red fist is safe, and nobody is
    spared.
  - The length: a jump from the fist's top is 0.75 s in the air. A longer blink brings a rider who jumps straight up at
    once down on the red fist; a shorter one leaves him too little time. A jump straight up clears a punch or a ram
    from 0.3 s into the blink (hard 0.1 s) until its end, and a jump away from the course from its first 0.15 s on. A
    jump along the course stays in the fist's way and is safe only late in the blink. Over a slam or a dive each jump
    from 0.1 s on is safe: the fist falls away under him. Walking off is too slow, except near an edge.
  - The attacks that overlap (double punch, slam + punch) have the same hold in both fists, so their order holds for
    each length. Their ways never overlap ("Two solid fists", below). The cubes
    behind a slam count from its launch (`SLAM_CUBES_DELAY`).
- The block of a fist (`WilyMechFistBlock`) stops players only: no shot, cube, orb or piece touches it. It follows the
  fist with the velocity that brings it there in one world step, so `FeetBlockRule` carries a rider.
  - Push: before the bodies move, a solid fist sets a player in its way out on the side where he was. A punch that hits
    Mega Man in the open hurts him once, pushes him ahead of it to the wall, and squeezes him there.
  - Wall slide: Mega Man slides and jumps on the sides of a fist as on a wall. A moving fist takes a slider along, up,
    down and sideways (`WilyMechFistBlock.takeAlong`): the reach of his side is less than a fast fist goes in a frame.
    The ceiling, the floor, a wall and the head hold him back. A slam that tracks him does not run after a slider, as
    after a rider. A red fist hurts a slider as at each touch.
  - Squeeze: when another block is in the way there, or an attacking fist carries its rider into the ceiling or fast
    (over 7.5 tiles per second) into a wall, he takes the fist's contact damage once and passes through this fist until he is
    clear of it. It is the same in every move but for a stuck fist, which hurts nobody, also when the other thing is the
    other fist. An invulnerable player leaves in the same way, unhurt. A slower ride into a wall slides him along the
    top.
  - The way out of a squeeze (`WilyMechFistBlock.moveOut`): he glides out of the fist at 20 tiles per second, at most
    0.2 s, and it is solid to him again there. Pressed on its top or under it, he goes to the nearer side, or to the
    other one when a wall, the head or the other fist is in the way of the first. Pressed at its side, he goes over
    or under it, whichever is nearer. When no such way is free, he takes the nearest free side of all four. With none, he
    passes through the fist until a side gets free.
  - The rider of a fist (owner, 2026-12-24, over the top that gave way on these moves: "the player just fell through
    the fist"). A fist that is not red takes its rider wherever he fits:
    - Under the ceiling (moving away, the line-up of a dive, the way home under the ceiling) or under the docked head
      (`WilyMechFistMotion.DOCKED_HEAD`), it squeezes him (owner, 2026-12-24, over a rider who was moved clear or passed
      unhurt: "When the fist pushed up into the ceiling, Mega Man was pushed out of the bottom of the fist. However, he
      wasn't damaged by the 'crush' as should be the case."). First the fist slows down over the last 8 art px of room
      (`WilyMechFist.pace`), 0.35 s at most in one state: a walk from the middle of its top to the end, or a jump off.
      Who is still there takes the damage and leaves at a side. At the moved-away place that is the side of the
      wall, since the other one leads into the head. His body counts as high as it is, so a crouch or a slide that fits
      is not crushed. Who stands at least half over the end of the top, or half out from under the head, slips off
      unhurt.
    - The side of the docked head, and a wall that the fist runs him into fast, hold him back: the fist slides on under
      him, and he drops off its rear end. From the far wall he gets off beside the head; from the near side he rides home.
    - The rise of a slam has room for him: it goes straight up, and does not turn or track him while he rides it, so he
      stays on until he jumps off, in the first 0.3 s of the hold at the latest, before the turn brings the flame up.
    - A turn between side and down takes him to the new height in the turn (0.08 s), and the turn of a hand upright for
      the palm attack (0.2 s) sets him on its fingers.
    - The world makes several steps per frame, and the fist moves in the first of them only. The room over a rider is
      kept through the others. When it was not, the fist never slowed down.
  - Pass: from the squeeze on, that player and that fist have no collision and no contact (feet, sides, head), also
    while it sticks, returns or turns, until there is a gap of more than 1 game px between them (owner, 2026-12-23). This
    is the only time that a live fist lets him through.
  - A player inside a fist for another reason, because it becomes solid, sticks, changes its shape, or he stands up from
    a crouch under it, leaves it in the same way at the nearest free side (`WilyMechFistBlock.letOut`). That hurts him only
    when no side is free.
  - The punch fist of a slam + punch comes home over the slam fist, which is still stuck: who stands on that one near the
    end of the way is squeezed between the two, or beside it at the start.
- The climb of a stuck side fist (owner, 2026-12-24): no platform is drawn, and he bumps his head on the fist from below.
  He jumps from the floor beside the free end, slides on it, and wall-jumps up and back over it. The free end is 43 art px
  high, and the jump from the floor brings his feet to art y 152:

  | Top of the block | Wall jumps | Time to the top |
  |---|---|---|
  | Low lane, y 144; high lane, y 132 | 1 | about 1.1 s |
  | Overhead lane, y 94; highest ram, y 91 | 2 | about 1.5 s |

  A fist whose bottom is higher than y 131 could not be reached so; that of the highest ram is at y 134, and he has about
  0.08 s at the top of the jump to take hold of it. Under a low fist he has 21 art px, room to duck;
  who stands up there is moved out at the free end. The fist takes a rider and a slider along as it pulls out.
- The two looks of a live fist (owner, 2026-12-23: "solid like blocks when glowing blue", "when glowing red, they
  glow violently and read clearly as damagers"; `WilyMechFistGlowLook`, which holds the frames and their clocks):
  - Blue is calm: the plain lit art and the blue rocket flame (`fist/glow`, `fist_down/glow`, frames 0 to 5), with no
    warm color. It burns fast, as of a rocket that holds itself in the air (owner, 2026-12-23: the glow of 0.2 s per
    frame was "very slow"): 0.05 s per frame, 3 frames of the game, and the 6 frames are one loop of a stream, with a
    steady white core at the nozzle and tongues that travel away and break off. It shows in every state of a live fist
    but stuck and red (owner, 2026-12-26).
  - The hold is blue too: the body blinks white (the `tell` frames) and the flame flares (frames 6 to 11 of the glow
    strips, 0.04 s per frame, longer and thicker, with sparks). No red shows before the ignition.
  - The tempo rises with the danger: calm 0.05 s per frame and 11 art px of bright flame behind the nozzle's mouth,
    the flare 0.04 s and 19, the red jet 0.03 s and 42.
  - The blue flame leaves the nozzle backward and stays inside the height of the nozzle's mouth (x 4, y 11 to 30 of a
    left side fist's cell): none of it lies over the fist's top or its underside, where players took the old glow,
    which curled around the rocket end, for a floor. Its bright part (white and light blue), in art px of the cell:

    | Flame | Left side fist | Down fist |
    |---|---|---|
    | Calm | -7, 14 to 4, 28: 11 x 14 | 14, -7 to 28, 4: 14 x 11 |
    | Flare | -15, 12 to 4, 30: 19 x 18 | 12, -15 to 30, 4: 18 x 19 |

    The dark blue tips reach to x -11 (calm) and -20 (flare). At the rest place the wall is 14 art px behind
    the mouth, so the whole calm flame shows. The mech draws behind the tiles, so the wall covers the flare of a fist at
    its launch place but for the 2 art px at the mouth.
  - Red is violent, from the rocket's ignition (0.1 s before the launch) until the fist sticks
    (`WilyMechFist.hurts`). One step is 0.03 s. The body strobes white-hot, red, hot, red (`fist/red`,
    `fist_down/red`); an aura of 4 shapes burns around it, with heat streaks and embers behind it (`fist/aura`,
    `fist_down/aura`, drawn under the fist in a cell with a margin of 24 art px along the fist and 16 across); the
    jet (`fist/jet`, 48 x 48, turned a quarter for a down fist) takes the place of the glow. A dive fist has its own strips of
    all of these (`fist_dive/tell`, `glow`, `red`, `jet`, `aura`), on the same clocks, in one cell of 112 x 112. Red starts with the
    white-hot frame and the 2 burst frames of the jet, so the ignition is one clear moment.
  - Red covers the whole fist, and the aura burns on every side, over the top too.
  - A stuck fist shows none of it: the red look ends in the frame of the hit, and the blue flame is back in the frame
    of the pull-out. The stand-up and a replacement show none either (they are dormant; their rocket coughs with
    `fist/flame`, then the glow sputters).
  - The red frames are made from the lit art by a script (`temp/.../fist-red-glow/make_red.py`), and the blue flame
    by another (`temp/.../round-weak-spots/flame/make_flame.py`). The first also rewrites the glow strips from
    their old frames, so run it no more without that step taken out.
- The way out of a fist, for a player on the floor: the low lane (metal to art y 187, its damager to 189) is ducked by
  a crouch or a slide with 3 art px to spare, and its block hits a standing Mega Man by 3; it is not jumped over.
  The same height clears him under the blue fist of the wind-up, which crushes a standing player under it. A slide
  toward the fist passes under it; one that runs with it ends too early, so he crouches then. A level ram goes no lower
  than the low lane, so a crouch clears it too. The high lane and the overhead lane pass over Mega Man on the
  floor. From a wall, he drops
  off under a level ram. A dive or a slam is not ducked: he leaves its landing place, best away from the fist's wall. In
  the far corner he climbs the wall with one wall jump: the damager of a diving fist is at about art y 158 when it
  reaches his column, and its jet does not reach it, so a player with his feet above that is out of its reach. On the
  floor, standing, he is safe with his center 39 art px or more past the landing place, or 37 (steepest dive) to 62
  (flattest) short of it, toward the fist's wall; a crouch needs 3 to 11 less there.
- A destroyed fist (`WilyMechFist.explode()`: no health left, or the boss calls it at the mech's defeat) has its own
  explosion (owner, 2026-12-23: a cooler one, with blinking junk; `WilyMechFistBlast` holds the tunings). It takes the
  place of the stock `Explosion` and its 3 small blasts. The beats, in seconds from the fist's end:
  - 0 to 0.067: the crack, in the fist's own cell and shape (`fist/crack`, `fist_down/crack`): the fist flashes white,
    then its 4 parts stand 2 art px apart, glowing, on the seams that a replacement locks together on.
  - 0.033 to 0.433: the blast (`fx/fist_blast`, 8 frames of 96 x 96 art px, 0.05 s each): a white star, a larger
    star, a ring that opens, then rings of ringed orbs that fly apart and blink out. It has no smoke. A
    right fist mirrors it, and a down fist or an upright hand turns it a quarter turn. A dive fist has the side blast and no
    crack art: it stays white-hot (`fist_dive/red`), and its junk starts on the places of a side fist turned 45 degrees. An upright hand (a palm
    destroyed by its eye) has the crack and the junk places of a down fist turned over, so the wrist stays below.
  - 0.13 to 0.68: 6 embers leave the blast one after another and rise; each is a ball of fire that shrinks and goes
    out (`phase_3/mech/fx/ember_trail`, 5 frames of 16 x 16 art px). The phase 1 break-up keeps `breakup/fx/smoke`.
  - From 0.067: 13 junk pieces show (`WilyMechFistJunkPiece`, `fist_junk/`: 4 fingers, the skull plate, the vent
    plate, the cuff ring, a white and an orange armor plate, the rocket nozzle and 3 bolts), cut from the fist's art
    with a closed outline. Each starts where it sits on the fist and flies away from its center with a lift, blinks,
    keeps the look of its fist (left, right or down: the 3 frames of its strip; a dive fist's look is that of its side), and falls through the floor and off
    the screen (`FallingPieceDef.WILY_FIST_JUNK`): no spin, no bounce, no rest, no collision. A stuck fist throws no
    piece into the wall or the floor that holds it.
  - The weight: `WILY_FIST_EXPLOSION_SOUND`, and a shake on both axes of 4, then 2 art px
    (0.18 s): stronger than a hit's first step and shorter than its 3 steps. Keep it above the fist's wall hit and
    the cube's crash: a destroyed fist is the player's reward.
  - It is only for show and outlives its fist: a `WilyMechFistExplosion` (decorations) with no body draws the crack
    behind the tiles as the fist is (they cut a stuck fist's crack where they cut the fist), and the blast and the
    embers in front of the tiles and under Mega Man, so a player who stood on the fist stays in view. It goes when
    its last frame has ended, or at once on a level reset, a room change and a gate; a piece ends as a cube's junk
    does. A plain `destroy()` (a level reset, the player's death) is silent.
- A fist has 6 buster shots of health (hard 8) and costs Wily none; only the eye in its open palm takes them (the
  palm attack, below), and they stay from one opening to the next. The defeat destroys it too. A destroyed
  fist's side is empty for 6 s; its replacement
  then comes out of the mech at the next idle (`WilyMechFistRespawn`, 1.52 s) as a magazine of 4 pieces that lock
  together (owner, 2026-12-22; no piece changes size). The pieces (`WilyMechFistPiece`, `fist_piece/`) are the dormant fist
  cut on its own seams, columns 17 and 42 and row 20 of its cell: rocket bar 14 x 32, finger bar 18 x 43, lower cube
  26 x 25, skull cube 26 x 19, each narrower than the hole. The socket under the shoulder pod sparks, steams and
  rumbles with its lamp blinking, and its hatch rolls up over the waiting rocket bar (0.36 s). Each push takes 0.07 s
  at a constant speed with a hard stop: the rocket bar is pushed out (0.36 s) and slides to the wall side (0.47 s),
  the finger bar is fed into the hole, pushed out (0.56 s) and slides to the other side (0.67 s), the lower cube is
  pushed down between them (0.76 s), the skull cube on top of it (0.94 s). The first and the last piece to stop at its
  place bump (the others make no sound). At
  1.1 s the bars, which wait 2 art px outside their places, clamp in with a double clank (`WILY_FIST_CLAMP_SOUND`),
  the seams flash white and the steam bursts; at
  1.2 s the whole fist takes over, still dormant, and powers on as it drops past its rest height (0.1 s), then it
  recoils and settles, live, with a ready signal over a thud and a short shake (0.22 s) while the hatch rolls down.
  The pieces lock under the socket, at the launch place; in the drop and the recoil the fist slides 12 art px from
  there to its rest place.
  The socket is a housing of 38 x 23 art px in the body art (all light levels, the wreck and the reactor glow), its
  hole 30 x 14. `socket/hatch` (the open hatch over the empty hole) draws over the body. A piece draws only its rows
  in the open part of the hole (over the hatch) and its rows under the socket, so the lower lip covers it on its way
  out; it moves sideways only when it is under the socket. The clamped pieces equal the dormant fist (`fist/off`, frame 1)
  pixel for pixel: only the lower cube's top row is closed with outline, and the skull cube draws over it. A change of
  the fist's lit frame needs the pieces cut again and the dormant art made again. The separate pieces
  stay inside x 4 to 63 and above y 172: off the wall
  (x 4). It hurts nobody and takes no damage until it rests
  and glows. The attack tell can start in its last 0.4 s, but only the cubes warn while it comes out, and the card is
  dealt only once it rests: before the mouth orbs and a taunt both fists need the whole tell to clear the walls. A punch chained into the
  plate waits until both fists are present; cubes and plain punches go in turn until then. With no fist, the cubes and
  the mouth orbs take turns, so the boss never waits for a fist.
- Phase 3 cards: an idle, then the attack with its own warning. A fist blinks white only where the blink runs on into a
  launch: in its hold, and just before the hold of a punch in the double punch (0.4 s, the second fist 0.65 s) and of
  the second punch of the slam + punch (0.5 s; `WilyMechPartTell`). In each other fist card the first sign is a fist that
  draws back at once. The mouth has a tell before its attack: it waits 0.4 s before it opens the plate (for
  the mouth orbs and a taunt the fists start to move away in it), or warms its printer up for 0.6 s before it prints
  cubes (the fists start to move away in that too). A chained plate or sortie has this tell too. What warns in each
  attack:

  - Punch and dive punch (rams): the fist draws back for 0.3 s (hard 0.25 s) and lines up for 0.9 s; its hold blinks white and flares for 0.6 s (hard 0.45 s),
    silent; then it is red, with the jet sound, for 0.1 s.
  - Slam, also in slam + punch and cubes + slam: the fist draws back, rises and tracks for 1.2 s in all, then the same hold and red.
  - The punches of slam + punch, double punch, plate and sortie: the fist goes to its lane in the same hold, then red.
    Before a plate or a sortie, the first sign is the other fist, which moves away for 0.9 s (hard 0.85 s), or, when both
    are away already, the punching fist, which comes down to its rest place. It starts its hold only there.
  - Plate: the cannon charge-up with its sound on the shut head, 1.1 s. The orbs fly out and pause (0.94 s, or 0.99 s with
    the bottom barrel). The plate's tell frame (0.3 s) is the end of that pause, so its flash warns of the launch, and the
    plate drops (0.32 s, a pound) as the orbs launch.
  - Sortie: the plate's tell frame and drop, then the head shakes for 0.3 s.
  - Cubes: the parted plate, the barrel, the light in its slot and the charge sound (the tell), then the print and a 0.5 s hang.
  - Taunt: no attack comes, so the plate shows no white flash: it waits 0.3 s and drops (0.32 s). A taunt with an orb warns
    as the mouth orbs do.
  - Mouth orbs: the plate's tell frame and drop, the charge-up sound and the mouth glow (0.4 s), 1 s in all.
  - Palm eye: the fist, in its plain look with the calm flame, slowly draws back from its hover place for 0.5 s (hard
    0.4 s) and waits there 0.4 s more: no blink and no flare, which are the warning of a launch. It stops being a block as it turns
    upright, in 0.2 s; the first orb comes 1.7 to 2.4 s later, after a charge of 0.6 s (hard 0.5 s).

  A card ends when its last fist starts home, as the eye of the palm goes in, when the last cube flies, or as the plate
  starts to close after a taunt or mouth orbs (it shuts by itself, `Phase3Handler.update`). So the idle runs with the
  rest. The next card's first warning can overlap what is left, all of it harmless or gone before that card strikes (a ram
  1.7 s after its first sign at the earliest, a slam 2.2 s, cubes 1.8 s, the first orb of a palm 2.4 s):

  - The plate's close, 0.4 s; the cubes wait for it, as they part a shut plate.
  - A fist on the last 0.95 s of its way home, on its own side of the room (`Phase3Handler.fistCrosses`), and the hand of a
    palm that closes, before a ram of the other fist.
  - The last cube in flight (0.6 s), the last pellets (1.3 s), a lobbed orb in its last arc and the last electric pillar.
  - The orb of a taunt ("With an orb", below), which bursts up to 1.6 s after the card's end.

  Every card but the double punch and the slam + punch starts with the fists at their moved-away places
  (`startsFromAway`), so a fist flies there from the wall or the ground (`chooseFistHomes`, `WilyMechFist.chooseHome`),
  not to its rest place and off again. Only the fist that punches next in a plate or a sortie goes to rest. Each tick
  previews the next card (`Phase3Handler.previewCard`, which counts a replacement that still comes out), and the idle
  sends both fists to rest for the two cards that need it. The tell waits for the fist that the card wants
  (`nextCardReady`). A moved-away fist and a replacement wait until no other fist crosses their side. A rider can slow a
  fist down, so the time that he may still take counts too (`WilyMechFist.timeToHome`).

  The card is dealt by `WilyMechAttackPattern` from the round of the
  `WilyMechHealthStage`. The card is dealt at the end of the tell, for
  the fists as they are then (owner, 2026-12-20), so a fist lost in the tell turns the plate card into a filler and the
  plate stays next. A card that cannot start goes back to the idle and stays the round's next card. No card comes twice
  in a row. The idle is at least 0.5, 0.35 and 0.2 s by stage (hard 0.35, 0.2 and 0.1 s). The stage, and with it the damage art
  level (the body and head overlays, the plate strip and its seam sparks), changes only at an idle start, under 3
  harmless blasts on the body and a shake.
- A slam: the fist on Mega Man's side draws back, rises straight up and turns knuckles down on the way (with a rider only in the hold), tracks him from
  over the reach of a jump, holds (the aim locks), slams into the
  highest ground within 8 art px of its center (`SLAM_GROUND_PROBE`) and sticks there.
  The other fist moves away for a plain slam. In a slam + punch
  the other fist punches the emptied wall on the low lane 0.5 s after the slam starts, and the slam fist stays stuck
  until that punch is near its rest place: a block in the room that Mega Man can stand on (also through a taunt inside the card).
- Two solid fists never go through each other (2026-12-24: two red fists merged into one blob):
  - Double punch: the first fist flies the low lane (metal from art y 144 down), the second one the overhead lane (metal
    to y 137, center y 115.5) 0.65 s later. The first one passes under the second one as that winds up at its wall, and
    sticks at about the time that the second one launches. The answer: duck the first fist (a crouch or a slide), then
    stay on the floor, where the second one passes over a standing Mega Man; a jump goes into it. From a wall: drop
    to the floor in the first fist's blink, and duck. The way home: the first one stays stuck until the second one has
    pulled out (0.4 s of rattle later), which crosses under the ceiling (center y 40.5) while the first one crosses at y 96.
  - Slam + punch: the slam tracks Mega Man only between art x 106 and 174 (a right slam fist; the left one mirrored,
    `WilyMechFistMotion.SLAM_BESIDE_PUNCH_MIN_X`), clear of the punch fist in the wall and at its rest place. The punch
    is past the slam before that comes down to its height. The punch is always on the low lane, so the corner beside the slam is no free place: he ducks there.
- The palm attack (`PALM_EYE`; `WilyMechPalm` its clock, `WilyMechPalmPose` its art numbers, `WilyMechPalmOrb`; art
  `fist_palm/`, `palm_orb/`): one fist turns upright at its own wall, flies 0.55 s to its hover place, opens its hand,
  and an eye pops out of the palm, looks at Mega Man and shoots. The other fist moves away and the head stays closed,
  so the orbs are the only threat. It needs one free fist (at rest or moved away); with none the card waits as the other
  fist cards do.
  - Which fist: the one whose eye was hurt more, so that its hits add up; else the one away from Mega Man. The fist
    that he stands on or beside is not taken while the other one is free.
  - The hover: the cell's left edge at art x 8 (the thumb 6 px off the wall), the eye's center at y 165 with a slow
    drift of 5 px up and down (3.2 s) and 1.5 px to the sides. The hand arrives 26 px higher and lowers itself as it
    opens and the eye pops out (0.65 s; `WilyMechPalm.LOWER_Y`): the flame first shows over a Mega Man who stands there.
    It rises again as the eye goes in and the hand closes, so that it turns back over him.
    The shot of a jump covers y 141 to 197, so each jump passes the eye's height twice; a shot from the floor (y 197) is too low.
  - The hand is a block (`WilyMechPalmPose.block`: fingers, palm, wrist and cuff), and its metal hurts nobody. Its thumb
    is not solid, so that 18 art px are free between the hand and its wall (16.5 at the end of the drift): who is behind it
    climbs out over it by wall jumps between the two, and nobody is wedged. As it comes down it moves a player under it
    aside, unhurt while a side is free (`WilyMechFist.sparesSqueezed`). Its calm flame hurts and nearly reaches the floor. The palm always faces the room.
  - The eye: a damageable circle, on from the first look after the pop until the shutter closes: 4.4 s, hard 4 s. It
    looks like a camera optic: a segmented metal housing with a green crosshair sensor, whose segments fill with
    green in the charge, up to a white star at the shot (`fist_palm/eye/`).
    The shut shutter, in the pop and on the way in, is a shield. The metal boxes leave the ball free, and a shot of
    Mega Man within 3 art px of the open eye meets no shield (`WilyMechFist.meetsPalmEye`), so the eye wins a tie, also
    for the wide shots.
  - The hits: 1 for a bullet, a precious gem, a shard of one or the touch of the needle spin, 2 for another weapon, and none for 0.2 s after one
    (`WilyMechPalm.HIT_DUR`), short enough that both passes of a jump count. A shot counts once, together with the blast that it bursts into
    (`WilyMechFist.countedBefore`): a charged shot's blast stays on the eye for 0.6 s and took 2 more every 0.2 s. So a
    full fist takes 3 charged shots, hard 4. Each hit of a sabre chain counts. A precious gem hits again after each
    pause, also while it stays on the eye. It counts 1, because with 2 the four gems of an orbit empty a full fist in
    about half a second. The spin is on for 0.3 s, so one spin that stays on the eye can hit twice. The hit shows a white flash, then the
    dark housing with a flickering sensor line; at half health or less (3, hard 4) a crack runs over the housing and
    sparks. At 0 the fist explodes as it hovers, and its replacement comes as after any other end.
  - The shots: 3 in stage 1, then 4, one more in hard mode, spread evenly over the time that the eye is out. The aim
    follows him, one of 5 looks each 28 degrees, and locks 0.12 s before the shot. It goes no steeper than 75 degrees.
  - The orb flies straight at 11 tiles per second (hard 13.5), through blocks and fists, and ends with a harmless burst
    on the ground, at a wall or the ceiling, on a hit and at the defeat. No shot destroys it, as with the mouth pellets.
  - A freeze holds the clock and stops the charge sound; so does every end of the fist.
  - With `debug` shapes on, the eye is green, its shields are cyan, the flame is yellow and the orb is magenta.
- A health stage shows at the hit that starts it: three harmless blasts on the head and the shoulders, a shake and the
  new cracks (`Phase3Handler.showDamageLevel`). Its round and its idles start at the next idle. The cracks of the head
  blink with the head.
- Rounds: stage 1 ram, taunt, palm, taunt, cubes, punch and plate, palm, electric orbs, ram, taunt, slam, mouth
  orbs; stage 2 dive, taunt, cubes, electric orbs, palm, mouth orbs, slam + punch, taunt, ram, taunt, palm, taunt, punch
  and plate; stage 3 double punch, taunt, electric orbs, cubes, taunt, palm, mouth orbs, dive, taunt, punch and sortie
  (Q5: only there), palm, taunt, cubes + slam. The double
  punch sends the fist on the side away from Mega Man along the low lane (its tell goes down to a standing head), and
  the other fist along the overhead lane 0.65 s later; each leaves its wall in its own tell, before the other's punch
  arrives. With a fist missing, a plain punch goes.
- The head window (`WilyMechHealthStage.headWindow`; owner, 2026-12-24: he was exposed for too long): the plate stays
  open for 2.6, 2.3 and 2 s by stage (hard 2.4, 2.1 and 1.8 s), in a taunt too; the head takes shots for 0.2 s more. The
  boss takes one hit each 1.25 s. A climb of the wall gets a shot off 0.8 s after it starts, so two hits need a climb that
  starts by the time the head opens; the fists leave the walls 0.9 s before that. After a stuck fist, a player who starts
  at the drop is in place 0.6 s into the window, in time for two hits in the shortest one too.
- The pace of phase 3, by stage, computed from the constants (one round, no hit on Mega Man, typical flight lengths). An
  attack is a threat with its own warning, the orb of a taunt included. The pause runs from the last moment that a
  threat can hurt to the first sign of the next attack, openings included. Its mean is over all attacks, with 0 for one
  that starts before the last one ends, and then only over the pauses there are. The idle is the part with no warning, no
  threat and no open head.

  | Stage | Attacks a minute | Mean pause | Mean without the overlaps | Idle per attack | Head open in a round |
  |---|---|---|---|---|---|
  | 1, normal | 10.5 | 1.5 s | 2.1 s | 0.7 s | 17.1 s of 57 |
  | 2, normal | 12.4 | 1.1 s | 1.6 s | 0.5 s | 19.3 s of 65 |
  | 3, normal | 13.7 | 0.8 s | 1.4 s | 0.5 s | 20.7 s of 66 |
  | 1, hard | 12.0 | 1.3 s | 2.0 s | 0.7 s | 16.6 s of 60 |
  | 2, hard | 14.0 | 0.9 s | 1.2 s | 0.6 s | 18.8 s of 69 |
  | 3, hard | 16.5 | 0.5 s | 0.8 s | 0.5 s | 20.5 s of 65 |

  The table is from before the slower burst orbs (2026-12-25), which make each lob card 2 to 4 s longer, and
  from before the longer electric card (2026-12-25; its open plate is now 0.9 to 1.9 s longer than on 2026-12-24), and
  from before the volley under the shut plate (2026-12-25; it makes each punch and plate 1.7 to 1.8 s longer).
- The sortie: the plate drops with no volley and no charge-up, and holds open; the head shakes 0.3 s on its dock, leaves
  to the side with no fist, swings down over the floor to the middle of the room and back
  (`WilyMechSortie`), redocks with a clunk and a shake, and the plate closes. Its ways out and back are curves that meet
  the swing at its speed, and it comes back a little higher than it went out, so the head never stops in the air.
  - The empty side is the one that the punching fist has left: that fist holds in the other wall until the plate closes,
    and the other fist is parked over it. No fist comes out of its socket or is missing here (the card needs two
    resting fists, a replacement enters only in an idle, and no fist takes damage in a punch); with one or both gone the
    side would still be free. So where the two fists are shows the side. The head stays 25 art px off the stuck fist.
  - The other fist parks nearer to its wall than for the other cards (`WilyMechFistMotion.SORTIE_AWAY_X`, cell x 10, not
    26): at 26 its knuckles lie 11 art px over the edge of the docked head, which would leave its dock through them. A
    climber's way beside it is 25 art px to the block, with the calm flame in it, as at the rest place.
  - The way out for a standing Mega Man, also under the bottom barrel of hard mode, in art px from the wall on the head's
    side: the floor up to 61, and from 140 on.

  It burns two phase 1 thruster flames under its chin
  (`WilyShipThrusters`): small in the shake and the sweep, where Mega Man passes under it, medium on the way out and
  back. The flames hurt on contact while they are drawn (owner, 2026-12-24; `WilyMechHeadFlame`). At the lowest point of
  the sweep the drawn tip ends at art y 183 and its damager at 178, over a standing Mega Man (184), and over the bottom
  of a whole bottom barrel (199). Under that barrel he slides (his top at 194) only while the head is
  about 2 tiles or more off the middle of the room on its way out, or on its way back. The head takes damage the whole time
  the plate is open. In the swing all of the head draws over the open plate (`WilyMechSortie.sweeps`), so the plate never
  hides Dr. Wily at the lowest point. The jaw plate clonks
  (`WILY_JAW_OPEN_SOUND`) as it drops to its stop and bites (`WILY_JAW_SHUT_SOUND`) as it shuts, in every card and in
  the stand-up. The plate, the body and the cannons stay put, and the cannons do not show.
- The taunt (`TAUNT`; owner, 2026-12-23: "Let's make him appear much more often, even when it serves no purpose other
  than to let the player hit him. He can do it just for gloating and being cocky, i.e. laughing at the player"): an
  opening. The plate drops, Wily laughs on his dock for the stage's window (below),
  and the plate shuts. The head never leaves its dock for it (owner, 2026-12-24, on a head that came down through the
  open jaw: "it looks super weird. I don't understand why he's doing this"). The plate drops with no white
  flash, which always means an attack (`WilyMechJawPlate.openToTaunt`); no cannon, glow or charge sound comes, and he
  laughs from the first frame that shows him.
  After a hit he looks scared, then angry, and laughs again. There is no laugh sound.
  - With an orb (`WilyMechMouthPattern.LOB_TAUNT`; owner, 2026-12-24: phase 3 "ought to be the most difficult of all"):
    each third taunt in stage 2 and each second one in stage 3 (hard each second one and each one;
    `WilyMechHealthStage.tauntOrbInterval`) opens as for an attack, with the flash, the charge sound and the mouth glow,
    and one lobbed orb leaves the mouth 0.4 s later. It lands on the side of the room away from Mega Man and bounces
    toward his wall in about 3.5 s, after the plate has shut. A taunt card waits for it up to 0.35 s after the plate starts
    to close. So the window keeps its length and its two safe hits, and the way
    down is what he must watch. The taunts of stage 1 are always free.
  - With a step (`Phase3Handler.updateChainedTaunt`): a taunt that is due after a level ram, a slam + punch or a double
    punch runs inside that card. The fist that stuck in the wall holds there, and the plate drops 0.3 s after
    the hit, so he laughs at the miss (or at the hit) while Mega Man climbs the fist and shoots from a jump. A
    ram may stick as high as its top at art y 91: he climbs its free end, or takes the other wall,
    which is free, and at the open height he shoots in the climb or as he drops off the top. The
    double punch holds both fists, a step at each wall. The fist pulls out as the plate closes.
  - Without a step: after a card that leaves no side fist in a wall (palm, cubes, a dive as the last ram),
    the taunt is a card of its own. Both fists move away, and the walls are free for the two wall jumps to the head's height.
  - A new hit on Mega Man makes a taunt due before the round's next card (`WilyMechAttackPattern.gloatNext`), never two in
    a row. Unlike the gloat of phase 2 it stops nothing: the attack that hit him runs to its end, or to its stuck fist,
    first.
- Phase 3 fires the same orbs from the holes of the whole barrels: the side holes, and in hard mode
  the bottom barrel's mouth too (owner, 2026-12-21), one volley per punch and plate, and in no other card. The volley
  charges, flies out and waits under the shut plate, in both modes (owner, 2026-12-25: "should not shoot homing skull orbs
  while the mouth is open (jaw is down) [...] the barrel is covered behind the jaw, but the homing skull orb is drawn in
  front of the jaw"). The plate then opens for its full window, 1.74 s after the start of the charge-up (1.79 s with the
  bottom barrel), so the card is that much longer than with the volley in the window, and the window has no charge-up or
  waiting orb in it. Orbs that are shot down before their launch bring the plate sooner, but not before the launch muzzle
  ends. The shut plate ends at art y 113, over the mouth of the bottom barrel (y 120). The side orbs
  pause at art x 64 and 192, clear of the walls that Mega Man climbs to shoot at the head. The bottom hole
  has no art of its own: it shows the side charge-up and launch muzzle turned a quarter turn to point down, and no
  idle smolder. No hole shows any of this art from the plate's tell on.
- The phase 3 defeat (3.64 s to Dr. Wily's exit, `Phase3Handler.startDefeat`): every attack ends, and the boss and its
  fists hurt nobody from the last hit on; only launched orbs and pellets fly on. The whole mech is destroyed (owner,
  2026-12-24: "Let's make the entire head, mech body, etc. be destroyed at the end of the boss fight"): at the end
  nothing of it stands. `WilyMechBreakup` holds the clock and the pieces, and `WilyMechDestruction` (decorations) draws
  them. In seconds from the last hit:
  - 0 and 0.15: the two fists explode. The jaw plate drops open from where it hangs (a mouth barrel that is out sinks
    into it), and stock explosions pop at the head until the first rupture.
  - 0.6 to 2.49: 12 ruptures walk over the mech, each with a spark, 2 scraps and a blast sound. A rupture
    (`destruction/rupture`, 7 frames of 48 x 48 art px) is a white star, then a ring that opens and rings of ringed
    orbs that fly apart and blink out, with no smoke. Each spike goes under the rupture of its shoulder (1.55, 1.68),
    and flames stand on the two reactors from their ruptures on.
  - 1.7: the plate cracks, and falls apart in 4 pieces at 2.06. 1.8: the body cracks, with its sockets, and falls apart in
    12 pieces at 2.44, with a thud and a room shake. The crack art takes the place of the part and its damage overlay in
    the same frame.
  - A docked head stays in the air where its dock was, also one that only shakes for its sortie. A head in the air of its
    sortie falls (`WilyMechHeadFall`): its engines sputter for 0.4 s, it drops to the floor with a thud and a room shake,
    and burns there. Out of the swing it falls straight down, over the plate; on the way out or back, still behind the
    plate, it falls outward to the end of the swing, clear of the plate. A bottom barrel (hard mode) goes into the floor
    under it.
  - 2.92: the skull cracks where it is, with 2 more ruptures at 3.25 and 3.3. Its barrels, whole or broken, and the bottom
    mount blow off at 3.38 (`WilyCapsuleBarrel.blowOff`). The skull's beats wait together for a head that lands later
    than 2.92 (`WilyMechBreakup.skullDelay`), and the end of the defeat with them; no fall of today is that long.
  - 3.4: the skull goes up in the nova (320 game px wide, 0.72 s; the same kind of blast as a rupture, drawn large:
    `destruction/nova`) and flies apart in 10 pieces, which start upward when
    the skull lies on the floor. It is the heaviest moment of the fight: the bomb blast and the fist explosion sound
    together, and the shake on both axes is 7, 5, then 3 art px (a fist's explosion has 4, then 2). Keep it above every
    other shake.
  - 3.64: Dr. Wily flies out of the nova, and the boss goes. The nova and the last pieces play on until 4.28.
  - The big chunks leave 5 embers each, one after another, that rise, shrink and go out (`phase_3/mech/fx/ember_trail`,
    `WilyMechBreakup.EMBER_TRAIL_REGION`), not smoke.
  - The pieces have no collision and do not turn, blink from 0.58 s of age and are gone at 0.88 s. They are behind the
    tiles, as the mech is; the ruptures and the nova are in front of the tiles, under Mega Man and Dr. Wily.
  - `Phase3Handler.reset` clears all of it when the boss is destroyed before the end. After the end, the
    `WilyMechDestruction` and the scraps (`WilyShipDebris`) go by themselves, or at once on a level reset or a room
    change.
- Dive (owner, 2026-12-20, round 3: a grab and slam): the tell raises both claws. At the dive start each claw takes
  a grab spot on the floor on its own side, toward its wall (`WilyCapsuleDiveGrab`): 4 tiles out from the hull center,
  at least 2, 2 tiles or more from the room's sides, and never within 2 tiles of Mega Man's center at that moment; a
  claw with no such spot folds up beside the hull (`DIVE_FOLD_TIP_Y`), clear of the floor in the slam, and does
  not grab. The claws reach down at 14 tiles per second and plant there
  (`WilyCapsuleTentacle.plant`: the plant art, the claw dust and a stamp each), grip for 0.25 s, then pull the hull
  straight down from rest, faster each frame (its average 10 tiles per second, the old dive speed), until it slams the
  ground under it, its bottom on the highest ground under the hull's width: a clang (the stick sound) and a room shake.
  The tips stay planted through the pull and the 0.75 s hold (the punish window); then the claws let go and return,
  and the hull rises at 8 tiles per second. The reach is a held path that turns no tighter than 1.5 tiles
  (`WilyCapsuleTentacleReachPath`); the body follows its trail and slithers while the hull is pulled down, as in every
  move (below).
  Both modes are the same.
- Slingshot (owner, 2026-12-21; it replaced the low sway): the tell spreads the claws above the platform heads. The
  hull folds its claws up over its barrels, drops beside the wall away from Mega Man, and makes 3 snaps from side to
  side, 4 in hard mode. Then it goes level to the room center and rises to its station, its claws hanging again.
  - The warning (owner, 2026-12-22): a `WarningSign` with a ping sits on the grab point for 0.6 s (hard 0.45 s) before
    the claw shoots out there, and until it plants; the point is fixed from the sign on. A fake shows it too.
  - The claw marks where the hull goes, on one straight line (owner, 2026-12-21: the first version was too fast, and its
    bent way was hard to predict). A snap: one claw shoots out (0.2 s) and plants; the hull strains up to 1.4 tiles
    straight back, shaking along the line (0.5 s, hard 0.45 s), and holds (0.1 s), both with the strained
    face. Then it flies along the same line until it meets the surface, with three ghosts behind it and no overshoot,
    and bounces 1 tile back while the claw comes home (0.45 s, hard 0.35 s). The next snap starts there.
  - A snap runs by speed, not by a fixed time: at most 11 tiles per second (hard 13), with a short speed-up and a short
    stop. A strain that meets a side of the room, the ceiling or a Mega Man behind the hull is shorter.
  - The grab points are fixed, and each grab is far-reaching (owner, 2026-12-22: an aim at Mega Man's place made short
    snaps that inched forward and squeezed him into a corner). `WilyCapsuleSlingshotPoint` holds 7 points per side,
    mirrored. The claw always grabs on the side opposite the hull, and each flight is 6 tiles or more.
  - The stab (owner, 2026-12-26: a ducking player sat the whole attack out; as the meteor of Inferno Man that always
    falls on the player): the free claw stabs Mega Man's place, moving or not, in every snap but a fake and the snap
    after it (its free claw is still across the room), so at most 3 times in both modes. A second `WarningSign` and the
    chomping claw show it together with the sign of the grab point; the place is fixed from then on. The two claws leave
    together. The stab goes over in an arc and comes straight down on the ground under him, or level into the wall that
    he hangs on (0.35 s near the hull, 0.55 s on average), stands for 0.12 s, lifts 2.5 tiles straight off, so that it
    does not sweep low, and goes home. The hull does not fly before the claw has lifted.
  - No stab when he has no way out of it (`WilyCapsuleSlingshot.stabLeavesWayOut`): 1.2 tiles to a side, or down the
    wall, upright, clear of the hull at its rest and its strain. So a Mega Man who ducks under a low hull on his side is
    not stabbed there; the hull flies to the other side next, and the stab comes from there.
  - The choice: a point fits when neither the claw's shot nor its arm touches Mega Man, and when the line leaves him a
    way out: no claw under him in the gap that he drops through, and no bottom barrel, whole or broken, lower than his
    duck, also after a step out of the corner from a stab. Of the points that fit, the snap takes at random one whose
    line meets him, else the nearest line; once in 4 snaps it takes any that fits, so that he cannot learn one row of
    lines by standing still. When no point fits, the hull waits for him to move, 1 s at most, and then takes any point.
  - The ways out: on the floor he ducks under the low crossing (`LOW`, also in the corners), and stands under the
    others; from a wall or a wall step he drops to the floor; from a platform he drops off it. The skull reaches 3.25
    tiles over the hull center, so no crossing passes under a platform rider and over a ducking Mega Man at the same
    time: the low points do not fit while he is on the platform on their side.
  - In hard mode the attack starts 1.3 tiles higher, so that he fits under the bottom barrel. A broken one counts as
    whole: its stub hangs to 1.73 tiles over the room's bottom on the low crossing, under his duck (2 tiles). After a
    last snap that ends lower than that start, the hull first rises straight up to that height, then goes level to the
    center.
  - In hard mode one snap after the first starts with a fake: the far claw plants and the hull strains half as far, then
    the other claw plants at another point for the real snap, with its own full warning.
  - Sounds: a creak (`CAPSULE_SLINGSHOT_STRAIN_SOUND`) from the start of each strain, a fake's too, cut as the strain
    or its hold ends, and at once in a gloat, a freeze, a break reaction or a defeat; it starts again when the strain goes
    on. It lasts 0.95 s, longer than a strain and its hold, so it never ends before the snap. The crack and whoosh
    (`CAPSULE_SLINGSHOT_SNAP_SOUND`) plays as the hull snaps.
  - The claws do not drift in the whole move, and their keep-out boxes are off (`WilyCapsuleTentacle.keepsOut`), as the
    hull flies through the platforms' space. The shot is `WilyCapsuleTentacle.shootAndPlant`; a planted claw turns
    to its surface (`plantDirection`). A gloat, a freeze or a break reaction holds the beat, and the move goes on.

- A hover deals the next card from `WilyCapsuleAttackPattern`, hops to the station that the card needs
  (`WilyCapsuleStations`), then settles there. The hop reads ahead: the whoosh plays as the hull leans a little toward
  the station, then it hops. Between attacks (the hop, the settle, a rest) the claws hang away from the hull and
  drift (`WilyCapsuleClawDrift`, below); where a hanging tip would be over a platform the claw hangs down and inward
  (`WilyCapsuleTells.restPose`). A rest card adds a rest at the station, where the hull drifts on a slow sine
  (toward the room center from a side station); an attack card shows its tell in PREPARE (`WilyCapsuleTells`: a claw
  pose, a face, a sound), then attacks. So each attack starts from a station, except the second attack of a chain,
  which starts where the first one ended.
- A body card is dealt only where it fits Mega Man's place: a dive only while he is below the platforms and within 5
  tiles in x of the dive station (`DIVE_CHECK_X_OFFSET`), a walk only while he is below the platforms, a charge only
  from a station far enough from him. The hull of a charge never goes lower than over the head of Mega Man standing
  on the floor; its claws do.
- A charge bites (owner, 2026-12-22: tucked claws made it harmless). In the tell both claws spread wide, or high
  beside a platform. In the lunge they first shoot out 6 tiles ahead of the still hull (0.6 s), 1.25 tiles to each side of
  its way (`WilyCapsuleTells.openJaw`), held off the walls; the hull flies after them and stops 4 tiles short of the aim,
  so the claws stay stretched out, and they close on the aimed place (`closedJaw`), 0.7 s; then they hang again as the
  hull goes back. The claws do not drift, and their keep-out boxes are off, from the lunge to the way back.
- An aimed attack (a lunge, a pin, a dive, a charge) aims at Mega Man during its tell and locks the aim a fixed time
  before the attack (0.5 s in both modes), with a ping and chomping claws; the claws of a lunge and a pin (and the
  charging hull) go to the
  locked aim, while a dive's grab spots come from Mega Man's place at the dive start. The lunges of phase 2 are simple stabs (`CLAW_LUNGE_SPEED`, 11 / 13 tiles per second). A charge's tell also leans the
  hull toward the aim.
- A lunge or a pin is one motion: stab, bite, recoil (owner, 2026-12-22: "think of a snake"). The stab springs to its
  speed, goes straight to the locked aim and eases to 3 tiles per second over its last 1.5 tiles. In the air the claw
  flows on into the recoil in the same frame; in the floor it sticks first, its body slack and waving.
- The recoil (`WilyCapsuleTentacleRecoilPath`) is one B-spline from the bite, at the tip's velocity there, to the live
  idle point: the tip draws back up its body, sweeps up to 6 tiles sideways just over the bite's height, curls up, or
  down when Mega Man's center is more than 0.5 tiles under the bite, and goes home on an S, slowing into the idle
  drift (about 2.25 s; a pin in the air loads its sweep 0.28 s longer). It peaks at no more than twice
  `CLAW_LASH_SPEED`. The curl keeps 2 tiles from Mega Man's x at the bite, inside `lashBounds`, or the sweep goes the
  other way; a downward curl stays a floor stab's height over `lashGrounds` and needs 1.5 tiles of drop. A stab
  shorter than 2.5 tiles, the pin's follow-up claw (the brawl) and a called-off lash recoil with no sweep. The dive's
  claws do not lash.
- The claw body is a snake (`WilyCapsuleTentacleChain`, owner 2026-12-20, the snake rebuild,
  `temp/.../snake-reference/model.md`): the claw (the head) leads and the body is the trail it drew, 64 stored points
  from the head to the anchor. The arm draws the anchor joint, 3 joints and the claw
  (`WilyCapsuleTentacle.SEGMENT_COUNT` 4 links), evenly spaced by arc length along the drawn body in every move. A slither wave travels from the head to
  the anchor (`WAVE_AMPLITUDE` 0.35 tiles while the claw travels, `WAVE_AMPLITUDE_IDLE` 0.25 while it hangs,
  `WAVE_LENGTH` 5 tiles, `WAVE_PERIOD` 1.6 s), zero at the head and at the anchor, so no joint of a
  held move is more than 0.35 tiles off the head's path. A stab blends the body straight between 35% and 85% of its
  way; after it the slither melts back in over 0.45 s (`MELT_TIME`). In a stab and a recoil the body bends between its
  ends; a recoil's wave is wider (0.5 tiles) and its middle sways up to 1.1 tiles behind the head and swings past
  (`SWAY_LAG`). A head that moves back against its body (a held move's return, a lifted foot) cuts the body where it is, so the arm backs along its body with no fold; a hanging or
  holding head bends the body between its ends and relaxes it straight in 0.8 s; the body is at most 10 tiles long
  and reels in at up to 12 tiles per second when it is much longer than the anchor-to-head distance (a walking foot
  that comes back near the capsule). The joints hurt and bounce Mega Man's shots off, so the whole body is a hazard.
- The return of a held move backs the claw along its body at 18 tiles per second until the body is 1 tile longer than the hang
  distance; then the idle follow takes the head home from where it is, at the speed it had.
- An idle claw's head follows its pose plus its drift (`WilyCapsuleClawDrift`: three sines per axis, 0.6, 0.35 and
  0.2 tiles in x over 11.3, 6.7 and 3.9 s, and 0.45, 0.25 and 0.15 tiles in y over 9.1, 5.3 and 3.1 s, phases and
  a period scale of 0.9 to 1.1 rolled per claw at spawn, so the two claws drift out of sync; at most 1.15 tiles in x
  and 0.85 in y off the pose, at most about 1.3 tiles per second). The keep-out boxes (the platform spaces, padded
  0.5 tiles and reaching 1.5 tiles under the box) move that goal out through the top or a side; a critically damped
  follow (8 per second, at most 10 tiles per second, turning no tighter than 1.5 tiles above about 1.2 tiles per
  second) takes the head there in the anchor's frame, and a head that the follow still carries into a box is pushed
  out of it at its edge. So a tell's or a hop's pose change is a curve, not a lunge.
- `WilyCapsuleHullMotion` holds the hull anchor. Hops ease it; the attacks (dive, charge, slingshot) move it
  directly; the boss sets the body center to its hull center each frame, so the fixtures move with the hull.
- A downward SIMPLE stab at a grounded Mega Man goes on to the floor; a claw that reaches it sticks there
  (`WilyCapsuleTentacle.STICK_DURATION`), and the hull is pulled down toward it: the punish window of a dodge. A
  lunge's or a pin's claw then sweeps along the floor.
- A new hit on Mega Man starts the gloat: the capsule holds still and laughs, the state timers and the cannon clock
  stop, and no claw stays stuck or lashes (`WilyCapsuleTentacle.retract`). Orbs that are out keep their own clock.

## Rules a change must keep

- While the damager of Mega Man's needle spin is on, its touch hurts all that his other weapons hurt (owner, 2026-12-26:
  "The spinning body should damage the fists, Wily, the skull orbs, etc."). The damager is then the player himself, who
  is no `IOwnable` and no projectile, so a rule on who may hurt a part asks `asPlayer` or `rootPlayer` of the damager
  too. The boss takes 2 (`SPIN_DAMAGE`, as from a needle; 4 in phase 1), once in his own pause. The spin gives Mega Man no
  protection: what hurts on contact still hurts him.
- Every offset and anchor is a whole NES px (2 game px); 1 art px of the ship is 1 NES px.
- Every part of the phase 3 mech draws in `BACKGROUND`, behind the tiles; a new part takes a `WilyMechPose`
  `*_DRAW_VALUE`. A fist and its glow and flame draw over the head
  and the jaw plate in every state (`WilyFinalBossPhase3FistDrawTest`).
- A charge leaves a way out, with 0.25 tiles to spare and no slide, to a Mega Man who starts to move 0.5 s (hard 0.4 s)
  after the aim locks, and hits who stays. A slingshot snap and its stab together leave a way out with no slide to one
  who starts to move 0.45 s after the signs show; the low crossing passes 0.18 tiles over his duck (hard 0.05; his hurt
  box is 1 tile high). The lines alone miss who ducks on the flat floor; the stab hits who stays there. A slingshot's
  grab points never move, and its strain and flight are one straight line toward the claw. A change of a hull or claw
  outline, or of a number in `WilyCapsuleSlingshot` or of the jaws in `WilyCapsuleTells`, keeps
  `WilyFinalBossPhase2SlingshotTest` and `WilyFinalBossPhase2LungeTest` green.
- A fist's flight never reaches a place sooner than it did at the steady speeds that its dodge windows were set with
  (punch 14, hard 16; ram 14, hard 17; slam 18 tiles per second): a slower start pays for a higher top speed. The
  fist's position never jumps in one frame. A free fist draws back before a move that is no attack,
  and a stuck one rattles. No fist crosses the room low but in an attack. No marker shows where a fist goes.
  A white blink of 0.1 s or more on a live fist always runs on into a launch.
  The blue flame of a live fist burns in every state but stuck and red. A new move leaves a sign before its flame reaches
  a player, and a way out, and never brings the flame up under a rider with no blink.
- The two waves of one crash run apart, so in one place they are one threat. A wave of a stuck side fist never hurts who
  stands on the fist or ducks under it, two waves never meet with Mega Man between them, and every wave is gone before the next fist
  launches. A change of a wave's speed, reach or growth, of a stuck time or of a delay between two fists keeps that.
- No two fists overlap, in an attack, stuck or on the way home: a change of a lane, a delay, a stuck time, a return or
  the slam's range beside a punch keeps the two apart in both modes.
- The step from blue to red changes the body's damagers and the flame's boxes, never the block. A red fist has
  no safe edge. A live fist is solid on all sides in every state, also stuck, in a turn and as the open hand; the crush is
  the only way through it. The top of each fist stuck in a wall is reached from the floor by its free end, so its bottom
  stays at art y 134 or lower on the screen, and a jump from the floor clears one stuck in the floor. The open hand
  leaves more than Mega Man's width to its wall. A fist that is not red squeezes a rider at the ceiling or the docked head
  only after its slow-down, and no fist lets him fall through while he has a free side. A longer turn or a new way
  keeps the last two. The block of a fist hurts a player only by a squeeze, once, and then lets him out until he is
  clear. The red look shows exactly while a fist hurts,
  and no warm color shows on a blue fist. A change of the lit fist art is repeated in `fist/red`, `fist_down/red` and
  the two `aura` strips, and in the `fist_dive` strips.
- While the plate is open over the docked head, no fist that hurts or is solid covers a wall or the line of fire from
  it. A new card keeps the tells of the punch it uses (hard mode too).
- A phase 3 card ends by itself and has a tell of 0.6 s or more and a way out from every place, and normal mode has at
  most two threats at once.
  Hard mode is faster and adds one more ram, cube or volley, but keeps the tells. A
  head window leaves time for two hits (1.7 s or more). A mouth pattern's last shot leaves while the plate is open; lobbed
  orbs may end later. A floor orb and its pieces stay below the line of fire to the open head at the walls; only the wall
  orbs cross it, not in the first 2.8 s of the open plate. Every lob leaves a way through on the floor.
  Every attack of a player hurts a lobbed orb in each state before its burst; no shot passes through one or bounces off.
- No capsule orb leaves its hole, flies out or waits in phase 3 while the jaw plate is down or moves
  (`Phase3Handler.updatePlateCard`): the open plate covers the bottom barrel, and the orbs draw over the plate.
- A shield of the jaw plate or of the chin never covers the damageable box of phase 3 or a level line of fire to it, also
  while the head is off its dock.
- The whole drawn jaw plate hurts in every frame of the fight: a change of its drops or its art keeps the boxes
  of `WilyCapsuleHitShapes` on it.
- Each round of phase 3 has its taunts spread so that, with both fists there, at most two attacks come between two
  openings of the head. The head stays on its dock in a taunt. No attack runs in it but the single orb of some taunts in
  stages 2 and 3, which reaches Mega Man's side only after the window; a taunt with no orb never looks like an attack (no
  white flash, cannon, glow or charge sound). Mega Man always has a way up to the head: a stuck fist as a step, or both walls free.
- The ship frames keep the hull registered (top row 75, cols 5-251); art animates only local parts. Whole-hull motion
  comes from `WilyShipMotion`, never from the frames.
- Each lazor volley leaves a place between the beams at least 1.5 times as wide as Mega Man, flat under his whole body,
  which he reaches from every place between the beams when he starts 0.3 s after the tell starts, with 0.25 s to spare
  (owner, 2026-12-26). A change of a volley's angle or directions, of the sway or of the tell keeps this at every sway
  speed. It replaces the rule that a warm-up never moves the shot of a lazor volley (2026-12-17).
- Two lazor volleys, and two barrage volleys, stay at least `WilyVolleyWarmUp.SHIP_JAW_DUR` apart, so that the jaw closes
  before the next warm-up.
- The flames of the phase 1 ship, the capsule's backfire, and the break-up's pieces, chunks, junk and effects are
  decorative: no fixtures, no damage.
- The flames of the capsule's jets hurt in phase 2 for exactly as long as they are drawn (owner, 2026-12-25, as the
  flames of the fists; `WilyCapsuleJetFlame`), as the touch of the hull does. The boxes end 2.75 tiles under the hull
  center (the burst 3.125), 0.56 to 1.19 tiles to each side of it: 0.8 (1.2) tiles under the skirt, inside the width of
  the hull and over the tip of the bottom barrel. They must leave Mega Man his ways out, so the jets are out
  (`Phase2Handler.jetsCut`) in a collapse, in a walk once the claws carry the hull, and in a slingshot from its drop on;
  they light again with the hull 5.75 tiles over the floor. A new low place of the hull keeps this.
- The flames under the phase 3 head hurt while they are drawn (owner, 2026-12-24),
  with boxes inside the picture, and leave a standing Mega Man free at the lowest point of the sortie.
- An arm keeps the anchor joint, 3 joints and the claw, evenly spaced along the drawn body in every move; the body
  of a held move follows the head's trail and no joint leaves it by more than the slither (0.35 tiles); a stab's body is
  straight near full stretch; the head's velocity never jumps from a stab to its idle drift, but at a floor stick; a
  held move's return backs along its body; the paths of the held moves and the tells turn no tighter than 1.5 tiles; the idle head never lunges (at most 10 tiles per second from its
  anchor) and its drift stays bounded and out of sync between the claws; a claw draws no path line
  (`WilyFinalBossPhase2ClawBodyTest`, `WilyCapsuleTentacleChainTest`, `WilyCapsuleTentacleLashPathTest`,
  `WilyCapsuleClawDriftTest`).
- A block of the room (floor, wall, step, bump, platform; not the ceiling) under the hull or a barrel shows as a flat silhouette, in every phase, as Mega Man does
  (`WilyPlayerSilhouette`; owner, 2026-12-22).
- The boss spawns after the room transition, so the map object `WilyMechSilhouette` shows the lying mech from the start
  of the transition; the boss's spawn removes it.
- The head in its sortie never touches a fist: a change of its path, of a lane or of a parked place keeps that.
- The head and the open plate change their draw order only where no pixel of the two touches: at the start and the end of the
  swing (`WilyMechSortie.sweeps`). A change of the path, the barrels, the flames or the plate art keeps that.
- Phase 2 draws, back to front: the ghosts of a slingshot snap (`PLAYGROUND` 0),
  the capsule's jets (`PLAYGROUND` 2), the capsule with its glass (3), its barrels and
  their debris and its steam (4), an orb that flies out of its hole (5), the cannon glow and the hit spark, smoke and
  backfire (6), the claw joints (7), the claw tip (8) and its dust and sparks (9), then an orb that is out of its hole
  and its launch burst (10). No boss sprite draws over a joint (`WilyFinalBossPhase2DrawOrderTest`). The break-up of the
  arms keeps 7 and 8 for the parts that wait, then their pieces and blades (9) and the bursts (10).
- The capsule effects (`WilyCapsuleFx`, art notes in the task folder): the glass draws over every face of phases 2
  and 3, in the hull sprite. The two jets burn under the flying capsule, the burst strip while a hop speeds up; they
  hide when it is frozen, cut (`Phase2Handler.jetsCut`), docked or blinking. A hit spark plays where a shot hits, or at the frame's center
  when the shot is off the art. Damage smoke (from a quarter of the phase's health lost) and backfire (from half, only
  with the jets on) come more often as health falls; smoke is released where it spawns, a backfire stays on its
  nozzle. Docked in phase 3 the effects draw with the head damage (`WilyCapsuleFxTest`).
- The phase 2 hit shapes (`WilyCapsuleHitShapes`) are traced in frame px and placed at the ship draw center: `SHIELD`
  boxes over the skull, the skirt and each barrel, and `DAMAGEABLE` boxes and a circle over the
  enclosure that holds Dr. Wily, down to and with its spikes. A shield meets the enclosure on an edge, with no gap and
  no overlap; a shot at a shield bounces, a shot at the enclosure damages, and one that touches both damages
  (`WilyFinalBossPhase2HitShapesTest`). A shot that touches several of these shields at once bounces once
  (`AbstractProjectile.startsShieldHit`, `WilyCapsuleShieldBounceTest`). A change of an outline in the phase 2
  frames or the barrel art updates the shapes.
- A break-up hitbox covers only drawn art: a change of a stage or wreck frame updates `STAGE_BOXES` or `WRECK_BOXES`.
- The capsule light is several overlapping circles, so its count stays within `HangarLights.CAPACITY`. Phase 3 adds no
  light.
- The same lights brighten the lying mech (`WilyMechHangarSprite`), in the hangar's bands and with its hold and fade:
  level 1 shows frame 1 of the `light` strips, levels 2 and 3 show frame 4 (lit) dimmed. From the rise on, no light reaches it.
- Flame animation defs stay out of the boss's `animDefs`: its `init()` adds a `_frozen` def for each key there.
- Phase 2 keeps rest windows in both modes: hard mode shortens the hops, the settles, the rests and the walk's descent,
  lifts and shifts, the tells (1.1 s, hard 0.85 s; 1 s, hard 0.8 s for a lunge and a pin) and the aim locks (0.5 s,
  hard 0.4 s), never a step's hang and chops, the stamp speed or the punish windows (the stuck
  claw, the collapse). The delays between attacks (hops, settles, tells, aim locks, the pin follow, rests) keep their
  values when the attacks change speed (`WilyFinalBossPhase2WhipTest` pins them). The gaps were cut by about a third on 2026-12-22 (owner: too
  slow in normal mode too). The cadence stays lively (owner,
  2026-12-20, round 5: the gaps felt very long): the mean time from an attack's end to the next attack's start, tell
  included, stays at or under the cadence of `9a3e03a45` in each health stage and mode, and hard mode's gaps are
  clearly shorter than normal's through the hops, the settles and the rests (`WilyFinalBossPhase2CadenceTest`).
- A dodge of a lash must stay possible with a reaction of 0.4 s (normal) or 0.3 s
  (hard) after a cue (the stab or the stick); the lash's tip is 1.5 tiles past its stab no sooner than
  0.2 s after that reaction, it never dips under its stab before a downward curl, and its curl, up or
  down, keeps 2 tiles from Mega Man (`WilyFinalBossPhase2WhipTest`, `WilyFinalBossPhase2LashCurlTest`,
  `WilyCapsuleTentacleLashPathTest`).
- A tell is one entry per card in `WilyCapsuleTells`; a new card gets a pose, a face of the existing phase 2 frames
  and a sound there, and its own state in the boss. A tell's claw path never passes the space where Mega Man stands on
  a platform (`WilyCapsuleTells.tellPose`), and no rest pose puts a tip there. An idle claw tip, drift included,
  never enters that space: the boss gives each claw the platform spaces as keep-out boxes
  (`WilyCapsuleTentacle.idleKeepOut`) at all times (a hull that rams a box included). The tip slides along the edge
  it reached, the bottom too, and does not jump to another side. While it is under a box its goal is beside the box, on
  the anchor's side, so it does not stay there (under a rider's platform at most about 0.5 s). The platforms' places
  are in `WilyCapsuleStations`. A new card joins the pattern through a stage's body cards (or a
  new slot) in `WilyCapsuleHealthStage`.
- A dive's claw grabs only where it is at least `WilyCapsuleDiveGrab.CLEARANCE` from Mega Man, and its tip stays
  planted from the grab until the hold ends (`WilyFinalBossPhase2DiveTest`).
- A walk leaves a way out of each stamp: only one foot is off its surface at a time, so the side of the stepping foot is
  open; two floor feet keep `MIN_FOOT_GAP`; a wall foot stays over the head of who stands on the floor.
  Each place on the floor, the bumps and the steps is in reach of an attack's first stamp, for a ducking Mega Man too: a
  change of the foot spots keeps both (his hitbox is 1 tile high then, and a planted claw hurts from 0.25 tiles over its
  ground).
- A walking foot is a held move of the claw (`holding`), not a stuck claw: the gloat frees stuck claws only, and the
  stuck-claw pull of the hull ignores planted feet.
- The cannon strips are drawn for the left hole: the right hole flips them, the bottom hole turns them a quarter turn
  (a 90-degree step, so no pixel turns off the grid). The boss picks each frame from its clocks (`WilyCapsuleCannons`),
  not by an animator.
- Both pods take their flicker frame from one clock in the boss, the right pod one frame late, so a key change of one
  pod never puts them in step.
