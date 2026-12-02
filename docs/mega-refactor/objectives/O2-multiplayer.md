# `O2`: Multiplayer

- Status: active

## Problem

- `P1`: The game was built for one player. Two people cannot play together, and logic that assumes one player makes
  each multiplayer step harder.
- `P2`: Split screen needs more than one view of a session, but gameplay code reads one game camera. Spawn and cull
  would act only for one player's view.
- `P3`: Lockstep netplay sends only inputs, and each machine runs its own simulation. Today the same inputs can give
  different results, because the physics step, the frame delta, random values and async pathfinding can differ. The
  two games then separate: for example, an enemy is dead on one machine and alive on the other.
- `P4`: The owner cannot see if current work helps netplay, or if a later phase will force a redo.

## Goal

Two dedicated multiplayer modes, separate from the main game: Spec Ops co-op missions (`108`) and PvP (`109`). These are
the crux of this objective, and they are the only two named multiplayer modes (owner, 2026-11-01). Players play them on
one machine or on the net. The technology under them is local play where two or more players share one screen, split
screen and netplay. From the owner: "Our design should be able to handle all of these."

Co-op in the main campaign is optional, and it comes after these modes (`110`). From the owner: "Redesigning the
campaign with co-op in mind is a huge undertaking, while having dedicated modes for multiplayer makes the scope much
more manageable".

## Phases

Each phase ships alone (owner, 2026-11-01). The phases are technical steps, and the two modes are their content.

1. **Phase 1:** two players on one machine, on one shared screen, with no split screen. Item `047`. This is the first
   target. Each player has their own input device.
2. **Phase 2:** split screen. Both players stay in the same room.
3. **Phase 3:** netplay with lockstep. Players are fixed at session start. Settings that change gameplay go to all
   peers at session start. Pause and pause-menu actions are inputs in the frames, so all peers stop together.

The first PvP target is one large room. Multi-room PvP comes after it (`111`).

The design must scale to 4 or more players. In local play, players can join and leave during play. Saves do not
depend on the player count.

## Done means

- Phase 1: two players finish a Spec Ops mission and play a PvP match on one machine, and a second player can join and
  leave during play.
- Phase 2: the same with two views.
- Phase 3: two machines finish a Spec Ops mission and a PvP match with no desync. A check compares the state of both
  machines for each tick.

Co-op in the main campaign (`110`) is not part of "done".

## Rules

A rule's phase is the first phase that needs it. A phase 3 rule still applies to a phase 1 branch, because it keeps
phase 3 possible, but it is never a reason to build phase 3 work early.

### `O2-R1`: Input through frames

- Rule: gameplay reads input only through the `InputFrame` of a slot.
- Problem: `P1`, `P3`
- Phase: 1
- Check: search gameplay code for `Gdx.input`, `controllerPoller` and direct device reads.
- Applies: `always-on`
- Active: `now`

### `O2-R2`: Seeded random

- Rule: gameplay random values come only from the seeded source.
- Problem: `P3`
- Phase: 3
- Check: detekt `ForbiddenMethodCall` with type resolution (`./gradlew detektMain`) and `core:verifyRandomRule`; CI
  runs both (since `161a`, 2026-11-17).
- Applies: `always-on`
- Active: now (since `011a`, 2026-11-15)

### `O2-R3`: One fixed tick

- Rule: gameplay runs on one fixed tick in all play, not only in a netplay session. The `MEDIUM` tier is the reference
  for feel. Tiers and auto-performance change only the frame rate and cosmetic budgets. An async result, for example a
  path, applies on a set tick.
- Problem: `P3`
- Phase: 3
- Check: search for `Gdx.graphics.deltaTime`, `fixedStep`, `performance.fps` and `settings.performance` in gameplay
  code. `010` must measure the cost split of simulation and render on a weak machine before it decides the tick.
- Applies: `always-on`
- Active: after `010`

### `O2-R4`: Stable order

- Rule: gameplay does not iterate a hash-ordered collection where the order can change the result. Players iterate in
  slot order. A distance tie goes to the lower slot.
- Problem: `P3`
- Phase: 3
- Check: review the iteration of `ObjectSet`, `ObjectMap`, `HashMap` and `HashSet` in gameplay code.
- Applies: `always-on`
- Active: `now`

