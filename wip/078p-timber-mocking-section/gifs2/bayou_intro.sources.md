# bayou_intro.gif

- Scenario: `../../temp/mega-refactor-078p-timber-mocking-section/gif_specs/scenarios/bayou_intro.py`
- Map: text layout
- Length: 14.4 s, sim at 60 Hz with world steps of 0.006667 s, GIF at 25 fps, one shared palette
- Motion comes from the ported code (gifkit); Mega Man's actions and their times are choreographed.

- Note: Map: layout2/layout.txt `room14`, columns 14-81 (the camera stays inside this room; x in the event log counts from column 14).
- Note: Art: Mud, MudSplash, SinkingLog, LilyPad and the CanonHopper mud_stand/skate frames are Fable's finished round-1 bayou art ($T/art/bayou_r1/1x, 2 game px per art px); everything else is the game's atlases.
- Note: The cypress trunks (T in layout.txt) are not in this slice; no placeholders are drawn here.
- Note: Mega Man's run on ground is about 4.4 tiles/s (friction), in mud about 1.5-1.8 (mud friction 20 + floor 2.5).

## Sources touched

| id | value | units | where | note |
|---|---|---|---|---|
| BLOCK_FRICTION_X | 2.5 | 1/s | `Block.kt` Block.STANDARD_FRICTION_X | added to the frictionOnSelf.x of a body that a vertical collision pushes out of the block |
| BLOCK_FRICTION_Y | 0 | 1/s | `Block.kt` Block.STANDARD_FRICTION_Y |  |
| BLOCK_SELF_FRICTION | 1 | 1/s | `PhysicsData.kt` PhysicsData.frictionOnSelf | default friction of every body (a moving block too) |
| BOUNCER_RULE_BEGIN | 1 | flag | `MegaContactRules.kt` ContactRuleIds.BOUNCER | the bounce runs on BEGIN of BOUNCER vs BODY/FEET/HEAD/SIDE |
| BOUNCE_ENDS_SWIM | 1 | flag | `PlayerBody.kt` PLAYER_BEHAVIORS_TO_END_ON_BOUNCE | a bounce ends swim, slide, etc. (not JUMPING) |
| BULLET_BODY | 0.5 | tiles | `Bullet.kt` Bullet body | 0.5 x 0.35 |
| BULLET_CLAMP | 10 | tiles/s | `Bullet.kt` Bullet.CLAMP | velocity clamp: the 12 tiles/s trajectory moves at 10 |
| BULLET_DMG_MEDIUM | 5 | hp | `StandardDamageNegotiator.kt` MEDIUM_DMG_NEGS[Bullet] | MockingByte and MockingBit are Size.MEDIUM |
| BULLET_DMG_SMALL | 15 | hp | `StandardDamageNegotiator.kt` SMALL_DMG_NEGS[Bullet] | CanonHopper is Size.SMALL: two buster shots |
| BULLET_SPAWN_X_AIR | 1 | tiles | `MegamanWeaponsHandler.kt` getSpawnPosition | x offset in the air and standing |
| BULLET_SPAWN_X_RUN | 1.75 | tiles | `MegamanWeaponsHandler.kt` getSpawnPosition | x offset from body center while running |
| BULLET_SPAWN_Y_AIR | -0.05 | tiles | `MegamanWeaponsHandler.kt` getSpawnPosition |  |
| BULLET_SPRITE | 2 | tiles | `Bullet.kt` Bullet sprite |  |
| BUSTER_COOLDOWN | 0.1 | s | `MegamanWeapons.kt` MEGA_BUSTER.cooldown |  |
| CAMERA_FOCUS_HEIGHT | 1.5 | tiles | `Megaman.kt` cameraFocusHeight | camera focus = body bottom center + focus height / 2 |
| CH_BODY_W | 1.5 | tiles | `CanonHopper.kt` CanonHopper body | 1.5 x 1 |
| CH_BULLET_SPEED | 10 | tiles/s | `CanonHopper.kt` CanonHopper.BULLET_SPEED | enemy Bullet trajectory |
| CH_FEET_W | 1.25 | tiles | `CanonHopper.kt` feet fixture | 1.25 x 0.1 on the body bottom |
| CH_GRAVITY | -22.5 | tiles/s^2 | `CanonHopper.kt` CanonHopper.GRAVITY | in the air; no friction |
| CH_GROUND_GRAVITY | -1.5 | tiles/s^2 | `CanonHopper.kt` CanonHopper.GROUND_GRAVITY | feet on ground |
| CH_JUMP_X | 5 | tiles/s | `CanonHopper.kt` CanonHopper.JUMP_X | HOP: vx = this x facing |
| CH_JUMP_Y | 8 | tiles/s | `CanonHopper.kt` CanonHopper.JUMP_Y | HOP: vy |
| CH_LAND_STOPS_X | 1 | flag | `CanonHopper.kt` preProcess | vy <= 0 and feet on ground: vx = 0 |
| CH_SHOOT_TIME | 0.5 | s | `CanonHopper.kt` CanonHopper.SHOOT_TIME | the shot inside STAND |
| CH_SHOT_OFFSET | 0.75 | tiles | `CanonHopper.kt` shoot() | spawn = center + (0.75 x facing, 0.25) |
| CH_SPRITE | 2 | tiles | `CanonHopper.kt` CanonHopper sprite | STAND bottom center, HOP center |
| CH_STAND_DUR | 1 | s | `CanonHopper.kt` CanonHopper.STAND_DUR | STAND, faces the player |
| DEFAULT_PARALLAX_X | 0.3125 | ratio | `Constants.kt` ConstVals.DEFAULT_PARALLAX_X | background scroll per camera px |
| DEFAULT_PERFORMANCE | 1 | flag | `DesktopRunner.kt` DEFAULT_PERFORMANCE | MEDIUM is the launch default |
| DISINTEGRATION_ANIM | 0.005 | s | `Disintegration.kt` Disintegration animation | 1x3 frames, 0.005 s each, looping |
| DISINTEGRATION_DUR | 0.275 | s | `Disintegration.kt` Disintegration.DURATION | death puff of an enemy |
| DISINTEGRATION_SIZE | 1 | tiles | `Disintegration.kt` Disintegration sprite |  |
| EGG_ONE_WAY_PASS | 1 | flag | `CollideDownOnlyBlock.kt` FixtureLabel.NO_PROJECTILE_COLLISION | eggs and bullets pass through one-way blocks |
| ENEMY_CULL_TIME | 1 | s | `AbstractEnemy.kt` AbstractEnemy.DEFAULT_CULL_TIME | an enemy out of the camera this long is destroyed (unless CULL_OUT_OF_BOUNDS is false) |
| ENEMY_DMG_DURATION | 0.1 | s | `AbstractHealthEntity.kt` AbstractHealthEntity.DEFAULT_DMG_DURATION | invincible time of an enemy after a hit |
| FEET_STICK | 1 | flag | `FeetBlockRule.kt` FeetBlockRule | feet on a moving block are translated by its position delta (unless STICK_TO_BLOCK says no) |
| FIXED_STEP | 0.00666667 | s | `Performance.kt` Performance.MEDIUM.fixedStep | WorldSystem steps the physics in fixed steps of 1/150 s with an accumulator: 2 or 3 steps per frame |
| FPS | 60 | frames/s | `Performance.kt` Performance.MEDIUM.fps | the default tier: one game frame = 1/60 s |
| FRS_LISTEN | 1 | flag | `FeetRiseSinkBlock.kt` shouldListenToFeet | only players and PushableBlock weigh it down |
| FRS_MOVE | 1 | flag | `FeetRiseSinkBlock.kt` preProcess MOVE | feet on it: vy = fall until minY; none: vy = rise until maxY |
| HOPPER_MUD_STAND_ANIM | 0.2 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (6. Art list (CanonHopper/mud_stand))` | 2 frames |
| HOPPER_SKATE_ANIM | 0.1 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (6. Art list (CanonHopper/skate))` | 2 frames |
| HOPPER_SKATE_FRICTION | 3 | 1/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (4. CanonHopper on mud)` | vx *= exp(-3 dt): 5 tiles/s glides 1.67 tiles |
| HOPPER_SKATE_STOP | 0.25 | tiles/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (4. CanonHopper on mud)` | SKATE -> STAND under this |
| LOG_BOB_DEPTH | 4 | game px | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (2. Sinking log, BOB)` | d(t) = -4 px sin(pi t / 0.3), as vy = d'(t) |
| LOG_BOB_DUR | 0.3 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (2. Sinking log, BOB)` |  |
| LOG_FALL | 0.5 | tiles/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (2. Sinking log, SINK)` | = Desert Man quicksand fall |
| LOG_H | 0.5 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (2. Sinking log, Behavior)` |  |
| LOG_MIN | 1 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (2. Sinking log, SINK)` | below rest |
| LOG_REST_ABOVE | 0.25 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (2. Sinking log, Behavior)` | rest top = mud top + 0.25 |
| LOG_RIPPLE_ANIM | 0.25 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (6. Art list (SinkingLog/ripple))` | 2 frames, while top > mud top - 0.5 tile |
| LOG_RISE | 1 | tiles/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (2. Sinking log, RISE)` |  |
| LOG_W | 3 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (2. Sinking log, Behavior)` | body 3 x 0.5 |
| MAX_HEALTH | 30 | hp | `Constants.kt` ConstVals.MAX_HEALTH | enemy health (AbstractHealthEntity uses it) |
| MM_ANIM_RUN | 0.125 | s | `MegamanAnimationDefs.kt` "run" | run: 2x2 frames |
| MM_ANIM_RUN_SHOOT | 0.125 | s | `MegamanAnimationDefs.kt` "run_shoot" |  |
| MM_ANIM_RUN_TRANS | 0.1 | s | `MegamanAnimationDefs.kt` "run_trans" | played once before "stand" (buildStandAnimation) |
| MM_ANIM_STAND | 1.5 | s | `MegamanAnimationDefs.kt` "stand" | stand: 2 frames, 1.5 s then 0.15 s (blink) |
| MM_ANIM_SWIM | 1 | frames | `MegamanAnimationDefs.kt` "swim" | shown only while SWIMMING (0.25 s per stroke) |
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
| MM_SWIM_TIMER | 0.25 | s | `MegamanValues.kt` MegamanValues.SWIM_TIMER | SWIMMING stays active this long; a new stroke needs a new A press |
| MM_SWIM_VEL_Y | 18 | tiles/s | `MegamanValues.kt` MegamanValues.SWIM_VEL_Y | a stroke ADDS this to vy (PlayerSwim init) |
| MM_WATER_GRAVITY | -37.5 | tiles/s^2 | `MegamanValues.kt` MegamanValues.WATER_GRAVITY | gravity while IN_WATER (before ground/jump/fall), x the scalar: -18.75 |
| MM_WATER_GRAVITY_SCALAR | 0.5 | ratio | `MegamanValues.kt` MegamanValues.WATER_GRAVITY_SCALAR | gravityScalar while IN_WATER (PlayerBody water listener) |
| MM_WATER_RUN_MAX_SPEED_SCALAR | 0.5 | ratio | `MegamanValues.kt` MegamanValues.WATER_RUN_MAX_SPEED_SCALAR | maxRunSpeed: RUN_MAX_SPEED x this while IN_WATER (Run.kt) |
| MUD_FILL_PRIORITY | 20 | PLAYGROUND value | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (1. Mud, Rendering)` | opaque fill; silhouettes at 21, pads/splash 22 |
| MUD_FRICTION_X | 20 | 1/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (1. Mud, Swim + friction)` | 0.625 x PPM; set each step in mud (+2.5 on a floor) |
| MUD_FRICTION_Y | 12 | 1/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (1. Mud, Swim + friction)` | 0.375 x PPM; sink terminal 18.75/12 = 1.56 tiles/s |
| MUD_SILHOUETTE_CLIP | 4 | game px | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (1. Mud, Rendering)` | clipY = mud top - 4 px; cut snapped to 2 px |
| MUD_SKATE_SURFACE_H | 0.25 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (1. Mud, Code changes (MudSurface))` | one-way, skaters only |
| MUD_SPLASH_PRIORITY | 22 | PLAYGROUND value | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (1. Mud, Code changes (SplashType.MUD))` | 2 tiles, alpha 1 |
| MUD_SURFACE_ANIM | 0.2 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (6. Art list (Mud/surface))` | 4 frames, loop |
| PAD_BOUNCE_ANIM | 0.05 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (3. Lily pad)` | 5 frames once, then still 2 x 0.5 s |
| PAD_SPRITE_DROP | 4 | game px | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (3. Lily pad)` | sprite 64 x 32, bottom 4 px below the object bottom |
| PAD_STILL_ANIM | 0.5 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (3. Lily pad)` |  |
| PAD_W | 2 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (3. Lily pad)` | not a block; bottom = mud top, 0.5 tall |
| PA_SWIM_TASK | 1 | flag | `PlayerAButton.kt` aButtonTaskOnWater | in water with the feet off the ground, A becomes SWIM; a feet-block contact sets JUMP (Megaman.kt) |
| PB_FEET_GRAVITY_HEIGHT | 0.1 | tiles | `PlayerBody.kt` feet gravity fixture | bodyOverGround = this fixture (width - 0.1, height 0.1, on the body bottom) overlaps a block |
| PB_FEET_SIZE | 0.5 | tiles | `PlayerBody.kt` feet fixture | feet 0.5 x 0.25, centered on the body bottom |
| PB_HEAD_SIZE | 0.75 | tiles | `PlayerBody.kt` head fixture | head 0.75 x 0.25 on the body top |
| PB_MIN_SPEED | 0.025 | tiles/s | `PlayerBody.kt` preProcess | velocity components below this are set to 0 each step |
| PB_NO_STICK_IN_WATER | 1 | flag | `PlayerBody.kt` feet STICK_TO_BLOCK | feet are not carried by a moving block in water |
| PB_WATER_ENTRY_STOP | 0 | flag | `PlayerBody.kt` water listener BEGIN | entering water from dry sets vy = 0 |
| PJ_END_STOPS_VY | 0 | flag | `JumpBehavior.kt` endKeepsFall | jump end (A released or vy <= 0) sets vy = 0: variable jump height |
| PJ_INIT_FRICTION_Y | 1 | 1/s | `PlayerJump.kt` init | jump start sets frictionOnSelf.y = 1 for the first world step |
| PPM | 32 | game px per tile | `Constants.kt` ConstVals.PPM |  |
| SPLASH_ANIM | 0.075 | s | `Splash.kt` Splash animation | 1x5 frames, 0.075 s, once |
| SPLASH_CULL_TIME | 0.375 | s | `Splash.kt` Splash.CULL_TIME |  |
| SPLASH_PER_TILE | 1 | count | `Splash.kt` splashOnWaterSurface | one splash per tile of the splasher width |
| SPLASH_SIZE | 2 | tiles | `Splash.kt` SplashType.BLUE size |  |
| SPRING_ANIM | 0.05 | s | `SpringBouncer.kt` "bounce" animation | 1x5 frames, looping while a bounce timer runs |
| SPRING_BOUNCE_DUR | 0.5 | s | `SpringBouncer.kt` SpringBouncer.BOUNCE_DUR | bounce animation time |
| SPRING_BOUNCE_IMPULSE | 25 | tiles/s | `SpringBouncer.kt` SpringBouncer.BOUNCE_IMPULSE | UP: vy SET, vx ADD 0 |
| SPRING_UP_X2 | 2 | ratio | `SpringBouncer.kt` bounce() | UP held doubles the impulse (then CLAMP_Y 40 cuts 50) |
| STANDARD_RESISTANCE_X | 6 | 1/s | `Constants.kt` ConstVals.STANDARD_RESISTANCE_X | player's default frictionOnSelf.x (velocity *= e^(-f*dt) each world step) |
| STANDARD_RESISTANCE_Y | 4 | 1/s | `Constants.kt` ConstVals.STANDARD_RESISTANCE_Y | player's default frictionOnSelf.y |
| VIEW_HEIGHT | 14 | tiles | `Constants.kt` ConstVals.VIEW_HEIGHT | camera view height |
| VIEW_WIDTH | 16 | tiles | `Constants.kt` ConstVals.VIEW_WIDTH | camera view width |

