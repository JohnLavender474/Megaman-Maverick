# Gator: behavior spec (branch 078p, #512)

New enemy for the muddy bayou of Timber Woman's stage (`TimberWoman_16x14_v4.tmx`, old pre-boss room). A robot
alligator, Mega Man style (armored back plates, bolt eyes, a hinged steel jaw). It **snores** when left alone, wakes
with a comic startle, **snaps** at close range, and **curls into an armored wheel and spins** to close distance fast.
On land it is a crawler; in mud it is a lurker that **leaps** at players standing above it. One encounter teaches it:
*make it spin, jump the wheel, shoot the belly while it is dizzy.*

Units: 1 tile = 32 game px = `ConstVals.PPM` (`Constants.kt:15`); speeds in tiles/s, gravity in tiles/s².
"New" = invented here, with the reason. Code paths are under `core/src/main/kotlin/com/megaman/maverick/game/`.

## 1. Code patterns to follow

| Pattern | Copy from |
|---|---|
| Class shape: `AbstractEnemy(services, size = Size.MEDIUM), IAnimatedEntity, IFaceable, IFreezableEntity` | `RollingBot.kt:57`, `MockingByte.kt:68` |
| `EnumStateMachineBuilder` + `stateTimers` map + `onChangeState` | `MockingByte.kt:129-137, 481-574` |
| Wake circle (`GameCircle`, `players.anyLive { overlaps }`) | `MockingByte.kt:139, 274-281` (`AWAKEN_RADIUS`) |
| "Noise" wake (player shooting toward it) | `AbstractEnemy.isMegamanShootingAtMe()` (`AbstractEnemy.kt:307`) |
| Shield fixture on only while rolling; `canBeDamagedBy` closed while rolling | `RollingBot.kt:148-149, 282, 298` |
| `damageOverrides.put(X::class, dmgNeg(n))` for a weak spot | `RollingBot.kt:126` |
| Freezing: `FreezableEntityHandler(onFrozen = { ...cancel attack... })` | `RollingBot.kt:96-105` (frozen 2 s = `STANDARD_FROZEN_DUR`, `Constants.kt:11`) |
| Ledge sensing: left/right foot `CONSUMER` fixtures that see `BLOCK`/`DEATH` | `RatRobot.kt:181-215` |
| Wall sensing: `SIDE` fixtures, `BodySense.SIDE_TOUCHING_BLOCK_LEFT/RIGHT` | `RatRobot.kt:168-178`, `GreenKoopaShell.kt:230-240` |
| Air/ground gravity split in `body.preProcess` | `CanonHopper.kt:193` (`GRAVITY -22.5`, `GROUND_GRAVITY -1.5`) |
| Water sense via a `WATER_LISTENER` fixture, half speed in water | `SpikeBot.kt:197, 292` (`WATER_MOVEMENT_SCALAR 0.5`) |
| Hard mode: `services.gameState.getDifficultyMode() == DifficultyMode.HARD`, shorter vulnerable windows | `Met.kt:280-281, 106-109` |
| Contact damage to the player: one entry per tag in `PlayerDamageNegotiator` | `docs/ways-of-working/gameplay.md` ("Damage to the player per fight") |
| Culling: default `AbstractEnemy` camera cull (1 s) + room events; respawns asleep | `AbstractEnemy.kt:82, 221-256` |

## 2. Body, sprite, damage

- **Size class `MEDIUM`.** Default 30 HP (`ConstVals.MAX_HEALTH = 30`, `Constants.kt:18`). From the `MEDIUM` table
  (`StandardDamageNegotiator.kt`): buster `Bullet` 5 (6 shots), `ChargedShot` 10/15 (3/2 shots), `SmallIceCube` 5,
  `PlayerSabreSlash` 12/15, **`Axe` = `MAX_HEALTH` (one hit)**.
- **Body (land, sleep, lurk, snap): 2 x 1 tiles.** New. Width 2 reads as "long animal" (Sealion 2 x 1.5,
  `Sealion.kt:242`); height 1 like `Met` (`Met.kt:954`), so a standing buster shot hits it.
- **Body (curl, spin): 1.25 x 1.25 tiles**, same as `RollingBot` ROLL (`RollingBot.kt:268`). Bottom-center stays fixed
  when the body changes size.
- **Sprite: 3 x 2 tiles, bottom-center on the body**, frame 48 x 32 art px (2 game px per art px, like
  `RollingBot` 48 px frame on 3 tiles). The extra height is headroom for the jaw-up leap pose.
- **Overhead sprite** (second sprite of the same entity, not a new entity): 1 x 1 tile, frame 16 x 16, drawn
  1.5 tiles above the body's top-center toward the snout. Shows `zzz` (SLEEP), `alert` (STARTLE) or `stars` (DIZZY);
  hidden otherwise. A second sprite key in `SpritesComponentBuilder` as `MockingByte.kt:428` builds one.
