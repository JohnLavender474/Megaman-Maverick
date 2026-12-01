# Process log: mega-refactor-077i-reactor-monkey

## Status

- Ticket: #248
- Goal: a richer Reactor Monkey mini boss: 2 phases with the Mad Beat, intro, full death, throw deck, Two-Ball
  Juggle, enraged ball and face, Hot Potato
- Done: `PLAN.md` steps 1 to 10; play test passed (owner, 2026-11-30); final pass (merge of `master`, style, tests,
  mutation checks, full checks, review); squash merge of PR #34 into `master` (`244970952`, 2026-11-30; the Hot
  Potato return code is kept with its `TODO`)
- State: merged
- Next: none. Open work is in the item `ITEM.md` ("Notes for active branches", 2026-11-30)
- Blocked:

## Entries

Add one dated entry for each work session. Put the newest entry at the bottom.

## 2026-11-26 (branch start, docs and assets)

- Owner order (from the phone): go ahead with the branch and the first-pass implementation, then push a draft PR.
- Branch cut from `mega-refactor-077h-reactor-monkey-art` (stacked; `077h` is not merged). Cloud session: Gradle and
  Maven are blocked by the proxy, so nothing compiles; the CI of the PR is the automated check.
- Docs: `SCOPE.md` (draft, first pass), `PLAN.md`, `NOTES.md`, `TODO.md`, `TEST-DEBT.md`, `ASSETS.md`.
- Assets: new frames folder `assets/sprites/frames/ReactorMonkey/` (22 `ReactorMonkey/*` strips from `077h` round 4,
  `chest_beat*` from round 5; `ReactorMonkeyBall/mad_0..3`). Page `ReactorMonkey.png` 1136 x 2042 and
  `ReactorMonkey.txt` (26 regions) packed by `temp/077i-reactor-monkey/pack.py`; `verify.py`: every region equals its
  frame pixel for pixel, 2 px apart, inside the 2 px border. `ReactorMonkey.tps` made by hand from
  `Backgrounds13.tps` (Basic, no rotation, border and shape padding 2, `ClearTransparentPixels`).
  `TextureAsset.REACTOR_MONKEY` added (all entries load). `assets/assets.txt` is git-ignored and generated, so no edit.
- README `CREDITS`: Reactor Monkey now has an "Original by" Balloon Cart line and an "Updated by Claude Fable 5.2" line.
- Play-check rooms from `ReactorMan_v3.tmx`: `room5` (spawn 199) before `mini_boss_room_1` (via `room6`, no spawn)
  and `alt_path_1_mini_boss_room_1` (via `alt_path_1_room_1`, no spawn); `room12` (spawn 566) before
  `mini_boss_room_2`.

## 2026-11-26 (steps 3 to 6, fight code first pass)

- Code agent, cloud session: nothing compiled (Gradle blocked); the CI of the PR is the check.
- `ReactorMonkey.kt` rewritten around 7 states (`INTRO_DROP`, `INTRO_LAND`, `INTRO_ROAR`, `STAND`, `HOLD`, `THROW`,
  `MAD_BEAT`); new `bosses/reactormonkey/ReactorMonkeyTuning.kt`; `ReactorMonkeyBall` gets `lob`, `skip`, a per-ball
  bounce limit and the enraged regions (spawn prop `ConstKeys.RED`); `PlayerDamageNegotiator` entries (4 and 3, the
  `master` fallback values). Details and numbers in `PLAN.md` steps 3 to 6.
- Plan change: `CHEST_BEAT_PASSES = 3`, not the art default 4 (main-session order; the owner decides at the play test).
- Choices: the intro drop is a draw offset (the body stays pinned); sounds are existing assets (`QUAKE_SOUND` land,
  `MM2_MECHA_DRAGON_SOUND` roar, `POUND_SOUND` beats; no steam sound); the mad face flash is a red tint blink for
  0.5 s over the strip's own red-eye cells; the throw delay interpolates by the health of the current phase.
- Test resources: `spawn-allocation-baseline.txt` line `bosses/ReactorMonkey.kt 1` removed (`throwDelayTimer` is a
  field now); `entity-tags.txt` unchanged (no new entity class).
- Defeat still uses the `master` explosions and alpha fade (step 9 changes it).

## 2026-11-26 (steps 7 to 9, juggle, Hot Potato, death)

- Code agent, cloud session: nothing compiled (Gradle blocked); the CI of the PR is the check.
- Step 7: the ball reference became owned lists (`incomingBalls`, `heldBall`, `liveBalls`); a phase-2 move choice
  (throw, juggle; never twice in a row); `ReactorMonkeyTuning.juggleBalls` (2 normal, 3 hard, phase 2).
- Step 8: Hot Potato in `ReactorMonkeyBall.hitProjectile` (full `ChargedShot` of a player); the owner flips to the
  shooter, which `AbstractEnemy.canBeDamagedBy` needs for the monkey to take the hit; the returned ball damages only
  its thrower. Monkey: `RETURNED_BALL_DAMAGE = 4`, stun `BALL_HIT` 1.2 s, `STUNNED_DAMAGE_SCALAR = 1.5`.
- Step 9: the `077g` death pattern: `dying` × 4, `collapse`, `dead` 1 s, `defeatDur` 3.0 s; no fade, no blink, no
  explosions; every ball explodes at the defeat.