### `O2-R5`: No single-player logic

- Rule: no logic assumes one player. Identity is the slot, not the entity. A rule that acts on one player names that
  player.
- Problem: `P1`
- Phase: 1
- Check: search for `first()` and index `0` on players, and for `targetPlayer` where the rule must act on each player.
- Applies: `always-on`
- Active: `now`

### `O2-R6`: No single-view logic

- Rule: gameplay does not depend on one camera. Spawn and cull ask about a set of views. All views of a session are in
  the same room, until `111` lifts this limit for PvP.
- Problem: `P2`
- Phase: 2
- Check: count the direct `gameCamera` reads and the camera overlap helpers in entity code.
- Applies: `always-on`
- Active: after `094`

### `O2-R7`: Simulation is apart from presentation

- Rule: gameplay does not depend on rendering or audio. After `010`, camera state that gameplay reads is a function of
  the simulation.
- Problem: `P3`
- Phase: 3
- Check: search gameplay code for reads of render state, sprite animation state and audio state.
- Applies: `always-on`
- Active: `now`

### `O2-R8`: Local data stays local

- Rule: local-only data (bindings) never enters the simulation. A setting that gameplay reads, for example
  `selectButtonAction`, is shared at session start. A pause-menu action is an input.
- Problem: `P3`
- Phase: 3
- Check: list the settings that gameplay reads, and confirm that each can come from session data.
- Applies: `always-on`
- Active: `now`

### `O2-R9`: Events and progress name a slot

- Rule: an event about one player names its slot. Per-player progress, for example lives, does not live on the entity.
- Problem: `P1`
- Phase: 1
- Check: review the `EventType` values whose payload is about a player.
- Applies: `always-on`
- Active: `now`

### `O2-R10`: Freezes are simulation state

- Rule: a freeze or a respawn delay is simulation state on the tick, not a UI timer that turns systems off.
- Problem: `P3`
- Phase: 3
- Check: search for `system.on` writes and for timers in level screen handlers.
- Applies: `linked items`
- Active: after `012`

Guidance, not a rule: avoid hidden state where that is cheap, so that rollback and late join stay possible upgrades.
Hidden state does not block a branch.

## Current state

Audit of `master` at `1fa0be319`, 2026-11-01. Counts are `grep` line counts, so they can include a few comments.

