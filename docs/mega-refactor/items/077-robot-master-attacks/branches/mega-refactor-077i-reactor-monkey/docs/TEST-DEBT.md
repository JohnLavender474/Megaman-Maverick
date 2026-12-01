# Test debt: mega-refactor-077i-reactor-monkey

The fight's spec while the moveset changes, one rule per line in plain words. Each line becomes a test when the owner
says the fight is final (`docs/ways-of-working/gameplay.md`, "Gameplay iteration"), on the `077b` rig pattern (a
scripted `GameRandom`). The code agent fills in the numbers it chooses and marks a line `[x]` when the code does it.

## Rules to make into tests

### Assets

- [ ] `ReactorMonkey` and `ReactorMonkeyBall` get every region they read from `TextureAsset.REACTOR_MONKEY` (and the
  calm ball from `PROJECTILES_1`); `core:smokeTest` covers it.

### Phases and damage

- [x] The monkey has 2 health phases; health rolls over at 0 in phase 1; defeat only at 0 in phase 2.
- [x] Damage on the monkey: each value is 2 × the `master` value (`BOSS_DMG_NEG` × 2, `Fireball`, `MagmaWave`,
  `MagmaFlame` 8, `MoonScythe` 4), so each weapon takes the same number of hits as on `master` over the 2 phases.
- [x] Damage to the player: `ReactorMonkey` (4) and `ReactorMonkeyBall` (owner `ReactorMonkey`, 3) keep the `master` values;
  a ball of another owner keeps the fallback value.
- [x] The tuning row follows the difficulty and the phase (`ReactorMonkeyTuning.of`): waits normal 2.0-2.5 /
  1.3-1.8 s, hard 1.2-1.5 / 0.8-1.1 s, longest at full health of the phase.

### Intro

- [x] The sprite shows in `ENTRANCE`; the strips run `intro_drop` (in the air), `intro_land`, `intro_roar`, then
  `stand`.
- [x] `isReady` is false until `intro_roar` ends, then true.
- [x] No damage to him in `ENTRANCE`.
- [x] No throw and no ball before `FIGHT`.
- [x] The land submits `SHAKE_CAM` once.
- [x] The drop starts with the sprite bottom at the view top and ends with his feet on the spawn point.

### Throw deck

- [x] Each throw is Lob, Skip or Fake; never the same type twice in a row.
- [x] The aims follow a shuffled cycle of `LEAD`, `CURRENT`, `NEAR`, `WIDE`: each aim once per 4 throws.
- [x] Skip: the ball's first contact is the floor 2 tiles ahead of his front edge; it hops 1.5 tiles high, the first
  hop lands at the aim x (speed 3 to 8 tiles/s); its bounce limit is the row's (4, phase 2: 5).
- [x] Fake: he holds the throw pose for a time in the row's range before the release.
- [x] The ball still drops in from `ball_spawn_y` over his head.

### Mad Beat and phase 2

- [x] The phase-2 start waits for the throw in progress (a ball held or falling in); no new ball spawns in the pose.
- [x] The pose plays `chest_beat` with `CHEST_BEAT_PASSES` (3) passes of cells 4 to 9 and submits `SHAKE_CAM` on cells 4
  and 7 of each pass (2 × passes shakes).
- [x] After the pose the strips are the `mad_` strips, and the steam shows at the ear points (a jet at the last
  beat cell, then jet + puff every 0.8 s); the steam is hidden in strips without ear points and when he is defeated.
- [x] Phase-2 balls use the `mad_` regions (balls spawned after the pose starts).
- [x] He can be hurt during the pose.
- [x] Two-Ball Juggle (phase 2 only): 2 balls (3 on hard) drop 0.4 s apart; the throws aim `LEAD`, `CURRENT` (,
  `NEAR`).
- [x] The juggle throws are Lobs; they do not change the throw deck or the aim cycle of the single throws.
- [x] In phase 2 the move is never the same twice in a row (throw, juggle); in phase 1 every move is a single throw.
- [x] At most 3 balls fall in at once; a 4th spawn throws.
- [x] A juggle ball that leaves the engine before the catch does not stop the fight (the juggle ends when no ball
  is left to drop or to catch).

### Hot Potato