- Choices: no stun during the Mad Beat (the pose goes on); a stun cancels the juggle and explodes the balls in his
  hands; a missed returned ball turns back into his ball at its first bounce; a caught ball is moved to the catch
  point (a late catch in a juggle no longer leaves it inside his body). Numbers in `PLAN.md` steps 7 to 9.
- Test resources: `entity-tags.txt` and `spawn-allocation-baseline.txt` unchanged (no new class, no constructor in
  `onSpawn`/`onDestroy`).

## 2026-11-29

- `master` and the `077h` cleanup (#32, rounds 1 to 4 removed) merged into the branch; no conflicts. #32 merged;
  #34 retargeted to `master`.
- Local automated checks (Corretto 17): `engine:test core:test core:smokeTest lwjgl3:jar detektMain
  core:verifyRandomRule`: pass (8 min 10 s).
- Review before the play test: 1 Sonnet agent (diff, `CODE_STYLE.md`, the 4 manual checks; no Gradle, no launch).
  Findings and fixes:
  - Check 2 (water room) used `--heartTanks all`, which holds E, so the monkey could not drop it: the command now
    gives `A,B,C,D,F,G,H`.
  - 4 `TODO` comments marked deferred moves, not accepted edge cases: removed (the moves are in `docs/TODO.md`).
    A comment-only change, so no new Gradle run.
  - Not fixed, for the owner: Heart Tank E spawns in `onDestroy` also on a player death mid-fight (same on `master`);
    a returned ball passes through the monkey while he is invincible after a hit; phase 1 throws are slower than
    `master` (2.0 to 2.5 s, was 1.25 to 2.5 s).
  - Checks 1, 3, 4 and 5: OK (rooms, spawns, routes, atlas regions, spawn properties).
- Play test round 1 (owner): check 1, the monkey does not render at all. Cause: the engine
  `AnimationsComponent.putAnimator(key, animator)` dropped its key and stored the animator under `DEFAULT_KEY`, so the
  2 steam animators replaced the monkey's own animator. The bug dates from `ceaa4cf5c` (2025-10-06), when the method
  was added; the only caller on `master` (`WilyCapsuleTentacleScissor`) has one animator, so it never showed. Fix: the
  method stores under its key. New engine test `AnimationsComponentTest` (red before the fix, green after).
  `engine:test core:test core:smokeTest`: pass.
- Play test round 1 (owner), part 2: a player who wall-jumps high on the wall dodged every throw (LEAD capped its
  height at 3 tiles, WIDE aimed 1 tile above the floor, Skip rolls on the floor); no tell of the throw type; the roar
  used the MechaDragon screech. Owner answers: every lob aims at the player's height (aim mix changes only x, WIDE
  removed, Skip only when the player is within 3 tiles of the floor) - done in `ReactorMonkey` (monkey's own aim,
  `OrbAim.point` unchanged for the other bosses); Fable tell poses per throw type (drafts in
  `temp/077i-tells/`); a new roar sound by a Fable agent (drafts in `temp/077i-roar/`). Gameplay round: no Gradle;
  the rules are in `docs/TEST-DEBT.md`.
- Roar: owner chose `roar_b` (Fable, synthesized) for both roars: `assets/sounds/reactor_monkey_roar.ogg`,
  `SoundAsset.REACTOR_MONKEY_ROAR_SOUND`, README credit; the MechaDragon screech is no longer used by the monkey.
  Tells round 1 (`temp/077i-tells/`): too weak (Lob like `throw` cell 0, Skip ball on the floor with no hands, Fake
  only a face); owner asked for round 2 (fresh Fable agent, `temp/077i-tells/round-2/`), with a red ball in
  `mad_throw` and a `skip_release` strip.
- Tells round 2 wired in (owner: "wire in and play"): 16 strips in a new atlas `ReactorMonkey2`
  (`TextureAsset.REACTOR_MONKEY_2`, `.tps` copy of `ReactorMonkey.tps`, packed with `Basic`). The red-ball
  `mad_throw` and `mad_throw_damaged` and the fixed `throw_damaged` cell 3 replace their frames.
  `ReactorMonkey.tps` does not repack with `Basic` (12 sprites do not fit, also with no new frames: the atlas was
  written by a script in the cloud), so the 3 changed regions were pasted in place in `ReactorMonkey.png` and a
  script checked that the other 19 regions are unchanged. Code: new state `TELL`; the Fake hold uses `tell_fake`;
  the unused `throw_hold` keys are removed. Open: no steam ear points for the mad tells (the steam hides in them);
  the `ReactorMonkey` atlas must be split before it can be repacked. Gameplay round: no Gradle.
- Play test round 2 (owner): the Fake hold is too long. Fake hold times halved: normal 0.15 to 0.3 s (was 0.3 to
  0.6), phase 2 0.15 to 0.25 s, hard 0.1 to 0.25 s, hard phase 2 0.1 to 0.2 s.
- Death (owner): "a more robust explosion and death; Fable draws the monkey blowing apart". Fable round 1 in
  `temp/077i-death/`; owner chose the physics debris option. New atlas `ReactorMonkey3` (`blow_apart` = the
  burst-only strip, `blast`, 12 debris strips), `TextureAsset.REACTOR_MONKEY_3`. `collapse` and `dead` are no longer
  used by the code (their regions stay in the `ReactorMonkey` atlas until it is split). Debris are sprites of the
  monkey, not entities (`reactormonkey/ReactorMonkeyDebris.kt`). Gameplay round: no Gradle.
