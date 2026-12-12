# gator.gif

- Scenario: `../../temp/mega-refactor-078p-timber-mocking-section/gif_specs/scenarios/gator.py`
- Map: text layout
- Length: 8.4 s, sim at 60 Hz with world steps of 0.006667 s, GIF at 25 fps, one shared palette
- Motion comes from the ported code (gifkit); Mega Man's actions and their times are choreographed.

- Note: Map: layout2/layout.txt `room14`, columns 66-91 (the camera stays inside this room; x in the event log counts from column 66).
- Note: Art: Fable's round-1 gator poses ($T/art/gator_r1/poses/1x): sleep, startled, walk, jaws_open, spin, Z. Curl = spin frame 1, dizzy = the walk pose flipped belly-up, the '!' and the stars are simple placeholders (GATOR_ART_GAPS).
- Note: The gator's spin (8 tiles/s, spec) is almost twice Mega Man's real ground run (about 4.4 tiles/s, friction-limited), not 8 vs 6 as gator.md assumes: outrunning the wheel is even less possible.
- Note: Waking: the 4-tile circle needs Mega Man in the pit, where its 1.5 s crawl always ends inside the snap box; here a shot toward it (noise, within 8 tiles) wakes it from the step, so the crawl ends with him 3+ tiles away and it curls.

## Sources touched

