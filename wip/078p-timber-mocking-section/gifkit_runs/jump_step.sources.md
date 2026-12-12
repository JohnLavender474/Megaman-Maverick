# jump_step.gif

- Scenario: `utils/gameplay_gif/scenarios/jump_step.py`
- Map: text layout
- Length: 6.4 s, sim at 60 Hz with world steps of 0.006667 s, GIF at 25 fps, one shared palette
- Motion comes from the ported code (gifkit); Mega Man's actions and their times are choreographed.


## Sources touched

| id | value | units | where | note |
|---|---|---|---|---|
| BLOCK_FRICTION_X | 2.5 | 1/s | `Block.kt` Block.STANDARD_FRICTION_X | added to the frictionOnSelf.x of a body that a vertical collision pushes out of the block |
| BLOCK_FRICTION_Y | 0 | 1/s | `Block.kt` Block.STANDARD_FRICTION_Y |  |
| BULLET_BODY | 0.5 | tiles | `Bullet.kt` Bullet body | 0.5 x 0.35 |
| BULLET_CLAMP | 10 | tiles/s | `Bullet.kt` Bullet.CLAMP | velocity clamp: the 12 tiles/s trajectory moves at 10 |
| BULLET_SPAWN_X_AIR | 1 | tiles | `MegamanWeaponsHandler.kt` getSpawnPosition | x offset in the air and standing |
| BULLET_SPAWN_X_RUN | 1.75 | tiles | `MegamanWeaponsHandler.kt` getSpawnPosition | x offset from body center while running |
| BULLET_SPAWN_Y_AIR | -0.05 | tiles | `MegamanWeaponsHandler.kt` getSpawnPosition |  |
| BULLET_SPRITE | 2 | tiles | `Bullet.kt` Bullet sprite |  |
| BUSTER_COOLDOWN | 0.1 | s | `MegamanWeapons.kt` MEGA_BUSTER.cooldown |  |
| CAMERA_FOCUS_HEIGHT | 1.5 | tiles | `Megaman.kt` cameraFocusHeight | camera focus = body bottom center + focus height / 2 |
| DEFAULT_PARALLAX_X | 0.3125 | ratio | `Constants.kt` ConstVals.DEFAULT_PARALLAX_X | background scroll per camera px |
| DEFAULT_PERFORMANCE | 1 | flag | `DesktopRunner.kt` DEFAULT_PERFORMANCE | MEDIUM is the launch default |
| FIXED_STEP | 0.00666667 | s | `Performance.kt` Performance.MEDIUM.fixedStep | WorldSystem steps the physics in fixed steps of 1/150 s with an accumulator: 2 or 3 steps per frame |
| FPS | 60 | frames/s | `Performance.kt` Performance.MEDIUM.fps | the default tier: one game frame = 1/60 s |
| MM_ANIM_RUN | 0.125 | s | `MegamanAnimationDefs.kt` "run" | run: 2x2 frames |
| MM_ANIM_RUN_SHOOT | 0.125 | s | `MegamanAnimationDefs.kt` "run_shoot" |  |
| MM_ANIM_RUN_TRANS | 0.1 | s | `MegamanAnimationDefs.kt` "run_trans" | played once before "stand" (buildStandAnimation) |
| MM_ANIM_STAND | 1.5 | s | `MegamanAnimationDefs.kt` "stand" | stand: 2 frames, 1.5 s then 0.15 s (blink) |
| MM_ATLAS | 1 | file | `TextureAsset.kt` TextureAsset.MEGAMAN_BUSTER | Megaman_v3.txt |
| MM_BODY_HEIGHT | 1.5 | tiles | `BodyComponent.kt` MEGAMAN_BODY_HEIGHT |  |
| MM_BODY_WIDTH | 1 | tiles | `BodyComponent.kt` MEGAMAN_BODY_WIDTH |  |
| MM_BULLET_VEL | 12 | tiles/s | `MegamanValues.kt` MegamanValues.BULLET_VEL | buster trajectory (the Bullet clamp cuts it to 10) |
| MM_CLAMP_X | 16 | tiles/s | `MegamanValues.kt` MegamanValues.CLAMP_X | velocity clamp x |
| MM_CLAMP_Y | 40 | tiles/s | `MegamanValues.kt` MegamanValues.CLAMP_Y | velocity clamp y (max fall speed) |
| MM_DEFAULT_FRAME_DUR | 0.125 | s | `MegamanAnimationDefs.kt` MegamanAnimationDefs.DEFAULT_FRAME_DUR |  |
| MM_FALL_GRAVITY | -75 | tiles/s^2 | `MegamanValues.kt` MegamanValues.FALL_GRAVITY | in the air, not jumping |
| MM_GROUND_GRAVITY | -0.15 | tiles/s^2 | `MegamanValues.kt` MegamanValues.GROUND_GRAVITY | while bodyOverGround |
| MM_JUMP_GRAVITY | -30 | tiles/s^2 | `MegamanValues.kt` MegamanValues.JUMP_GRAVITY | while the JUMPING behavior is active |
| MM_JUMP_VEL | 25 | tiles/s | `MegamanValues.kt` MegamanValues.JUMP_VEL | vy set on jump start |
| MM_RUN_1_SCALAR | 0.75 | ratio | `MegamanValues.kt` MegamanValues.RUN_1_SCALAR | run impulse scale while runTime < RUN_1_TIME (on ground) |
| MM_RUN_1_TIME | 0.1 | s | `MegamanValues.kt` MegamanValues.RUN_1_TIME |  |
| MM_RUN_2_SCALAR | 0.9 | ratio | `MegamanValues.kt` MegamanValues.RUN_2_SCALAR | run impulse scale while runTime < RUN_2_TIME (on ground) |
| MM_RUN_2_TIME | 0.25 | s | `MegamanValues.kt` MegamanValues.RUN_2_TIME |  |
| MM_RUN_3_SCALAR | 1 | ratio | `MegamanValues.kt` MegamanValues.RUN_3_SCALAR |  |
| MM_RUN_IMPULSE | 40 | tiles/s^2 | `MegamanValues.kt` MegamanValues.RUN_IMPULSE | added once per frame: impulse * frameDelta |
| MM_RUN_MAX_SPEED | 6 | tiles/s | `MegamanValues.kt` MegamanValues.RUN_MAX_SPEED | no impulse while |vx| >= this |
| MM_SHOOT_ANIM_TIME | 0.3 | s | `MegamanValues.kt` MegamanValues.SHOOT_ANIM_TIME | "_shoot" animation keys while this runs |
| MM_SPRITE_AIR_OFFSET_Y | -0.25 | tiles | `SpritesComponent.kt` getSpriteYTranslation | sprite y shift when not over ground |
| MM_SPRITE_SIZE | 3 | tiles | `SpritesComponent.kt` MEGAMAN_SPRITE_SIZE | square sprite, bottom center on the body bottom center |
| PB_FEET_GRAVITY_HEIGHT | 0.1 | tiles | `PlayerBody.kt` feet gravity fixture | bodyOverGround = this fixture (width - 0.1, height 0.1, on the body bottom) overlaps a block |
| PB_FEET_SIZE | 0.5 | tiles | `PlayerBody.kt` feet fixture | feet 0.5 x 0.25, centered on the body bottom |
| PB_HEAD_SIZE | 0.75 | tiles | `PlayerBody.kt` head fixture | head 0.75 x 0.25 on the body top |
| PB_MIN_SPEED | 0.025 | tiles/s | `PlayerBody.kt` preProcess | velocity components below this are set to 0 each step |
| PJ_END_STOPS_VY | 0 | flag | `JumpBehavior.kt` endKeepsFall | jump end (A released or vy <= 0) sets vy = 0: variable jump height |
| PJ_INIT_FRICTION_Y | 1 | 1/s | `PlayerJump.kt` init | jump start sets frictionOnSelf.y = 1 for the first world step |
| PPM | 32 | game px per tile | `Constants.kt` ConstVals.PPM |  |
| STANDARD_RESISTANCE_X | 6 | 1/s | `Constants.kt` ConstVals.STANDARD_RESISTANCE_X | player's default frictionOnSelf.x (velocity *= e^(-f*dt) each world step) |
| STANDARD_RESISTANCE_Y | 4 | 1/s | `Constants.kt` ConstVals.STANDARD_RESISTANCE_Y | player's default frictionOnSelf.y |
| VIEW_HEIGHT | 14 | tiles | `Constants.kt` ConstVals.VIEW_HEIGHT | camera view height |
| VIEW_WIDTH | 16 | tiles | `Constants.kt` ConstVals.VIEW_WIDTH | camera view width |

