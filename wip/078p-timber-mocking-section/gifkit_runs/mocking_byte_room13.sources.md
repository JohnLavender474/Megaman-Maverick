# mocking_byte_room13.gif

- Scenario: `utils/gameplay_gif/scenarios/mocking_byte_room13.py`
- Map: assets/tiled_maps/tmx/TimberWoman_16x14_v4.tmx, room `room13`
- Length: 13.6 s, sim at 60 Hz with world steps of 0.006667 s, GIF at 25 fps, one shared palette
- Motion comes from the ported code (gifkit); Mega Man's actions and their times are choreographed.


## Sources touched

| id | value | units | where | note |
|---|---|---|---|---|
| BIT_ANIM_SPIN | 0.1 | s | `MockingBit.kt` MockingBit "spin" |  |
| BIT_BODY | 0.25 | tiles | `MockingBit.kt` MockingBit body |  |
| BIT_SPEED | 8 | tiles/s | `MockingBit.kt` MockingBit.SPEED | straight at the player center at spawn; no block collision |
| BIT_SPRITE | 1.5 | tiles | `MockingBit.kt` MockingBit sprite |  |
| BLOCK_FRICTION_X | 2.5 | 1/s | `Block.kt` Block.STANDARD_FRICTION_X | added to the frictionOnSelf.x of a body that a vertical collision pushes out of the block |
| BLOCK_FRICTION_Y | 0 | 1/s | `Block.kt` Block.STANDARD_FRICTION_Y |  |
| BULLET_BODY | 0.5 | tiles | `Bullet.kt` Bullet body | 0.5 x 0.35 |
| BULLET_CLAMP | 10 | tiles/s | `Bullet.kt` Bullet.CLAMP | velocity clamp: the 12 tiles/s trajectory moves at 10 |
| BULLET_DMG_MEDIUM | 5 | hp | `StandardDamageNegotiator.kt` MEDIUM_DMG_NEGS[Bullet] | MockingByte and MockingBit are Size.MEDIUM |
| BULLET_SPAWN_X_AIR | 1 | tiles | `MegamanWeaponsHandler.kt` getSpawnPosition | x offset in the air and standing |
| BULLET_SPAWN_X_RUN | 1.75 | tiles | `MegamanWeaponsHandler.kt` getSpawnPosition | x offset from body center while running |
| BULLET_SPAWN_Y_AIR | -0.05 | tiles | `MegamanWeaponsHandler.kt` getSpawnPosition |  |
| BULLET_SPRITE | 2 | tiles | `Bullet.kt` Bullet sprite |  |
| BUSTER_COOLDOWN | 0.1 | s | `MegamanWeapons.kt` MEGA_BUSTER.cooldown |  |
| CAMERA_FOCUS_HEIGHT | 1.5 | tiles | `Megaman.kt` cameraFocusHeight | camera focus = body bottom center + focus height / 2 |
| DEFAULT_PARALLAX_X | 0.3125 | ratio | `Constants.kt` ConstVals.DEFAULT_PARALLAX_X | background scroll per camera px |
| DEFAULT_PERFORMANCE | 1 | flag | `DesktopRunner.kt` DEFAULT_PERFORMANCE | MEDIUM is the launch default |
| DISINTEGRATION_ANIM | 0.005 | s | `Disintegration.kt` Disintegration animation | 1x3 frames, 0.005 s each, looping |
| DISINTEGRATION_DUR | 0.275 | s | `Disintegration.kt` Disintegration.DURATION | death puff of an enemy |
| DISINTEGRATION_SIZE | 1 | tiles | `Disintegration.kt` Disintegration sprite |  |
| EGG_BODY | 0.5 | tiles | `MockingByteEgg.kt` MockingByteEgg body |  |
| EGG_GRAVITY | -22.5 | tiles/s^2 | `MockingByteEgg.kt` MockingByteEgg.GRAVITY | no friction, no clamp |
| EGG_ONE_WAY_PASS | 1 | flag | `CollideDownOnlyBlock.kt` FixtureLabel.NO_PROJECTILE_COLLISION | eggs and bullets pass through one-way blocks |
| EGG_PIECES | 5 | count | `MockingByteEgg.kt` MockingByteEggShatter.PIECES |  |
| EGG_PIECE_GRAVITY | -22.5 | tiles/s^2 | `MockingByteEgg.kt` MockingByteEggShatter.GRAVITY |  |
| EGG_PIECE_IMPULSES | 2 | tiles/s | `MockingByteEgg.kt` MockingByteEggShatter.IMPULSES | (-2,0.5) (-1,1) (0,2) (1,1) (2,0.5) |
| EGG_SPRITE | 1.5 | tiles | `MockingByteEgg.kt` MockingByteEgg sprite |  |
| ENEMY_CULL_TIME | 1 | s | `AbstractEnemy.kt` AbstractEnemy.DEFAULT_CULL_TIME | an enemy out of the camera this long is destroyed (unless CULL_OUT_OF_BOUNDS is false) |
| ENEMY_DMG_DURATION | 0.1 | s | `AbstractHealthEntity.kt` AbstractHealthEntity.DEFAULT_DMG_DURATION | invincible time of an enemy after a hit |
| FIXED_STEP | 0.00666667 | s | `Performance.kt` Performance.MEDIUM.fixedStep | WorldSystem steps the physics in fixed steps of 1/150 s with an accumulator: 2 or 3 steps per frame |
| FPS | 60 | frames/s | `Performance.kt` Performance.MEDIUM.fps | the default tier: one game frame = 1/60 s |
| MAX_HEALTH | 30 | hp | `Constants.kt` ConstVals.MAX_HEALTH | enemy health (AbstractHealthEntity uses it) |
| MBY_ANIM_AWAKEN | 0.1 | s | `MockingByte.kt` MockingByte.animDefs |  |
| MBY_ANIM_FALL_ASLEEP | 0.1 | s | `MockingByte.kt` MockingByte.animDefs |  |
| MBY_ANIM_HOVER | 0.1 | s | `MockingByte.kt` MockingByte.animDefs |  |
| MBY_ANIM_LEAVE_NEST | 0.1 | s | `MockingByte.kt` MockingByte.animDefs |  |
| MBY_ANIM_RETURN | 0.1 | s | `MockingByte.kt` MockingByte.animDefs |  |
| MBY_ANIM_RISE | 0.1 | s | `MockingByte.kt` MockingByte.animDefs |  |
| MBY_AWAKEN_DUR | 0.4 | s | `MockingByte.kt` MockingByte.AWAKEN_DUR |  |
| MBY_AWAKEN_RADIUS | 8 | tiles | `MockingByte.kt` MockingByte.AWAKEN_RADIUS | SLEEP -> AWAKEN when a player body overlaps this circle |
| MBY_BODY | 1 | tiles | `MockingByte.kt` MockingByte body | 1 x 1, ABSTRACT (no block collision) |
| MBY_DIVE_DELAY | 0.5 | s | `MockingByte.kt` MockingByte.DIVE_DELAY | aim time ("dive1") |
| MBY_DIVE_OUT_OF_BOUNDS_DUR | 1 | s | `MockingByte.kt` MockingByte.DIVE_OUT_OF_BOUNDS_DUR | time off camera before it picks a nest |
| MBY_DIVE_SPEED | 12 | tiles/s | `MockingByte.kt` MockingByte.DIVE_SPEED | straight line at the player center |
| MBY_DROP_EGG_COOLDOWN | 0.5 | s | `MockingByte.kt` MockingByte.DROP_EGG_COOLDOWN | pauses the hover delay after the egg drop |
| MBY_EGG_SPAWN_OFFSET | -0.5 | tiles | `MockingByte.kt` dropEgg | egg center = body center - 0.5 tile |
| MBY_ENTER_NEST_DUR | 0.2 | s | `MockingByte.kt` MockingByte.ENTER_NEST_DUR | declared; RETURN_TO_NEST goes straight to FALL_ASLEEP |
| MBY_FALL_ASLEEP_DUR | 1 | s | `MockingByte.kt` MockingByte.FALL_ASLEEP_DUR |  |
| MBY_HOVER_DELAY | 0.5 | s | `MockingByte.kt` MockingByte.HOVER_DELAY | still time before each hover glide |
| MBY_HOVER_DROP_EGG_INDEX | 1 | index | `MockingByte.kt` MockingByte.HOVER_DROP_EGG_INDEX | the egg drops on the 1st hover |
| MBY_HOVER_DROP_EGG_TIME | 0.1 | s | `MockingByte.kt` MockingByte.HOVER_DROP_EGG_TIME | into the hover delay |
| MBY_HOVER_MAX_SPEED | 12 | tiles/s | `MockingByte.kt` MockingByte.HOVER_MAX_SPEED |  |
| MBY_HOVER_MIN_SPEED | 4 | tiles/s | `MockingByte.kt` MockingByte.HOVER_MIN_SPEED |  |
| MBY_HOVER_TIMES_BEFORE_DIVE | 3 | count | `MockingByte.kt` MockingByte.HOVER_TIMES_BEFORE_DIVE |  |
| MBY_LEAVE_NEST_DUR | 0.2 | s | `MockingByte.kt` MockingByte.LEAVE_NEST_DUR |  |
| MBY_MAX_RISE_SPEED | 8 | tiles/s | `MockingByte.kt` MockingByte.MAX_RISE_SPEED |  |
| MBY_MAX_SPAWNED | 2 | count | `MockingByte.kt` MockingByte.MAX_SPAWNED | canSpawn is false while 2 are alive |
| MBY_MIN_RISE_SPEED | 1 | tiles/s | `MockingByte.kt` MockingByte.MIN_RISE_SPEED | eased: min at the ends, max at the midpoint |
| MBY_REACH_EPSILON | 0.25 | tiles | `MockingByte.kt` reached target | epsilonEquals on x and y |
| MBY_RISE_DUR | 1 | s | `MockingByte.kt` MockingByte.RISE_DUR | RISE ends at the target or after this, whichever is first |
| MBY_RISE_START_SHIFT | 0.5 | tiles | `MockingByte.kt` onChangeState RISE | body jumps up 0.5 tile when RISE starts |
| MBY_SPRITE | 1.5 | tiles | `MockingByte.kt` MockingByte sprite | bottom center on the body; -0.25 tile while flying |
| MBY_SPRITE_FLY_OFFSET | -0.25 | tiles | `MockingByte.kt` sprite preProcess |  |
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
| NEST_DEFAULT_RISE | 2 | tiles | `MockingByteNest.kt` MockingByteNest.DEFAULT_RISE_AMOUNT | the Tiled property `rise` overrides it |
| NEST_SPRITE | 1.5 | tiles | `MockingByteNest.kt` MockingByteNest sprite | bottom center on the nest point |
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
| WOOD_CRATE_SPRITE | 2 | tiles | `WoodCrate.kt` WoodCrate sprite size |  |

