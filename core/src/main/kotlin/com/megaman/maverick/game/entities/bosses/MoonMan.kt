package com.megaman.maverick.game.entities.bosses

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.OrderedSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.UtilMethods
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.GamePair
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.direction
import com.maverick.game.engine.state.StateMachine
import com.maverick.game.engine.state.StateMachineBuilder
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.damage.dmgNeg
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.state.BossPhase
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractBoss
import com.megaman.maverick.game.entities.contracts.IScalableGravityEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.GravitySwitchAura
import com.megaman.maverick.game.entities.projectiles.Asteroid
import com.megaman.maverick.game.entities.projectiles.MoonScythe
import com.megaman.maverick.game.entities.projectiles.PreciousGem
import com.megaman.maverick.game.entities.projectiles.SharpStar
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.levels.MaverickLevels
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.MegaUtilMethods
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.toGameRectangle
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*
import kotlin.math.abs

// In game, Moon Man's name has been changed to Lunar Man. Keeping his class name here as Moon Man to avoid having to
// make many changes throughout existing code & maps.
class MoonMan(services: MegaServices) : AbstractBoss(services), IAnimatedEntity, IScalableGravityEntity, IFaceable,
    IDirectional {

    companion object {
        const val TAG = "MoonMan"

        const val SPRITE_SIZE = 3f

        // if false, Gravity Man's direction rotation will never change
        private const val CHANGE_GRAVITY = false

        private const val BODY_WIDTH = 1.25f
        private const val BODY_HEIGHT = 1.75f

        private const val JUMP_IMPULSE_Y = 10f
        private const val JUMP_MAX_IMPULSE_X = 8f
        private const val JUMP_MIN_HORIZONTAL_SCALAR = 0.5f
        private const val JUMP_MAX_HORIZONTAL_SCALAR = 0.75f
        private const val JUMP_HORIZONTAL_SCALAR_DENOMINATOR = 8

        private const val GRAVITY = 37.5f
        private const val GROUND_GRAVITY = 1.5f
        private const val DEFAULT_GRAVITY_SCALAR = 0.25f
        private const val DEFAULT_FRICTION_X = 6f
        private const val DEFAULT_FRICTION_Y = 1.015f

        private const val INIT_DUR = 0.3f
        private const val STAND_DUR = 0.5f
        private const val SPAWN_ASTEROID_MIN_DELAY = 1f
        private const val SPAWN_ASTEROID_MAX_DELAY = 1f
        private const val THROW_ASTEROID_DELAY = 0.75f
        private const val ASTEROIDS_END_DUR = 1f

        private const val GRAVITY_CHANGE_BEGIN_DUR = 0.3f
        private const val GRAVITY_CHANGE_CONTINUE_DUR = 1.2f
        private const val GRAVITY_CHANGE_END_DUR = ConstVals.GAME_CAM_ROTATE_TIME

        private const val GRAVITY_CHANGE_DELAY_DUR = 2.5f
        private const val GRAVITY_CHANGE_DELAY_DUR_HARD = 1f
        private const val GRAVITY_CHANGE_START_CHANCE = 0.25f
        private const val GRAVITY_CHANGE_CHANGE_DELTA = 0.25f

        private const val ASTEROIDS_TO_SPAWN = 3
        private const val ASTEROIDS_TO_SPAWN_HARD = 4
        private const val ASTEROID_MIN_SPEED = 10f
        private const val ASTEROID_MAX_SPEED = 12f
        private const val ASTEROID_SCALAR = 0.75f

        private const val SHARP_STAR_MIN_SPEED = 8f
        private const val SHARP_STAR_MAX_SPEED = 10f
        private const val SHARP_STAR_MOVEMENT_SCALAR = 0.75f

        private const val MOON_SCYTHE_SPEED = 8f
        private const val MOON_SCYTHE_SPEED_HARD = 10f
        private const val MOON_SCYTHE_MOVEMENT_SCALAR = 0.75f
        private val MOON_SCYTHE_DEG_OFFSETS = gdxArrayOf(10f, 40f, 70f)
        private val MOON_SCYTHE_DEG_OFFSETS_HARD = gdxArrayOf(10f, 30f, 50f, 70f)

        private val STAND_SHOOT_DURS = gdxArrayOf(0.5f, 0.5f, 1f, 0.5f, 1f, 0.5f, 0.6f)
        private val SHOOT_KEYS = kotlin.Array(STAND_SHOOT_DURS.size + 1) { "shoot_$it" }
        private val GRAVITY_CHANGE_TIMER_KEYS = ProcessState.entries.map { "gravity_change_${it.name.lowercase()}" }
        private val STATE_KEYS = MoonManState.entries.map { it.name.lowercase() }.toTypedArray()

        private val ANIM_DEFS = orderedMapOf<String, AnimationDef>(
            "defeated" pairTo AnimationDef(2, 2, 0.1f),
            "gravity_change_begin" pairTo AnimationDef(3, duration = 0.1f, loop = false),
            "gravity_change_continue" pairTo AnimationDef(2, 2, 0.1f),
            "gravity_change_end" pairTo AnimationDef(),
            "jump" pairTo AnimationDef(),
            "jump_land" pairTo AnimationDef(2, duration = 0.1f, loop = false),
            "shoot_0" pairTo AnimationDef(2, 2, 0.1f, false),
            "shoot_1" pairTo AnimationDef(3, duration = 0.1f, loop = false),
            "shoot_2" pairTo AnimationDef(3, duration = 0.1f),
            "shoot_3" pairTo AnimationDef(2, duration = 0.1f, loop = false),
            "shoot_4" pairTo AnimationDef(3, duration = 0.1f),
            "shoot_5" pairTo AnimationDef(),
            "shoot_6" pairTo AnimationDef(2, 2, 0.1f, false),
            "throw_asteroids" pairTo AnimationDef(2, 2, duration = 0.1f),
            "stand" pairTo AnimationDef(2, 1, gdxArrayOf(0.3f, 0.1f))
        )

        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class MoonManState { INIT, STAND, JUMP, THROW_ASTEROIDS, GRAVITY_CHANGE }

    override lateinit var facing: Facing
    override var direction: Direction
        get() = body.direction
        set(value) {
            if (CHANGE_GRAVITY) body.direction = value
        }
    override var gravityScalar = 1f

    private lateinit var stateMachine: StateMachine<MoonManState>
    private val currentState: MoonManState
        get() = stateMachine.getCurrentElement()

    private val timers = ObjectMap<String, Timer>()

    private val canActivateGravityChange: Boolean
        get() = timers["gravity_change_delay"].isFinished()
    private lateinit var gravityChangeState: ProcessState
    private lateinit var currentGravityChangeDir: Direction
    private var gravityChangeChance = 0f

    private var shootIndex = 0
    private var standIndex = 0
    private var jumpIndex = 0

    private val asteroidSpawnBounds = GameRectangle()
    private val asteroidsToThrow = Array<GamePair<Asteroid, Timer>>()
    private var asteroidsSpawned = 0

    private val scythes = OrderedSet<MoonScythe>()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.BOSSES_2.source)
            ANIM_DEFS.keys().forEach { key ->
                val atlasKey = "${TAG}/${key}"
                when {
                    key.contains("shoot") -> {
                        val index = key.split("_")[1].toInt()
                        val shootKey = "${TAG}/shoot"
                        val region = atlas.findRegion(shootKey, index)
                        regions.put(key, region)
                    }
                    else -> {
                        val region = atlas.findRegion(atlasKey)
                        regions.put(key, region)
                    }
                }
            }
        }
        super.init()
        addComponent(defineAnimationsComponent())
        stateMachine = buildStateMachine()
        damageOverrides.put(PreciousGem::class, dmgNeg(3))
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        body.setCenter(spawn)

        stateMachine.reset()

        buildTimers()
        timers.forEach { it.value.reset() }

        FacingUtils.setFacingOf(this)

        shootIndex = 0
        standIndex = 0
        jumpIndex = 0

        asteroidsSpawned = 0
        asteroidSpawnBounds.set(
            spawnProps.get(
                Asteroid.TAG.lowercase(),
                RectangleMapObject::class
            )!!.rectangle.toGameRectangle()
        )

        gravityChangeState = ProcessState.BEGIN

        val direction = targetPlayer.direction
        this.direction = direction
        currentGravityChangeDir = direction

        gravityScalar = if (services.levelState.currentLevel!! == MaverickLevels.MOON_MAN)
            spawnProps.getOrDefault("${ConstKeys.GRAVITY}_${ConstKeys.SCALAR}", DEFAULT_GRAVITY_SCALAR, Float::class)
        else 1f

        body.physics.gravityOn = true

        scythes.clear()
    }

    override fun isReady(delta: Float) = timers[ConstKeys.INIT].isFinished()

    override fun onReady() {
        GameLogger.debug(TAG, "onReady()")
        super.onReady()
    }

    override fun onDefeated(delta: Float) {
        GameLogger.debug(TAG, "onDefeated()")
        super.onDefeated(delta)

        asteroidsToThrow.forEach { it.first.destroy() }
        asteroidsToThrow.clear()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()

        asteroidsToThrow.forEach { it.first.destroy() }
        asteroidsToThrow.clear()
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            val scytheIter = scythes.iterator()
            while (scytheIter.hasNext) {
                val scythe = scytheIter.next()
                if (!scythe.existenceState.liveAfterUpdate) scytheIter.remove()
            }

            if (bossComponent.phase == BossPhase.INTRO) return@add

            if (defeated) {
                body.physics.velocity.setZero()
                body.physics.gravityOn = false
                explodeOnDefeat(delta)
                return@add
            }

            FacingUtils.setFacingOf(this)

            if (currentState != MoonManState.GRAVITY_CHANGE) {
                val gravityChangeDelayTimer = timers["gravity_change_delay"]
                gravityChangeDelayTimer.update(delta)

                if (gravityChangeDelayTimer.isJustFinished()) gravityChangeChance = GRAVITY_CHANGE_START_CHANCE
                else if (gravityChangeDelayTimer.isFinished()) {
                    gravityChangeChance += GRAVITY_CHANGE_CHANGE_DELTA * delta
                    if (gravityChangeChance > 1f) gravityChangeChance = 1f
                }
            }

            val iter = asteroidsToThrow.iterator()
            while (iter.hasNext()) {
                val (asteroid, throwTimer) = iter.next()

                throwTimer.update(delta)

                if (throwTimer.isFinished()) {
                    val speed = UtilMethods.interpolate(ASTEROID_MAX_SPEED, ASTEROID_MIN_SPEED, getHealthRatio())

                    val impulse = targetPlayer.body.getCenter()
                        .sub(asteroid.body.getCenter())
                        .nor().scl(speed * ConstVals.PPM)

                    if (services.levelState.currentLevel!! == MaverickLevels.MOON_MAN)
                        impulse.scl(ASTEROID_SCALAR)

                    asteroid.impulse.set(impulse)

                    iter.remove()
                }
            }

            when (currentState) {
                MoonManState.INIT, MoonManState.STAND -> {
                    if (!body.isSensing(BodySense.FEET_ON_GROUND)) return@add

                    if (currentState == MoonManState.STAND &&
                        shootIndex < STAND_SHOOT_DURS.size &&
                        canShootInStandState()
                    ) {
                        val timer = timers[SHOOT_KEYS[shootIndex]]
                        timer.update(delta)
                        if (timer.isFinished()) {
                            timer.reset()
                            shootIndex++
                        }
                        return@add
                    }

                    val timerKey = currentState.name.lowercase()
                    val timer = timers[timerKey]
                    timer.update(delta)

                    if (timer.isFinished() ||
                        (canShootInStandState() && shootIndex >= STAND_SHOOT_DURS.size && scythes.isEmpty)
                    )
                        stateMachine.next()
                }
                MoonManState.JUMP -> if (shouldGoToStandState()) stateMachine.next()
                MoonManState.THROW_ASTEROIDS -> {
                    val max = when (services.gameState.getDifficultyMode()) {
                        DifficultyMode.HARD -> ASTEROIDS_TO_SPAWN_HARD
                        else -> ASTEROIDS_TO_SPAWN
                    }

                    if (asteroidsSpawned < max) {
                        val timer = timers["spawn_asteroid_delay"]
                        timer.update(delta)
                        if (timer.isFinished()) {
                            spawnAsteroid()
                            asteroidsSpawned++
                            timer.reset()
                        }
                    } else {
                        val timer = timers["spawn_asteroids_end"]
                        timer.update(delta)
                        if (timer.isFinished()) {
                            timer.reset()
                            stateMachine.next()
                        }
                    }
                }
                MoonManState.GRAVITY_CHANGE -> {
                    val timer = timers[GRAVITY_CHANGE_TIMER_KEYS[gravityChangeState.ordinal]]
                    timer.update(delta)
                    if (timer.isFinished()) {
                        timer.reset()

                        when (gravityChangeState) {
                            ProcessState.END -> {
                                gravityChangeState = ProcessState.BEGIN
                                direction = currentGravityChangeDir

                                val next = stateMachine.next()
                                GameLogger.debug(TAG, "update(): GRAVITY_CHANGE: end state, go to next=$next")
                            }
                            else -> {
                                GameLogger.debug(TAG, "update(): GRAVITY_CHANGE: current=$gravityChangeState")
                                val ordinal = gravityChangeState.ordinal + 1
                                gravityChangeState = ProcessState.entries[ordinal]
                                GameLogger.debug(TAG, "update(): GRAVITY_CHANGE: next=$gravityChangeState")

                                if (gravityChangeState == ProcessState.END) activateGravityChange()
                            }
                        }
                    }
                }
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.physics.receiveFrictionY = false
        body.physics.defaultFrictionOnSelf.x = DEFAULT_FRICTION_X
        body.physics.defaultFrictionOnSelf.y = DEFAULT_FRICTION_Y
        body.setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM)

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val feetFixture =
            Fixture(body, FixtureType.FEET, GameRectangle().setSize(0.75f * ConstVals.PPM, 0.2f * ConstVals.PPM))
        feetFixture.offsetFromBodyAttachment.y = -BODY_HEIGHT * ConstVals.PPM / 2f
        body.addFixture(feetFixture)
        debugShapes.add { feetFixture }

        val headFixture =
            Fixture(body, FixtureType.HEAD, GameRectangle().setSize(ConstVals.PPM.toFloat(), 0.2f * ConstVals.PPM))
        headFixture.offsetFromBodyAttachment.y = BODY_HEIGHT * ConstVals.PPM / 2f
        body.addFixture(headFixture)
        debugShapes.add { headFixture }

        val leftFixture =
            Fixture(body, FixtureType.SIDE, GameRectangle().setSize(0.1f * ConstVals.PPM, ConstVals.PPM.toFloat()))
        leftFixture.putProperty(ConstKeys.SIDE, ConstKeys.LEFT)
        leftFixture.offsetFromBodyAttachment.x = -BODY_WIDTH * ConstVals.PPM / 2f
        body.addFixture(leftFixture)
        debugShapes.add { leftFixture }

        val rightFixture =
            Fixture(body, FixtureType.SIDE, GameRectangle().setSize(0.1f * ConstVals.PPM, ConstVals.PPM.toFloat()))
        rightFixture.offsetFromBodyAttachment.x = BODY_WIDTH * ConstVals.PPM / 2f
        rightFixture.putProperty(ConstKeys.SIDE, ConstKeys.RIGHT)
        body.addFixture(rightFixture)
        debugShapes.add { rightFixture }

        body.preProcess.put(ConstKeys.DEFAULT) {
            if (body.isSensing(BodySense.HEAD_TOUCHING_BLOCK)) {
                val velocity = body.physics.velocity
                when (direction) {
                    Direction.UP -> if (velocity.y > 0f) velocity.y = 0f
                    Direction.DOWN -> if (velocity.y < 0f) velocity.y = 0f
                    Direction.LEFT -> if (velocity.x < 0f) velocity.x = 0f
                    Direction.RIGHT -> if (velocity.x > 0f) velocity.x = 0f
                }
            }

            val gravity = if (body.isSensing(BodySense.FEET_ON_GROUND)) GROUND_GRAVITY else GRAVITY
            val gravityVec = GameObjectPools.fetch(Vector2::class)
            when (direction) {
                Direction.UP -> gravityVec.set(0f, -gravity)
                Direction.DOWN -> gravityVec.set(0f, gravity)
                Direction.LEFT -> gravityVec.set(-gravity, 0f)
                Direction.RIGHT -> gravityVec.set(gravity, 0f)
            }.scl(ConstVals.PPM * gravityScalar)
            body.physics.gravity.set(gravityVec)

            body.physics.applyFrictionX = body.isSensing(BodySense.FEET_ON_GROUND)
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(
            this, body, BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        )
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(SPRITE_SIZE * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.setOriginCenter()
            sprite.rotation = direction.rotation

            val position = DirectionPositionMapper.getInvertedPosition(direction)
            sprite.setPosition(body.getPositionPoint(position), position)

            val flipX = if (direction == Direction.UP) isFacing(Facing.LEFT) else isFacing(Facing.RIGHT)
            sprite.setFlip(flipX, false)

            sprite.hidden = damageBlink || services.levelState.roomTransition
        }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = {
            if (defeated) "defeated" else when (currentState) {
                MoonManState.INIT -> if (body.isSensing(BodySense.FEET_ON_GROUND)) "gravity_change_begin" else "jump"
                MoonManState.STAND -> when {
                    body.isSensing(BodySense.FEET_ON_GROUND) ->
                        if (canShootInStandState()) SHOOT_KEYS[shootIndex] else "stand"
                    else -> "jump"
                }
                MoonManState.GRAVITY_CHANGE -> GRAVITY_CHANGE_TIMER_KEYS[gravityChangeState.ordinal]
                else -> STATE_KEYS[currentState.ordinal]
            }
        }
        val animations = ObjectMap<String, IAnimation>()
        ANIM_DEFS.forEach {
            val key = it.key
            val def = it.value
            val region = regions[key] ?: throw IllegalStateException("Region with key=$key is null")
            animations.put(key, Animation(region, def.rows, def.cols, def.durations, def.loop))
        }
        val animator = Animator(keySupplier, animations)
        return AnimationsComponent(this, animator)
    }

    private fun activateGravityChange() {
        currentGravityChangeDir = currentGravityChangeDir.getOpposite()
        // TODO: the swap changes the gravity only while the target player (always Megaman for now) is alive; with
        //  more players, the rule for dead players is for item 047
        if (targetPlayer.existenceState.liveAfterUpdate) services.gravity.set(currentGravityChangeDir)

        gravityChangeChance = 0f
        timers["gravity_change_delay"].reset()

        requestToPlaySound(SoundAsset.LIFT_OFF_SOUND, false)

        val aura = MegaEntityFactory.fetch(GravitySwitchAura::class)!!
        aura.spawn(props(ConstKeys.POSITION pairTo body.getCenter()))

        GameLogger.debug(TAG, "activateGravityChange(): gravity=$currentGravityChangeDir")
    }

    private fun jump(target: Vector2) {
        var jumpImpulseY = JUMP_IMPULSE_Y * ConstVals.PPM
        if (direction == Direction.DOWN) jumpImpulseY *= -1f

        val yDiff = abs(targetPlayer.body.getY() - body.getY())
        val horizontalScalar = (yDiff / (JUMP_HORIZONTAL_SCALAR_DENOMINATOR * ConstVals.PPM))
            .coerceIn(JUMP_MIN_HORIZONTAL_SCALAR, JUMP_MAX_HORIZONTAL_SCALAR)
        val impulse = MegaUtilMethods.calculateJumpImpulse(
            body.getCenter(),
            target,
            jumpImpulseY,
            horizontalScalar = horizontalScalar
        )
        impulse.x = impulse.x.coerceIn(-JUMP_MAX_IMPULSE_X * ConstVals.PPM, JUMP_MAX_IMPULSE_X * ConstVals.PPM)

        body.physics.velocity.set(impulse.x, impulse.y)
    }

    private fun onChangeState(current: MoonManState, previous: MoonManState) {
        when (previous) {
            MoonManState.STAND -> {
                standIndex++
                GameLogger.debug(TAG, "onChangeState(): increment standIndex=$standIndex")
            }
            MoonManState.JUMP -> {
                jumpIndex++
                GameLogger.debug(TAG, "onChangeState(): increment jumpIndex=$jumpIndex")
            }
            else -> GameLogger.debug(TAG, "onChangeState(): no action when previous=$previous")
        }

        when (current) {
            MoonManState.STAND -> {
                timers["stand"].reset()
                if (canShootInStandState()) shootIndex = 0
            }
            MoonManState.JUMP -> {
                jump(targetPlayer.body.getCenter())
                if (canShootInJumpState()) shootIndex = 0
            }
            MoonManState.THROW_ASTEROIDS -> {
                val duration =
                    UtilMethods.interpolate(SPAWN_ASTEROID_MIN_DELAY, SPAWN_ASTEROID_MAX_DELAY, getHealthRatio())
                timers["spawn_asteroid_delay"].resetDuration(duration)
                asteroidsSpawned = 0
            }
            MoonManState.GRAVITY_CHANGE -> {
                ProcessState.entries.forEach {
                    val key = "gravity_change_${it.name.lowercase()}"
                    timers[key].reset()
                }
            }
            else -> GameLogger.debug(TAG, "onChangeState(): no action when current=$current")
        }
    }

    private fun buildStateMachine(): StateMachine<MoonManState> {
        val builder = StateMachineBuilder<MoonManState>()
        MoonManState.entries.forEach { builder.state(it.name, it) }
        builder.setOnChangeState(this::onChangeState)
        builder.setTriggerChangeWhenSameElement(false)
        builder.initialState(MoonManState.INIT.name)
            .transition(MoonManState.INIT.name, MoonManState.STAND.name) { bossComponent.phase != BossPhase.ENTRANCE && shouldGoToStandState() }
            .transition(MoonManState.STAND.name, MoonManState.THROW_ASTEROIDS.name) { shouldEnterThrowAsteroidsState() }
            .transition(MoonManState.STAND.name, MoonManState.GRAVITY_CHANGE.name) { shouldEnterGravityChangeState() }
            .transition(MoonManState.STAND.name, MoonManState.JUMP.name) { body.isSensing(BodySense.FEET_ON_GROUND) }
            .transition(MoonManState.GRAVITY_CHANGE.name, MoonManState.STAND.name) { true }
            .transition(MoonManState.THROW_ASTEROIDS.name, MoonManState.STAND.name) { true }
            .transition(MoonManState.JUMP.name, MoonManState.STAND.name) { shouldGoToStandState() }
        return builder.build()
    }

    private fun buildTimers() {
        timers.put("init", Timer(INIT_DUR))
        timers.put("stand", Timer(STAND_DUR))
        timers.put("gravity_change_begin", Timer(GRAVITY_CHANGE_BEGIN_DUR))
        timers.put("gravity_change_continue", Timer(GRAVITY_CHANGE_CONTINUE_DUR))
        timers.put("gravity_change_end", Timer(GRAVITY_CHANGE_END_DUR))
        timers.put(
            "gravity_change_delay", Timer(
                if (services.gameState.getDifficultyMode() == DifficultyMode.HARD) GRAVITY_CHANGE_DELAY_DUR_HARD
                else GRAVITY_CHANGE_DELAY_DUR
            )
        )
        timers.put("spawn_asteroid_delay", Timer(SPAWN_ASTEROID_MAX_DELAY))
        timers.put("spawn_asteroids_end", Timer(ASTEROIDS_END_DUR))

        for (i in 0 until STAND_SHOOT_DURS.size) {
            val key = "shoot_$i"
            val dur = STAND_SHOOT_DURS[i]
            val timer = Timer(dur)
            timer.setRunOnJustFinished(
                when (i) {
                    2 -> this::shootMoonScythe
                    4 -> this::shootStar
                    else -> null
                }
            )
            timers.put(key, timer)
        }
    }

    private fun shouldEnterGravityChangeState(): Boolean {
        if (!canActivateGravityChange || shouldEnterThrowAsteroidsState()) return false
        val randomPercentage = services.random.nextFloat(0f, 1f)
        return randomPercentage < gravityChangeChance
    }

    private fun shouldEnterThrowAsteroidsState() = (standIndex + 1) % 3 == 0

    private fun shouldGoToStandState() = body.isSensing(BodySense.FEET_ON_GROUND) &&
        (if (direction == Direction.UP) body.physics.velocity.y <= 0f else body.physics.velocity.y >= 0f)

    private fun canShootInStandState() = standIndex % 2 == 0

    private fun canShootInJumpState() = (jumpIndex + 1) % 2 == 0

    private fun shootMoonScythe() {
        val scytheOffsets = if (services.gameState.hardMode) MOON_SCYTHE_DEG_OFFSETS_HARD else MOON_SCYTHE_DEG_OFFSETS
        for (i in 0 until scytheOffsets.size) {
            val speed = if (services.gameState.hardMode) MOON_SCYTHE_SPEED_HARD else MOON_SCYTHE_SPEED

            val trajectory = GameObjectPools.fetch(Vector2::class).set(0f, speed * ConstVals.PPM)

            var rotOffset = scytheOffsets[i] * facing.value
            if (direction == Direction.DOWN) rotOffset *= -1f
            val rotation = (if (isFacing(Facing.LEFT)) 90f else 270f) + rotOffset
            trajectory.rotateDeg(rotation)

            val scytheScalar = if (services.levelState.currentLevel!! == MaverickLevels.MOON_MAN)
                MOON_SCYTHE_MOVEMENT_SCALAR else 1f

            val scythe = MegaEntityFactory.fetch(MoonScythe::class)!!
            scythe.spawn(
                props(
                    ConstKeys.POSITION pairTo body.getCenter().add(0.5f * ConstVals.PPM * facing.value, 0f),
                    "${ConstKeys.MOVEMENT}_${ConstKeys.SCALAR}" pairTo scytheScalar,
                    ConstKeys.TRAJECTORY pairTo trajectory,
                    ConstKeys.ROTATION pairTo rotation,
                    ConstKeys.FADE pairTo false,
                    ConstKeys.OWNER pairTo this
                )
            )

            scythes.add(scythe)
        }

        requestToPlaySound(SoundAsset.WHIP_SOUND, false)
    }

    private fun shootStar() {
        val position = if (targetPlayer.direction == Direction.UP) Position.TOP_CENTER else Position.BOTTOM_CENTER

        val speed = UtilMethods.interpolate(SHARP_STAR_MAX_SPEED, SHARP_STAR_MIN_SPEED, getHealthRatio())

        val trajectory =
            targetPlayer.body.getPositionPoint(position).sub(body.getCenter()).nor().scl(speed * ConstVals.PPM)

        val starScalar = if (services.levelState.currentLevel!! == MaverickLevels.MOON_MAN)
            SHARP_STAR_MOVEMENT_SCALAR else 1f

        val sharpStar = MegaEntityFactory.fetch(SharpStar::class)!!
        sharpStar.spawn(
            props(
                ConstKeys.POSITION pairTo body.getCenter().add(0.5f * ConstVals.PPM * facing.value, 0f),
                "${ConstKeys.MOVEMENT}_${ConstKeys.SCALAR}" pairTo starScalar,
                ConstKeys.ROTATION pairTo trajectory.angleDeg(),
                ConstKeys.TRAJECTORY pairTo trajectory
            )
        )

        requestToPlaySound(SoundAsset.SOLAR_BLAZE_SOUND, false)
    }

    private fun spawnAsteroid() {
        val spawn = GameObjectPools.fetch(Vector2::class)
        spawn.x = services.random.nextFloat(asteroidSpawnBounds.getX(), asteroidSpawnBounds.getMaxX())
        spawn.y = services.random.nextFloat(asteroidSpawnBounds.getY(), asteroidSpawnBounds.getMaxY())

        val asteroid = MegaEntityFactory.fetch(Asteroid::class)!!
        asteroid.spawn(
            props(
                ConstKeys.POSITION pairTo spawn,
                ConstKeys.TYPE pairTo Asteroid.REGULAR,
                ConstKeys.DELAY pairTo THROW_ASTEROID_DELAY,
            )
        )

        asteroidsToThrow.add(asteroid pairTo Timer(THROW_ASTEROID_DELAY))
    }
}