## Approximations

| id | kind | real code | sim | visible effect |
|---|---|---|---|---|
| BOUNCER_SIMPLE | simplified | BouncerRule on BEGIN of the BOUNCER fixture with BODY, FEET, HEAD or SIDE: VelocityAlterator (vy SET, vx ADD 0), then the RUNNABLE receivers (end swim/slide/air dash, A = air dash out of water); DINK sound. | A bounce when the body plus feet rectangle starts to overlap the bouncer; the same velocity and behavior ends. | None. |
| BUSTER_UNCHARGED | simplified | MegamanWeaponFire.fireMegaBuster: charge levels, shoot-down, movement scalar, max shots on screen. | Uncharged shots only, at the real spawn offset and speed (clamp 10 tiles/s), cooldown 0.1 s. | No charged shots. |
| CAMERA_DIRECT | simplified | Camera parts (CameraFollow, CameraRoomBounds, CameraLimitStage): follow the focus, clamp to the room limits that ease at CAMERA_LIMIT_EASE_SPEED, smooth follow after a gravity change, shakes. | Camera center = player focus (body bottom center + focus height / 2), clamped to the room rectangle. No easing, no room transitions, no shake. | Same framing inside one room. Room transitions are not shown. |
| CHOREO_INPUT | choreographed | The player presses buttons (Megaman.defineControllerComponent, PlayerRun.kt, JumpBehavior.kt). | The scenario gives actions with times (run_to, jump, shoot, stop); the sim turns each action into held buttons for the frames it lasts. Run speed, jump arc and landing come from the ported physics, not from the author. | Timing is the author's; motion is the code's. A real player would not move with frame-exact starts. |
| DAMAGE_SIMPLE | simplified | DamageRule + damage negotiators + MegaPlayer.takeDamageFrom: health, invincibility, knockback (Knockbacks.kt). | A player overlapping an enemy damager body is hurt: knockback (DMG_X, DMG_Y) away from it, 0.5 s "damaged" with no control, then 1.5 s flashing. Health is not tracked for the player; enemies have 30 hp and a buster shot does 5 (Size.MEDIUM). | No health bar; the player never dies. |
| ENEMY_BODY_BLOCKS | simplified | An enemy body collides with blocks through the WorldSystem handlers and senses FEET_ON_GROUND, HEAD_TOUCHING_BLOCK and the sides through fixtures. | The feet and head fixture rectangles are tested against the blocks each step; collisions resolve in block order. | Corner cases may differ by a pixel. |
| ENEMY_NO_FREEZE | not ported | Freeze (ice weapon) and frozen animations of MockingByte and MockingBit. | Not simulated. | None unless a scenario needs the ice weapon. |
| ENEMY_SPAWN_CAMERA | simplified | SpawnersLayerBuilder: enemies spawn through SpawnerFactory.spawnerForWhenInCamera (respawn after re-arm), decorations with spawn_type spawn_room spawn on room entry; canSpawn can refuse. | An enemy spawns the first frame its Tiled rectangle overlaps the camera and its canSpawn passes; it does not respawn. spawn_room objects of the room spawn at the start. | An enemy killed and scrolled back into view stays dead. |
| LAYOUT_TILES | simplified | Levels are TMX maps with real tile art. | A text layout draws X as the Timber Woman grass/dirt tiles of the swamp tileset (gids 6/7/8 top, 16 below) and - as a one-way block with the grass top tile. | The look is close to the stage; tile variety is lower. |
| MOVING_BLOCK | simplified | A block body moves in Body.process (STATIC bodies move too); FeetBlockRule translates the feet owner by the block's position delta; collisions then push. | The block moves in the same world step before the player's contacts; the player is translated by its delta. | Under 1 px of difference at a contact edge. |
| MUD_ART_ROUND1 | simplified | The final atlas regions of Environs1/Mud, Specials1/SinkingLog and LilyPad. | Fable's round-1 art from $T/art/bayou_r1/1x at 2 game px per art px; edge tiles at the pool ends. | The art may change before it ships. |
| MUD_SILHOUETTE_MASK | simplified | MudSilhouettes (spec): every sprite of a body inside the mud, priority < PLAYGROUND 20, redrawn flat black below mud top - 4 px, the cut snapped to 2 px from the sprite bottom. | Every drawn sprite with priority PLAYGROUND < 20 whose pixels fall on mud cells below the clip line is redrawn black there (the mud cells are the mask), so a sprite next to a bank is cut at the bank edge. | Same look; a sprite of a body not inside the mud but drawn over it would also be silhouetted. |
| NO_INTERPOLATION | simplified | BodyInterpolation draws bodies between the last two world steps by the accumulator alpha; SpritesSystem snaps to whole px in pixel-perfect mode. | Sprites draw at the body position after the last world step of the frame, rounded to whole game px. | Up to 1 step (1/150 s) of lag in where a sprite is drawn: under 2 px at run speed. |
| NO_ITEM_DROPS | not ported | AbstractEnemy.collectDeathEffects may drop an item on death. | No drops. | A killed enemy never leaves a health bulb. |
| NO_SOUND | not ported | Sound effects and music. | GIFs are silent. | None. |
| ONLY_MOVES_RUN_JUMP | not ported | Megaman behaviors: wall slide, air dash, ground slide, crouch, climb, swim, jetpack; post-action momentum; ice and snow; A-button task switching (jump, air dash, swim). | Only run, jump (with release cut), fall, land, shoot, hurt, swim (water), stun, bounce. A jump may start only while bodyOverGround. | A scenario cannot show a slide, an air dash, a climb or a wall slide. |
| SPEC_ENTITY | choreographed | The entity does not exist in Kotlin yet. | Its behavior and numbers come from a spec file (Spec records). | It shows the design intent, not shipped behavior. |
| SPLASH_DECOR | simplified | Splash.splashOnWaterSurface: one Splash per tile of the splasher width on the water top; 5 frames x 0.075 s; cull after 0.375 s. | The same; the splash is drawn at its type's priority and alpha. | None. |
| SWIM_STROKE | simplified | PlayerSwim: SWIMMING starts on a new A press while IN_WATER and aButtonTask == SWIM, adds SWIM_VEL_Y to vy, lasts SWIM_TIMER; JUMP_BOOST enhancement scales it. | Same, without enhancements; the scenario presses A (jump action) for each stroke. | None for the default loadout. |
| TILES_LAYERS_FLAT | simplified | Tiled layers are drawn by the map renderer in their sections; the background (ForestBKG_v2) is a preset Background with parallax. | Tile layers are drawn in file order under all sprites; the background image (2x) tiles horizontally and scrolls at DEFAULT_PARALLAX_X; no animated tiles, no foreground layer. | A foreground tile that should cover a sprite does not. |
| WATER_SIMPLE | simplified | WaterRule + the PlayerBody water listener (the whole body): IN_WATER sense, vy = 0 on entry from dry, gravity WATER_GRAVITY x WATER_GRAVITY_SCALAR, run cap x0.5, A = SWIM with the feet off the ground, splash on entry and exit, no stick to moving blocks; Water clamps its body to the camera; bubbles (BubbleEmitterComponent). | Same rules per world step with the body rectangle as the listener. No under-water bubbles; the splash on exit is placed at the water the body just left. | No bubbles rise from a swimmer. |
| WORLD_SINGLE_PASS | simplified | WorldSystem.cycle: preProcess, process, quadtree contact collection, contact listener, collision handler (MegaCollisionHandler then StandardCollisionHandler) per body pair in container order, postProcess. | Same order per fixed step, but the contacts are tested directly for the player's feet, head, sides and feet gravity fixtures against all blocks, and collisions resolve in block list order. | Corner cases (a body touching two blocks at a seam) may resolve in a different order; the gap is under 1 px. |