- No weapon sends a ball back now (owner, 2026-11-29: the charged shot made it too strong). A charged shot that
  hits a ball does what it does on `master`. The rules below hold for a later weapon that calls `returnToThrower`:
  it sends the ball back toward the monkey (at 0.7 of his body height, speed max(current, 8 tiles/s) × 1.25).
- [x] A ball that is held, falling in, exploding or already returned cannot be sent back.
- [x] A returned ball does not hurt the player (it can damage only its thrower).
- [x] A returned ball that touches him does 4 damage, explodes, and starts the stun (`ball_hit` in phase 1,
  `mad_ball_hit` in phase 2) of 1.2 s (1.14 s from a throw pose, which starts at cell 2); the balls in his hands and
  falling in explode.
- [x] No throw during the stun; no stun in the Mad Beat or in a stun (the damage counts).
- [x] A hit during the stun does 1.5 × the damage, rounded up.
- [x] A returned ball that misses him bounces on the next block as a normal ball (it can hurt the player again) and
  explodes at its bounce limit.

### Death

- [x] At the defeat every live ball explodes (thrown, falling, juggled, returned).
- [x] The death plays `dying` (4 loops, 1.28 s), then `collapse` once (0.72 s, a shake and a thud at cell 5), then
  `dead` until the defeat time ends; no alpha fade, no blink, no defeat explosions.
- [x] `defeatDur` = the death sequence + the 1 s hold (3.0 s).
- [x] The Heart Tank of a `heart_tank` spawn appears at `onDestroy` when the save does not hold it.
- [x] No ball is left in the engine after `onDestroy`.

## Existing tests broken by a round

- None yet.

## Play test round 1 (2026-11-29)

- Every lob (Lob and Fake, juggle balls too) aims at the player's center height; the aim mix (LEAD, CURRENT, NEAR)
  changes only x. WIDE is not used.
- Skip is chosen only when the player's bottom is at most 3 tiles above the monkey's bottom.
- Throw type never repeats the last one.
- A Lob shows `tell_lob` (0.10 + 0.18 s), then the throw from `throw` cell 2 (release 0.1 s after the throw
  starts). A Skip shows `tell_skip` (0.10 + 0.20 s), then `skip_release` (0.08 + 0.14 s); the ball leaves at 0.08 s
  from the art point (34, 127). A Fake holds on the looping `tell_fake` (0.12 s per cell), then throws from `throw`
  cell 2. Juggle throws have no tell and use the full `throw`. The mad versions use the `mad_` keys.
- He can be stunned (Hot Potato) in the tell too.
- Death: `dying` loops 2 times (0.64 s), then `blow_apart` (12 cells, 1.02 s). At cell 6 (0.48 s into it) the blast
  starts: a 0.5 s shake, `EXPLOSION_2_SOUND` and `QUAKE_SOUND`, the 6-cell `blast` ring on the core point, and 20
  debris sprites (10 parts, 4 bolts, 6 shards) thrown from their art points with their launch speeds (mirrored when he
  faces right), gravity 30 tiles/s², spin by cells. Each piece is a pooled `ReactorMonkeyDebris` entity with no
  collision: it outlives the monkey and is culled 1 s after it leaves the camera. The main sprite hides after the
  strip; the defeat ends 0.6 s later. A respawn clears the blast.

## Tube beamer redraw (2026-11-29)

- `TubeBeamerV2` shows `charge` and `charge_sparks` when the beam delay has 0.8 s or less left (at once when the
  delay is under 0.8 s), on both difficulties; before that it shows `idle`.
- While the beam is on, the beamer shows `fire`, and the beam shows `beam_start` on tile 0, one `beam_mid` on each
  tile `i` with `i` tiles < the length, and `beam_end` with its far edge at the length (at least 1 tile).
- After the beam ends (damager off), the beam cells up to the last length show `beam_fade` for 0.15 s and the beamer
  shows `cooldown` for 0.3 s, then `idle`; `charge` has priority over `cooldown`.
- All beam sprites start their animations in the same frame, and every beamer and beam sprite turns by
  `direction.rotation + 90`.
- The beamer and the beam draw in `PLAYGROUND` (beam mid 2, start and sparks 3, end 4, beamer 5); the impact stays
  at `PLAYGROUND` 15, 2x2 tiles, centered on the hit point.
