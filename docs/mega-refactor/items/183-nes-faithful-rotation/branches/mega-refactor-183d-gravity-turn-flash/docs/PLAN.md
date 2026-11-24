# Plan: mega-refactor-183d-gravity-turn-flash

How to do the work in `SCOPE.md`. Written after the owner's answers of 2026-11-24. When the plan changes, write the
reason in the process log.

Group for one implementation subagent: steps 1 to 2 (engine), steps 3 to 5 (screen and flash), steps 6 to 8
(whirl and triggers). The main session checks each group before the next.

## Steps

### 1. `CameraRotation`: holds before and after the turn

- Changes: `start(direction, time, holdBefore = 0f, holdAfter = 0f)`. Parts `BEFORE`, `TURN`, `AFTER` (a small enum
  on the class), with `part` and `partTime` readable. `rotating` is `true` from `start` to the end of `AFTER`. The
  angle and `sideways` move only in `TURN`; `blendDuration` counts only the turn. `onFinished` fires once, at the
  end of `AFTER`. A `start` in `BEFORE` or `TURN` retargets as today; in `AFTER` it restarts from `BEFORE` (`TODO`
  edge case: a turn asked for during the fade out restarts the flash from clear; see this plan, step 1). A start
  with the direction it already has and while `rotating` does nothing (2 players submit the event in one frame).
  `snap` clears the part. Existing callers with no holds keep today's behavior.
- Check: `CameraRotationTest`: the old cases pass unchanged; new cases: the window length, no angle change in
  `BEFORE` and `AFTER`, `sideways` per part, the callback once at the end of `AFTER`, a retarget in `BEFORE` and in
  `TURN`, a restart in `AFTER`, a same-direction start is ignored, `snap` mid-window. `./gradlew engine:test`.
- Done: yes (2026-11-24)

### 2. `Background.startRotation` takes the holds

- Changes: pass `holdBefore` and `holdAfter` through to its own `CameraRotation`.
- Check: compiles; covered by step 1 tests.
- Done: yes (2026-11-24)

### 3. Constants

- Changes: `ConstVals`: `GRAVITY_TURN_DELAY = 0.25f`, `GRAVITY_TURN_FADE_IN = 0.25f`, `GRAVITY_TURN_FADE_OUT = 0.25f`,
  the hold before (`DELAY + FADE_IN`) and the total (`hold before + GAME_CAM_ROTATE_TIME + FADE_OUT`).
- Check: compiles.
- Done: yes (2026-11-24)

### 4. `GravityTurnFlash` (core, `screens/levels/`)

- Changes: reads the game `CameraRotation` part and part time. Alpha: 0 in the delay, up in the fade in, 1 in the
  turn, down in the fade out; stepped in 10 steps like `Fade`. One `GameSprite` with the `COLORS` `white` region,
  `DrawingPriority(FOREGROUND, FLASH_PRIORITY)`, `FLASH_PRIORITY` above every world `FOREGROUND` value in use (the
  highest found is 20). Sized to the view diagonal, centred on the camera position plus the draw offset. Adds itself
  to the `FOREGROUND` queue only while the alpha is above 0. No per-frame allocation.
- Check: a core test of the alpha per part and at the part edges. `./gradlew core:test`.
- Done: yes (2026-11-24)

### 5. `MegaLevelScreen`

- Changes: the `START_GAME_CAM_ROTATION` handler passes the holds to the game rotation and each background. `draw`
  adds the flash sprite before the `FOREGROUND` poll. Make the flash at screen init. Check that the level reset
  (`snap(UP)`) and the player spawn (`MegaPlayer.kt:295`) do not show a flash at level start or respawn; if they do,
  write it in the process log and fix the start path (no flash at spawn).
- Check: compiles; `core:test`.
- Done: yes (2026-11-24)

### 6. `GravitySwitchAura`: foreground and delay

- Changes: sprite priority `FOREGROUND`, `FLASH_PRIORITY + 1` (a constant next to the flash). Spawn prop
  `ConstKeys.DELAY` (default `0f`): hidden and not growing until the delay ends; reset in `onSpawn`.
- Check: `core:smokeTest`; a small test that the whirl stays hidden for the delay if `testServices()` allows it.
- Done: yes (2026-11-24)

### 7. Whirl spawns at each live player

- Changes: `GravitySwitcharoo` (its skin), `LevelRoomHandler`, `MoonMan`: spawn one whirl at the body centre of each
  live player (`players.forEach`), with `ConstKeys.DELAY` = the hold before. `GravityChange` zones: one new spawn,
  reached from `BodyGravityChangeRule` when it sets the gravity for a player (the zone entity spawns it, so the rule
  holds no draw code).
- Check: compiles; `core:test` (`ContactRuleSelectionTest`).
- Done: yes (2026-11-24)

### 8. `MoonMan` timing

- Changes: `GRAVITY_CHANGE_END_DUR` = the total of the sequence.
- Check: compiles.
- Done: yes (2026-11-24)

### 9. Automated checks and review before the play test

- Changes: none. Run `engine:test`, `core:test`, `core:smokeTest`, `lwjgl3:jar`, `detektMain core:verifyRandomRule`.
  One Sonnet review agent (diff, contract, `docs/CODE_STYLE.md`, no game launch). Check that `REFACTOR_TEST_051`
  `to_gravity` leads into `gravity_room`. Play scripts in `temp/play/`.
- Check: all pass; findings fixed.
- Done: yes (2026-11-24)
