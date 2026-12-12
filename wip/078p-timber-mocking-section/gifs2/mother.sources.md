# mother.gif

- Scenario: `../../temp/mega-refactor-078p-timber-mocking-section/gif_specs/scenarios/mother.py`
- Map: text layout
- Length: 12.4 s, sim at 60 Hz with world steps of 0.006667 s, GIF at 25 fps, one shared palette
- Motion comes from the ported code (gifkit); Mega Man's actions and their times are choreographed.

- Note: Map: layout2/layout.txt `mother_room`, columns 0-15 (the camera stays inside this room; x in the event log counts from column 0).
- Note: Art: Fable's round-1 Mother frames ($T/art/mother_r1/1x, 96 x 72) at the game's 2 game px per art px: 6 x 4.5 tiles, not the 4 x 4 tiles (64 x 64 art) of mother.md. On the great nest (top 11 tiles up) her crest reaches 15.5 tiles: above the 14-tile room, so it is cut at the top of the screen.
- Note: Poses with no frame yet (tells, gust, drop, land, pant) use the nearest drawn frame (MOTHER_ART_GAPS); the tells flash white.
- Note: Poop puddle stickiness = the mud's x friction (20/s, bayou_terrain.md) per the owner's 'like mud does', plus mother.md's 0.7 jump scalar and no y friction (POOP_FRICTION_X).
- Note: Mega Man's times were found by a search over the sim (code ahead of time). No choreography of the loop avoided every hit: the called byte's glides, its MockingBit, the fans and the puddle overlap; the one hit kept here is the byte's first glide.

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
| CALL_PER_SCREECH | 1 | count | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (6. CALL)` | P1 |
| CAMERA_FOCUS_HEIGHT | 1.5 | tiles | `Megaman.kt` cameraFocusHeight | camera focus = body bottom center + focus height / 2 |
| CAM_SHAKE_TOGGLE | 1 | flag | `CameraShake.kt` CameraShake.update | each interval the camera moves by +(x, y) * unit, then back by -(x, y) * unit |
| CAM_SHAKE_UNIT | 32 | px | `MegaLevelScreen.kt` CameraShake(ConstVals.PPM) |  |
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
| FEATHER_BODY | 0.5 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (7. Feathers)` | sprite 1 tile (16 x 16 art) |
| FEATHER_SPEED | 8 | tiles/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (7. Feathers)` | = MockingBit.SPEED |
| FEATHER_STICK | 0.5 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (7. Feathers)` | stuck in a block, blinking, then gone |
| FIXED_STEP | 0.00666667 | s | `Performance.kt` Performance.MEDIUM.fixedStep | WorldSystem steps the physics in fixed steps of 1/150 s with an accumulator: 2 or 3 steps per frame |
| FPS | 60 | frames/s | `Performance.kt` Performance.MEDIUM.fps | the default tier: one game frame = 1/60 s |
| GLOB_BODY | 0.5 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (5. Glob)` | sprite 1 tile |
| GLOB_GRAVITY | -22.5 | tiles/s^2 | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (5. Glob)` | MockingByteEgg.GRAVITY |
| GUST_BOX_H | 4 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (8. Gust)` |  |
| GUST_BOX_W | 10 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (8. Gust)` |  |
| GUST_PUSH | 3 | tiles/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (8. Gust)` | players in the 10 x 4 box are pushed away from her x |
| GUST_SWEEP_RANGE | 4.5 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (5. Sweep by gust)` | puddle center within this of her x |
| GUST_SWEEP_TIME | 0.3 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (5. Sweep by gust)` | into GUST |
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
| MINI_BOSS_DMG_DURATION | 0.5 | s | `AbstractBoss.kt` AbstractBoss.DEFAULT_MINI_BOSS_DMG_DURATION | hit invulnerability of a mini boss |
| MM_ANIM_DAMAGED | 0.05 | s | `MegamanAnimationDefs.kt` "damaged" |  |
| MM_ANIM_RUN | 0.125 | s | `MegamanAnimationDefs.kt` "run" | run: 2x2 frames |
| MM_ANIM_RUN_SHOOT | 0.125 | s | `MegamanAnimationDefs.kt` "run_shoot" |  |
| MM_ANIM_RUN_TRANS | 0.1 | s | `MegamanAnimationDefs.kt` "run_trans" | played once before "stand" (buildStandAnimation) |
| MM_ANIM_STAND | 1.5 | s | `MegamanAnimationDefs.kt` "stand" | stand: 2 frames, 1.5 s then 0.15 s (blink) |
| MM_ANIM_STUNNED | 0.05 | s | `MegamanAnimationDefs.kt` "stunned" | 2x1 frames |
| MM_ATLAS | 1 | file | `TextureAsset.kt` TextureAsset.MEGAMAN_BUSTER | Megaman_v3.txt |
| MM_BODY_HEIGHT | 1.5 | tiles | `BodyComponent.kt` MEGAMAN_BODY_HEIGHT |  |
| MM_BODY_WIDTH | 1 | tiles | `BodyComponent.kt` MEGAMAN_BODY_WIDTH |  |
| MM_BULLET_VEL | 12 | tiles/s | `MegamanValues.kt` MegamanValues.BULLET_VEL | buster trajectory (the Bullet clamp cuts it to 10) |
| MM_CLAMP_X | 16 | tiles/s | `MegamanValues.kt` MegamanValues.CLAMP_X | velocity clamp x |
| MM_CLAMP_Y | 40 | tiles/s | `MegamanValues.kt` MegamanValues.CLAMP_Y | velocity clamp y (max fall speed) |
| MM_DAMAGE_DURATION | 0.5 | s | `MegamanValues.kt` MegamanValues.DAMAGE_DURATION | controls locked, "damaged" animation |
| MM_DAMAGE_FLASH_DURATION | 0.05 | s | `MegamanValues.kt` MegamanValues.DAMAGE_FLASH_DURATION | flash toggle interval |
| MM_DAMAGE_RECOVERY_TIME | 1.5 | s | `MegamanValues.kt` MegamanValues.DAMAGE_RECOVERY_TIME | invincible and flashing after the damage |
| MM_DEFAULT_FRAME_DUR | 0.125 | s | `MegamanAnimationDefs.kt` MegamanAnimationDefs.DEFAULT_FRAME_DUR |  |
| MM_DMG_X | 8 | tiles/s | `MegamanValues.kt` MegamanValues.DMG_X | knockback vx, away from the damager |
| MM_DMG_Y | 5 | tiles/s | `MegamanValues.kt` MegamanValues.DMG_Y | knockback vy |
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
| MM_STUN_DUR | 0.25 | s | `MegamanValues.kt` MegamanValues.STUN_DUR | default stun; a STUN_PLAYER event may give its own duration |
| MM_STUN_IMPULSE_X | 2.5 | tiles/s | `MegamanValues.kt` MegamanValues.STUN_IMPULSE_X | vx = this x -facing on stun (backwards) |
| MM_STUN_IMPULSE_Y | 2 | tiles/s | `MegamanValues.kt` MegamanValues.STUN_IMPULSE_Y | vy on stun |
| MOONHEAD_SHAKE_DUR | 0.5 | s | `MoonHead.kt` MoonHead.SLAM_SHAKE_DUR |  |
| MOONHEAD_SHAKE_INTERVAL | 0.1 | s | `MoonHead.kt` MoonHead.SLAM_SHAKE_INTERVAL |  |
| MOONHEAD_SHAKE_X | 0.001 | PPM | `MoonHead.kt` MoonHead.SLAM_SHAKE_X | x PPM in the event, x PPM again in CameraShake: 1 px |
| MOONHEAD_SHAKE_Y | 0.005 | PPM | `MoonHead.kt` MoonHead.SLAM_SHAKE_Y | 5 px |
| MOONHEAD_STUN_DUR | 0.5 | s | `MoonHead.kt` MoonHead.SLAM_STUN_DUR | STUN_BOUNCE_IF_ON_SURFACE |
| MOTHER_BODY_H | 1.75 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (3. Body)` |  |
| MOTHER_BODY_W | 2 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (3. Body)` | 2 x 1.75, ABSTRACT |
| MOTHER_BULLET_DMG | 2 | hp | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (3. Damage taken)` | own table, like ReactorMonkey |
| MOTHER_DROP_SPEED | 14 | tiles/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (4. DROP)` |  |
| MOTHER_FAN | 0.3 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (4. FAN)` |  |
| MOTHER_FAN_EDGE | 2 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (4. FAN_MOVE)` | x clamped to [left + 2, right - 2] |
| MOTHER_FAN_TELL | 0.5 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (4. FAN_TELL)` |  |
| MOTHER_GLIDE_MAX | 12 | tiles/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (4. glide)` | MockingByte HOVER_MAX_SPEED (P1) |
| MOTHER_GLIDE_MIN | 4 | tiles/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (4. glide)` | MockingByte HOVER_MIN_SPEED (P1) |
| MOTHER_GUST | 1.2 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (4. GUST)` |  |
| MOTHER_GUST_TELL | 0.4 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (4. GUST_TELL)` |  |
| MOTHER_HP | 30 | hp | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (3. Body)` | ConstVals.MAX_HEALTH |
| MOTHER_LAND | 0.15 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (4. LAND)` |  |
| MOTHER_LAND_EDGE | 1.25 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (4. LAND_MOVE)` | x clamped to [left + 1.25, right - 1.25] |
| MOTHER_LAND_SPLAT_HALF | 1.5 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (4. LAND)` | splatters puddles overlapping x +- 1.5 |
| MOTHER_LAND_TELL | 0.6 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (4. LAND_TELL)` |  |
| MOTHER_NEST_IDLE | 0.8 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (4. NEST_IDLE)` |  |
| MOTHER_PANT | 1.2 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (4. PANT)` |  |
| MOTHER_PANT_SCALAR | 1.5 | ratio | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (3. Damage taken)` | ceil(dmg x 1.5) in PANT: buster 3 |
| MOTHER_POOP | 0.3 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (4. POOP)` |  |
| MOTHER_POOP_TELL | 0.4 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (4. POOP_TELL)` |  |
| MOTHER_REACH | 0.25 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (4. glide)` | the byte's epsilon |
| MOTHER_SCREECH | 0.6 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (4. SCREECH)` |  |
| MOTHER_SCREECH_TELL | 0.7 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (4. SCREECH_TELL)` |  |
| MOTHER_TAKEOFF | 0.2 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (4. RETURN)` |  |
| NEST_DEFAULT_RISE | 2 | tiles | `MockingByteNest.kt` MockingByteNest.DEFAULT_RISE_AMOUNT | the Tiled property `rise` overrides it |
| NEST_SPRITE | 1.5 | tiles | `MockingByteNest.kt` MockingByteNest sprite | bottom center on the nest point |
| PB_FEET_GRAVITY_HEIGHT | 0.1 | tiles | `PlayerBody.kt` feet gravity fixture | bodyOverGround = this fixture (width - 0.1, height 0.1, on the body bottom) overlaps a block |
| PB_FEET_SIZE | 0.5 | tiles | `PlayerBody.kt` feet fixture | feet 0.5 x 0.25, centered on the body bottom |
| PB_HEAD_SIZE | 0.75 | tiles | `PlayerBody.kt` head fixture | head 0.75 x 0.25 on the body top |
| PB_MIN_SPEED | 0.025 | tiles/s | `PlayerBody.kt` preProcess | velocity components below this are set to 0 each step |
| PJ_END_STOPS_VY | 0 | flag | `JumpBehavior.kt` endKeepsFall | jump end (A released or vy <= 0) sets vy = 0: variable jump height |
| PJ_INIT_FRICTION_Y | 1 | 1/s | `PlayerJump.kt` init | jump start sets frictionOnSelf.y = 1 for the first world step |
| POOP_FRICTION_X | 20 | 1/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/bayou_terrain.md (1. Mud (MUD_FRICTION_X), per the owner: the poop sticks "like mud does")` | SET each step while the feet touch the puddle (+2.5 of the floor); mother.md 5 had 16 |
| POOP_FRICTION_Y | 0 | 1/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (5. Stickiness)` | no y friction |
| POOP_JUMP_SCALAR | 0.7 | ratio | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (5. Stickiness)` | JUMP_VEL x 0.7 for a jump that starts in the puddle |
| PPM | 32 | game px per tile | `Constants.kt` ConstVals.PPM |  |
| PUDDLE_EDGE | 1.5 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (5. Puddle)` | center clamped to [left + 1.5, right - 1.5] |
| PUDDLE_H | 0.25 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (5. Puddle)` |  |
| PUDDLE_MAX | 2 | count | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (5. Puddle)` | POOP is skipped at the max |
| PUDDLE_W | 3 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (5. Puddle)` | sticky region 3 x 0.25 on the floor |
| SPLATTER_DUR | 0.24 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (5. SPLATTER)` | + 5 pieces with the egg-shatter impulses, gravity -22.5 |
| SPLAT_JUMPS | 3 | count | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (5. Splatter by jumps)` |  |
| STANDARD_RESISTANCE_X | 6 | 1/s | `Constants.kt` ConstVals.STANDARD_RESISTANCE_X | player's default frictionOnSelf.x (velocity *= e^(-f*dt) each world step) |
| STANDARD_RESISTANCE_Y | 4 | 1/s | `Constants.kt` ConstVals.STANDARD_RESISTANCE_Y | player's default frictionOnSelf.y |
| STUN_IF_ON_SURFACE | 1 | flag | `Stuns.kt` onStunPlayerEvent | STUN_BOUNCE_IF_ON_SURFACE skips a player who is not on a surface |
| STUN_ONLY_GROUNDED | 1 | flag | `StunComponent.kt` StunComponent.update | the stun timer runs only while the feet are on the ground |
| SWEPT_DUR | 0.4 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (5. Sweep by gust)` |  |
| SWEPT_SPEED | 5 | tiles/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/mother.md (5. Sweep by gust)` | slides away for 0.4 s, blinking |
| VIEW_HEIGHT | 14 | tiles | `Constants.kt` ConstVals.VIEW_HEIGHT | camera view height |
| VIEW_WIDTH | 16 | tiles | `Constants.kt` ConstVals.VIEW_WIDTH | camera view width |

## Approximations

| id | kind | real code | sim | visible effect |
|---|---|---|---|---|
| BUSTER_UNCHARGED | simplified | MegamanWeaponFire.fireMegaBuster: charge levels, shoot-down, movement scalar, max shots on screen. | Uncharged shots only, at the real spawn offset and speed (clamp 10 tiles/s), cooldown 0.1 s. | No charged shots. |
| BYTE_SORT_INT | simplified | MockingByte sorts nests and return positions with a comparator that truncates dst2 differences to Int. | The sim sorts by the exact squared distance. | Only differs when two candidates are within ~1 px^2 of each other. |
| CALL_NEST_CHOICE | choreographed | mother.md 6: CALL wakes a sleeping byte, else spawns one in an empty nest. | With no byte, the new byte goes into the empty nest farthest from the player (the fairer pick). | The spec does not say which empty nest; this is a choice. |
| CAMERA_DIRECT | simplified | Camera parts (CameraFollow, CameraRoomBounds, CameraLimitStage): follow the focus, clamp to the room limits that ease at CAMERA_LIMIT_EASE_SPEED, smooth follow after a gravity change, shakes. | Camera center = player focus (body bottom center + focus height / 2), clamped to the room rectangle. No easing, no room transitions, no shake. | Same framing inside one room. Room transitions are not shown. |
| CAMERA_SHAKE_OFFSET | simplified | CameraShake moves camera.position by +(x, y) * PPM, then back, each interval; other camera parts also move the camera each frame. | The offset is added on top of the follow/pinned position: it alternates between +(x, y) * PPM and 0 each interval. | The shake amplitude reads the same; its phase against other camera moves may differ. |
| CHOREO_INPUT | choreographed | The player presses buttons (Megaman.defineControllerComponent, PlayerRun.kt, JumpBehavior.kt). | The scenario gives actions with times (run_to, jump, shoot, stop); the sim turns each action into held buttons for the frames it lasts. Run speed, jump arc and landing come from the ported physics, not from the author. | Timing is the author's; motion is the code's. A real player would not move with frame-exact starts. |
| DAMAGE_SIMPLE | simplified | DamageRule + damage negotiators + MegaPlayer.takeDamageFrom: health, invincibility, knockback (Knockbacks.kt). | A player overlapping an enemy damager body is hurt: knockback (DMG_X, DMG_Y) away from it, 0.5 s "damaged" with no control, then 1.5 s flashing. Health is not tracked for the player; enemies have 30 hp and a buster shot does 5 (Size.MEDIUM). | No health bar; the player never dies. |
| ENEMY_NO_FREEZE | not ported | Freeze (ice weapon) and frozen animations of MockingByte and MockingBit. | Not simulated. | None unless a scenario needs the ice weapon. |
| ENEMY_SPAWN_CAMERA | simplified | SpawnersLayerBuilder: enemies spawn through SpawnerFactory.spawnerForWhenInCamera (respawn after re-arm), decorations with spawn_type spawn_room spawn on room entry; canSpawn can refuse. | An enemy spawns the first frame its Tiled rectangle overlaps the camera and its canSpawn passes; it does not respawn. spawn_room objects of the room spawn at the start. | An enemy killed and scrolled back into view stays dead. |
| GUST_PUSH_SIMPLE | simplified | A VELOCITY_ALTERATION fixture (StormPush) pushes players in the gust box. | Each world step a player whose body overlaps the box is moved 3 tiles/s away from her x. | The push reads the same; it does not stack with the run the way a velocity alteration might. |
| LAYOUT_TILES | simplified | Levels are TMX maps with real tile art. | A text layout draws X as the Timber Woman grass/dirt tiles of the swamp tileset (gids 6/7/8 top, 16 below) and - as a one-way block with the grass top tile. | The look is close to the stage; tile variety is lower. |
| MOTHER_ART_GAPS | simplified | mother.md section 12: screech_tell, fan_tell, poop_tell, gust, land_tell, drop, land, pant, takeoff frames. | Round-1 art has perch, fly, screech, throw, poop and hurt: tells use the fly/perch frame with a white flash on every other 0.1 s, GUST flaps the two fly frames at 0.06 s, DROP/LAND use fly 2, PANT uses hurt. The puddle stages SPLASHED/THIN are the puddle art with holes cut in it. | Those poses are stand-ins. |
| NO_INTERPOLATION | simplified | BodyInterpolation draws bodies between the last two world steps by the accumulator alpha; SpritesSystem snaps to whole px in pixel-perfect mode. | Sprites draw at the body position after the last world step of the frame, rounded to whole game px. | Up to 1 step (1/150 s) of lag in where a sprite is drawn: under 2 px at run speed. |
| NO_ITEM_DROPS | not ported | AbstractEnemy.collectDeathEffects may drop an item on death. | No drops. | A killed enemy never leaves a health bulb. |
| NO_SOUND | not ported | Sound effects and music. | GIFs are silent. | None. |
| ONLY_MOVES_RUN_JUMP | not ported | Megaman behaviors: wall slide, air dash, ground slide, crouch, climb, swim, jetpack; post-action momentum; ice and snow; A-button task switching (jump, air dash, swim). | Only run, jump (with release cut), fall, land, shoot, hurt, swim (water), stun, bounce. A jump may start only while bodyOverGround. | A scenario cannot show a slide, an air dash, a climb or a wall slide. |
| SPEC_ENTITY | choreographed | The entity does not exist in Kotlin yet. | Its behavior and numbers come from a spec file (Spec records). | It shows the design intent, not shipped behavior. |
| STUN_SIMPLE | simplified | STUN_PLAYER event -> Stuns.onStunPlayerEvent -> StunComponent (bounce (2.5 x -facing, 2), the timer counts only while the feet are on the ground, controls locked, "stunned" animation). | The same rules, started by the entity that sends the event. | None. |
| TILES_LAYERS_FLAT | simplified | Tiled layers are drawn by the map renderer in their sections; the background (ForestBKG_v2) is a preset Background with parallax. | Tile layers are drawn in file order under all sprites; the background image (2x) tiles horizontally and scrolls at DEFAULT_PARALLAX_X; no animated tiles, no foreground layer. | A foreground tile that should cover a sprite does not. |
| WORLD_SINGLE_PASS | simplified | WorldSystem.cycle: preProcess, process, quadtree contact collection, contact listener, collision handler (MegaCollisionHandler then StandardCollisionHandler) per body pair in container order, postProcess. | Same order per fixed step, but the contacts are tested directly for the player's feet, head, sides and feet gravity fixtures against all blocks, and collisions resolve in block list order. | Corner cases (a body touching two blocks at a seam) may resolve in a different order; the gap is under 1 px. |

## Input timeline (choreography)

- 2.95 s: run to x=7.0
- 4.10 s: jump, release A after 0.15 s
- 4.50 s: run to x=7.5
- 5.10 s: jump (full)
- 5.70 s: jump (full)
- 6.30 s: jump (full)
- 6.30 s: run to x=10.0
- 7.00 s: face left
- 7.10 s: shoot
- 7.65 s: shoot
- 9.35 s: run to x=8.7
- 10.40 s: face right
- 10.60 s: shoot
- 11.15 s: shoot

## Event log (computed)

- 0.000 s: Megaman: land at x=4.50 y=2.00
- 0.783 s: MotherMockingByte: NEST_IDLE -> SCREECH_TELL at (8.00, 11.00)
- 1.483 s: MotherMockingByte: SCREECH_TELL -> SCREECH at (8.00, 11.00)
- 1.483 s: Megaman: stunned
- 1.483 s: MotherMockingByte: calls a new byte into the nest at x=14.50
- 1.500 s: MockingByteCalled: spawned
- 1.500 s: MockingByteCalled: SLEEP -> AWAKEN at (14.50, 5.50)
- 1.900 s: MockingByteCalled: AWAKEN -> LEAVE_NEST at (14.50, 5.50)
- 2.083 s: MotherMockingByte: SCREECH -> FAN_MOVE at (8.00, 11.00)
- 2.117 s: MockingByteCalled: LEAVE_NEST -> RISE at (14.50, 6.00)
- 2.583 s: MockingByteCalled: RISE -> HOVER (hover 1) at (14.50, 7.78)
- 2.650 s: MotherMockingByte: FAN_MOVE -> FAN_TELL at (4.16, 9.00)
- 2.700 s: MockingByteCalled: drops an egg
- 3.167 s: MotherMockingByte: FAN_TELL -> FAN at (4.16, 9.00)
- 3.167 s: MotherMockingByte: feather fan
- 3.383 s: MockingByteEgg: hits a block at (14.50, 1.91)
- 3.400 s: MockingBit: hatches, flies at (5.57, 2.75)
- 3.467 s: MotherMockingByte: FAN -> POOP_MOVE at (4.16, 9.00)
- 3.683 s: MotherMockingByte: POOP_MOVE -> POOP_TELL at (5.92, 9.00)
- 3.733 s: Megaman: reached x=7.07 (run_to 7.0)
- 4.100 s: Megaman: jump at x=7.07
- 4.100 s: MotherMockingByte: POOP_TELL -> POOP at (5.92, 9.00)
- 4.100 s: MotherMockingByte: drops a poop glob
- 4.400 s: MotherMockingByte: POOP -> FAN_MOVE at (5.92, 9.00)
- 4.533 s: Megaman: land at x=7.12 y=2.11
- 4.550 s: Megaman: hurt by MockingByteCalled
- 4.667 s: Megaman: land at x=6.56 y=2.12
- 4.833 s: MockingByteCalled: HOVER -> HOVER (hover 2) at (6.75, 2.90)
- 4.883 s: PoopGlob: lands at x=5.92
- 4.883 s: MotherMockingByte: FAN_MOVE -> FAN_TELL at (7.07, 9.00)
- 4.900 s: PoopPuddle: puddle at x=5.92
- 5.100 s: Megaman: jump at x=6.11 (jump x0.7)
- 5.100 s: PoopPuddle: jump 1 out of the puddle
- 5.400 s: MotherMockingByte: FAN_TELL -> FAN at (7.07, 9.00)
- 5.400 s: MotherMockingByte: feather fan
- 5.450 s: Megaman: reached x=7.52 (run_to 7.5)
- 5.600 s: MockingByteCalled: HOVER -> HOVER (hover 3) at (7.03, 4.71)
- 5.683 s: Megaman: land at x=7.52 y=2.06
- 5.700 s: Megaman: jump at x=7.52 (jump x0.7)
- 5.700 s: MotherMockingByte: FAN -> GUST_MOVE at (7.07, 9.00)
- 5.700 s: PoopPuddle: jump 2 out of the puddle
- 6.167 s: MockingByteCalled: HOVER -> DIVE at (7.27, 4.66)
- 6.283 s: Megaman: land at x=7.52 y=2.06
- 6.300 s: Megaman: jump at x=7.52 (jump x0.7)
- 6.300 s: PoopPuddle: jump 3 out of the puddle
- 6.300 s: PoopPuddle: splatters
- 6.550 s: MotherMockingByte: GUST_MOVE -> GUST_TELL at (5.92, 2.75)
- 6.850 s: Megaman: reached x=10.03 (run_to 10.0)
- 6.883 s: Megaman: land at x=10.03 y=2.06
- 6.967 s: MotherMockingByte: GUST_TELL -> GUST at (5.92, 2.75)
- 7.117 s: Megaman: shoot
- 7.350 s: MotherMockingByte: takes 2 (GUST)
- 7.350 s: MotherMockingByte: hit by buster, hp=28
- 7.667 s: Megaman: shoot
- 8.000 s: MotherMockingByte: takes 2 (GUST)
- 8.000 s: MotherMockingByte: hit by buster, hp=26
- 8.167 s: MotherMockingByte: GUST -> LAND_MOVE at (5.92, 2.75)
- 8.450 s: MockingByteCalled: DIVE -> RETURN_TO_NEST at (14.50, 12.50)
- 9.267 s: MotherMockingByte: LAND_MOVE -> LAND_TELL at (11.43, 9.00)
- 9.450 s: MockingByteCalled: RETURN_TO_NEST -> FALL_ASLEEP at (14.50, 5.18)
- 9.867 s: MotherMockingByte: LAND_TELL -> DROP at (11.43, 9.00)
- 10.100 s: Megaman: reached x=8.67 (run_to 8.7)
- 10.383 s: MotherMockingByte: DROP -> LAND at (11.43, 2.00)
- 10.383 s: MotherMockingByte: lands: thump
- 10.450 s: MockingByteCalled: FALL_ASLEEP -> SLEEP at (14.50, 5.50)
- 10.533 s: MotherMockingByte: LAND -> PANT at (11.43, 2.00)
- 10.617 s: Megaman: shoot
- 10.683 s: MotherMockingByte: takes 3 (PANT)
- 10.683 s: MotherMockingByte: hit by buster, hp=23
- 11.167 s: Megaman: shoot
- 11.217 s: MotherMockingByte: takes 3 (PANT)
- 11.217 s: MotherMockingByte: hit by buster, hp=20
- 11.733 s: MotherMockingByte: PANT -> TAKEOFF at (11.43, 2.00)
- 11.950 s: MotherMockingByte: TAKEOFF -> RETURN at (11.43, 2.60)