- Play test round 3 (owner): the death looks good, but the pieces must fall off screen before they are culled, so
  each piece is an entity. New `decorations/ReactorMonkeyDebris` (pooled, abstract body, gravity, camera cull),
  spawned by the monkey at the blast with the spec index, position, trajectory and flip; `entity-tags.txt` updated.
  The spec table stays in `bosses/reactormonkey/ReactorMonkeyDebrisSpec.kt`. Gameplay round: no Gradle.
- Play test round 3, crash at the blast: `GdxRuntimeException: #iterator() cannot be used nested`. `startBlast`
  walked `ReactorMonkeyDebrisSpec.ALL` with an iterator, and the first debris spawn ran `ReactorMonkeyDebris.init()`,
  which walked the same LibGDX `Array`. Both now use index loops.
- Play test round 4 (owner): knocking the balls back with the charged shot is too strong. The charged-shot trigger
  (`ReactorMonkeyBall.hitProjectile`) is removed; the knock-back code stays for a later special weapon (`TODO` in the
  code and in `docs/TODO.md`).
- Owner QoL (not monkey work, logged as a small out-of-scope change): `specials_*` layers now use the `specials`
  builder (`MULTI_LAYER_KEYS` in `MegaMapLayerBuilders.kt`), and the 10 background `EventTrigger` objects of
  `ReactorMan_v3.tmx` moved from `specials` to a new layer `specials_backgrounds` (same object ids; a script checked
  that all 454 objects stay). Rule in `docs/ways-of-working/levels.md` ("Split a layer by purpose"); root `CLAUDE.md`
  updated.
- Owner (Reactor Man backgrounds): a background change must be hidden by tiles, as at room 2 to 3. Rule "Hide each
  background change" in `docs/ways-of-working/levels.md`. Check script `temp/077i-bkg/coverage.py` (main checkout
  temp): view cells with no tile during the pan of each background change: room 2 to 3: 0; room 7 to 8: 85;
  room 10 to 11: 109; room 13 to 14: 104.
- Reactor Man tiles (owner): Fable rounds 1 to 3 in `temp/077i-pillars/` (round 3: dark line art, so sprites read
  better; contrast up in 21 of 28 sprite-area pairs). Applied: tileset ids 467-545 appended (ids 0-466 and the
  animations unchanged, checked by script), 133 pillar cells in room1 and room3 remapped to the variants, and a new
  tile layer `tiles_cover` under `tiles_back` with 746 cover cells at room 7 to 8, 10 to 11 and 13 to 14. A script
  checked that the map XML outside the tile data is unchanged. `coverage.py`: 0 free cells at the 3 transitions
  (was 85, 109, 104). README tileset credit updated.
- Tube beamer redraw (owner: "a complete redo of the sprites and anims for the beamers and beam"). Art by Claude
  Fable 5.2 in `temp/077i-beamers/` (notes there). New atlas `TubeBeamerV2` (frames
  `assets/sprites/frames/TubeBeamerV2/`, `.tps` copy of `ReactorMonkey3.tps`, packed with `Basic`,
  `TextureAsset.TUBE_BEAMER_V2`); a script checked that each of the 10 regions equals its frame. `TubeBeamerV2`
  draws the beamer in `PLAYGROUND` with `idle`, `charge` (+ `charge_sparks`), `fire` and `cooldown`, and the beam as
  `beam_start`, `beam_mid` per whole tile and `beam_end` at the length (19 mid sprites at most, was 160), then
  `beam_fade`; all turned by the direction. `TubeBeamExplosion` (used only by the beamer) uses the new `impact`
  strip, 2x2 tiles (was 4.5); its damager is unchanged. `ReactorMan_v3.tmx`: tile 116 cleared in `tiles1` at the
  21 beamer cells; a script checked that only these 21 cells change and that the XML outside the tile data is
  unchanged. Decisions taken from the art agent's recommendations; owner judges in play: rose pink energy, the
  `charge_sparks` overlay on, the charge at 0.8 s before the beam on both difficulties (was the second half of the
  delay), `beam_fade` and `cooldown` after the damager is off, tile 116 cleared. Kept: the beam damager (1 tile
  wide), the beam timings, growth, clamps, damage, culling and sounds. The beamers that `ReactorMan` spawns are
  destroyed at the beam end, so they show no fade or cooldown, and they now draw in front of the tiles. Not
  checked: no Gradle run (gameplay round), so the compile and the look in the game are open for the play test.