## Approximations

| id | kind | real code | sim | visible effect |
|---|---|---|---|---|
| BLOCKS_STATIC | simplified | Special blocks move or react (WoodCrate falls, floats and breaks; LadderTop lets a climber pass). | All blocks are static. WoodCrate draws its idle frame; LadderTop acts as a one-way block. | A crate never falls or breaks. |
| BUSTER_UNCHARGED | simplified | MegamanWeaponFire.fireMegaBuster: charge levels, shoot-down, movement scalar, max shots on screen. | Uncharged shots only, at the real spawn offset and speed (clamp 10 tiles/s), cooldown 0.1 s. | No charged shots. |
| BYTE_SORT_INT | simplified | MockingByte sorts nests and return positions with a comparator that truncates dst2 differences to Int. | The sim sorts by the exact squared distance. | Only differs when two candidates are within ~1 px^2 of each other. |
| CAMERA_DIRECT | simplified | Camera parts (CameraFollow, CameraRoomBounds, CameraLimitStage): follow the focus, clamp to the room limits that ease at CAMERA_LIMIT_EASE_SPEED, smooth follow after a gravity change, shakes. | Camera center = player focus (body bottom center + focus height / 2), clamped to the room rectangle. No easing, no room transitions, no shake. | Same framing inside one room. Room transitions are not shown. |
| CHOREO_INPUT | choreographed | The player presses buttons (Megaman.defineControllerComponent, PlayerRun.kt, JumpBehavior.kt). | The scenario gives actions with times (run_to, jump, shoot, stop); the sim turns each action into held buttons for the frames it lasts. Run speed, jump arc and landing come from the ported physics, not from the author. | Timing is the author's; motion is the code's. A real player would not move with frame-exact starts. |
| DAMAGE_SIMPLE | simplified | DamageRule + damage negotiators + MegaPlayer.takeDamageFrom: health, invincibility, knockback (Knockbacks.kt). | A player overlapping an enemy damager body is hurt: knockback (DMG_X, DMG_Y) away from it, 0.5 s "damaged" with no control, then 1.5 s flashing. Health is not tracked for the player; enemies have 30 hp and a buster shot does 5 (Size.MEDIUM). | No health bar; the player never dies. |
| ENEMY_NO_FREEZE | not ported | Freeze (ice weapon) and frozen animations of MockingByte and MockingBit. | Not simulated. | None unless a scenario needs the ice weapon. |
| ENEMY_SPAWN_CAMERA | simplified | SpawnersLayerBuilder: enemies spawn through SpawnerFactory.spawnerForWhenInCamera (respawn after re-arm), decorations with spawn_type spawn_room spawn on room entry; canSpawn can refuse. | An enemy spawns the first frame its Tiled rectangle overlaps the camera and its canSpawn passes; it does not respawn. spawn_room objects of the room spawn at the start. | An enemy killed and scrolled back into view stays dead. |
| NO_INTERPOLATION | simplified | BodyInterpolation draws bodies between the last two world steps by the accumulator alpha; SpritesSystem snaps to whole px in pixel-perfect mode. | Sprites draw at the body position after the last world step of the frame, rounded to whole game px. | Up to 1 step (1/150 s) of lag in where a sprite is drawn: under 2 px at run speed. |
| NO_ITEM_DROPS | not ported | AbstractEnemy.collectDeathEffects may drop an item on death. | No drops. | A killed enemy never leaves a health bulb. |
| NO_SOUND | not ported | Sound effects and music. | GIFs are silent. | None. |
| ONLY_MOVES_RUN_JUMP | not ported | Megaman behaviors: wall slide, air dash, ground slide, crouch, climb, swim, jetpack; post-action momentum; ice and snow; A-button task switching (jump, air dash, swim). | Only run, jump (with release cut), fall, land, shoot, hurt. A jump may start only while bodyOverGround. | A scenario cannot show a slide or an air dash. |
| SPRITE_FIRST_FRAME_STATIC | not ported | The entity runs its own behavior (for example CanonHopper hops and shoots). | Entities of the map that have no port are drawn as one still frame at their spawn point and do nothing. | They look frozen. The sidecar lists them. |
| TILES_LAYERS_FLAT | simplified | Tiled layers are drawn by the map renderer in their sections; the background (ForestBKG_v2) is a preset Background with parallax. | Tile layers are drawn in file order under all sprites; the background image (2x) tiles horizontally and scrolls at DEFAULT_PARALLAX_X; no animated tiles, no foreground layer. | A foreground tile that should cover a sprite does not. |
| WORLD_SINGLE_PASS | simplified | WorldSystem.cycle: preProcess, process, quadtree contact collection, contact listener, collision handler (MegaCollisionHandler then StandardCollisionHandler) per body pair in container order, postProcess. | Same order per fixed step, but the contacts are tested directly for the player's feet, head, sides and feet gravity fixtures against all blocks, and collisions resolve in block list order. | Corner cases (a body touching two blocks at a seam) may resolve in a different order; the gap is under 1 px. |

