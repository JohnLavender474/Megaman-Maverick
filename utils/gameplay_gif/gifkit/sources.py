"""Every number the simulation uses, with the Kotlin file it comes from.

A `Src` is a value that exists in the game code. `tests/test_sources_drift.py` opens `file` and checks that the value
is still there:
- with `pattern=None`, it finds `val <NAME> = <expr>` (NAME is the part of `name` after the last dot) and compares the
  evaluated expression with `value`;
- with a `pattern`, it checks that the pattern text is in the file (whitespace-insensitive). Use a pattern for values
  that are not a named constant (a literal inside an expression, an `AnimationDef(...)`).

A `Spec` is a value of an entity that is not in the Kotlin code yet. It names the spec file that sets it. The sidecar
of a GIF marks it "SPEC, not in code yet". The drift test skips it.

Units: "tiles" = `ConstVals.PPM` game px (32). Speeds in tiles/s, accelerations in tiles/s^2, times in s. The sim
multiplies by PPM where the Kotlin code does.
"""
from dataclasses import dataclass
from typing import Optional

CORE = 'core/src/main/kotlin/com/megaman/maverick/game/'
ENGINE = 'engine/src/main/kotlin/com/maverick/game/engine/'


@dataclass(frozen=True)
class Src:
    id: str
    value: float
    file: str
    name: str
    units: str
    note: str = ''
    pattern: Optional[str] = None


@dataclass(frozen=True)
class Spec:
    id: str
    value: float
    spec_file: str
    units: str
    note: str = ''


SOURCES = {}


def _add(rec):
    if rec.id in SOURCES:
        raise ValueError(f'duplicate source id {rec.id}')
    SOURCES[rec.id] = rec
    return rec


def src(id, value, file, name, units, note='', pattern=None):
    return _add(Src(id, value, file, name, units, note, pattern))


def spec(id, value, spec_file, units, note=''):
    """Register a constant of an entity that is not in Kotlin yet (see README, "Spec entities")."""
    return _add(Spec(id, value, spec_file, units, note))


def S(id):
    """The value of a source or spec record."""
    return SOURCES[id].value


# ---- world, time, camera -------------------------------------------------------------------------------------------
C = CORE + 'Constants.kt'
src('PPM', 32, C, 'ConstVals.PPM', 'game px per tile')
src('VIEW_WIDTH', 16, C, 'ConstVals.VIEW_WIDTH', 'tiles', 'camera view width')
src('VIEW_HEIGHT', 14, C, 'ConstVals.VIEW_HEIGHT', 'tiles', 'camera view height')
src('STANDARD_RESISTANCE_X', 6, C, 'ConstVals.STANDARD_RESISTANCE_X', '1/s',
    "player's default frictionOnSelf.x (velocity *= e^(-f*dt) each world step)")
src('STANDARD_RESISTANCE_Y', 4, C, 'ConstVals.STANDARD_RESISTANCE_Y', '1/s', "player's default frictionOnSelf.y")
src('DEFAULT_PARALLAX_X', 5 / 16, C, 'ConstVals.DEFAULT_PARALLAX_X', 'ratio', 'background scroll per camera px')
src('MAX_HEALTH', 30, C, 'ConstVals.MAX_HEALTH', 'hp', 'enemy health (AbstractHealthEntity uses it)')

P = CORE + 'state/Performance.kt'
src('FPS', 60, P, 'Performance.MEDIUM.fps', 'frames/s', 'the default tier: one game frame = 1/60 s',
    pattern='MEDIUM(60, 1f / 150f)')
src('FIXED_STEP', 1 / 150, P, 'Performance.MEDIUM.fixedStep', 's',
    'WorldSystem steps the physics in fixed steps of 1/150 s with an accumulator: 2 or 3 steps per frame',
    pattern='MEDIUM(60, 1f / 150f)')
src('DEFAULT_PERFORMANCE', 1, 'lwjgl3/src/main/kotlin/com/megaman/maverick/game/lwjgl3/DesktopRunner.kt',
    'DEFAULT_PERFORMANCE', 'flag', 'MEDIUM is the launch default',
    pattern='DEFAULT_PERFORMANCE = Performance.MEDIUM.name')

src('CAMERA_FOCUS_HEIGHT', 1.5, CORE + 'entities/megaman/Megaman.kt', 'standingBodyHeight', 'tiles',
    'camera focus = body bottom center + focus height / 2', pattern='override val standingBodyHeight = MEGAMAN_BODY_HEIGHT')

