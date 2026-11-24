# Scope: mega-refactor-183d-gravity-turn-flash

- Status: approved
- Approved: 2026-11-24

## Goal

The gravity turn no longer shows a camera turn at a free angle. When the gravity changes, the game waits a short
time, the screen fades to white, the camera and the backgrounds turn under the white as they do today, and the white
fades out on the turned view. The whirl (`GravitySwitchAura`) draws over the white.

## Item

`183` (NES-faithful rotation), "Proposed scope", part `183d: gravity turn behind a flash` (first named `183a`):

- The camera does not turn on screen. The screen flashes to a full colour, and while the flash covers the screen,
  the camera turns as it does today.
- The flash adds a hold before and after the turn: the screen fades to the colour, holds while the turn runs, and
  fades back. When the flash ends, the camera has its new orientation.
- The rotation logic stays the same; only what the player sees changes. The backgrounds turn with the camera, behind
  the same flash.
- It changes camera and screen code only, and no sprite art. It does not depend on `058` (who starts a turn).

Owner decisions (`ITEM.md`, 2026-11-24): flash colour white; the whirl and the white are `FOREGROUND` sprites, the
whirl above the white; enemies, shots and non-player bodies stay frozen for the whole sequence; durations 0.25 s
delay, 0.25 s fade in, 0.75 s turn, 0.25 s fade out; the sequence spawns one whirl at the player for every turn, in
place of the 3 spawns per trigger; `MoonMan`'s gravity-change end state lasts the full sequence.

Branch decisions (2026-11-24, after the brief): D1 and D2 are replaced by option A: each trigger keeps its own
whirl spawn and chooses its skin; the whirl spawns at each live player with a delay, so that it shows from full
white. This reverses "the sequence spawns one whirl at the player for every turn" (the owner did not want the whirl
skin, an animation detail, on `WorldGravity`, which is physics state).

## Current state

Scan of `master` at `8894c8709`.

- Trigger path: a gravity source calls `WorldGravity.set(direction)` (`players/WorldGravity.kt:12`), which sets each
  player's `direction`. The setter calls `turnBodyAndCamera` (`players/PlayerGravity.kt:57`): it sets the body
  direction, starts the smooth follow, submits `START_GAME_CAM_ROTATION`, locks movement (`CAMERA_ROTATION`), turns
  gravity off and zeroes the velocity. Callers: `Megaman.kt:111`, `Protoman.kt:126`.
- Gravity sources: `BodyGravityChangeRule` (the `GravityChange` zones), `GravitySwitcharoo.kt:205`, the room
  property `megaman_direction` (`LevelRoomHandler.kt:141-151`), `MoonMan.kt:527`.
- Turn: `MegaLevelScreen.kt:837-846` handles the event: `game.cameraRotation.start(direction, GAME_CAM_ROTATE_TIME)`
  and `background.startRotation(direction, GAME_CAM_ROTATE_TIME)` for each background (each `Background` has its own
  `CameraRotation`, `Background.kt:70,118`). `GAME_CAM_ROTATE_TIME = 0.75f` (`Constants.kt:34`).
- End: the game's `CameraRotation` callback (`MegamanMaverickGame.kt:203-206`) stops the smooth follow and submits
  `END_GAME_CAM_ROTATION`; `MegaPlayer.kt:196-199` unlocks movement and turns gravity on.
- Freeze: about 35 sites read `ICameraView.rotating` (`CameraView.kt:15`, which reads `CameraRotation.rotating`):
  `IBody.defaultDoUpdate` (`IBodyExtensions.kt:25`, every non-player body), `AbstractProjectile.kt:19`, enemies,
  `MegamanAnimationKeySupplier.kt:37`, `MegamanTrailSpriteV2.kt:90,107`, `PlayerRules.kt:22`, `GravitySwitcharoo`.
- Whirl: `GravitySwitchAura` (`entities/decorations/`), a `PLAYGROUND` sprite (default `GameSprite()` priority) that
  doubles its size every 0.1 s and dies after 1 s. Spawned at the switch (`GravitySwitcharoo.kt:209`, with its skin:
  all 21 switches in `WilyStage3_v4.tmx` use `lab`), at slot 0 (`LevelRoomHandler.kt:148`) and at `MoonMan`
  (`MoonMan.kt:535`). `GravityChange` zones spawn none.