## Input timeline (choreography)

- 0.30 s: run to x=14.8
- 0.30 s: jump (full) when x passes 11.3
- 1.75 s: run to x=16.9
- 3.00 s: jump, release A after 0.05 s
- 3.30 s: jump, release A after 0.05 s
- 3.50 s: run to x=19.3
- 3.60 s: jump, release A after 0.05 s
- 3.90 s: jump, release A after 0.05 s
- 4.90 s: run to x=33.3
- 4.90 s: jump (full) when x passes 20.4
- 5.50 s: jump (full) when x passes 26.7
- 6.60 s: hold up until 8.0
- 8.90 s: run to x=44.0
- 10.50 s: jump (full) when x passes 42.1
- 11.82 s: jump, release A after 0.16 s
- 13.35 s: shoot
- 13.55 s: shoot

## Event log (computed)

- 0.000 s: Megaman: land at x=10.00 y=3.00
- 0.733 s: Megaman: jump at x=11.33
- 1.350 s: Megaman: reached x=14.83 (run_to 14.8)
- 1.450 s: SinkingLog: REST -> BOB (top 3.25)
- 1.450 s: Megaman: land at x=14.83 y=3.36
- 1.767 s: SinkingLog: BOB -> SINK (top 3.26)
- 2.200 s: SinkingLog: SINK -> RISE (top 3.03)
- 2.283 s: Megaman: enters Mud at x=16.66
- 2.400 s: Megaman: reached x=16.92 (run_to 16.9)
- 2.433 s: SinkingLog: RISE -> REST (top 3.26)
- 3.000 s: Megaman: swim stroke at (16.92, 1.97)
- 3.300 s: Megaman: swim stroke at (16.92, 2.88)
- 3.300 s: Megaman: leaves the water at x=16.92
- 3.617 s: Megaman: enters Mud at x=17.21
- 3.900 s: Megaman: swim stroke at (17.50, 2.64)
- 3.917 s: Megaman: leaves the water at x=17.51
- 4.117 s: SinkingLog: REST -> BOB (top 3.25)
- 4.117 s: Megaman: land at x=18.18 y=3.35
- 4.367 s: Megaman: reached x=19.37 (run_to 19.3)
- 4.417 s: SinkingLog: BOB -> SINK (top 3.26)
- 4.917 s: Megaman: enters Mud at x=19.39
- 5.600 s: Megaman: jump at x=20.42
- 5.600 s: SinkingLog: SINK -> RISE (top 2.66)
- 5.617 s: Megaman: leaves the water at x=20.46
- 6.200 s: SinkingLog: RISE -> REST (top 3.26)
- 6.283 s: Megaman: land at x=23.91 y=3.05
- 6.283 s: Megaman: enters Mud at x=23.95
- 6.550 s: Megaman: leaves the water at x=24.50
- 7.050 s: Megaman: enters Mud at x=26.52
- 7.150 s: Megaman: jump at x=26.70
- 7.150 s: Megaman: leaves the water at x=26.72
- 7.850 s: Megaman: bounced by LilyPad at x=30.47 (vy 50.0)
- 8.350 s: Megaman: land at x=33.37 y=7.12
- 8.367 s: Megaman: reached x=33.41 (run_to 33.3)
- 9.883 s: Megaman: bounced by LilyPad at x=37.78 (vy 25.0)
- 10.383 s: Megaman: enters Mud at x=40.72
- 10.383 s: Megaman: land at x=40.76 y=3.00
- 10.783 s: Megaman: leaves the water at x=41.51
- 11.000 s: Megaman: jump at x=42.18
- 11.350 s: Megaman: reached x=44.06 (run_to 44.0)
- 11.467 s: CanonHopperMud: shoots at (49.75, 4.75)
- 11.667 s: Megaman: land at x=44.06 y=4.11
- 11.833 s: Megaman: jump at x=44.06
- 11.950 s: CanonHopperMud: STAND -> HOP at (50.50, 4.00)
- 12.267 s: Megaman: land at x=44.06 y=4.11
- 12.667 s: CanonHopperMud: HOP -> SKATE at (46.93, 4.03)
- 13.100 s: CanonHopperMud: SKATE -> STAND at (45.75, 4.00)
- 13.367 s: Megaman: shoot
- 13.383 s: CanonHopperMud: hit by buster, hp=15
- 13.567 s: Megaman: shoot
- 13.583 s: CanonHopperMud: destroyed
- 13.583 s: CanonHopperMud: hit by buster, hp=0