## Input timeline (choreography)

- 0.00 s: jump (full) when x passes 8.4
- 0.00 s: jump (full) when x passes 17.4
- 0.30 s: run to x=23.5
- 5.68 s: jump (full)
- 6.20 s: run to x=21.7
- 7.05 s: face right
- 7.10 s: shoot
- 7.30 s: shoot
- 7.42 s: jump (full)
- 7.42 s: run to x=20.2
- 8.02 s: run to x=17.0
- 9.18 s: jump (full)
- 9.95 s: run to x=28.0
- 9.95 s: jump (full) when x passes 18.0
- 9.95 s: jump (full) when x passes 25.4

## Event log (computed)

- 0.000 s: Megaman: land at x=4.50 y=4.00
- 1.317 s: Megaman: jump at x=8.46
- 1.917 s: Megaman: land at x=11.95 y=6.09
- 2.167 s: Megaman: land at x=13.47 y=4.10
- 2.967 s: MockingByte: spawned
- 3.000 s: Megaman: jump at x=17.42
- 3.150 s: MockingByte: SLEEP -> AWAKEN at (25.50, 12.50)
- 3.567 s: MockingByte: AWAKEN -> LEAVE_NEST at (25.50, 12.50)
- 3.583 s: Megaman: land at x=20.86 y=6.09
- 3.783 s: MockingByte: LEAVE_NEST -> RISE at (25.50, 13.00)
- 3.883 s: Megaman: land at x=22.47 y=4.09
- 4.100 s: Megaman: reached x=23.59 (run_to 23.5)
- 4.517 s: MockingByte: RISE -> HOVER (hover 1) at (25.50, 15.75)
- 4.633 s: MockingByte: drops an egg
- 5.633 s: MockingByteEgg: hits a block at (25.50, 3.86)
- 5.650 s: MockingBit: hatches, flies at (23.59, 4.75)
- 5.683 s: Megaman: jump at x=23.59
- 6.433 s: Megaman: land at x=22.80 y=4.07
- 6.683 s: Megaman: reached x=21.65 (run_to 21.7)
- 7.000 s: MockingByte: HOVER -> HOVER (hover 2) at (23.62, 4.96)
- 7.117 s: Megaman: shoot
- 7.150 s: MockingByte: hit by buster, hp=25
- 7.317 s: Megaman: shoot
- 7.350 s: MockingByte: hit by buster, hp=20
- 7.433 s: Megaman: jump at x=21.65
- 7.817 s: Megaman: reached x=20.14 (run_to 20.2)
- 7.833 s: MockingByte: HOVER -> HOVER (hover 3) at (21.72, 6.51)
- 8.017 s: Megaman: land at x=20.14 y=6.09
- 8.650 s: MockingByte: HOVER -> DIVE at (19.37, 6.74)
- 8.750 s: Megaman: land at x=17.26 y=4.10
- 8.817 s: Megaman: reached x=16.98 (run_to 17.0)
- 9.183 s: Megaman: jump at x=16.98
- 9.933 s: Megaman: land at x=16.98 y=4.07
- 10.317 s: Megaman: jump at x=18.01
- 11.067 s: Megaman: land at x=22.34 y=4.07
- 11.100 s: MockingByte: DIVE -> RETURN_TO_NEST at (23.00, 17.00)
- 11.717 s: Megaman: jump at x=25.44
- 11.833 s: MockingByte: RETURN_TO_NEST -> FALL_ASLEEP at (21.09, 11.99)
- 12.250 s: Megaman: reached x=28.04 (run_to 28.0)
- 12.317 s: Megaman: land at x=28.04 y=6.09
- 12.833 s: MockingByte: FALL_ASLEEP -> SLEEP at (21.00, 12.25)