- Draw: `MegaLevelScreen.draw` draws the backgrounds (own cameras), then `BACKGROUND`, the tiles, `PLAYGROUND` and
  `FOREGROUND` drawables with the game camera, then the HUD with the UI camera. The highest `FOREGROUND` priority
  found is 20 (`ExplosionOrb.SPRITE_PRIORITY_VALUE`). The white region is `TextureAsset.COLORS` `white`.
- `MoonMan`: the `gravity_change_end` timer is `GRAVITY_CHANGE_END_DUR = GAME_CAM_ROTATE_TIME` (`MoonMan.kt:112,618`);
  `activateGravityChange()` runs when the `END` state starts (`:405`), and the next swap waits at least
  `GRAVITY_CHANGE_DELAY_DUR_HARD = 1f` after the `END` state.
- Reset: `MegaLevelScreen.kt:1096` snaps the rotation to `UP`.
- Tests: `engine/src/test/.../camera/CameraRotationTest.kt` (turn, shortest way, end callback, no turn, snap).

## In scope

1. `CameraRotation` (engine) gets a hold before and a hold after the turn: `start(direction, time, holdBefore,
   holdAfter)`. `rotating` is `true` for the whole window, so all freeze readers and the `END_GAME_CAM_ROTATION`
   callback keep their code and cover the whole sequence. The angle moves only in the turn part. It exposes the
   part and the time in it, for the flash.
2. A new `GravityTurnFlash` (core, `screens/levels/`), owned by `MegaLevelScreen`: from the game rotation's part and
   time it gives the white alpha (0 in the delay, up in the fade in, 1 in the turn, down in the fade out; stepped
   like `Fade`). In `draw`, while the alpha is above 0, it adds one white `FOREGROUND` sprite, centred on the
   camera and as large as the view diagonal, so that it also covers the view during the turn.
3. `MegaLevelScreen` starts the game rotation and each background rotation with the same holds.
4. Constants: the 4 durations and their total in `ConstVals`.
5. `GravitySwitchAura`: `FOREGROUND` sprite, priority one above the white; a spawn prop `ConstKeys.DELAY`: hidden
   and not growing until the delay ends.
6. The whirl spawns move to the player: `GravitySwitcharoo` (with its skin), `LevelRoomHandler` and `MoonMan` spawn
   one whirl at the body centre of each live player, with the delay of the hold before the turn.
6b. `GravityChange` zones spawn the same whirl (default skin) when they turn a player (new spawn site, reached from
   `BodyGravityChangeRule`).
7. `MoonMan`: `GRAVITY_CHANGE_END_DUR` is the total of the sequence.
8. Tests: `CameraRotationTest` for the holds (the window, the angle only in the turn, the callback at the end, a
   new start inside the window); a test of the flash alpha per part.

## Out of scope

- Who starts a turn (`058`), the per-player event (`turnBodyAndCamera`).
- The HUD: it draws after the world with the UI camera, so it stays visible over the white.
- The other `183` sites (entity sprites).

## Affected areas and risks

- `CameraRotation` is shared by the game camera and each `Background`; `sideways` (the view-size blend) must move
  only in the turn part.
- A new turn inside the window (2 players submit the event in one frame; a gravity change while frozen). Rule: in
  the delay or the turn, retarget as today; in the fade out, restart the window from the start (accepted edge case,
  `TODO`).
- The whirl spawns at the event and lives 1 s; by full white (0.5 s) it is 64 tiles wide at half alpha. It can be
  hard to see over the white. The play test tunes it.
- The turn takes 1.5 s in place of 0.75 s: longer frozen time in `MoonMan`, Wily 3 and the `051` gravity rooms.

## Overlap with other branches

Active: `078f`, `178b` (`ITEMS.md`). Neither touches the camera, the backgrounds, the gravity sources or
`MegaLevelScreen` draw code (to check again at the merge).

## Objective check