- **Fixtures:** `BODY`, `DAMAGER`, `DAMAGEABLE` (= body bounds), `FEET`, `SIDE` x2, foot `CONSUMER` x2 (ledge),
  `WATER_LISTENER` (mud sense, see section 4), `SHIELD` (= body bounds, active only in CURL and SPIN), and a
  **jaw `DAMAGER`** 1 x 0.75 tiles at the snout end, active only in SNAP and LEAP. All in the debug shapes.

### Damage it takes, by state

| State | Takes damage? | Notes |
|---|---|---|
| SLEEP, LURK_SLEEP | yes, normal | The first hit also wakes it (STARTLE). A free opening shot for the player who sees the Zzz. |
| CURL, SPIN | **no**, shots `DINK` off the `SHIELD` (Bullet bounce code `Bullet.kt:155-193`) | `canBeDamagedBy` = `damager is Axe` only (an axe cuts through and kills). A **fully charged** `ChargedShot` that hits the shield ends the spin: go to DIZZY, no damage. |
| DIZZY | yes, **belly weak spot**: `Bullet` 10 (3 shots) instead of 5 | `damageOverrides.put(Bullet::class, dmgNeg { if (dizzy) 10 else 5 })`. New; the reward for jumping the wheel. |
| all others | yes, normal | |

Freezing (`SmallIceCube`): 2 s frozen; freezing in CURL/SPIN cancels the spin into DIZZY when it thaws (as
`RollingBot` sends a frozen roller to OPEN). Frozen in mud: it holds its depth (no gravity).

### Damage it deals (`PlayerDamageNegotiator`, one entry)

`Gator.TAG pairTo dmgNeg { if ((it as Gator).attacking) 4 else 3 }`: body contact 3 (the `MEDIUM` fallback,
`PlayerDamageNegotiator.fallbackDamage`); jaws (SNAP, LEAP) and wheel (SPIN) 4 (as `MetaWheelF` 4, a rolling
enemy). Contact damage stays on while asleep: the Zzz marks it as an enemy.

## 3. State machine

```text
            hit / player in wake circle / player shoots toward it (<= 8 tiles)
 SLEEP ───────────────────────────────────────────────► STARTLE ──► CRAWL ◄────────────────┐
   │ (spawned in mud: LURK_SLEEP, same triggers) ──────► STARTLE ──► LURK                 │
                                                                                          │
 CRAWL ── player in snap box ──► OPEN_JAWS ──► SNAP ──► RECOVER ──────────────────────────┤
 CRAWL ── crawl timer done, player >= 3 tiles away, on ground ──► CURL ──► SPIN ──► DIZZY ┘
 CRAWL ── walks off a bank into mud (splash) ──► LURK
 SPIN  ── rolls into mud ──► SPIN (torpedo, mud speed) ── ends in mud ──► LURK (no dizzy)
 SPIN  ── torpedo meets a bank <= 1 tile high ──► hop up, SPIN continues on land
 LURK  ── player above it on a log/pad/bank ──► SUBMERGE ──► LEAP ──► (lands in mud) LURK (cooldown)
 LURK  ── player in the mud ──► DIVE ──► SWIM (under the surface) ──► BITE (up at the player) ──► LURK (cooldown)
 LURK  ── reaches a bank <= 1 tile above the mud ──► CLIMB_OUT ──► CRAWL
 any   ── frozen ──► (hold) ──► thaw: CURL/SPIN go to DIZZY, else resume the state
```

### State table (the sim contract)

Gravity: `-22.5` in air, `-1.5` on ground (`CanonHopper.kt:59-60`, also `RollingBot`, `SpikeBot`). "Pinned" =
kinematic: gravity off, body top held at `mudSurfaceY + 0.375` tiles (eyes and back plates show, like a log).