## Map objects not simulated

- CannoHoney at (66.50, 8.50) tiles: still frame (SPRITE_FIRST_FRAME_STATIC)
- CanonHopper at (34.75, 6.00) tiles: still frame (SPRITE_FIRST_FRAME_STATIC)
- Bat (hard mode only) at (21.00, 10.50) tiles: not drawn
- Bat (hard mode only) at (42.50, 10.25) tiles: not drawn
- Bat (hard mode only) at (56.00, 12.00) tiles: not drawn
- Bat (hard mode only) at (69.00, 10.00) tiles: not drawn
- Bat (hard mode only) at (62.50, 9.75) tiles: not drawn
- FallingLeaves at (2.00, 13.00) tiles: not drawn
- FallingLeaves at (16.00, 13.00) tiles: not drawn
- SmallGrassPatch at (6.00, 4.00) tiles: not drawn
- SmallGrassPatch at (12.00, 4.00) tiles: not drawn
- SmallGrassPatch at (23.00, 4.00) tiles: not drawn
- FallingLeaves at (30.00, 13.00) tiles: not drawn
- FallingLeaves at (44.00, 13.00) tiles: not drawn
- SmallGrassPatch at (27.00, 6.00) tiles: not drawn
- SmallGrassPatch at (39.00, 4.00) tiles: not drawn
- SmallGrassPatch at (44.00, 8.00) tiles: not drawn
- FallingLeaves at (58.00, 13.00) tiles: not drawn
- FallingLeaves at (72.00, 13.00) tiles: not drawn
- SmallGrassPatch at (49.00, 8.00) tiles: not drawn
- SmallGrassPatch at (62.00, 2.00) tiles: not drawn
- SmallGrassPatch at (73.00, 2.00) tiles: not drawn
- Ladder at (2.00, -8.00) tiles: not drawn