## Approximations

| id | kind | real code | sim | visible effect |
|---|---|---|---|---|
| BUSTER_UNCHARGED | simplified | MegamanWeaponFire.fireMegaBuster: charge levels, shoot-down, movement scalar, max shots on screen. | Uncharged shots only, at the real spawn offset and speed (clamp 10 tiles/s), cooldown 0.1 s. | No charged shots. |
| CAMERA_DIRECT | simplified | Camera parts (CameraFollow, CameraRoomBounds, CameraLimitStage): follow the focus, clamp to the room limits that ease at CAMERA_LIMIT_EASE_SPEED, smooth follow after a gravity change, shakes. | Camera center = player focus (body bottom center + focus height / 2), clamped to the room rectangle. No easing, no room transitions, no shake. | Same framing inside one room. Room transitions are not shown. |
| CHOREO_INPUT | choreographed | The player presses buttons (Megaman.defineControllerComponent, PlayerRun.kt, JumpBehavior.kt). | The scenario gives actions with times (run_to, jump, shoot, stop); the sim turns each action into held buttons for the frames it lasts. Run speed, jump arc and landing come from the ported physics, not from the author. | Timing is the author's; motion is the code's. A real player would not move with frame-exact starts. |
| LAYOUT_TILES | simplified | Levels are TMX maps with real tile art. | A text layout draws X as the Timber Woman grass/dirt tiles of the swamp tileset (gids 6/7/8 top, 16 below) and - as a one-way block with the grass top tile. | The look is close to the stage; tile variety is lower. |
| NO_INTERPOLATION | simplified | BodyInterpolation draws bodies between the last two world steps by the accumulator alpha; SpritesSystem snaps to whole px in pixel-perfect mode. | Sprites draw at the body position after the last world step of the frame, rounded to whole game px. | Up to 1 step (1/150 s) of lag in where a sprite is drawn: under 2 px at run speed. |
| NO_SOUND | not ported | Sound effects and music. | GIFs are silent. | None. |
| ONLY_MOVES_RUN_JUMP | not ported | Megaman behaviors: wall slide, air dash, ground slide, crouch, climb, swim, jetpack; post-action momentum; ice and snow; A-button task switching (jump, air dash, swim). | Only run, jump (with release cut), fall, land, shoot, hurt. A jump may start only while bodyOverGround. | A scenario cannot show a slide or an air dash. |
| TILES_LAYERS_FLAT | simplified | Tiled layers are drawn by the map renderer in their sections; the background (ForestBKG_v2) is a preset Background with parallax. | Tile layers are drawn in file order under all sprites; the background image (2x) tiles horizontally and scrolls at DEFAULT_PARALLAX_X; no animated tiles, no foreground layer. | A foreground tile that should cover a sprite does not. |
| WORLD_SINGLE_PASS | simplified | WorldSystem.cycle: preProcess, process, quadtree contact collection, contact listener, collision handler (MegaCollisionHandler then StandardCollisionHandler) per body pair in container order, postProcess. | Same order per fixed step, but the contacts are tested directly for the player's feet, head, sides and feet gravity fixtures against all blocks, and collisions resolve in block list order. | Corner cases (a body touching two blocks at a seam) may resolve in a different order; the gap is under 1 px. |

## Input timeline (choreography)

- 0.40 s: run to x=12.5
- 1.95 s: jump (full)
- 3.00 s: jump, release A after 0.1 s
- 3.70 s: shoot
- 4.20 s: face left
- 4.30 s: shoot
- 4.80 s: run to x=9.0

## Event log (computed)

- 0.000 s: Megaman: land at x=1.50 y=1.00
- 1.950 s: Megaman: jump at x=7.90
- 2.550 s: Megaman: land at x=11.39 y=3.09
- 2.767 s: Megaman: reached x=12.52 (run_to 12.5)
- 3.000 s: Megaman: jump at x=12.52
- 3.350 s: Megaman: land at x=12.52 y=3.12
- 3.717 s: Megaman: shoot
- 4.317 s: Megaman: shoot
- 5.633 s: Megaman: land at x=9.12 y=1.09
- 5.667 s: Megaman: reached x=8.96 (run_to 9.0)