| State | Enter when | vx (tiles/s) | vy | Body | Jaw dmg | Shield | Timer | Exit |
|---|---|---|---|---|---|---|---|---|
| SLEEP | spawn on ground (`asleep`=true) | 0 | gravity | 2x1 | off | off | - | wake trigger → STARTLE |
| LURK_SLEEP | spawn in mud, or a log under a sleeper sinks to its min | 0 | pinned | 2x1 | off | off | - | wake trigger → STARTLE |
| STARTLE | wake trigger | 0 | hop **+6** once (on land; ~0.8 tile) / 0 in mud | 2x1 | off | off | **0.6 s** | land: CRAWL; mud: LURK. Faces the player at the end. |
| CRAWL | after STARTLE, RECOVER, DIZZY, CLIMB_OUT | **2.5** toward facing | gravity | 2x1 | off | off | crawl **1.5 s** | snap box → OPEN_JAWS; timer done + `|dx| >= 3` + feet on ground + player in the wheel's height band (overlaps 0..1.25 tiles above the gator's bottom) → CURL; timer done else: face player, restart (a player on a ledge above gets no spin); ledge with no mud below → turn; wall → turn; enters mud → LURK (splash) |
| OPEN_JAWS | player in snap box: ahead, snout gap **<= 1.25**, player overlaps the jaw's height band (the top 0.75 tiles of the body) | 0 | gravity | 2x1 | off | off | **0.4 s** | SNAP |
| SNAP | after OPEN_JAWS | **+8.33** until it has moved **1.25 tiles** (start x tracked; the last step is cut to the rest) | gravity | 2x1 | **on** for the whole lunge | off | cap **0.25 s** | RECOVER. `gator_chomp` at SNAP start. |
| RECOVER | after SNAP | 0 (set at RECOVER start) | gravity | 2x1 | off | off | **0.5 s** | CRAWL (hard: CURL if `|dx| >= 3`, feet on ground and the player in the wheel's height band) |
| CURL | CRAWL/LURK decision | 0 | gravity / pinned | 1.25x1.25 | off | **on** | **0.5 s** | SPIN. Direction locked to the player's side at CURL **start** (hard: at CURL end). |
| SPIN | after CURL | **8** land / **6** mud | gravity on land; pinned in mud | 1.25x1.25 | wheel = 4 dmg | **on** | max **2.0 s** | wall: bounce (reverse, vy +4, `SMB3_BUMP_SOUND`), bounces left -1; wall with 0 bounces left, or timer: land → DIZZY, mud → LURK. Off a ledge: falls, keeps vx (into mud: splash, torpedo). Bank <= 1 tile from mud: hop vy +8, continue at land speed. Lily pad: bounced (BouncerRule), keeps vx. Full charged shot → DIZZY. |
| DIZZY | spin ends on land; full charged shot on the shield | 0 | gravity | 2x1 | off | off | **1.0 s** (hard **0.6 s**) | CRAWL, facing the player |
| LURK | in mud and awake | **2.0** toward the player's x | pinned | 2x1 | off | off | - | leap box → SUBMERGE (if cooldown done); player in the same mud → DIVE (if cooldown done); bank <= 1 tile → CLIMB_OUT |
| DIVE | LURK, player in the same mud | 0 | sinks until its top is 0.5 tiles under the surface | 2x1 | off | off | **0.4 s** | SWIM. Eyes sink, a bubble trail starts (`BLOOPITY_SOUND`). |
| SWIM | after DIVE | **3.0** toward the player (both axes; the depth follows the player's center, kept at least 0.5 tiles under the surface and above the mud floor) | kinematic | 2x1 | off | off | max **3.0 s** | bite box (player center within 1.5 tiles of the snout) → BITE; timer or player leaves the mud → rise to LURK. Drawn as a silhouette like any body in the mud; its bubble trail on the surface marks where it is. |
| BITE | from SWIM | lunge **8** toward the player's center at BITE start for **0.2 s** (~1.6 tiles) | kinematic | 2x1 | **on** | off | **0.2 s** + **0.4 s** recover | rise to LURK, cooldown **1.5 s** (the same cooldown gates DIVE and SUBMERGE). `gator_chomp_mud` when the jaws close (0.2 s, with the bite burst). |
| SUBMERGE | leap box: player not in mud, body gap `<= 3`, player feet **0..3.5** tiles above `mudSurfaceY`; no leap when a solid bank (not a `SinkingLog`, not a `MudSurface`) lies between them and the player's near side is more than 1 tile past the bank edge (the gator lurks to the bank and climbs out) | 0 | sinks to top = surface - 0.25 | 2x1 | off | off | **0.5 s** | LEAP. Target x = player x at SUBMERGE start (hard: at LEAP start). |
| LEAP | after SUBMERGE | moves to target x over the rise (max **4.5** tiles/s) | `vy = sqrt(2*22.5*h)`, h = player feet height above surface + **1.375**, clamped **1.5..4.875** (vy 8.2..14.8); then gravity | 2x1 | **on** | off | until back in mud | LURK, leap cooldown **1.0 s**, splash on entry. `gator_leap_mud` at LEAP start, `gator_chomp` when the jaws close. |
| CLIMB_OUT | LURK at a bank, bank top <= 1 tile above surface | 1.5 toward the bank | +8 once (`CanonHopper.JUMP_Y`, ~1.4 tiles) | 2x1 | off | off | until feet on ground | CRAWL |

Notes for the sim:
- Facing: `FacingUtils.setFacingOf(this)` at each decision point (end of STARTLE, CRAWL timer, RECOVER, DIZZY), not
  every frame, so a player can get behind it during a crawl. The sprite flips; nothing rotates.
- Snap box and leap box are measured from body bounds to the nearest live player (`targetPlayer`).
- CRAWL ledge rule (RatRobot foot consumers): a foot that sees no `BLOCK` and no mud under it turns the gator; a
  foot over mud lets it walk off. SPIN has no ledge rule.
- `|dx| >= 3` before CURL means a spin never starts point-blank: the player always has >= 3 tiles to react.

### Wake triggers (SLEEP, LURK_SLEEP)

1. Any player body overlaps the **wake circle, radius 4 tiles** from the body center. New: half of
   `MockingByte.AWAKEN_RADIUS` / `MoonEyeStone.AWAKEN_RADIUS` = 8, so the player gets close enough to see the snore
   joke before it wakes. Spawn prop `wake_radius` overrides it.
2. Any damage (it takes the hit, then STARTLE).
3. **Noise:** `isMegamanShootingAtMe()` while that player is within 8 tiles (the MockingByte radius). Shooting at a
   sleeper from far away wakes it: the shot still lands first, so a sharp player gets one free hit.

Not a trigger: walking past behind cover, landing nearby, other enemies. A room transition culls and respawns it
asleep (default culling).

### STARTLE (the comic beat, fair)

0.6 s, new: longer than `MockingByte.AWAKEN_DUR` 0.4 so the gag reads, and it gives the player a free 0.6 s. It does
not move sideways and its jaw is off (only body contact). Shows the `alert` overhead frame, a 0.8-tile hop on land
(`gator_hop`), a head-shake, then it turns to the player.

Owner decision (2026-12-17, option C): in mud the gator both swims under the surface and bites a player in the mud
from below, and leaps at a player above the mud (on a log, pad or bank). The swim replaces the earlier in-mud torpedo
start from LURK; a spin that rolls into the mud from land still becomes a torpedo. Swim art: start from the `leap`
frames (owner: "promising for a swim animation"), body level, and redraw the on-land `leap` pose. Open: whether
anything (the lens eye) should show through the black silhouette while it swims.

Owner decisions on the r6 art (2026-12-17, owner accepted the recommendations):
1. The red lens eye glows through the mud silhouette in DIVE, SWIM and BITE: a second sprite drawn above the mud fill.
2. `submerge` is redrawn as a full body, with the stack going down (it was cut flat at the bottom in the mud).
3. The stack stays down in LEAP.
4. `bite_burst` plays at the mud BITE and also when the jaws close in LEAP; not in the land SNAP.
5. The burst keeps its reach of about 1.4 tiles; it fades out after the jaw damage window.
6. `submerge` bubbles: option A+B (`art/gator_r6/bubbles/`): `submerge_no_bubbles` plus a `body_to_surface_bubbles`
   sprite anchored to the mud surface, priority 23, played once from SUBMERGE start, removed at LEAP (owner,
   2026-12-17). Bubbles in the mud draw in colour, not black, so Mega Man's breath bubbles match.
Art: `art/gator_r6/` and `art/gator_r6/effects/` (anchors, rows per `Mud.waveFrame`, priorities in its design_notes.md).

## 4. Mud, logs, lily pads, ledges

**What the gator needs from the mud spec** (Mud is not written yet; these are the gator's assumptions):
- The mud has a `WATER` fixture (or a new `MUD` fixture with the same listener rule), so the gator's
  `WATER_LISTENER` gives an "in mud" sense, as `SpikeBot` reads `BodySense.IN_WATER`.
- The gator can read the mud's surface Y (the top of the mud bounds) and the mud's left/right edges. Pinned states
  use it.
- The gator **ignores the mud's extra friction and the player's swim physics**: in mud it is kinematic (LURK,
  pinned SPIN) and sets its own velocity. Mud slows it by a fixed scalar of 0.75 (spin 8 → 6, crawl 2.5 → lurk 2.0;
  new: a native animal pays less than `SpikeBot`'s 0.5 in water).
- The gator draws under the mud's surface overlay, so its submerged part gets the same silhouette treatment as the
  player's. With the body top 0.375 tiles above the surface, the eyes and back plates show: it reads like a log.
- Splash on entry/exit: `Splash.splashOnWaterSurface` with the mud's splash type, `SPLASH_SOUND`.
- An enemy that dies submerged drops no item (same rule as `AbstractEnemy.kt:159-161` for sand).

**Logs** (sinking logs, built like `FeetRiseSinkBlock`):
- `FeetRiseSinkBlock.shouldListenToFeet` today accepts only players and `PushableBlock` (`FeetRiseSinkBlock.kt:96-101`).
  The log entity must also accept `Gator` feet, so **a gator on a log sinks it**.
- A gator sleeping on a log holds the log sunk; at the log's min depth the gator is in mud and turns into
  LURK_SLEEP (a "log" that snores). When it wakes and leaves, the log rises back: the room changes when it wakes.
- CRAWL on a log: logs are blocks, so the ledge rule turns it at the log's ends unless mud is below (it always is:
  it slides off into the mud and lurks). Level designers: a crawling gator on a log ends in the mud within ~1 s.
- SPIN across logs: rolls over them (too fast to sink them more than a bob). Torpedo SPIN meeting a log's side in mud:
  the log is a wall → bounce.
- From LURK, a log whose top is <= 1 tile above the surface is a bank → CLIMB_OUT onto it.

**Lily pads** (`SpringBouncer`-like, `BOUNCER` fixture; `BouncerRule` affects `BODY/FEET/HEAD/SIDE`,
`MegaContactRules.kt:50`): only SPIN keeps the bounce (it flies over in an arc and keeps vx; designers can use a pad as
a ramp). In every other state the gator sets its velocity each frame, so a pad has no lasting effect. A lurker passes
under pads (its body is below the surface; the pad is above it).

**Ledges on land:** CRAWL turns at a drop without mud below; SPIN rolls off any ledge (into a pit = death by the
`DEATH` fixture). Rule for the map: do not end a spin lane at a pit unless the designer wants a self-kill gag.

## 5. Hard mode

Same moves, shorter windows (pattern: `Met` hard durations ~0.7x, `RatRobot.HARD_SPEED` 6 vs 4):

| Item | Normal | Hard |
|---|---|---|
| Crawl speed | 2.5 | 3.0 |
| Spin wall bounces | 1 | 2 |
| Spin direction locked | at CURL start | at CURL end |
| DIZZY | 1.0 s | 0.6 s |
| After RECOVER, player `|dx| >= 3` | CRAWL | CURL at once |
| LEAP target x | at SUBMERGE start | at LEAP start |

## 6. Telegraphs (what the player sees before each hit)

| Attack | Telegraph | Time to react |
|---|---|---|
| Snap | it crawls to a snout gap of 1.25 tiles, then jaws open wide, red mouth lining, eyes flash | 0.4 s, then a 1.25-tile lunge at 8.33 tiles/s (step back 2 tiles = safe) |
| Spin | curls into a wheel, plates close, rev (`REV_SOUND`), dust; only when the player is in the wheel's height band | 0.5 s + it starts >= 3 tiles away; 8 tiles/s > player run 6 (`MegamanValues.RUN_MAX_SPEED`), so the answer is jump, not run. The wheel is 1.25 tiles tall |
| Leap | eyes sink, bubble ring at the surface where it will rise (`BLOOPITY_SOUND`), then `gator_leap_mud` as it leaves the mud | 0.5 s; it aims at where the player stood (apex 1.375 tiles over the player's feet, at most 4.5 tiles/s sideways), so a step aside dodges; on a bank, more than 1 tile from the edge is safe |
| Bite from below | DIVE (eyes sink, 0.4 s), then the bubble trail closing in, jaws open in the silhouette | the 0.4 s dive plus the swim; the bite aims at where the player was, so a jump out of the mud or a dodge escapes it |
| Wake | Zzz stops, `alert` mark, hop | 0.6 s, no sideways move |

Sounds: land chomp `GATOR_CHOMP_SOUND` (SNAP start, the jaws closing in LEAP); mud chomp `GATOR_CHOMP_MUD_SOUND`
(BITE, when the jaws close); startle hop `GATOR_HOP_SOUND`; leap out of the mud `GATOR_LEAP_MUD_SOUND` (LEAP start).
**Snore** (optional new asset `GATOR_SNORE_SOUND`, a 2-tone NES noise per breath, low volume, only while on camera).
Without it, the Zzz and breathing carry the joke. Shots on the wheel: `DINK_SOUND` (from `Bullet`). Wall bounce:
`SMB3_BUMP_SOUND`.

## 7. Spawn props (Tiled `enemies` layer object, class `Gator`)

| Prop | Type | Default | Meaning |
|---|---|---|---|
| `asleep` | bool | true | false = spawns in CRAWL/LURK (for a chase) |
| `facing` | string `left`/`right` | toward the player | sleep facing (the snout side matters for the snap box) |
| `wake_radius` | float tiles | 4 | wake circle |

Placement: bottom-center of the object = body bottom-center (as `RollingBot.kt:133`). In mud, place the object with its
bottom 0.625 tiles below the surface; the gator pins itself on spawn.

## 8. Art list for Fable

Rules (`docs/ways-of-working/art.md`): sprite drawn at 2 game px per art px (single art px allowed); NES master
palette only; each 8x8 cell at most 3 colors + transparent; **max 2 sprite palettes for the whole gator** (suggest
palette A: dark green / mid green / black outline; palette B: white / steel grey / red for teeth, eyes, belly panel,
Zzz and stars). No rotated pixels: the wheel turns by drawn frames, not by rotation. All frames bottom-aligned (feet
on the last row; the body bottom is the frame bottom). Robotic and Mega-Man-like: rivets, segmented back plates, a
hinged jaw with square teeth, round bolt eyes with a lid, a hatch belly panel (the weak spot) in palette B.

Main sprite: **48 x 32 art px per frame**, strips under `Enemies?/Gator/<key>.png` (one column, rows = frames, as
`AnimationDef(rows, 1, ...)`).

| Key | Frames | Timing (s) | Loop | Must show |
|---|---|---|---|---|
| `sleep` | 2 | 0.8, 0.6 | yes | lying flat, eyes shut (lid down), jaw slightly ajar; frame 2: back plates rise 1 px (breath in), a small snot bubble/vent puff at the nostril |
| `startle` | 3 | 0.1, 0.3, 0.2 | no | eyes pop wide, body jolts up (legs straight); then head-shake; then settles facing forward |
| `crawl` | 4 | 0.1 each | yes | low belly crawl, diagonal legs alternate, tail sways 1-2 px |
| `open_jaws` | 2 | 0.1, 0.3 | no | jaw opening; then wide open, red mouth lining, teeth bright, eyes flash (the telegraph) |
| `snap` | 2 | 0.075 each | no | jaw slammed shut with a lunge lean; small bite spark at the teeth |
| `recover` | 2 | 0.25 each | no | head shake / jaw reset |
| `curl` | 4 | 0.125 each | no | tail tucks under, plates close over, ends as a round armored wheel (about 24 x 24 inside the frame, bottom-aligned) with a rev spark |
| `spin` | 4 | 0.05 each | yes | the wheel at 4 turn steps (plates at 0/22.5/45/67.5 deg drawn as pixel art), dust at the bottom |
| `dizzy` | 2 | 0.15 each | yes | flipped belly-up, legs up, belly hatch shows (weak spot, palette B), eyes spiral |
| `lurk` | 2 | 0.2 each | yes | swimming pose, legs tucked, tail sweep; eyes and back plates on the top 12 px (the part above the mud) |
| `lurk_sleep` | 2 | 0.8, 0.6 | yes | as `lurk` but eyes shut, breathing; must read like a log from the top 12 px |
| `submerge` | 2 | 0.25 each | no | eyes sinking, bubbles at the top edge |
| `leap` | 2 | 0.1, then hold | no | head tilted up out of the frame top area, jaws wide open (rising); jaws shut (apex/fall) |
| `climb_out` | 1 | - | - | front legs up on a ledge, body angled |
| `frozen` | 1 | - | - | the `crawl` pose in the ice palette (as other freezables) |

No hurt frames: the engine damage blink (`DEFAULT_DMG_BLINK_DUR` 0.05) is the hurt. Death is the standard
`Disintegration`.

Overhead sprite: **16 x 16 art px per frame**, palette B.

| Key | Frames | Timing (s) | Loop | Must show |
|---|---|---|---|---|
| `zzz` | 3 | 0.3 each | yes | a small z rising to a bigger Z, drifting 2 px up per frame |
| `alert` | 1 | - | - | a bold "!" |
| `stars` | 2 | 0.15 each | yes | 2-3 stars circling |

## 9. Encounter sketches

Legend: `@` player start, `G` gator (z = asleep), `=` ground, `~` mud surface, `L` log, `o` lily pad, `|` wall.

**A. Land lesson (first meeting).** Flat floor, wall at the end. The player walks in and sees the snore before the
4-tile circle wakes it. Startle, crawl, snap if close; back off and it curls, spins at you, bounces off the wall once,
comes back, hits the wall again (or the timer) and lies dizzy: 3 belly shots.

```text
                                        |
 @                      Gz              |
=========================================
 <-- >= 10 tiles of run-up -->  <6 tiles>
```

**B. The snoring log.** A row of sinking logs over mud; the 3rd "log" is a gator (Zzz shows). Hopping onto log 2 wakes
it; it lurks, then leaps at the player standing on a log (0.5 s bubble ring). Logs keep the player above the mud, so
the leap is the threat and the window (shoot it in the air).

```text
 @                                            
====   L     L    Gz      L      L     ======
====~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~====
====~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~====
```

**C. Bank to bank (spin crosses mud).** Low banks (<= 1 tile above the mud) on both sides of a mud pool, a lily pad
in the middle as an escape. The gator on the far bank curls and spins: it rolls off its bank, torpedoes across the
mud at 6, hops up the near bank at 8. The player jumps it (or takes the pad up and over). If the spin ends in the
mud, it lurks instead of getting dizzy: the lesson is to fight it on land.

```text
                    o
 @                                      Gz
==========~~~~~~~~~~~~~~~~~~~~~~~~~=========
==========~~~~~~~~~~~~~~~~~~~~~~~~~=========
```

Placement rules: give a sleeper >= 6 tiles of clear floor on the player's side (snap + spin room); no spin lane that
ends at a pit; at most 2 gators awake on one screen; do not put a leap box under a vine climb (no dodge on a ladder).

## 10. Numbers and their sources

| Value | Number | Source / reason |
|---|---|---|
| HP / damage taken | 30, MEDIUM table | `Constants.kt:18`, `StandardDamageNegotiator.MEDIUM_DMG_NEGS` |
| Dizzy belly buster damage | 10 | new: halves the shots (6 → 3) as the spin's reward |
| Contact / attack damage | 3 / 4 | `PlayerDamageNegotiator.fallbackDamage` MEDIUM 3; `MetaWheelF.TAG` 4 |
| Wake radius | 4 tiles | new: half `MockingByte.AWAKEN_RADIUS` 8 so the snore is seen |
| Noise range | 8 tiles | `MockingByte.AWAKEN_RADIUS` |
| Startle | 0.6 s, hop +6 | new (comic beat > `MockingByte.AWAKEN_DUR` 0.4); hop < `CanonHopper.JUMP_Y` 8 |
| Crawl | 2.5 (hard 3.0) | `SuctionRoller.VEL_X` 2.5; hard x1.2 (RatRobot hard x1.5, toned down for a big enemy) |
| Crawl decision timer | 1.5 s | new: between `RollingBot.ROLL_DURATION` 1 and `Met.MAX_JUMP_DURATION` 2 |
| Snap trigger / telegraph / lunge / recover | 1.25 tiles / 0.4 s / 1.25 tiles at 8.33 (cap 0.25 s) / 0.5 s | `MockingByte.AWAKEN_DUR` 0.4; lunge new; `RollingBot.OPEN_DELAY` 0.5 |
| Curl | 0.5 s | `MockingByte.DIVE_DELAY` 0.5 |
| Spin speed | 8 land, 6 mud | `GreenKoopaShell.SPEED` 8, `Met.RUN_SPEED` 8; mud x0.75 new |
| Spin max | 2.0 s | new: 16 tiles max, one screen width |
| Wall bounce hop | +4 | new: small bump so the bounce reads |
| Dizzy | 1.0 s (hard 0.6) | `Met.SHIELDING_DURATION` 1.15 / hard 0.8 ratio |
| Gravity air / ground | -22.5 / -1.5 | `CanonHopper.kt:59-60`, `RollingBot.kt:73-74` |
| Lurk | 2.0 | crawl x0.75 (rounded) |
| Submerge | 0.5 s | `MockingByte.DIVE_DELAY` 0.5 |
| Leap height / speed x | 1.5..4.875 tiles (vy 8.2..14.8) / <= 4.5 | `leap_fix.py` (option C); with gravity -22.5 |
| Leap cooldown | 1.0 s | new: one leap per second at most |
| Climb-out hop | +8 | `CanonHopper.JUMP_Y` 8 |
| Body land / wheel | 2x1 / 1.25x1.25 | Met height 1 (`Met.kt:954`); `RollingBot.kt:268` |
| Sprite / frame | 3x2 tiles / 48x32 px | 2 game px per art px, as `RollingBot` (48 px on 3 tiles) |
| Freeze | 2 s | `ConstVals.STANDARD_FROZEN_DUR` |

## 11. Open points for the owner

- Snore sound: a new NES-style asset, or silent with the Zzz only.
- The axe one-shots it (standard MEDIUM table) even through the spin. In Timber Woman's own stage the axe is only
  there on a revisit, so first-time play never sees it.
- Frozen gator in mud as a temporary platform (stand on its back for 2 s) would be a nice Frigid Shot trick; left out
  of v1 because it needs a block fixture on an enemy.

## Play-test decisions, 2026-12-17 (owner accepted the recommendations)

- Sounds (`sound/gator/`): land chomp `gator_chomp_B` (SNAP and the jaws closing in LEAP), mud chomp `gator_chomp_mud_B`
  (BITE, when the jaws close, next to the bite burst), startle hop `gator_hop_A`, leap out of the mud `gator_leap_mud_A`
  (try it with the mud splash; drop it if the two blur). No existing `CHOMP_SOUND` or `SMB3_JUMP_SOUND` for the gator.
- Reach (analysis in `temp/mega-refactor-078p-timber-mocking-section/snap_sim.py`, `leap_sim.py`):
  - SNAP: the crawl approaches until the snout gap is <= 1.25 tiles and the player overlaps the jaw's height band;
    lunge 1.25 tiles at 8.33 tiles/s, ended by distance, jaw on for the whole lunge, 0.25 s cap. Step back 2 tiles = safe.
  - SPIN on land (CRAWL -> CURL and hard RECOVER -> CURL): only when the player is in the wheel's height band; a player
    on a ledge above gets no spin, the gator keeps crawling.
  - LEAP: apex h = player feet height above the surface + 1.375, clamped 1.5..4.875; leap box feet 0..3.5; horizontal
    speed <= 4.5. A player on a bank farther than 1 tile from the edge: no leap; the gator lurks to the bank and climbs out.
  - Torpedo, BITE, body contact: unchanged.
- SPIN turn-around (owner play test, 2026-12-17: a wheel the player jumped over rolled off screen): on land, when the
  player is 1.5 tiles behind the wheel, it brakes at 24 tiles/s², reverses and spins back at full speed; 1 turn (hard 2);
  each turn restarts the 2 s spin timer and plays `REV_SOUND`. The torpedo in mud does not turn.
- SPIN stays on screen (owner play test, 2026-12-17: after its turn the wheel still rolled off screen and was culled): on
  land, when the wheel's leading edge comes within 1.5 tiles of the camera edge and it is not turning, it brakes to a stop
  at 24 tiles/s² and goes DIZZY. Nothing else steers it.
- Back on screen (owner, 2026-12-17: "if the gator is partially or completely off screen, then it should try to get back
  on screen in a reasonable non-overpowered or over-tuned manner"): a CRAWL that is partly or wholly off screen faces the
  screen and crawls in at its normal speed; no CURL until it is on screen; SNAP still allowed; a wall or drop in the way
  holds it in place. Together with the SPIN stop above, a wheel that ends at the edge goes DIZZY, then crawls back. The
  mud states already move toward the player. No speed boost and no teleport.
- Transitions (owner, 2026-12-17; art `art/gator_r6/transitions/`, wiring table in its design_notes.md): all 14 strips
  are wired and play over existing state time. Hard-mode DIZZY stays 0.6 s; the belly bonus keeps the whole DIZZY;
  he keeps walking through `turn`; a spin that ends at a wall, by the timer or by a charged shot stops dead (no slide).
- Spin shield (owner, 2026-12-17: "shielded and not damageable when spinning"): CURL and SPIN take no damage from
  anything, the axe included (this replaces the axe exception above). A full charged shot still ends the spin, and the
  gator takes no damage for 0.1 s after, so that shot and its explosion do not hurt the dizzy gator.
- Death (owner, 2026-12-17, option A): one explosion with no damage, as `Junkroid`, and 4 junk pieces thrown with
  `FallingPieceDef.DEBRIS` (`art/gator_r6/debris/`: back plate, snout, stack, lens; regions `Gator/debris1..4` in
  `Enemies1`).
- Shots on the wheel (owner, 2026-12-17): a shot that hits CURL or SPIN dinks and deflects off the SHIELD; the BODY
  fixture ignores projectiles while shielded (`NO_PROJECTILE_COLLISION` with an exception when not shielded), so a buster
  shot is no longer destroyed on the body.
- Overdrive rush (owner, 2026-12-17: the snap was still easy to dodge): in CRAWL on the ground, a player ahead in the
  jaw band 1.25..5 tiles from the snout starts a rush at 6 tiles/s (hard 7; Mega Man runs about 4.4), crawl frames 2.5x
  faster, `REV_SOUND`, for at most 1 s. A rush that reaches snap range opens the jaws for 0.25 s instead of 0.4 s. It
  stops at a wall, a drop, a player behind it, in the air, or after 1 s; then a 1.5 s cooldown. Art: crawl frames for
  now; a run strip is optional.

## Play-test decision: faster attacks and moves (2026-12-17)

Owner: the flat room makes the gator easy to outrun; raise the speed of all attacks and movements slightly.
About +15%: crawl 2.5→2.9 (hard 3→3.45), rush 6→7 (hard 7→8), snap 8.33→9.6 (same 1.25 lunge), spin 8→9.2 land and
6→6.9 mud, lurk 2→2.3, swim 3→3.5, bite 8→9.2 (lunge 0.2→0.175 s, same reach), leap max x 4.5→5.2, climb x 1.5→1.7.
Vertical hops and timers stay. Land spin 9.2 stays above player run 6, so the answer is still jump.

## Play-test decision: Met-style jumps (2026-12-17)

Owner: on land the gator jumps up steps and onto platforms toward the player, as `Met` does with `JumpPlanner`.
- CRAWL (also in a rush and in the off-screen crawl-back) looks 1.25 tiles ahead with `GroundProbe.checkAhead`; at a
  wall it plans a step jump (`STEP_JUMPS`, landing at least 0.5 tiles higher, both feet on the ground). In a normal crawl
  only toward a player ahead; in the crawl-back toward the screen. When no jump fits, the old rule stays: turn at the
  wall (crawl-back: wait).
- Every 0.25 s on the ground, a player at least 1.5 tiles above the gator's bottom and within 6 tiles sideways starts a
  platform plan (`PLATFORM_JUMPS`, landing at least 1 tile higher and nearer the player); the gator faces the player
  for it. Not in the crawl-back.
- JUMP_CROUCH 0.15 s (stands still, plans again at the end; no plan → CRAWL), then JUMP: the planned velocity, vx held
  each frame, `GATOR_HOP_SOUND` at take-off; lands → faces the player → CRAWL (`land` transition). Into mud → LURK.
- Tables (tiles/s, forward x up, gravity 22.5, body 2x1; `temp/<branch>/jump_sim.py`): steps (2.5,10) (3.5,11) (3,12.5)
  (4,13) (3.5,14.5) (4.5,15), rises up to 3 tiles; platforms (2.5,13) (3.5,13) (4.5,13) (3,15) (4.5,15) (6,15), rises
  up to about 4 tiles. The apex of the highest jump is 5 tiles.
- Poses from existing art: crouch = `land`, take-off = `climb_start`, air = `climb_out`.
  TODO: a crouch and an air pose of their own, if the borrowed ones do not read.
- Body contact damage as in CRAWL; the jaw stays off. Mud CLIMB_OUT and LEAP do not change. Test room `gator_steps`.