# ---- blocks --------------------------------------------------------------------------------------------------------
B = CORE + 'entities/blocks/Block.kt'
src('BLOCK_FRICTION_X', 2.5, B, 'Block.STANDARD_FRICTION_X', '1/s',
    'added to the frictionOnSelf.x of a body that a vertical collision pushes out of the block')
src('BLOCK_FRICTION_Y', 0, B, 'Block.STANDARD_FRICTION_Y', '1/s')
src('WOOD_CRATE_SPRITE', 2, CORE + 'entities/blocks/WoodCrate.kt', 'WoodCrate sprite size', 'tiles',
    pattern='.sprite(TAG, GameSprite().also { sprite -> sprite.setSize(2f * ConstVals.PPM) })')

# ---- Mega Man ------------------------------------------------------------------------------------------------------
MV = CORE + 'entities/megaman/constants/MegamanValues.kt'
for _n, _v, _u, _note in (
    ('CLAMP_X', 16, 'tiles/s', 'velocity clamp x'),
    ('CLAMP_Y', 40, 'tiles/s', 'velocity clamp y (max fall speed)'),
    ('RUN_1_SCALAR', 0.75, 'ratio', 'run impulse scale while runTime < RUN_1_TIME (on ground)'),
    ('RUN_1_TIME', 0.1, 's', ''),
    ('RUN_2_SCALAR', 0.9, 'ratio', 'run impulse scale while runTime < RUN_2_TIME (on ground)'),
    ('RUN_2_TIME', 0.25, 's', ''),
    ('RUN_3_SCALAR', 1, 'ratio', ''),
    ('RUN_MAX_SPEED', 6, 'tiles/s', 'no impulse while |vx| >= this'),
    ('RUN_IMPULSE', 40, 'tiles/s^2', 'added once per frame: impulse * frameDelta'),
    ('JUMP_VEL', 25, 'tiles/s', 'vy set on jump start'),
    ('GROUND_GRAVITY', -0.15, 'tiles/s^2', 'while bodyOverGround'),
    ('JUMP_GRAVITY', -30, 'tiles/s^2', 'while the JUMPING behavior is active'),
    ('FALL_GRAVITY', -75, 'tiles/s^2', 'in the air, not jumping'),
    ('DAMAGE_DURATION', 0.5, 's', 'controls locked, "damaged" animation'),
    ('DAMAGE_RECOVERY_TIME', 1.5, 's', 'invincible and flashing after the damage'),
    ('DAMAGE_FLASH_DURATION', 0.05, 's', 'flash toggle interval'),
    ('DMG_X', 8, 'tiles/s', 'knockback vx, away from the damager'),
    ('DMG_Y', 5, 'tiles/s', 'knockback vy'),
    ('BULLET_VEL', 12, 'tiles/s', 'buster trajectory (the Bullet clamp cuts it to 10)'),
    ('SHOOT_ANIM_TIME', 0.3, 's', '"_shoot" animation keys while this runs'),
):
    src('MM_' + _n, _v, MV, 'MegamanValues.' + _n, _u, _note)

MB = CORE + 'entities/megaman/components/BodyComponent.kt'
src('MM_BODY_WIDTH', 1, MB, 'MEGAMAN_BODY_WIDTH', 'tiles')
src('MM_BODY_HEIGHT', 1.5, MB, 'MEGAMAN_BODY_HEIGHT', 'tiles')
MS = CORE + 'entities/megaman/components/SpritesComponent.kt'
src('MM_SPRITE_SIZE', 3, MS, 'MEGAMAN_SPRITE_SIZE', 'tiles', 'square sprite, bottom center on the body bottom center')
src('MM_SPRITE_AIR_OFFSET_Y', -0.25, MS, 'getSpriteYTranslation', 'tiles', 'sprite y shift when not over ground',
    pattern='!bodyOverGround && !isBehaviorActive(BehaviorType.WALL_SLIDING) -> -0.25f')

PB = CORE + 'players/PlayerBody.kt'
src('PB_FEET_SIZE', 0.5, PB, 'feet fixture', 'tiles', 'feet 0.5 x 0.25, centered on the body bottom',
    pattern='GameRectangle().setSize(0.5f * ConstVals.PPM, 0.25f * ConstVals.PPM)')