| Rule | State | Evidence | Closing item |
|------|-------|----------|--------------|
| `O2-R1` | `holds` for gameplay | `Gdx.input` is only in `KeyboardInput.kt:35`, `ControllerUtils.kt:10`, `ScreenController.kt:96` and `ControllerSettingsScreen.kt:284`. 0 reads in entities. Entities read `player.input` (`PipePortal.kt:159`). `031f` removed `controllerPoller`, so menus and skip screens read `MegaPlayers.menuInput`. The frame is built once per render, with one `InputFrameBuilder` per slot, and slot 1 has a frame only with `--players 2` (`MegamanMaverickGame.kt:581-582`). | `010`, `047` |
| `O2-R2` | `holds` (since `011a`, 2026-11-15) | All random values come from `MegaServices.random` (`GameRandom`, `engine/.../common/random/`), one `SeededRandom` per session from `--randSeed` or the clock. `UtilMethods.random`, `getRandom*` and `superRandom` are deleted. Since `161a` (2026-11-17), detekt `ForbiddenMethodCall` with type resolution checks `core`, `engine` and `lwjgl3` main sources (0 findings at the merge; since `185c`, 2026-12-02, the main sources of every module, with `lwjgl3` renamed `maverick-desktop`), also calls with no receiver, with an argument or on a subclass; `core:verifyRandomRule` checks the rule against a fixture. It reads only `.kt` files and skips a call that does not resolve. One stream: a cosmetic draw moves the next gameplay draw. A seed alone does not repeat a run before `010`. | `010` |
| `O2-R3` | `broken` | Physics has an accumulator, but the step comes from the tier (`Performance.kt`, `WorldSystem.kt:106-127`), auto-performance changes it during play (`MegamanMaverickGame.kt:559`), and leftover time is dropped (`WorldSystem.kt`, the `maxIterations` branch). Frame delta drives timers (`update(delta)` in 278 entity files). 7 entity lines read `performance.fixedStep`. `Gdx.graphics.deltaTime` is in `GameEntityUtils.kt:171`, `BikerKibbo.kt:143`, `SubmarineJoe.kt:277` and `MegaLevelScreen.kt:286`. Async paths apply when `future.isDone` is true, with a wall-clock timeout (`AsyncPathfindingSystem.kt`). Since `011a`, the weapon sort uses the engine spawn count (`MegaGameEntity.spawnOrder`), not wall-clock time; `AsyncPathfindingSystem` keeps a wall-clock timeout (`TODO` for `010`). | `010` |
| `O2-R4` | `partly` | The core is ordered: `GameSystem.kt:16`, `GameEntity.kt:13`, `EventsManager.kt:16`, `MegaGameEntities.kt:13-15`, `WorldSystem.kt:91-92`. Players iterate by slot (`MegaPlayers.kt:35`). Hash order remains: `getOfTags` and `getOfTypes` give an `ObjectSet` (`MegaGameEntities.kt:44,54`), used at `TimberWoman.kt:408`, `DarknessV2.kt:345` and `DarknessV4.kt:527`. Each listener reads its events through `eventKeyMask`, a hash-ordered `ObjectSet` (`EventsManager.kt:72`, `IEventListener.kt:7`), so 2 event keys in one frame can arrive in a different order on each run. 34 `ObjectSet` or `ObjectMap` declarations over entity-like types are not reviewed one by one. | `095` |
| `O2-R5` | `partly` | Since `047i` (2026-11-17), a gathered side exit pans each player on the transition axis only (`CameraRoomTransition.axisOnly`), so the room carry no longer moves every player to the lead's point; vertical exits still use one shared point (phase 3 of `047`). Since `047k` (2026-11-18), a gate opens only when every live player (also one who beams in after a death) touches it, a horizontal gate pans each player on its axis, and a vertical gate pans to one shared point; in co-op a `GateBlock` holds a waiting player on top of an `UP` gate, but vertical gates are not final, and co-op levels avoid them (`170`). All 591 `targetPlayer` lines (142 files, recount 2026-11-02) go through one function, `MegaPlayers.targetFor`. Since `047b`, it gives the nearest live player, and a target can flip between 2 players at almost equal distance (`112`). `047b` made 8 sites act on any live player through `anyLive` and `forEachLive`. Since `fix/players-any-dead-slot` (2026-11-09), the entity `players.any` sites use `anyLive`, so a dead player does not count while another is live; `MegaLevelScreen` and the `FEET_SAND` rule keep `any` on purpose. Since `fix/koopa-shell-kicker` (2026-11-10), a Koopa shell rolls away from the player who kicked it, not from the target. Since `047a`, `MegaPlayers` has capacity `MAX_PLAYERS`, which is 2 (`MegamanMaverickGame.kt:238`), and input is built per slot. Since `047g`, with 2 players the camera follows the group (`PlayersFocus`, the mean of the players in the world), and the view edge rules (`CameraViewEdges`) act on each player. Since `178a` (2026-11-23), `--bot follow` makes slot 1 a bot (`MegaPlayers.isBot`, `players/bots/FollowBrain.kt`: a delayed copy of slot 0's input), and the group focus leaves a bot out. Since `047h`, a side room exit holds every player until all live players are at it, then starts the transition; top and bottom room exits still trigger on slot 0 alone. Since `047j`, co-op holds a player fully below the view in a tall room and warps it to the partner (`bottom=WARP`), and a held player with no free partner dies. Since `127a`, the warp tests its spot (`WarpSpotTest`: solids, `DEATH`, `TELEPORTER` and hurtful `DAMAGER` fixtures, ground under a side spot), tries the side the partner faces first, waits while the partner does not stand, and lands on the partner's spot after a cap (`ViewEdgeRules.warpCap`) unless a solid blocks it (`143` to `145`). Since `047c`, a co-op death while the partner lives costs one shared life and respawns the player next to the partner after 1 s (`SlotRespawn`); the level reset comes only when no player is alive. Since `109b` (2026-11-20), a PvP death respawns only the dead slot at its own level spawn, with no life cost and no level reset (`SlotRespawnRule.AT_SPAWN` in `SessionRules`), and with slot 0 dead the level screen rules, the room scan, fights and the level end act on the live player. Some level rules still act on slot 0 (the pause input, the HUD, the checkpoint spawn, the beam-in at the level start; `TODO`s at `MegaLevelScreen.kt` and `BeamInView.kt`). The spawn and level-end locks act on all players. Since `fix/quicksand-two-players`, each player on `QuickSand` has a private floor, so each player sinks and rises alone. Known sites have `TODO` comments, for example `AbstractEnemy.kt:99`, `GutsTank.kt:277`. 16 lines use `is Megaman` or `as Megaman`. | `047` |
| `O2-R6` | `broken` (waiting) | One `gameCamera` in `MegaServices.kt:34`. 178 entity files read it directly or through a helper. The helpers carry much of it: `overlapsGameCamera` has 162 entity lines and one body (`IMegaGameEntity.kt:13`), and `getGameCameraCullingLogic` has 2 bodies (`GameEntityUtils.kt:57,60`). 115 lines in 87 entity files read `gameCamera` directly. Since `109a` (2026-11-20), a room with `wrap=true` wraps players and shots at its side edges, and `IBody.overlapsGameCam()` also counts the far side of a body across a wrap edge (`world/wrap/WrapRooms.kt`); the wrap region is the current room, which must be one view wide. | `094` |
| `O2-R7` | `partly` | Gameplay reads the camera: cull, spawn, `CameraScroll` deaths and, since `047g`, the view edge rules (walls, bounce, warp and kill at the view edges). The camera moves in the render path, after `engine.update` (`MegaLevelScreen.kt:908`, `:921`), with a speed from `Gdx.graphics.deltaTime` (`MegaLevelScreen.kt:286`). 17 lines read an animation `isFinished`; most are cosmetic (`SmokePuff.kt:93`), and they are not reviewed one by one. | `010`, `095` |
| `O2-R8` | `partly` | Bindings stay out of the simulation: the device adapters turn them into held masks. `selectButtonAction` is read per slot (`ControllerComponent.kt:114`, `AirDashBehavior.kt:38,43`), so session data can supply it. The pause screen changes gameplay directly, not through inputs: weapon (`LevelPauseScreen.kt:562`) and health tanks (`LevelPauseScreen.kt:578`). | `013`, `095` |
| `O2-R9` | `partly` | Player life-cycle events carry `PlayerEventKeys.SLOT` (`Megaman.kt:377,386`). Lives are one shared count; the calls take a slot, but the value is not per slot (`GameState.kt:39,270`). `TURN_CONTROLLER_OFF` and `TURN_CONTROLLER_ON` have no slot, and act on all players (`LevelRoomHandler.kt:54`). The accepted gap of 2026-11-01 (only slot 0 submits `PLAYER_SPAWN`) closed with `038b` (2026-11-06): `PLAYER_SPAWN` is gone, and the respawn routine sends `LEVEL_RESET`, a level fact with no slot. A spawn event for each slot comes with `047` when a listener needs one. | `047`, `038` |
| `O2-R10` | `broken` (waiting) | 22 lines write a system `on` flag: 8 in `MegaLevelScreen.kt`, 6 in `PlayerStatsHandler.kt`, 2 in `LevelStateHandler.kt`, 2 in `MegamanMaverickGame.kt`, 3 in `WilyFinalBoss.kt`, 1 in `Laser.kt`. `118a` (2026-11-02) added 2 such writes in `fights/FightSteps.kt` (`HoldWorld` and its lease) for the fight that moved; the 2 old ones in `MegaLevelScreen.kt` stay for the other fights until `118g`. A fight's tick runs in the screen until `010`. | `012`, `010` |