| id | value | units | where | note |
|---|---|---|---|---|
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
| EGG_ONE_WAY_PASS | 1 | flag | `CollideDownOnlyBlock.kt` FixtureLabel.NO_PROJECTILE_COLLISION | eggs and bullets pass through one-way blocks |
| ENEMY_CULL_TIME | 1 | s | `AbstractEnemy.kt` AbstractEnemy.DEFAULT_CULL_TIME | an enemy out of the camera this long is destroyed (unless CULL_OUT_OF_BOUNDS is false) |
| ENEMY_DMG_DURATION | 0.1 | s | `AbstractHealthEntity.kt` AbstractHealthEntity.DEFAULT_DMG_DURATION | invincible time of an enemy after a hit |
| FIXED_STEP | 0.00666667 | s | `Performance.kt` Performance.MEDIUM.fixedStep | WorldSystem steps the physics in fixed steps of 1/150 s with an accumulator: 2 or 3 steps per frame |
| FPS | 60 | frames/s | `Performance.kt` Performance.MEDIUM.fps | the default tier: one game frame = 1/60 s |
| GATOR_ANIM_CRAWL | 0.1 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (8. Art list (crawl))` |  |
| GATOR_ANIM_SLEEP | 0.8 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (8. Art list (sleep))` | 0.8 then 0.6 |
| GATOR_ANIM_SPIN | 0.05 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (8. Art list (spin))` | 4 frames |
| GATOR_ANIM_ZZZ | 0.3 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (8. Art list (overhead zzz))` | 3 frames |
| GATOR_BODY_W | 2 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (2. Body, sprite, damage)` | land body 2 x 1 |
| GATOR_BOUNCES | 1 | count | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (SPIN))` | normal mode |
| GATOR_BOUNCE_VY | 4 | tiles/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (SPIN))` | wall bounce hop |
| GATOR_CLIMB_VX | 1.5 | tiles/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (CLIMB_OUT))` | vy +8 once (CanonHopper.JUMP_Y) |
| GATOR_CRAWL_SPEED | 2.5 | tiles/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (CRAWL))` | SuctionRoller.VEL_X |
| GATOR_CRAWL_TIMER | 1.5 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (CRAWL))` |  |
| GATOR_CURL_DUR | 0.5 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (CURL))` |  |
| GATOR_CURL_MIN_DX | 3 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (CRAWL))` | no spin closer than this |
| GATOR_DIZZY_BULLET | 10 | hp | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (2. Damage it takes, by state)` | belly weak spot: 3 shots |
| GATOR_DIZZY_DUR | 1 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (DIZZY))` |  |
| GATOR_GRAVITY | -22.5 | tiles/s^2 | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table)` | air; CanonHopper.GRAVITY |
| GATOR_GROUND_GRAVITY | -1.5 | tiles/s^2 | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table)` | ground; CanonHopper.GROUND_GRAVITY |
| GATOR_LEAP_COOLDOWN | 1 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (LEAP))` |  |
| GATOR_LEAP_MAX | 4 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (LEAP))` |  |
| GATOR_LEAP_MIN | 1.5 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (LEAP))` | h clamped 1.5..4 |
| GATOR_LURK_SPEED | 2 | tiles/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (LURK))` |  |
| GATOR_NOISE_RANGE | 8 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. Wake triggers)` | a player shooting toward it within this wakes it |
| GATOR_OPEN_JAWS_DUR | 0.4 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (OPEN_JAWS))` |  |
| GATOR_OVERHEAD_UP | 1.5 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (2. Body, sprite, damage)` | overhead sprite above the top-center toward the snout |
| GATOR_PIN_TOP | 0.375 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table)` | pinned: body top = mud surface + 0.375 |
| GATOR_RECOVER_DUR | 0.5 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (RECOVER))` |  |
| GATOR_SNAP_DUR | 0.15 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (SNAP))` |  |
| GATOR_SNAP_DX | 2.5 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (OPEN_JAWS))` | snap box ahead of the snout |
| GATOR_SNAP_DY | 1.5 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (OPEN_JAWS))` |  |
| GATOR_SNAP_SPEED | 6.67 | tiles/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (SNAP))` | lunge 1 tile |
| GATOR_SPIN_MAX | 2 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (SPIN))` |  |
| GATOR_SPIN_MUD_SPEED | 6 | tiles/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (SPIN))` | torpedo in mud |
| GATOR_SPIN_SPEED | 8 | tiles/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (SPIN))` | land; vs Mega Man's real ground run of about 4.4 tiles/s (friction), not 6 as the spec assumes |
| GATOR_SPRITE_W | 3 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (2. Body, sprite, damage)` | 3 x 2 tiles, 48 x 32 art |
| GATOR_STARTLE_DUR | 0.6 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (STARTLE))` |  |
| GATOR_STARTLE_HOP | 6 | tiles/s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (STARTLE))` | vy once, on land |
| GATOR_SUBMERGE_DUR | 0.5 | s | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. State table (SUBMERGE))` |  |
| GATOR_WAKE_RADIUS | 4 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (3. Wake triggers)` | half MockingByte.AWAKEN_RADIUS |
| GATOR_WHEEL | 1.25 | tiles | SPEC, not in code yet: `temp/mega-refactor-078p-timber-mocking-section/specs/gator.md (2. Body, sprite, damage)` | CURL/SPIN body 1.25 x 1.25 |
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
| DAMAGE_SIMPLE | simplified | DamageRule + damage negotiators + MegaPlayer.takeDamageFrom: health, invincibility, knockback (Knockbacks.kt). | A player overlapping an enemy damager body is hurt: knockback (DMG_X, DMG_Y) away from it, 0.5 s "damaged" with no control, then 1.5 s flashing. Health is not tracked for the player; enemies have 30 hp and a buster shot does 5 (Size.MEDIUM). | No health bar; the player never dies. |
| ENEMY_BODY_BLOCKS | simplified | An enemy body collides with blocks through the WorldSystem handlers and senses FEET_ON_GROUND, HEAD_TOUCHING_BLOCK and the sides through fixtures. | The feet and head fixture rectangles are tested against the blocks each step; collisions resolve in block order. | Corner cases may differ by a pixel. |
| ENEMY_NO_FREEZE | not ported | Freeze (ice weapon) and frozen animations of MockingByte and MockingBit. | Not simulated. | None unless a scenario needs the ice weapon. |
| ENEMY_SPAWN_CAMERA | simplified | SpawnersLayerBuilder: enemies spawn through SpawnerFactory.spawnerForWhenInCamera (respawn after re-arm), decorations with spawn_type spawn_room spawn on room entry; canSpawn can refuse. | An enemy spawns the first frame its Tiled rectangle overlaps the camera and its canSpawn passes; it does not respawn. spawn_room objects of the room spawn at the start. | An enemy killed and scrolled back into view stays dead. |
| GATOR_ART_GAPS | simplified | gator.md section 8: curl, snap, recover, dizzy, lurk, leap, climb_out, alert and stars frames. | Round-1 art has sleep, startled, walk, jaws_open, spin, submerged and Z only: curl = spin frame 1, snap = jaws_open, recover = walk, dizzy = walk flipped belly-up, lurk/submerge = submerged, leap = jaws_open, alert "!" and stars are drawn as simple placeholders. | Those poses are stand-ins, not the final look. |
| GATOR_DINK | simplified | Bullet.kt bounce code: a shot on the SHIELD dinks off. | A buster shot on the wheel is reflected back up-and-away at its speed. | The angle may differ. |
| LAYOUT_TILES | simplified | Levels are TMX maps with real tile art. | A text layout draws X as the Timber Woman grass/dirt tiles of the swamp tileset (gids 6/7/8 top, 16 below) and - as a one-way block with the grass top tile. | The look is close to the stage; tile variety is lower. |
| MUD_ART_ROUND1 | simplified | The final atlas regions of Environs1/Mud, Specials1/SinkingLog and LilyPad. | Fable's round-1 art from $T/art/bayou_r1/1x at 2 game px per art px; edge tiles at the pool ends. | The art may change before it ships. |
| MUD_SILHOUETTE_MASK | simplified | MudSilhouettes (spec): every sprite of a body inside the mud, priority < PLAYGROUND 20, redrawn flat black below mud top - 4 px, the cut snapped to 2 px from the sprite bottom. | Every drawn sprite with priority PLAYGROUND < 20 whose pixels fall on mud cells below the clip line is redrawn black there (the mud cells are the mask), so a sprite next to a bank is cut at the bank edge. | Same look; a sprite of a body not inside the mud but drawn over it would also be silhouetted. |
| NO_INTERPOLATION | simplified | BodyInterpolation draws bodies between the last two world steps by the accumulator alpha; SpritesSystem snaps to whole px in pixel-perfect mode. | Sprites draw at the body position after the last world step of the frame, rounded to whole game px. | Up to 1 step (1/150 s) of lag in where a sprite is drawn: under 2 px at run speed. |
| NO_ITEM_DROPS | not ported | AbstractEnemy.collectDeathEffects may drop an item on death. | No drops. | A killed enemy never leaves a health bulb. |
| NO_SOUND | not ported | Sound effects and music. | GIFs are silent. | None. |
| ONLY_MOVES_RUN_JUMP | not ported | Megaman behaviors: wall slide, air dash, ground slide, crouch, climb, swim, jetpack; post-action momentum; ice and snow; A-button task switching (jump, air dash, swim). | Only run, jump (with release cut), fall, land, shoot, hurt, swim (water), stun, bounce. A jump may start only while bodyOverGround. | A scenario cannot show a slide, an air dash, a climb or a wall slide. |
| SPEC_ENTITY | choreographed | The entity does not exist in Kotlin yet. | Its behavior and numbers come from a spec file (Spec records). | It shows the design intent, not shipped behavior. |
| SPLASH_DECOR | simplified | Splash.splashOnWaterSurface: one Splash per tile of the splasher width on the water top; 5 frames x 0.075 s; cull after 0.375 s. | The same; the splash is drawn at its type's priority and alpha. | None. |
| SPRITE_FIRST_FRAME_STATIC | not ported | The entity runs its own behavior (for example CanonHopper hops and shoots). | Entities of the map that have no port are drawn as one still frame at their spawn point and do nothing. | They look frozen. The sidecar lists them. |
| SWIM_STROKE | simplified | PlayerSwim: SWIMMING starts on a new A press while IN_WATER and aButtonTask == SWIM, adds SWIM_VEL_Y to vy, lasts SWIM_TIMER; JUMP_BOOST enhancement scales it. | Same, without enhancements; the scenario presses A (jump action) for each stroke. | None for the default loadout. |
| TILES_LAYERS_FLAT | simplified | Tiled layers are drawn by the map renderer in their sections; the background (ForestBKG_v2) is a preset Background with parallax. | Tile layers are drawn in file order under all sprites; the background image (2x) tiles horizontally and scrolls at DEFAULT_PARALLAX_X; no animated tiles, no foreground layer. | A foreground tile that should cover a sprite does not. |
| WATER_SIMPLE | simplified | WaterRule + the PlayerBody water listener (the whole body): IN_WATER sense, vy = 0 on entry from dry, gravity WATER_GRAVITY x WATER_GRAVITY_SCALAR, run cap x0.5, A = SWIM with the feet off the ground, splash on entry and exit, no stick to moving blocks; Water clamps its body to the camera; bubbles (BubbleEmitterComponent). | Same rules per world step with the body rectangle as the listener. No under-water bubbles; the splash on exit is placed at the water the body just left. | No bubbles rise from a swimmer. |
| WORLD_SINGLE_PASS | simplified | WorldSystem.cycle: preProcess, process, quadtree contact collection, contact listener, collision handler (MegaCollisionHandler then StandardCollisionHandler) per body pair in container order, postProcess. | Same order per fixed step, but the contacts are tested directly for the player's feet, head, sides and feet gravity fixtures against all blocks, and collisions resolve in block list order. | Corner cases (a body touching two blocks at a seam) may resolve in a different order; the gap is under 1 px. |

## Input timeline (choreography)

- 1.60 s: run to x=7.85
- 2.60 s: shoot
- 4.76 s: run to x=9.0
- 5.29 s: jump (full)
- 6.10 s: run to x=13.6
- 6.85 s: shoot
- 7.05 s: shoot
- 7.25 s: shoot

## Event log (computed)

- 0.000 s: Megaman: land at x=4.00 y=6.00
- 2.600 s: Megaman: reached x=7.90 (run_to 7.85)
- 2.617 s: Megaman: shoot
- 2.633 s: Gator: SLEEP -> STARTLE at (15.00, 4.00)
- 3.233 s: Gator: STARTLE -> CRAWL at (15.00, 4.00)
- 4.750 s: Gator: CRAWL -> CURL at (11.25, 4.00)
- 5.133 s: Megaman: reached x=9.01 (run_to 9.0)
- 5.267 s: Megaman: land at x=9.01 y=4.08
- 5.267 s: Gator: CURL -> SPIN at (11.25, 4.00)
- 5.300 s: Megaman: jump at x=9.01
- 5.617 s: Gator: wheel bounces off a wall at x=8.62
- 6.050 s: Megaman: land at x=9.01 y=4.07
- 6.717 s: Gator: wheel hits a wall at x=17.38, 0 bounces left
- 6.717 s: Gator: SPIN -> DIZZY at (17.38, 4.00)
- 6.867 s: Megaman: shoot
- 7.067 s: Megaman: shoot
- 7.083 s: Gator: hit by buster, hp=20
- 7.200 s: Gator: hit by buster, hp=10
- 7.267 s: Megaman: reached x=13.67 (run_to 13.6)
- 7.267 s: Megaman: shoot
- 7.383 s: Gator: destroyed
- 7.383 s: Gator: hit by buster, hp=0