src('PB_FEET_GRAVITY_HEIGHT', 0.1, PB, 'feet gravity fixture', 'tiles',
    'bodyOverGround = this fixture (width - 0.1, height 0.1, on the body bottom) overlaps a block',
    pattern='GameRectangle().setHeight(0.1f * ConstVals.PPM)')
src('PB_HEAD_SIZE', 0.75, PB, 'head fixture', 'tiles', 'head 0.75 x 0.25 on the body top',
    pattern='GameRectangle().setSize(0.75f * ConstVals.PPM, 0.25f * ConstVals.PPM)')
src('PB_MIN_SPEED', 0.025, PB, 'preProcess', 'tiles/s', 'velocity components below this are set to 0 each step',
    pattern='abs(body.physics.velocity.x) < 0.025f * ConstVals.PPM')
src('PJ_INIT_FRICTION_Y', 1, CORE + 'players/PlayerJump.kt', 'init', '1/s',
    'jump start sets frictionOnSelf.y = 1 for the first world step',
    pattern='player.direction.isVertical() -> player.body.physics.frictionOnSelf.y = 1f')
src('PJ_END_STOPS_VY', 0, CORE + 'entities/megaman/behaviors/JumpBehavior.kt', 'endKeepsFall', 'flag',
    'jump end (A released or vy <= 0) sets vy = 0: variable jump height', pattern='endKeepsFall = false')

MA = CORE + 'entities/megaman/sprites/MegamanAnimationDefs.kt'
src('MM_DEFAULT_FRAME_DUR', 0.125, MA, 'MegamanAnimationDefs.DEFAULT_FRAME_DUR', 's')
src('MM_ANIM_STAND', 1.5, MA, '"stand"', 's', 'stand: 2 frames, 1.5 s then 0.15 s (blink)',
    pattern='"stand" pairTo AnimationDef(2, 1, gdxArrayOf(1.5f, 0.15f))')
src('MM_ANIM_RUN', 0.125, MA, '"run"', 's', 'run: 2x2 frames', pattern='"run" pairTo AnimationDef(2, 2, DEFAULT_FRAME_DUR)')
src('MM_ANIM_RUN_SHOOT', 0.125, MA, '"run_shoot"', 's', pattern='"run_shoot" pairTo AnimationDef(2, 2, DEFAULT_FRAME_DUR)')
src('MM_ANIM_RUN_TRANS', 0.1, MA, '"run_trans"', 's', 'played once before "stand" (buildStandAnimation)',
    pattern='"run_trans" pairTo AnimationDef(duration = 0.1f)')
src('MM_ANIM_DAMAGED', 0.05, MA, '"damaged"', 's', pattern='"damaged" pairTo AnimationDef(3, 1, 0.05f)')
src('MM_ATLAS', 1, CORE + 'assets/TextureAsset.kt', 'TextureAsset.MEGAMAN_BUSTER', 'file', 'Megaman_v3.txt',
    pattern='MEGAMAN_BUSTER("Megaman_v3.txt")')

# ---- buster --------------------------------------------------------------------------------------------------------
BU = CORE + 'entities/projectiles/Bullet.kt'
src('BULLET_CLAMP', 10, BU, 'Bullet.CLAMP', 'tiles/s', 'velocity clamp: the 12 tiles/s trajectory moves at 10')
src('BULLET_BODY', 0.5, BU, 'Bullet body', 'tiles', '0.5 x 0.35',
    pattern='body.setSize(0.5f * ConstVals.PPM, 0.35f * ConstVals.PPM)')
src('BULLET_SPRITE', 2, BU, 'Bullet sprite', 'tiles', pattern='sprite.setSize(2f * ConstVals.PPM)')
WH = CORE + 'entities/megaman/handlers/MegamanWeaponsHandler.kt'
src('BULLET_SPAWN_X_RUN', 1.75, WH, 'getSpawnPosition', 'tiles', 'x offset from body center while running',
    pattern='megaman.running -> 1.75f')
src('BULLET_SPAWN_X_AIR', 1, WH, 'getSpawnPosition', 'tiles', 'x offset in the air and standing',
    pattern='!megaman.body.isSensing(BodySense.FEET_ON_GROUND) -> 1f')