## Redo risk

**Short answer:** the merged player and input work (`029`, `031`, `061`, `084`, `016`, `014`, `062`) was the correct direction, and nothing there needs a rewrite. The real rework is in the camera (`051`, `016`), and it comes with phases 2 and 3. Most of the netplay work is new work that was already planned (`010`, `011`), not a redo of merged work.

| Merged work | What must change | Phase | Size |
|-------------|------------------|-------|------|
| `109a` screen wrap | The wrap region is the current room of the one shared camera, and it must be one view wide. One view per player (`094`) or a match over several rooms (`111`) must change the region and the camera "seen" test. | 3 | One region supplier (`LevelState.wrapRegion`) and one seen test (`overlapsGameCam`); the engine wrap takes the region as a lambda. |
| `051` camera parts | The camera moves in the render path with a frame delta (`MegaLevelScreen.kt:286,921`). Gameplay reads the camera, so it must move on the tick, in the simulation. | 3 | One call site for the order and one for the speed, but a contract check of all `051` behavior, because cull and scroll timing can change. |
| `051` camera parts | `CameraController`, `CameraFollow.focus`, `CameraScroll` and `CameraEdgeBlocks` assume one view. Two views need one controller per view. Scroll deaths, edge blocks and crush surfaces need a rule for two views of one room. | 2 | This is the largest redo: 7 files in `screens/levels/camera/` and the part classes in `engine/.../camera/`. |
| `047g` shared view | `PlayersFocus` and `CameraViewEdges` assume one view that shows all players. Split screen needs a focus per view and a rule for when the view edges act. | 2 | 3 files in `screens/levels/camera/` (with `WarpSpotTest` since `127a`), built only with 2 players. |
| `016` `MegaServices.gameCamera` | One view in the services holder must become a set of views. | 2 | 1 field. The helpers cover 162 `overlapsGameCamera` lines and the cull logic. 115 direct lines in 87 entity files need a review. |
| `031` input build | The frame is built once per render (`MegamanMaverickGame.kt:581-582`). It must be built once per tick, or `JUST_PRESSED` can be seen twice or lost. | 3 | 1 call site, plus the tick loop of `010`. `InputFrame` itself needs no change, and it is already the lockstep payload. |
| `031` input build | `MegaPlayers.menuInput` is the one place that chooses the slot for menus. `047a` added the slot builders. | 1 | Planned in `047`. 1 line for `menuInput`. This is the next step, not a redo. |
| `031f` system frame | `Esc` is in a system frame outside the slot frames (`game.systemInput`). A replay or a lockstep run must carry it too, or an `Esc` pause is lost. | 3 | 1 more `Long` per frame, in `055` and `010`. |
| Pause screen (not from a merged item) | Weapon and tank choices must become inputs. | 3 | 2 sites in `LevelPauseScreen.kt`. |