- A respawn of a pooled beamer starts in `idle` with no fade and no cooldown.
- Boss beamers (2026-11-30): the 14 boss room beamers are map `TubeBeamerV2` spawns with `can_beam=false`, so they
  stay in `idle` and never beam on their own. `ReactorMan` fires beamer `i` by `startBeamDelay(1 s)` on the live
  beamer of its `beamer_<i+1>` map object: charge, fire for 1 s, then fade and cooldown, then `can_beam` is false
  again and the index leaves the active beamers. A destroy of `ReactorMan` destroys only the beamers that are active.
  A missing boss beamer entity throws.

## Floating Can knock-off (2026-11-30)

- [x] A `ReactorMonkeyBall` that touches a `FloatingCan` destroys the can (no item drop, no disintegration) and
  spawns one `FloatingCanKnockedOff` at the can center, flipped when the ball center is to the right of the can; any
  other projectile on the can, and the ball's own motion and bounces, do not change. Test on the `testServices()`
  pattern: spawn both, run the `ProjectileRule` contact, read the entities of the two tags.

## Reactor Monkey damager shapes (2026-11-30)

- [ ] The monkey has no `DAMAGER` that covers its whole body rectangle; its damagers are the boxes of the current pose
  (`HUNCH` for `STAND`, `UPRIGHT` for the intro, `MAD_BEAT` and `BALL_HIT`, `LOB` or `SKIP` for `TELL`, `FAKE` for
  `HOLD`, `LOB` then `CROUCH` from throw cell 2 for `THROW`, `CROUCH` for a skip release). The boxes mirror with
  `facing`, the unused fixtures are off, and all damagers are off when `defeated`. A player in the tail box of
  `STAND` takes the `ReactorMonkey` damage of `PlayerDamageNegotiator`.

## Final pass (2026-11-30)

The lines above are now tests, except the lines in "Not tested". A later section replaces an older line where they
differ (round 1 replaces the old death, aim and tell lines; the WIDE aim and the `collapse` strip are gone). Tests:

| Rules | Test (`core/src/test/.../`) |
|---|---|
| Phases, damage on the monkey, damage to the player, tuning rows, waits | `entities/bosses/reactormonkey/ReactorMonkeyDamageTest` |
| Intro | `ReactorMonkeyIntroTest` |
| Throw deck, Skip limit, aims (exact target from the lob impulse), tells, Fake hold, Skip hop and bounce limit, `ball_spawn_y` | `ReactorMonkeyThrowTest` |
| Mad Beat, steam, mad ball, Two-Ball Juggle, move choice, a lost juggle ball | `ReactorMonkeyPhase2Test` |
| Death (balls, `dying`, `blow_apart`, blast, debris, end), Heart Tank, no ball after `onDestroy` | `ReactorMonkeyDefeatTest` |
| Damager and damageable pose boxes | `ReactorMonkeyPoseFixturesTest` |
| Ball explosion damager per cell, harmless explosion | `ReactorMonkeyBallTest` |
| Floating Can knock-off | `entities/enemies/FloatingCanKnockOffTest` |
| Tube beamer redraw, boss beamer API, level reset, pooled respawn | `entities/hazards/TubeBeamerV2Test` |
| `spawn_on_level_reset` | `spawns/SpawnRoomEventsTest` (on the new `SpawnersLayerBuilder.spawnRoomEvents`) |
| Assets | `core:smokeTest` |

Mutation checks: 13 mutations in 2 runs, each caught (process log).

### Not tested

- Hot Potato (6 lines): no production code calls `ReactorMonkeyBall.returnToThrower` (it is private, and no weapon
  sends a ball back since 2026-11-29), so `returned` is always false and the return, the stun and the stun damage
  cannot run. A test could reach them only through reflection.
- "At most 3 balls fall in at once; a 4th spawn throws": a guard on a private path. No public sequence reaches it
  (a move starts only when no ball falls in, and the largest juggle is 3).
- Boss beamers, the `ReactorMan` side (it fires beamer `i` of its `beamer_<i+1>` object, drops the index at the end,
  stops only the active beamers at its destroy, and throws for a missing beamer): the beamer side is tested; the boss
  side runs inside the `ReactorMan` fight AI, and no `ReactorMan` test rig exists. The owner's play test covers it.
- Debris flight (gravity 30 tiles/s², spin by cells, cull 1 s after it leaves the camera), "a respawn clears the
  blast", and the impact sprite (`PLAYGROUND` 15, 2x2 tiles): draw and decoration values only; the spawn count, the
  art indices and the mirror of the debris are tested.