src('BULLET_SPAWN_Y_AIR', -0.05, WH, 'getSpawnPosition', 'tiles', pattern='!megaman.body.isSensing(BodySense.FEET_ON_GROUND) -> -0.05f')
src('BUSTER_COOLDOWN', 0.1, CORE + 'entities/megaman/weapons/MegamanWeapons.kt', 'MEGA_BUSTER.cooldown', 's',
    pattern='id = "mega_buster",\n        cooldown = 0.1f')
src('BULLET_DMG_MEDIUM', 5, CORE + 'damage/StandardDamageNegotiator.kt', 'MEDIUM_DMG_NEGS[Bullet]', 'hp',
    'MockingByte and MockingBit are Size.MEDIUM', pattern='Bullet::class pairTo dmgNeg(5)')
src('ENEMY_DMG_DURATION', 0.1, CORE + 'entities/contracts/AbstractHealthEntity.kt',
    'AbstractHealthEntity.DEFAULT_DMG_DURATION', 's', 'invincible time of an enemy after a hit')
src('ENEMY_CULL_TIME', 1, CORE + 'entities/contracts/AbstractEnemy.kt', 'AbstractEnemy.DEFAULT_CULL_TIME', 's',
    'an enemy out of the camera this long is destroyed (unless CULL_OUT_OF_BOUNDS is false)')

D = CORE + 'entities/explosions/Disintegration.kt'
src('DISINTEGRATION_DUR', 0.275, D, 'Disintegration.DURATION', 's', 'death puff of an enemy')
src('DISINTEGRATION_ANIM', 0.005, D, 'Disintegration animation', 's', '1x3 frames, 0.005 s each, looping',
    pattern='Animation(region!!, 1, 3, 0.005f, true)')
src('DISINTEGRATION_SIZE', 1, D, 'Disintegration sprite', 'tiles', pattern='sprite.setSize(ConstVals.PPM.toFloat())')

# ---- MockingByte family --------------------------------------------------------------------------------------------
MBY = CORE + 'entities/enemies/MockingByte.kt'
for _n, _v, _u, _note in (
    ('MAX_SPAWNED', 2, 'count', 'canSpawn is false while 2 are alive'),
    ('AWAKEN_DUR', 0.4, 's', ''),
    ('AWAKEN_RADIUS', 8, 'tiles', 'SLEEP -> AWAKEN when a player body overlaps this circle'),
    ('FALL_ASLEEP_DUR', 1, 's', ''),
    ('LEAVE_NEST_DUR', 0.2, 's', ''),
    ('ENTER_NEST_DUR', 0.2, 's', 'declared; RETURN_TO_NEST goes straight to FALL_ASLEEP'),
    ('RISE_DUR', 1, 's', 'RISE ends at the target or after this, whichever is first'),
    ('MIN_RISE_SPEED', 1, 'tiles/s', 'eased: min at the ends, max at the midpoint'),
    ('MAX_RISE_SPEED', 8, 'tiles/s', ''),
    ('HOVER_DELAY', 0.5, 's', 'still time before each hover glide'),
    ('HOVER_MIN_SPEED', 4, 'tiles/s', ''),
    ('HOVER_MAX_SPEED', 12, 'tiles/s', ''),
    ('HOVER_DROP_EGG_INDEX', 1, 'index', 'the egg drops on the 1st hover'),
    ('HOVER_DROP_EGG_TIME', 0.1, 's', 'into the hover delay'),
    ('HOVER_TIMES_BEFORE_DIVE', 3, 'count', ''),
    ('DROP_EGG_COOLDOWN', 0.5, 's', 'pauses the hover delay after the egg drop'),
    ('DIVE_DELAY', 0.5, 's', 'aim time ("dive1")'),
    ('DIVE_SPEED', 12, 'tiles/s', 'straight line at the player center'),
    ('DIVE_OUT_OF_BOUNDS_DUR', 1, 's', 'time off camera before it picks a nest'),
):
    src('MBY_' + _n, _v, MBY, 'MockingByte.' + _n, _u, _note)
src('MBY_BODY', 1, MBY, 'MockingByte body', 'tiles', '1 x 1, ABSTRACT (no block collision)',
    pattern='body.setSize(ConstVals.PPM.toFloat())')
src('MBY_SPRITE', 1.5, MBY, 'MockingByte sprite', 'tiles', 'bottom center on the body; -0.25 tile while flying',
    pattern='sprite.setSize(1.5f * ConstVals.PPM)')