No redo found:

- `014`: contact order is ordered, and it stays stable.
- `062`, `063`, `064`: no effect on these rules.
- `061`, `084`: the player state is per entity, and `selectButtonAction` is per slot.
- `031e`: bindings stay out of the simulation.

Not a redo, but new work that is larger than the table shows:

- `010`: with a constant delta, the 278 entity files with `update(delta)` need no edit (inference). The work is in the 7 `fixedStep` reads, the 4 direct `deltaTime` reads, the event, spawn and input order, and the feel check against `MEDIUM`.
- `011`: 169 random-call lines in 56 entity files change to the new source.

## Items

| Item | Status | Note |
|------|--------|------|
| `010` | idea | [One simulation clock: fixed tick for gameplay, separate present phase](../items/010-fixed-tick/ITEM.md) (main) |
| `011` | done | [One seedable, interceptable random source with named streams](../items/011-game-random/ITEM.md) (main) |
| `161` | done | [A type-aware check for direct random calls](../items/161-random-call-lint/ITEM.md) |
| `164` | idea | [Move the text-scan guards to detekt](../items/164-guards-to-detekt/ITEM.md) |
| `029` | done | [`IPlayer` contract, players service and `CharacterDef`](../items/029-player-contract/ITEM.md) (main) |
| `030` | planned | [Faction and root owner instead of `owner == megaman`](../items/030-faction/ITEM.md) (main) |
| `031` | done | [Input frames per player (`InputFrame`), devices and bindings](../items/031-input-frames/ITEM.md) (main) |
| `047` | active | [Co-op with multiple controllers](../items/047-co-op/ITEM.md) (main) |
| `059` | idea | [Max health read through from the profile](../items/059-max-health-read-through/ITEM.md) (main) |
| `061` | done | [Thin player view; locks and signals as components and functions](../items/061-thin-player/ITEM.md) (main) |
| `051` | done | [X-style camera bounds, auto-scroll and other camera behaviors](../items/051-camera-behaviors/ITEM.md) |
| `012` | planned | [Named, composable freezes with a reason table](../items/012-named-freezes/ITEM.md) |
| `013` | planned | [Level flow state machine; pause as an overlay](../items/013-level-flow-fsm/ITEM.md) |
| `016` | done | [Narrow services instead of `game` everywhere](../items/016-narrow-services/ITEM.md) |
| `019` | done | [One spawn phase per tick with destroy notifications](../items/019-spawn-phase/ITEM.md) |
| `020` | planned | [Cheaper broad phase with stable contact order](../items/020-broad-phase/ITEM.md) |
| `038` | done | [One ordered respawn routine instead of an event chain](../items/038-respawn-routine/ITEM.md) |
| `055` | planned | [Record and replay for contract checks](../items/055-record-and-replay/ITEM.md) |
| `094` | idea | [Split screen (`O2` phase 2)](../items/094-split-screen/ITEM.md) (main) |
| `127` | done | [View edge warp: test the warp spot for solids](../items/127-warp-spot-solids/ITEM.md) (main) |
| `143` | idea | [View edge warp: the cap does not run while no partner is in view](../items/143-warp-cap-out-of-view/ITEM.md) (main) |
| `144` | idea | [View edge warp beside a partner on a ladder](../items/144-warp-ladder-partner/ITEM.md) (main) |
| `145` | idea | [View edge warp: the landing after the cap tests only solids](../items/145-warp-fallback-hazards/ITEM.md) (main) |
| `128` | idea | [Cull near players, not only by the camera view](../items/128-cull-near-players/ITEM.md) (main) |
| `129` | idea | [View edge warp visuals, phase 2](../items/129-warp-visuals/ITEM.md) |
| `095` | idea | [Netplay with lockstep (`O2` phase 3)](../items/095-netplay/ITEM.md) (main) |
| `097` | idea | [Stable order for event keys in `EventsManager`](../items/097-stable-event-key-order/ITEM.md) (main) |
| `102` | idea | [A game mode concept](../items/102-game-modes/ITEM.md) |
| `108` | idea | [Spec Ops co-op missions](../items/108-spec-ops-mode/ITEM.md) (main) |
| `109` | active | [PvP modes](../items/109-pvp-mode/ITEM.md) (main) |
| `110` | idea | [Co-op in the main campaign](../items/110-co-op-campaign/ITEM.md) (main) |
| `111` | idea | [PvP across multiple rooms](../items/111-pvp-multi-room/ITEM.md) (main) |
| `118` | done | [Boss fights as routines, rules and leases](../items/118-boss-fight-routines/ITEM.md) |
| `119` | planned | [`PLAYER_DESTROYED` and `LEVEL_FAILED`](../items/119-player-left-world-event/ITEM.md) (main) |
| `120` | idea | [A player that turns hostile and comes back](../items/120-hostile-player/ITEM.md) |
| `122` | idea | [Human-driven boss](../items/122-human-driven-boss/ITEM.md) |
| `112` | planned | [Targeting as a policy that each entity owns](../items/112-targeting-policies/ITEM.md) |
| `130` | planned | [`LevelCamera` and `SharedView`: the camera stack out of `MegaLevelScreen`](../items/130-level-camera/ITEM.md) |
| `131` | idea | [Room exit: a player past the exit wall outside the shared span](../items/131-exit-outside-span/ITEM.md) (main) |
| `132` | idea | [Spread the players after a room transition](../items/132-spread-after-transition/ITEM.md) (main) |
| `133` | idea | [A cue that shows who waits at a room exit](../items/133-exit-wait-cue/ITEM.md) |
| `135` | idea | [A player held below the view is left behind at a side room exit](../items/135-held-player-left-behind/ITEM.md) (main) |
| `136` | idea | [Co-op: a player can skip a spike floor in a tall room](../items/136-tall-room-spike-skip/ITEM.md) (main) |
| `169` | idea | [`LevelState` by lifetime and owner](../items/169-level-state-lifetimes/ITEM.md) |
| `170` | idea | [`UP` and `DOWN` gates in co-op](../items/170-coop-vertical-gates/ITEM.md) |
| `175` | idea | [`LevelPlayers`: player spawns, deaths and slot respawn out of `MegaLevelScreen`](../items/175-level-players/ITEM.md) |
| `178` | active | [NPCs and AI allies that fight next to the players](../items/178-npc-allies/ITEM.md) |
| `179` | idea | [Named player slots (`PlayerSlot.PLAYER_1`, `PlayerSlot.PLAYER_2`)](../items/179-named-player-slots/ITEM.md) |
| `186` | idea | [A remote bot connector: outside programs drive a player and read the world](../items/186-remote-bot-connector/ITEM.md) |