- Tube beamer round 2 (owner, 2026-11-30: the beamer heads vanish during a room transition, the beam start is flat,
  the beam needs its own sound). Owner accepted the recommendations (2026-11-30, `/go-with-recs`):
  - Cull at `END_ROOM_TRANS` (was `BEGIN_ROOM_TRANS`), with the room read from `ConstKeys.ROOM` as in
    `FireballBar`. Cause: the head was tile 116 before the redraw and is now the entity's sprite, so the cull at the
    start of the pan hid it. The room spawner already spawns at `BEGIN_ROOM_TRANS`.
  - The beam delay does not run while `levelState.roomTransition` is true, so no beamer starts a beam during a pan.
    Side effect: the beamers of a room that the player enters start their delay after the pan.
  - `beam_start` variant B by Claude Fable 5.2 (`temp/077i-beam-start/`): a 1 px throat at the bore height, a white
    bloom ball, then the beam. Region patched in place in `TubeBeamerV2.png` (same size and position); a script
    checked that the region equals the frame. The `beam_fade` start cell (owner: "Sure!", 2026-11-30): new frame
    `beam_fade_start` (cell 0 at the bore height), used by the first beam tile of the fade only. Atlas repacked
    with the `.tps` project (`Basic`); a script checked that the 10 old regions keep their names and pixels and
    that the new region equals its frame.
  - Sound `tube_beam_fire.ogg` = `laser_fire_a` by Claude Fable 5.2 (`temp/077i-beam-sound/`, synthesized, 0.5 s,
    mono 48 kHz), `SoundAsset.TUBE_BEAM_FIRE_SOUND`, played where `BURST_SOUND` was. No charge sound. README credit
    added. Not checked: no Gradle run (gameplay round).