src('MBY_SPRITE_FLY_OFFSET', -0.25, MBY, 'sprite preProcess', 'tiles', pattern='sprite.translate(0f, -0.25f * ConstVals.PPM)')
src('MBY_RISE_START_SHIFT', 0.5, MBY, 'onChangeState RISE', 'tiles', 'body jumps up 0.5 tile when RISE starts',
    pattern='body.translate(0f, 0.5f * ConstVals.PPM)')
src('MBY_REACH_EPSILON', 0.25, MBY, 'reached target', 'tiles', 'epsilonEquals on x and y',
    pattern='epsilonEquals(targetPosition, 0.25f * ConstVals.PPM)')
src('MBY_EGG_SPAWN_OFFSET', -0.5, MBY, 'dropEgg', 'tiles', 'egg center = body center - 0.5 tile',
    pattern='body.getCenter().sub(0f, 0.5f * ConstVals.PPM)')
for _k, _p in (('AWAKEN', '"awaken" pairTo AnimationDef(2, 2, 0.1f, false)'),
               ('FALL_ASLEEP', '"fall_asleep" pairTo AnimationDef(3, 1, 0.1f, false)'),
               ('LEAVE_NEST', '"leave_nest" pairTo AnimationDef(2, 1, 0.1f, false)'),
               ('RETURN', '"return_to_nest" pairTo AnimationDef(2, 1, 0.1f, true)'),
               ('RISE', '"rise" pairTo AnimationDef(2, 1, 0.1f, true)'),
               ('HOVER', '"hover" pairTo AnimationDef(2, 1, 0.1f, true)')):
    src('MBY_ANIM_' + _k, 0.1, MBY, 'MockingByte.animDefs', 's', pattern=_p)

N = CORE + 'entities/decorations/MockingByteNest.kt'
src('NEST_DEFAULT_RISE', 2, N, 'MockingByteNest.DEFAULT_RISE_AMOUNT', 'tiles', 'the Tiled property `rise` overrides it')
src('NEST_SPRITE', 1.5, N, 'MockingByteNest sprite', 'tiles', 'bottom center on the nest point',
    pattern='sprite.setSize(1.5f * ConstVals.PPM)')

E = CORE + 'entities/projectiles/MockingByteEgg.kt'
src('EGG_GRAVITY', -22.5, E, 'MockingByteEgg.GRAVITY', 'tiles/s^2', 'no friction, no clamp')
src('EGG_BODY', 0.5, E, 'MockingByteEgg body', 'tiles', pattern='body.setSize(0.5f * ConstVals.PPM)')
src('EGG_SPRITE', 1.5, E, 'MockingByteEgg sprite', 'tiles', pattern='sprite.setSize(1.5f * ConstVals.PPM)')
src('EGG_PIECES', 5, E, 'MockingByteEggShatter.PIECES', 'count')
src('EGG_PIECE_IMPULSES', 2, E, 'MockingByteEggShatter.IMPULSES', 'tiles/s',
    '(-2,0.5) (-1,1) (0,2) (1,1) (2,0.5)', pattern='Vector2(-2f, 0.5f),\n            Vector2(-1f, 1f),\n            Vector2(0f, 2f),\n            Vector2(1f, 1f),\n            Vector2(2f, 0.5f)')
src('EGG_PIECE_GRAVITY', -22.5, E, 'MockingByteEggShatter.GRAVITY', 'tiles/s^2',
    pattern='body.setSize(0.25f * ConstVals.PPM)\n        body.physics.applyFrictionX = false\n        body.physics.applyFrictionY = false\n        body.physics.gravity.y = GRAVITY * ConstVals.PPM')
src('EGG_ONE_WAY_PASS', 1, CORE + 'entities/blocks/CollideDownOnlyBlock.kt', 'FixtureLabel.NO_PROJECTILE_COLLISION',
    'flag', 'eggs and bullets pass through one-way blocks', pattern='FixtureLabel.NO_PROJECTILE_COLLISION')