## Gaps with no item

None. The objectives audit of 2026-11-01 gave each gap an item or a note on an existing item.

## Decisions

- 2026-11-01: netplay targets lockstep. Rollback is a possible later upgrade.
- 2026-11-01: one fixed tick in all play (`O2-R3`), because the sources make a fixed step the base of the simulation,
  not a netplay mode.
- 2026-11-01: netplay players are fixed at session start.
- 2026-11-01: split-screen players stay in the same room.
- 2026-11-01: settings that change gameplay go to all peers at session start, and pause-menu actions are inputs.
- 2026-11-01: the first netplay target is the same build on the same platform.
- 2026-11-01: Spec Ops (`108`) and PvP (`109`) are the crux of this objective. They are separate from the main game,
  and they run on one machine or on the net.
- 2026-11-01: co-op in the main campaign is optional, and it comes after these modes (`110`). This replaces the goal of
  phase 1 that two players finish the main campaign.
- 2026-11-01: the first PvP target is one large room. Multi-room PvP comes after it (`111`).

## Open questions

- Does PvP change the netplay plan? `095` asks if PvP needs rollback.
- Does a lobby replace "players can join and leave during play" in the modes? See `102`.
- Does PvP need `094` from its start? A room larger than one view cannot show all players on one shared screen. See
  `109`.