- Reactor Man area look (owner, 2026-11-30: at room 10 to 11 "the background of room 11 has green dots running in an
  animation while room 10 doesn't"). Scan (`temp/077i-bkg-scan/`, read-only): tiles hide all 4 background switches
  (0 to 0.4% of the view open per pixel); the jump is in the look. Wily Stage 1 shows its switch at the room 5 to 6
  pan: bug ticket #396 (owner: "Go for it"). Fable preview (`temp/077i-bkg-bridge/`): the green dots are animated
  girder tiles in `tiles2` of the shaft rooms only, not the parallax background; a parallax overlay did not help.
  Owner chose the "dim + lit" bridge for room 10 to 11 ("I like the look of this one"): 20 new tiles (ids 546 to
  565, 5 dim-dot twins of the lit girders x 4 frames, by Claude Fable 5.2) with 5 animations in the `.tsx`, and 71
  `tiles2` cells of room 10 changed (42 dim at columns 212 to 243, 29 lit at columns 244 to 259). A script checked
  that only these 20 tileset cells and these 71 map cells change and that the XML outside the tile data is
  unchanged; `scan.py` still gives 0.2% open at room 10 to 11. Room 13 to 14 (owner: "Yes, apply it to the 13-14 transition, too"): 22 `tiles2` cells of
  room 14 (columns 346 to 351) use the same dim tiles; no new tiles; script checks as above; `scan.py` 0.4% open.

## 2026-11-30 (Floating Can knock-off gag)

- Owner request: in `mini_boss_room_2`, when the monkey's ball hits a `FloatingCan`, the can is "knocked off screen
  in the foreground": it flies toward the camera and out of the view, spinning and crying. A gag, and it makes the
  fight fairer (the cans and the throws together were hard to dodge).
- Decisions (owner, with the art by Claude Fable 5.2 in `temp/077i-can-gag/`): tears only as drawn in
  `knocked_spin` (no particles); `hit_flash` at the contact point, 0.15 s, above the can; hold `knocked_spin` cell 0
  for 0.1 s, then tumble on an arc away from the ball, up then down; scale 1 to 3 in whole steps (as
  `preview_stepped_scale_4x.gif`), then scale 3 until fully out of the view; draw in the foreground; no damage and
  no collision; the `FloatingCan` is destroyed at once with no explosion, death sound or item drop; the ball keeps
  its behavior.
- Built: `FloatingCanKnockedOff` (`entities/decorations/`, pooled, no body): `knocked_spin` 8 cells at 0.05 s, flip X
  when knocked to the left, `hit_flash` 3 cells at 0.05 s at 0.5 tile from the can center toward the ball (the art
  preview's 8 art px). Motion from `notes.md` converted to tiles (1 art px = 1/16 tile): `x = 4.375t - 0.625t^2`,
  `y = 6.875t - 11.875t^2`, `t` from the end of the hit stop. Draw: `FOREGROUND` 25 (can) and 26 (flash), which the
  level screen draws after the tiles and every `PLAYGROUND` sprite. Cull: out of the camera view for 0.1 s.
- Hook: a `HIT_BY_PROJECTILE` receiver on the can's `BODY` fixture (`ProjectileRule`, ball `PROJECTILE` against can
  `BODY`), which spawns the decoration, plays `SMB3_KICK_SOUND` (as the `Whack` of `AbstractEnemy`) and destroys
  the can. Chosen because it keeps the gag in the can, needs no change to the ball, and the rule already calls it
  for every projectile that touches the can's body.
- The ball today on a can: no effect. `DamageRule` asks the can, and `AbstractEnemy.canBeDamagedBy` refuses an
  owned damager whose owner is not a player; `ProjectileRule` calls `hitBody`, which the ball does not override. The
  ball still passes through, unchanged.
- Scope: `FloatingCanHole` is in `QuickRun`, `Test1`, `WilyStage2_v2` and `ReactorMan_v3` (rooms 4, 5, 10 and
  `mini_boss_room_2`); `ReactorMonkey` is in `mini_boss_room_1`, `alt_path_1_mini_boss_room_1` and
  `mini_boss_room_2`, and only it spawns the ball. So the ball meets cans only in `mini_boss_room_2`.
- Frames `knocked_spin.png` and `hit_flash.png` in `assets/sprites/frames/ReactorMonkey3/FloatingCanKnockedOff/`,
  atlas `ReactorMonkey3` repacked with its `.tps` (`Basic`, 896x1958). A script checked that the 14 old regions keep
  their names and pixels and that the 2 new regions equal their frames (alpha-0 pixels ignored). README credit added
  under Reactor Monkey. `entity-tags.txt`: one line added.
- Not checked: no Gradle run (gameplay round), so the compile, the smoke test and the look in the game are open for
  the play test. The original artist of the `FloatingCan` sprites is not in the README; the credit says "the Floating
  Can sprites of this game".
- README credit of the can gag frames: the original Floating Can sprite is by Capcom (owner, 2026-11-30).

## 2026-11-30 (Reactor Man boss beamers)

- Owner report: "The fight against Reactor Man still renders the 'old' laser beamers; each 'new' laser beamer does
  not render until it is beaming, and it disappears after it finishes beaming."
- Cause: the boss room heads were still tile 116 (gid 116, turned) in `tiles1` at the 14 beamer cells (row 74,
  columns 361 to 374), because the redraw cleared only the 21 stage cells. `ReactorMan` spawned a `TubeBeamerV2`
  from its `beamer_N` map objects (layer `children`, name `Beamer`) only when it fired, and destroyed it at the beam
  end, so the new head showed only during the delay and the beam.
- Fix: the 14 `beamer_N` objects (ids 680 to 693) moved from `children` to `hazards` as `TubeBeamerV2` spawns with
  `can_beam=false` and `spawn_type=spawn_room` (they keep `spawn_room=boss_room`, `direction` and `ignore`). The room
  spawner spawns them at `BEGIN_ROOM_TRANS`, as the stage beamers, so the heads show during the pan into the boss
  room (the boss itself spawns only at the end of the pan), after the defeat, and on a replay of a completed level
  (no boss spawn). `ReactorMan` finds the live beamer by the map object id (`MegaGameEntities.getOfId`, throws when
  none), sets `onEndBeam` (one callback per index, made once) and calls the new `TubeBeamerV2.startBeamDelay(1 s)`;
  the callback sets `canBeam = false` and removes the index from the active beamers. `ReactorMan.onDestroy` destroys
  only the active beamers (as before, a beam stops at once on a level reset); their spawners rearm, and the room
  spawner spawns them again when the player enters the boss room. `TubeBeamerV2` no longer reads the
  `on_end_beam` spawn prop (no caller left); `onEndBeam` is null at each spawn. Tile 116 cleared at the 14 cells.
- Kept: which beamer fires, the queue, the 1 s delay (charge in its last 0.8 s), the 1 s beam, growth, damage and
  sounds. Change in the look only: the heads are always there, and each beam now shows `beam_fade` and the head
  `cooldown` after the beam (the boss beamers were destroyed at the beam end before). Timing detail: the delay
  starts in the frame of the boss update, not at the next engine update after a spawn, so a beam starts up to 1
  frame earlier.
- Checks: `temp/077i-boss-beamers/check_map.py` (main checkout temp folder) compares the map with `HEAD`: only 14
  `tiles1` cells change (gid 116 with flip bits `0xA0000000` to 0); the 14 objects differ only in layer, name and
  the 2 new properties; the rest of the XML is identical. Imports and APIs checked by hand.
- Not checked: no Gradle run (play test round), so the compile, the smoke test and the fight in the game are open
  for the play test.
- Play test, can gag (owner, 2026-11-30): "The gag appears to be working as intended. Looks very good!" Passed.

## 2026-11-30 (boss beamers at the defeat and at a death)

- Owner report (play test): "The beamers disappear when Reactor Man is defeated. They should remain even after he's
  defeated. But we should make sure they're culled at the end of the player's death if the player dies during the
  fight."
- Cause, traced: `AbstractBoss.triggerDefeat` (`AbstractBoss.kt:287`) sets `defeated`; the fight outro of
  `stageBossPlan` (`FightPlans.kt:93`) runs `NotifyListenersOfBossDefeat` (`FightSteps.kt:118`), which calls
  `onBossDefeated` on each entity that is an `IBossListener` and not a boss (`FightSteps.kt:123-124`).
  `TubeBeamerV2` implements `IHazard` (`TubeBeamerV2.kt:72`), and `IHazard` extends `IBossListener`
  (`IHazard.kt:3`), whose default `onBossDefeated` calls `destroy()` (`IBossListener.kt:5-7`). So all 14 boss
  beamers were destroyed at the start of the outro. Later `ReactorMan.onDestroy` also destroyed the active beamers.
- Death path today: `TubeBeamerV2` culled only at `END_ROOM_TRANS` to another room, so a beamer stayed alive through
  a death and respawn; the boss destroyed only its active beamers at `LEVEL_RESET`.
- Fix:
  - `TubeBeamerV2.stopBeaming()`: `canBeam = false`, `onEndBeam = null`, and a beam that is on ends at once into its
    fade and cooldown (shared with the normal beam end through `startFadeAndCooldown()`). A beamer in its delay or
    charge stops charging (the charge shows only while `canBeam`).
  - `TubeBeamerV2.onBossDefeated` overrides the default destroy and calls `stopBeaming()`. The beamers stay idle
    until the level ends.
  - `ReactorMan.onDestroy` calls `stopBeaming()` on the active beamers in place of `destroy()`, so no live beamer
    keeps a callback into a destroyed boss (the callback throws on an index that is not active).
  - `TubeBeamerV2` culls also at `LEVEL_RESET`, for every `TubeBeamerV2`. Reason: all live `TubeBeamerV2` objects
    (`ReactorMan_v3`, `Test1`) use `spawn_type=spawn_room` with the default events. The cull calls `destroy()`, the
    queued destroy runnable releases the room spawner (`Spawner.kt:24-27`, `38`), and `PLAYER_READY` (sent by the
    respawn step `Ready`, after `BeamIn`, `RespawnSteps.kt:158`) spawns the beamers of the respawn room again
    (`SpawnersLayerBuilder.kt:116-157`); the beamers of another room spawn at `BEGIN_ROOM_TRANS` into it. So the
    boss beamers come back fresh when the player re-enters the boss room, and the stage beamers come back fresh in
    the respawn room, as on the first entry.
- Behavior change beyond the request: a stage beamer in the respawn room now restarts its beam cycle at the respawn
  (before, it kept its timing through the death). Any `TubeBeamerV2` alive at any boss defeat now stays idle in
  place of being destroyed (only the Reactor Man boss room has beamers and a boss together).
- Not checked: no Gradle run (play test round), so the compile and the fight in the game are open for the play test.
  Imports and APIs checked by hand (`Timer.setToEnd`, `IBossListener.onBossDefeated`, `EventType.LEVEL_RESET`).
- Second mini-boss fight, can spawn (owner, 2026-11-30: the cans spawn at the top of the left wall, so wall jumps
  touch them; owner chose a pipe flush with the ceiling at the top center, so no block reaches into the ball throws).
  `ReactorMan_v3.tmx`: block `533` (the 1x2 pipe at room column 1) removed; `FloatingCanHole` `561` moved from
  room column 1, row 3 to column 6, row 1 (under the low ceiling); `tiles1`: the old pipe tiles removed, ceiling
  tiles 23 and 24 at columns 1 and 2, the pipe end tile 75 in the ceiling row at column 6; `tiles_back`: the girder
  column at column 1 continues to the ceiling (317, 318). A script checked that only these 8 cells and the 2
  objects change. Render: `temp/077i-can-hole/room_2x.png`.
- Can knock-off sound (owner, 2026-11-30: "We need a new sound effect to play when a floating can gets knocked off
  screen"; round 1 too long, "multiple enemies being knocked off at the same time will result in sound overlap";
  owner chose the short `c`: "I like C too"). `floating_can_knock_off.ogg` = `temp/077i-can-sound/can_knock_off_c_short.ogg`
  by Claude Fable 5.2 (synthesized; 0.35 s, mono 48 kHz, peak -11.7 dB), `SoundAsset.FLOATING_CAN_KNOCK_OFF_SOUND`
  with the default (a new play stops the copy that still plays), in place of `SMB3_KICK_SOUND` in
  `FloatingCan.knockOff`. README credit added. Not checked: no Gradle run (gameplay round).
- Can knock-off sound louder (owner, 2026-11-30: "I can barely hear the sound in gameplay"): the same `c_short` synthesis rendered at peak -1.0 dB, mean -10.9 dB (was -11.7 and -20.9; `enemy_damage.ogg` is 0.0 and -12.2) as `temp/077i-can-sound/can_knock_off_c_short_loud.ogg`.
- New ball art and ball explosion (art by Claude Fable 5.2 in `temp/077i-ball/` of the main checkout, `notes.md`).
  Owner decisions (2026-11-30, recommendations accepted): (1) the explosion is drawn at 6x6 tiles (the art size);
  (2) the ball's own `DAMAGER` circle keeps radius 1.75 tiles and is active for explode cells 0-3 (0.2 s), then off;
  this replaces the `EXPLOSION_FIELD` (3 random `Explosion`s) and `EXPLODING_ALPHA`. The ball plays
  `EXPLOSION_2_SOUND` once and is destroyed after 0.4 s.
  - Frames: `Projectiles1/ReactorMonkeyBall/{0..3,explode}.png`; the mad frames moved to
    `ReactorMonkey2/ReactorMonkeyBall/mad/{0..3,explode}.png` (regions `ReactorMonkeyBall/mad/<n>`). Reason:
    `ReactorMonkey.tps` does not repack with `Basic`, and a frame name that ends in `_<n>` gets a TexturePacker index.
    `Projectiles1` and `ReactorMonkey2` repacked with their `.tps` (`Basic`); the old `mad_0..3` regions removed from
    `ReactorMonkey.txt` and their pixels cleared by script. A script (`temp/077i-ball-pack/verify.py`, worktree)
    checked: every unchanged region of the 3 atlases keeps its name and pixels (transparent pixels equal), and every
    new region equals its frame.
  - Code: 4-cell loops for all stages (`ANIM_DURS` 0.125, 0.1, 0.075, 0.05), explode animations of 8 cells at 0.05 s
    (no loop), sprite 6 tiles while exploding.
  - Defeat (owner: a ball must not vanish at the defeat). Cause: the mini-boss outro step
    `NotifyListenersOfBossDefeat` calls `onBossDefeated` on every `IBossListener`, and the default destroys the
    projectile, so each ball sprite vanished in the defeat frame (only the separate `ExplosionField` stayed); the ball
    in the hand was also still `hidden`. Fix: `ReactorMonkeyBall.onBossDefeated` and `ReactorMonkey.explodeAllBalls`
    call the new `explodeHarmless()`, which plays the explosion with the damager off; `explodeAndDie` sets
    `hidden = false`, so a held ball explodes at the hand. Choice: no damage after the defeat, as other projectiles
    (the default destroy removes them, so they deal no damage; the mini-boss plan has no `BossDefeatLock`).
  - Not checked: no Gradle run (gameplay round).
- 2026-11-30: ball explosion damager follows the art (owner: the player was inside the drawn explosion and took no
  damage).
  - Cause: the damager kept the ball radius (1.75 tiles) and was on for cells 0 to 3 only. The art reaches 1.9 tiles
    in cell 0 and about 3 tiles in cells 4 to 6.
  - Fix: the `DAMAGER` circle radius is set each frame from the current explode cell: 1.9, 2.1, 2.3, 2.65, 2.9,
    2.95, 3 tiles for cells 0 to 6 (95th percentile of the opaque pixels of each 96x96 cell, 16 art px per tile).
    Damage is on for cells 0 to 6; cell 7 (15 spark pixels) does no damage. This replaces the earlier choice of a
    fixed 1.75-tile radius for cells 0 to 3.
  - Not checked: no Gradle run (gameplay round).
- 2026-11-30: monkey damagers follow the drawn body (owner: the tail, one shoulder and other drawn parts did not
  hurt the player).
  - Cause: one `DAMAGER` equal to the 3.5x5-tile body. A script (`temp/077i-monkey-damagers/eval.py`, worktree)
    measured the opaque pixels of each fight and intro frame: the body rectangle covered 39% to 77% of the monkey
    pixels (ball pixels not counted).
  - Fix: the body-rectangle `DAMAGER` is removed. 4 `DAMAGER` fixtures (rectangles) are placed each frame from the
    boxes of one of 6 poses (`HUNCH`, `UPRIGHT`, `LOB`, `FAKE`, `SKIP`, `CROUCH`), chosen by state; only `THROW`
    also reads the cell (cell 2 and after is `CROUCH`). The boxes are in tiles behind the body center and above the
    body bottom, and mirror with `facing`. Unused fixtures are off; all are off when `defeated`. Each active damager
    is a debug shape. After: 75% to 97% of the monkey pixels per frame. Not covered on purpose: the hair, the tail
    tip, the held ball art, the raised fists of the chest beat, the front arm of the crouch.
  - `BODY` and `DAMAGEABLE` keep the body rectangle (not changed).
  - Not checked: no Gradle run (gameplay round).
- 2026-11-30: play test passed (owner): new ball art and explosion, all balls explode at the defeat, the explosion
  damager radius per cell, and the monkey damagers per pose (commits `ab0cc2f8e`, `6a233225e`, `8383f0447`,
  `11bb7282e`).
- 2026-11-30: monkey `DAMAGEABLE` follows the pose boxes (owner: yes, shots at the tail and the outer shoulder must
  hit). The body-rectangle `DAMAGEABLE` is gone. Each pose box now has a `DAMAGER` and a `DAMAGEABLE` fixture with the
  same size and offset, set each frame, off when defeated. Renames: `ReactorMonkeyPose`, `ReactorMonkeyPoseBox`,
  `POSE_BOXES`, `hitPose()`, `placePoseFixtures()`. `BODY` keeps the body rectangle. The debug shapes show the
  damagers only (the damageables are the same rectangles).
  - Not checked: no Gradle run (gameplay round).
- 2026-11-30: beamers missing during the respawn beam-in (owner: after a death in the monkey fight, the beamers on
  screen showed only after the player was ready).
  - Cause: `TubeBeamerV2` culled itself on every `LEVEL_RESET`. A `spawn_room` spawner spawns again only on
    `PLAYER_READY`, `BEGIN_ROOM_TRANS` or `SET_TO_ROOM_NO_TRANS`, and the reset of the room bounds after a death sends
    none of these before `PLAYER_READY`.
  - Fix: on `LEVEL_RESET`, a beamer whose `spawn_room` is the room after the reset stays and goes back to its spawn
    state (`resetBeamState()`: no beam, no fade, spawn delay, spawn `can_beam`, no `onEndBeam`). A beamer of another
    room is culled, as before. The death still stops every beam, which was the goal of the earlier cull.
  - If the current room is not yet set when `LEVEL_RESET` arrives, the beamer is culled and spawns at
    `PLAYER_READY`, as before the fix.
  - Not checked: no Gradle run (gameplay round).
- 2026-11-30: play test: the beamers still showed only after ready. Cause: the beamers of the respawn room (for
  example `room12` after a death in `mini_boss_room_2`) were already culled when the player left that room, so only
  `PLAYER_READY` spawned them again; `641693400` covers only a beamer that is still alive in the respawn room.
  - Options scanned (read-only): bring back `PLAYER_SPAWN` (rejected: it was renamed to `LEVEL_RESET` in `038b`, D1,
    and would be a second name for the same moment), a `rearm()` flag, no cull at the reset. Owner chose option A.
  - Fix (option A): the `spawn_room` spawner reads the bool spawn prop `spawn_on_level_reset`
    (`SpawnType.SPAWN_ON_LEVEL_RESET`). When true, its default accept set also holds `LEVEL_RESET`, which the
    respawn routine sends in the step that spawns the players. `LEVEL_RESET` is added to the spawner mask; the predicate
    ignores it unless the flag is set. The room is set before the event run (`MegaLevelScreen` frame order), so the
    room check works. All 35 `TubeBeamerV2` objects in `ReactorMan_v3.tmx` set the prop (script
    `temp/077i-beamer-reset/add_prop.py`). `641693400` stays for a beamer alive in the respawn room.
  - Not checked: no Gradle run (gameplay round).
- 2026-11-30: play test passed (owner): the monkey `DAMAGEABLE` per pose (`3b365d371`) and the beamers at the respawn
  beam-in (`641693400`, `6bca85486`).

## 2026-11-30 (final pass before the squash merge)

- Owner: every play test passed; the PR is ready to merge. This pass follows `gameplay.md` ("test when the design is
  final"). PR #34 has 0 open review threads.
- Merge: `origin/master` (`58b0a3cb5`, 12 commits: `FloatExtensions`, `DesertMan`, `Fade.kt`, `CODE_STYLE.md`,
  `README.md`, docs) into the branch, commit `bcb2fde74`. No conflicts.
- `CODE_STYLE.md` rules from `master`, applied to the branch code (no behavior change):
  - `ReactorMonkey.init`: the companion table `TELL_REGION_KEYS` is walked by index.
  - `ReactorMonkeyTuning.of(hard, ...)` parameter renamed `hardMode`.
  - `TubeBeamerV2`: the difficulty is read with `services.gameState.hardMode`, and at the use: `spawnDelay` keeps
    only the `delay` spawn prop (nullable), and `resetBeamState()` resolves the default from the difficulty (review
    finding 3). The `DifficultyMode` import is gone.
  - Boolean `flip` renamed `mirrored` in `ReactorMonkeyDebris` and `FloatingCanKnockedOff`.
  - `SpawnersLayerBuilder`: the accepted events of a `spawn_room` spawner are made once by the new companion function
    `spawnRoomEvents(spawnProps)` (production caller: `build`; test: `SpawnRoomEventsTest`), not parsed again on each
    event. Same events as before.
- Tests (all new; no existing test was broken by a round): 94 cases in 10 specs, listed in `docs/TEST-DEBT.md`
  "Final pass". New rig `ReactorMonkeyRig` (scripted `MonkeyRandom`, camera view 16x14 tiles). The lines left untested
  and the reasons are in `docs/TEST-DEBT.md` "Not tested".
- Mutation checks (2 runs, files restored by copy and checked with `cmp`):
  - Run 1, 6 mutations, each caught: no shake in `updateMadBeat` (Mad Beat shakes); throw-type repeat allowed (deck,
    Skip limit, aims); `canBeDamagedBy` without the `ENTRANCE` check (intro damage); `explodeAllBalls` with no
    explosion (death balls); `STAND` pose `UPRIGHT` (pose boxes); `CHARGE_DUR` 0.5 (beamer charge, boss beamer,
    level reset).
  - Run 2, 7 mutations, each caught: juggle interval 0.5 (juggle); ear points for every strip (steam hidden);
    throw delay min and max swapped (waits); knock-off flip inverted (knock-off); `spawn_on_level_reset` adds
    `PLAYER_READY` (spawn events); explosion damage for 8 cells (ball radii); every beamer culled at the reset (level
    reset).
- Full checks (Corretto 17, one run): `engine:test core:test core:smokeTest lwjgl3:jar lost-memories-desktop:jar
  detektMain core:verifyRandomRule` passed: `engine:test` 789, `core:test` 3166, `core:smokeTest` 483, 0 failures.
  `entity-tags.txt` and `known-entity-failures.txt` unchanged in this pass.
- Review (1 agent, Sonnet, read only, on the diff against `master`):
  1. Open, owner decision: `ReactorMonkeyBall.returnToThrower`, `canBeReturned`, `endReturn`, `thrower`, the
     `RETURN_*` constants and the `returned` branches (and in `ReactorMonkey` the `RETURNED_BALL_DAMAGE` entry and the
     whole stun path) have no production caller since the charged shot stopped sending balls back (2026-11-29). This
     breaks "code only with a production caller". Options: remove it now (no gameplay change), or keep it with its
     `TODO` for a later weapon.
  2. Open, known: `TubeBeamerV2.onBossDefeated` stops a beamer in place of the old destroy, for every beamer at any
     boss defeat (logged as a behavior change on 2026-11-30, "Behavior change beyond the request"). Only the Reactor
     Man boss room has beamers and a boss together.
  3. Fixed: the difficulty copy in `TubeBeamerV2.spawnDelay` (above).
  4. Not confirmed, no fix: `pruneBalls` tests only `liveAfterUpdate`, so a pooled ball destroyed and fetched again
     in one frame could stay in the lists; a second explode is a no-op.