BI = CORE + 'entities/enemies/MockingBit.kt'
src('BIT_SPEED', 8, BI, 'MockingBit.SPEED', 'tiles/s', 'straight at the player center at spawn; no block collision')
src('BIT_BODY', 0.25, BI, 'MockingBit body', 'tiles', pattern='body.setSize(0.25f * ConstVals.PPM)')
src('BIT_SPRITE', 1.5, BI, 'MockingBit sprite', 'tiles', pattern='sprite.setSize(1.5f * ConstVals.PPM)')
src('BIT_ANIM_SPIN', 0.1, BI, 'MockingBit "spin"', 's', pattern='"spin" pairTo AnimationDef(2, 1, 0.1f, true)')

# ---- Mega Man: water, swim, stun ----------------------------------------------------------------------------------
for _n, _v, _u, _note in (
    ('WATER_RUN_MAX_SPEED_SCALAR', 0.5, 'ratio', 'maxRunSpeed: RUN_MAX_SPEED x this while IN_WATER (Run.kt)'),
    ('WATER_GRAVITY_SCALAR', 0.5, 'ratio', 'gravityScalar while IN_WATER (PlayerBody water listener)'),
    ('WATER_GRAVITY', -37.5, 'tiles/s^2', 'gravity while IN_WATER (before ground/jump/fall), x the scalar: -18.75'),
    ('SWIM_VEL_Y', 18, 'tiles/s', 'a stroke ADDS this to vy (PlayerSwim init)'),
    ('SWIM_TIMER', 0.25, 's', 'SWIMMING stays active this long; a new stroke needs a new A press'),
    ('STUN_DUR', 0.25, 's', 'default stun; a STUN_PLAYER event may give its own duration'),
    ('STUN_IMPULSE_X', 2.5, 'tiles/s', 'vx = this x -facing on stun (backwards)'),
    ('STUN_IMPULSE_Y', 2, 'tiles/s', 'vy on stun'),
):
    src('MM_' + _n, _v, MV, 'MegamanValues.' + _n, _u, _note)
src('MM_ANIM_SWIM', 1, MA, '"swim"', 'frames', 'shown only while SWIMMING (0.25 s per stroke)',
    pattern='"swim" pairTo AnimationDef()')
src('MM_ANIM_STUNNED', 0.05, MA, '"stunned"', 's', '2x1 frames', pattern='"stunned" pairTo AnimationDef(2, 1, 0.05f)')
src('PB_WATER_ENTRY_STOP', 0, PB, 'water listener BEGIN', 'flag', 'entering water from dry sets vy = 0',
    pattern='if (player.direction.isVertical()) body.physics.velocity.y = 0f')
src('PB_NO_STICK_IN_WATER', 1, PB, 'feet STICK_TO_BLOCK', 'flag', 'feet are not carried by a moving block in water',
    pattern='feetFixture.setReceiver(Receivers.STICK_TO_BLOCK) { _, _ -> !body.isSensing(BodySense.IN_WATER) }')
src('PA_SWIM_TASK', 1, CORE + 'players/PlayerAButton.kt', 'aButtonTaskOnWater', 'flag',
    'in water with the feet off the ground, A becomes SWIM; a feet-block contact sets JUMP (Megaman.kt)',
    pattern='!body.isSensing(BodySense.FEET_ON_GROUND) && !isBehaviorActive(BehaviorType.WALL_SLIDING)')
src('STUN_ONLY_GROUNDED', 1, CORE + 'entities/state/StunComponent.kt', 'StunComponent.update', 'flag',
    'the stun timer runs only while the feet are on the ground', pattern='if (grounded) timer.update(delta)')
src('STUN_IF_ON_SURFACE', 1, CORE + 'entities/state/Stuns.kt', 'onStunPlayerEvent', 'flag',
    'STUN_BOUNCE_IF_ON_SURFACE skips a player who is not on a surface',
    pattern='if (stunType == StunType.STUN_BOUNCE_IF_ON_SURFACE && !stun.onSurface())')

# ---- camera shake (engine CameraShake, the unit is PPM) ------------------------------------------------------------
CS = ENGINE + 'camera/CameraShake.kt'
src('CAM_SHAKE_TOGGLE', 1, CS, 'CameraShake.update', 'flag',
    'each interval the camera moves by +(x, y) * unit, then back by -(x, y) * unit',
    pattern='camera.position.x += shakeX * unit')
src('CAM_SHAKE_UNIT', 32, CORE + 'screens/levels/MegaLevelScreen.kt', 'CameraShake(ConstVals.PPM)', 'px',
    pattern='cameraShake = CameraShake(ConstVals.PPM.toFloat())')