| Rule | Effect | Note |
|------|--------|------|
| `O1-R3` No new fragile order | no effect | The flash adds its sprite in `draw` before the `FOREGROUND` poll; the priority sets the order. |
| `O1-R5` Code only with a production caller | no effect | Each new API has its caller: the holds (`MegaLevelScreen`), the part and time (`GravityTurnFlash`). |
| `O2-R5` No logic assumes one player | helps | The whirl spawns at each live player, not at slot 0 or at the trigger. |
| `O2-R7` Gameplay does not depend on rendering | no effect | The window is in `CameraRotation`; the flash only reads it. |
| `O5-R1` No per-frame allocation | no effect | One sprite, made once. |
| `O6-R2` Named checks | helps | New `CameraRotationTest` cases and the flash test. |
| `O9` player experience | helps | No free-angle camera turn on screen (issue #4). |

## Open questions

None.

## Found after the brief

- 3 more `WorldGravity.set` callers start a turn and so get the flash, with no whirl (as today):
  `CapsuleTeleporter.kt:210`, `PortalHopper.kt:205`, and the player spawn `MegaPlayer.kt:295`. The plan checks that
  a spawn or a respawn does not start a visible flash (the level reset snaps the rotation, `MegaLevelScreen.kt:1096`).

# Contract

## Automated checks

- [x] `./gradlew engine:test` passes.
- [x] `./gradlew core:test` passes.
- [x] `./gradlew core:smokeTest` passes.
- [x] `./gradlew lwjgl3:jar` builds.
- [x] `./gradlew detektMain core:verifyRandomRule` passes.
- [x] The review before the play test finds that every manual check compiles, launches and runs as written. No
  game launch.

## Manual playthrough

Each check starts away from the trigger, so the sequence starts after the player is in control (owner, 2026-11-24:
a spawn inside a `GravityChange` zone turned the gravity before the player spawned).

| Level | What to check |
|-------|---------------|
| `MOON_MAN` room `room6`, walk into `room7`/`room8` | `GravitySwitcharoo` contact: delay, fade to white, whirl over the white, no visible turn, the white fades on the turned view; enemies stay frozen; the player moves again after the fade. |
| `REFACTOR_TEST_051` room `scroll_switch_mid` | `GravitySwitcharoo` contact in a scroll: same sequence, one whirl at the player; the scroll and shots wait for the whole sequence. |
| `REFACTOR_TEST_051` room `to_gravity`, walk right into `gravity_room` | Room `megaman_direction` change (up to down): same sequence; the room transition and the camera are as before. |
| `REFACTOR_TEST_051` room `scroll_gravity`, into `scroll_gravity_right` | Room `megaman_direction` change (up to left) at a scroll: same sequence; the scroll waits for it. |
| `WILY_STAGE_3` room `room6`, `--heartTanks all --healthTanks all` | Real level: the `room7` switch turns the gravity down; after the next 2 bosses, the entry into `room8` turns it up: same sequence. |
| `MOON_MAN` room `room14` (before the boss room), `--heartTanks all --healthTanks all` | The boss swap: same sequence; `MoonMan` resumes only after the white is gone. |
| `WILY_STAGE_3` room `room4` (before the boss room), `--heartTanks all --healthTanks all` | Inferno Man rematch: each of the 2 switches in the boss room runs the same sequence; the boss and its shots stay frozen until the white is gone. |

## Behaviors to check

- The backgrounds are turned when the white fades; they do not turn before the white.
- The HUD stays visible.
- Death and respawn in a turned room: the view snaps as before.
- Pause during the sequence: the sequence holds and resumes.

## Intended changes

- The gravity turn takes 1.5 s (0.25 delay, 0.25 fade in, 0.75 turn, 0.25 fade out) in place of 0.75 s, and is
  hidden under a white flash.
- Enemies, shots and non-player bodies stay frozen for the 1.5 s.
- The whirl draws in `FOREGROUND` above the white, at each live player, from full white on; the switch and
  `MoonMan` no longer spawn it at their own position. `GravityChange` zones now spawn a whirl too.
- `MoonMan`'s gravity-change end state lasts 1.5 s.
- A camera turn asked for while the respawn routine runs (a spawn whose `direction` differs from the body's) snaps
  at once, with no flash (added at implementation, `PLAN.md` step 5; today it is a 0.75 s turn in the beam-in).