- Phase 1 rules from `047` and `029`: the camera rule, the off-screen rule, who triggers a room transition, and what
  happens when one player dies. The owner leans to "the camera follows the lead player".
- Cross-platform netplay: is desktop against web a target? Sources warn that determinism across platforms is not
  guaranteed, and web needs its own transport.

## Sources

No libGDX guide to netplay was found on 2026-11-01. The libGDX sources below cover only sockets and fixed steps.

Read in full:

- [Fix Your Timestep!](https://gafferongames.com/post/fix_your_timestep/): constant steps, and rendering at any rate.
- [Deterministic Lockstep](https://gafferongames.com/post/deterministic_lockstep/): only inputs are sent, both sides
  need the same delta time, and results must match to the bit.
- [GGPO](https://www.ggpo.net/): rollback needs full determinism and also save and load of state.
- [libGDX networking wiki](https://libgdx.com/wiki/networking): TCP sockets do not work on GWT.

Search summaries only, not read in full:

- [libGDX Box2D wiki](https://libgdx.com/wiki/extensions/physics/box2d)
- [libGDX cookbook: fixed timestep](https://www.oreilly.com/library/view/libgdx-cross-platform-game/9781783287291/ch10s11.html)
- [gamedev.net: lockstep with libGDX and KryoNet](https://gamedev.net/forums/topic/708508-lockstep-protocol-for-multiplayer-reducing-latency/)
- [Lightyear deterministic replication](https://docs.rs/crate/lightyear_deterministic_replication/latest)
- [Deterministic Lockstep in Networked Games (thesis)](https://hdms.bsz-bw.de/files/7106/Deterministic_Lockstep_in_Networked_Games.pdf)
- [Chaotix Recompiled v0.13.0](https://github.com/YuutaTsubasa/ChaotixRecompiled/releases/tag/v0.13.0)
- [pinch-points `net.rs`](https://docs.rs/pinch-points/latest/src/pinch_points/sim/net.rs.html)

Project notes: `029` `NOTES.md` ("Co-op gaps and ideas", "Readiness for split screen and online play"), `031`
`NOTES.md`, `010` `NOTES.md`, `030` `NOTES.md`.