# ---- Water + Splash ------------------------------------------------------------------------------------------------
WA = CORE + 'entities/special/Water.kt'
src('WATER_ANIM', 0.1, WA, 'SPRITE_DEFS surface', 's', '2x2 frames per surface sprite, 0.1 s',
    pattern='"surface_waves_outline" pairTo WaterSpriteDef(\n                AnimationDef(2, 2, 0.1f), DrawingPriority(DrawingSection.FOREGROUND, 20), 1f')
src('WATER_UNDER_ALPHA', 0.2, WA, 'SPRITE_DEFS under', 'alpha', 'FOREGROUND 10, translucent overlay',
    pattern='"under" pairTo WaterSpriteDef(\n                AnimationDef(), DrawingPriority(DrawingSection.FOREGROUND, 10), 0.2f')
SP = CORE + 'entities/decorations/Splash.kt'
src('SPLASH_CULL_TIME', 0.375, SP, 'Splash.CULL_TIME', 's')
src('SPLASH_ANIM', 0.075, SP, 'Splash animation', 's', '1x5 frames, 0.075 s, once',
    pattern='Animation(regions[t.name], 1, 5, 0.075f, false)')
src('SPLASH_SIZE', 2, SP, 'SplashType.BLUE size', 'tiles',
    pattern='BLUE(0.5f, DrawingSection.PLAYGROUND, -1, 2f * ConstVals.PPM, "Water/Splash_v2")')
src('SPLASH_PER_TILE', 1, SP, 'splashOnWaterSurface', 'count', 'one splash per tile of the splasher width',
    pattern='val numSplashes = ceil(splasher.getWidth() / ConstVals.PPM).toInt()')

# ---- SpringBouncer -------------------------------------------------------------------------------------------------
SB = CORE + 'entities/special/SpringBouncer.kt'
src('SPRING_BOUNCE_DUR', 0.5, SB, 'SpringBouncer.BOUNCE_DUR', 's', 'bounce animation time')
SBF = CORE + 'entities/special/SpringBounce.kt'
src('SPRING_BOUNCE_IMPULSE', 25, SBF, 'SPRING_BOUNCE_IMPULSE', 'tiles/s', 'UP: vy SET, vx ADD 0')
src('SPRING_UP_X2', 2, SBF, 'springBounce()', 'ratio', 'UP held doubles the impulse (then CLAMP_Y 40 cuts 50)',
    pattern='impulse.forceY *= 2f')
src('SPRING_ANIM', 0.05, SB, '"bounce" animation', 's', '1x5 frames, looping while a bounce timer runs',
    pattern='"bounce" pairTo Animation(regions["bounce"], 1, 5, 0.05f, true)')
src('BOUNCER_RULE_BEGIN', 1, CORE + 'world/contacts/MegaContactRules.kt', 'ContactRuleIds.BOUNCER', 'flag',
    'the bounce runs on BEGIN of BOUNCER vs BODY/FEET/HEAD/SIDE',
    pattern='sets(ContactRuleIds.BOUNCER, setOf(BOUNCER), setOf(BODY, FEET, HEAD, SIDE), BouncerRule, BEGIN)')
src('BOUNCE_ENDS_SWIM', 1, PB, 'PLAYER_BEHAVIORS_TO_END_ON_BOUNCE', 'flag', 'a bounce ends swim, slide, etc. (not JUMPING)',
    pattern='BehaviorType.SWIMMING,\n    BehaviorType.JETPACKING')

# ---- FeetRiseSinkBlock ---------------------------------------------------------------------------------------------
FR = CORE + 'entities/blocks/FeetRiseSinkBlock.kt'
src('FRS_MOVE', 1, FR, 'preProcess MOVE', 'flag', 'feet on it: vy = fall until minY; none: vy = rise until maxY',
    pattern='body.getY() > minY -> body.physics.velocity.y = fallingSpeed * ConstVals.PPM')
src('FRS_LISTEN', 1, FR, 'shouldListenToFeet', 'flag', 'only players and PushableBlock weigh it down',
    pattern='entity.asPlayer != null || entity is PushableBlock')
src('BLOCK_SELF_FRICTION', 1, ENGINE + 'world/body/PhysicsData.kt', 'PhysicsData.frictionOnSelf', '1/s',
    'default friction of every body (a moving block too)', pattern='var frictionOnSelf: Vector2 = Vector2(1f, 1f)')
src('FEET_STICK', 1, CORE + 'world/contacts/rules/FeetBlockRule.kt', 'FeetBlockRule', 'flag',
    'feet on a moving block are translated by its position delta (unless STICK_TO_BLOCK says no)',
    pattern='val posDelta = blockFixture.getBody().getPositionDelta()')

# ---- CanonHopper ---------------------------------------------------------------------------------------------------
CH = CORE + 'entities/enemies/CanonHopper.kt'
for _n, _v, _u, _note in (
    ('STAND_DUR', 1, 's', 'STAND, faces the player'),
    ('SHOOT_TIME', 0.5, 's', 'the shot inside STAND'),
    ('GRAVITY', 22.5, 'tiles/s^2', 'downward, in the air (StandardGravity); no friction'),
    ('GROUND_GRAVITY', 1.5, 'tiles/s^2', 'downward, feet on ground (StandardGravity)'),
    ('BULLET_SPEED', 10, 'tiles/s', 'enemy Bullet trajectory'),
    ('JUMP_X', 5, 'tiles/s', 'HOP: vx = this x facing'),
    ('JUMP_Y', 8, 'tiles/s', 'HOP: vy'),
):
    src('CH_' + _n, _v, CH, 'CanonHopper.' + _n, _u, _note)
src('CH_BODY_W', 1.5, CH, 'CanonHopper body', 'tiles', '1.5 x 1', pattern='body.setSize(1.5f * ConstVals.PPM, ConstVals.PPM.toFloat())')
src('CH_FEET_W', 1.25, CH, 'feet fixture', 'tiles', '1.25 x 0.1 on the body bottom',
    pattern='Fixture(body, FixtureType.FEET, GameRectangle().setSize(1.25f * ConstVals.PPM, 0.1f * ConstVals.PPM))')
src('CH_SPRITE', 2, CH, 'CanonHopper sprite', 'tiles', 'STAND bottom center, HOP center',
    pattern='sprite.setSize(2f * ConstVals.PPM)')
src('CH_SHOT_OFFSET', 0.75, CH, 'shoot()', 'tiles', 'spawn = center + (0.75 x facing, 0.25)',
    pattern='body.getCenter().add(0.75f * ConstVals.PPM * facing.value, 0.25f * ConstVals.PPM)')
src('CH_LAND_STOPS_X', 1, CH, 'preProcess', 'flag', 'vy <= 0 and feet on ground (not mud): vx = 0',
    pattern='if (body.physics.velocity.y <= 0f && body.isSensing(BodySense.FEET_ON_GROUND) && !isOnMud())\n                body.physics.velocity.x = 0f')
src('BULLET_DMG_SMALL', 15, CORE + 'damage/StandardDamageNegotiator.kt', 'SMALL_DMG_NEGS[Bullet]', 'hp',
    'CanonHopper is Size.SMALL: two buster shots', pattern='SMALL_DMG_NEGS = objectMapOf<KClass<out IDamagerEntity>, DamageNegotiation>(\n            Bullet::class pairTo dmgNeg(15)')

# ---- values that spec entities reuse from shipped code (cited by the spec files) -----------------------------------
src('MINI_BOSS_DMG_DURATION', 0.5, CORE + 'entities/contracts/AbstractBoss.kt',
    'AbstractBoss.DEFAULT_MINI_BOSS_DMG_DURATION', 's', 'hit invulnerability of a mini boss')
MH = CORE + 'entities/bosses/MoonHead.kt'
src('MOONHEAD_SHAKE_DUR', 0.5, MH, 'MoonHead.SLAM_SHAKE_DUR', 's')
src('MOONHEAD_SHAKE_INTERVAL', 0.1, MH, 'MoonHead.SLAM_SHAKE_INTERVAL', 's')
src('MOONHEAD_SHAKE_X', 0.001, MH, 'MoonHead.SLAM_SHAKE_X', 'PPM', 'x PPM in the event, x PPM again in CameraShake: 1 px')
src('MOONHEAD_SHAKE_Y', 0.005, MH, 'MoonHead.SLAM_SHAKE_Y', 'PPM', '5 px')
src('MOONHEAD_STUN_DUR', 0.5, MH, 'MoonHead.SLAM_STUN_DUR', 's', 'STUN_BOUNCE_IF_ON_SURFACE')
