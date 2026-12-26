package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.*
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.TimeMarkedRunnable
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.direction
import com.maverick.game.engine.state.EnumStateMachineBuilder
import com.maverick.game.engine.state.StateMachine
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
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.*
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.explosions.IceShard
import com.megaman.maverick.game.entities.hazards.SmallIceCube
import com.megaman.maverick.game.entities.invincible
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.projectiles.MagmaGoop
import com.megaman.maverick.game.entities.projectiles.Snowball
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.utils.misc.GravityUtils
import com.megaman.maverick.game.utils.misc.HeadUtils
import com.megaman.maverick.game.world.body.*

class SniperJoe(services: MegaServices) : AbstractEnemy(services), IAnimatedEntity, IScalableGravityEntity,
    IDirectional, IFaceable, IFreezableEntity {

    companion object {
        const val TAG = "SniperJoe"

        private const val SHOOT_OFFSET_X = 0.5f
        private const val SHOOT_OFFSET_Y = 0.1f

        private const val BULLET_SPEED = 10f

        private const val SNOWBALL_X = 8f
        private const val SNOWBALL_Y = 5f
        private const val SNOWBALL_GRAV = 22.5f

        private const val FIREBALL_X = 10f

        private const val JUMP_COOLDOWN = 2f
        private const val JUMP_IMPULSE = 15f

        private const val SHIELD_OFFSET = 0.675f

        private const val IDLE_DUR = 1f
        private const val SHOOT_DUR = 2f
        private const val TURN_DUR = 0.5f

        private const val GROUND_GRAVITY = 0.15f
        private const val GRAVITY = 56.25f

        private val TIMES_TO_SHOOT = floatArrayOf(0.5f, 1f, 1.5f)

        private val animDefs = orderedMapOf<SniperJoeType, OrderedMap<String, AnimationDef>>(
            SniperJoeType.ORANGE pairTo orderedMapOf(
                "idle" pairTo AnimationDef(2, 1, gdxArrayOf(1f, 0.15f), true),
                "shoot" pairTo AnimationDef(3, 1, 0.1f, false),
                "turn" pairTo AnimationDef(2, 1, 0.1f, false),
                "jump" pairTo AnimationDef(),
                "frozen" pairTo AnimationDef()
            ),
            SniperJoeType.SNOW pairTo orderedMapOf(
                "idle" pairTo AnimationDef(2, 1, gdxArrayOf(1f, 0.15f), true),
                "shoot" pairTo AnimationDef(3, 1, 0.1f, false),
                "turn" pairTo AnimationDef(2, 1, 0.1f, false),
                "jump" pairTo AnimationDef(),
                "frozen" pairTo AnimationDef()
            ),
            SniperJoeType.FIRE pairTo orderedMapOf(
                "idle" pairTo AnimationDef(2, 1, gdxArrayOf(1f, 0.15f), true),
                "shoot" pairTo AnimationDef(3, 1, 0.1f, false),
                "turn" pairTo AnimationDef(),
                "jump" pairTo AnimationDef(2, 1, 0.1f, false),
                "frozen" pairTo AnimationDef()
            ),
            SniperJoeType.CANDY_CANE pairTo orderedMapOf(
                "idle" pairTo AnimationDef(2, 1, gdxArrayOf(1f, 0.15f), true),
                "shoot" pairTo AnimationDef(3, 1, 0.1f, false),
                "turn" pairTo AnimationDef(2, 1, 0.1f, false),
                "jump" pairTo AnimationDef(),
                "frozen" pairTo AnimationDef()
            )
        )
        private val regions = ObjectMap<String, TextureRegion>()

        private val ANIMATION_KEYS = SniperJoeType.entries.map { type ->
            SniperJoeState.entries.map { state -> "${type.name.lowercase()}/${state.name.lowercase()}" }.toTypedArray()
        }.toTypedArray()

        private fun animationKey(type: SniperJoeType, state: SniperJoeState) = ANIMATION_KEYS[type.ordinal][state.ordinal]
    }

    private enum class SniperJoeType { ORANGE, SNOW, FIRE, CANDY_CANE }

    private enum class SniperJoeState { IDLE, TURN, SHOOT, JUMP, FROZEN }

    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }

    override val invincible: Boolean
        get() = super.invincible || frozen

    override lateinit var facing: Facing

    override var gravityScalar = 1f

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(
        this,
        onFrozen = {
            stateMachine.reset()
            stateTimers.values().forEach { it.reset() }
        }
    )

    private lateinit var stateMachine: StateMachine<SniperJoeState>
    private val currentState: SniperJoeState
        get() = stateMachine.getCurrentElement()
    private val stateTimers = orderedMapOf(
        SniperJoeState.IDLE pairTo Timer(IDLE_DUR),
        SniperJoeState.TURN pairTo Timer(TURN_DUR),
        SniperJoeState.FROZEN pairTo Timer(ConstVals.STANDARD_FROZEN_DUR),
        SniperJoeState.SHOOT pairTo Timer(SHOOT_DUR).also { timer ->
            TIMES_TO_SHOOT.forEach { time -> timer.addRunnable(TimeMarkedRunnable(time) { shoot() }) }
        },
    )

    private lateinit var type: SniperJoeType

    private var scaleBullet = true

    private val shouldUpdate: Boolean
        get() = !services.gameCamera.rotating
    private val shielded: Boolean
        get() = currentState != SniperJoeState.SHOOT

    private val jumpCooldown = Timer(JUMP_COOLDOWN)
    private var canJump = true

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            animDefs.forEach { entry1 ->
                val type = entry1.key
                val map = entry1.value
                map.keys().forEach { key ->
                    val fullKey = "${type.name.lowercase()}/$key"
                    regions.put(fullKey, atlas.findRegion("$TAG/$fullKey"))
                }
            }
        }
        super.init()
        addComponent(defineAnimationsComponent())
        stateMachine = buildStateMachine()
        damageOverrides.put(SmallIceCube::class, dmgNeg(15))
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        direction =
            Direction.valueOf(spawnProps.getOrDefault(ConstKeys.DIRECTION, ConstKeys.UP, String::class).uppercase())

        val spawn = when {
            spawnProps.containsKey(ConstKeys.BOUNDS) ->
                spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
            else -> spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        }
        val position = DirectionPositionMapper.getInvertedPosition(direction)
        body.positionOnPoint(spawn, position)

        type = SniperJoeType.valueOf(
            spawnProps.getOrDefault(ConstKeys.TYPE, SniperJoeType.ORANGE.name, String::class).uppercase()
        )

        gravityScalar = spawnProps.getOrDefault("${ConstKeys.GRAVITY}_${ConstKeys.SCALAR}", 1f, Float::class)
        scaleBullet = spawnProps.getOrDefault("${ConstKeys.SCALE}_${ConstKeys.BULLET}", true, Boolean::class)

        stateMachine.reset()
        stateTimers.values().forEach { it.reset() }

        frozen = false

        FacingUtils.setFacingOf(this)

        jumpCooldown.setToEnd()
        canJump = spawnProps.getOrDefault(ConstKeys.JUMP, true, Boolean::class)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        frozen = false
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            if (!shouldUpdate) return@add

            freezeHandler.update(delta)
            if (frozen) return@add

            val timer = stateTimers[currentState]
            timer?.let {
                it.update(delta)
                if (it.isFinished()) {
                    GameLogger.debug(TAG, "update(): timer finished, go to next state")
                    stateMachine.next()
                }
            }

            val shouldEndJump = currentState == SniperJoeState.JUMP && shouldEndJumping()
            if (shouldEndJump) {
                GameLogger.debug(TAG, "update(): should end jump")
                stateMachine.next()
            }

            if (body.isSensing(BodySense.FEET_ON_GROUND))
                jumpCooldown.update(delta)

            if (!currentState.equalsAny(SniperJoeState.JUMP, SniperJoeState.TURN, SniperJoeState.FROZEN)) when {
                shouldStartTurning() -> {
                    GameLogger.debug(TAG, "update(): should start turning")
                    stateMachine.next()
                }
                shouldStartJumping() -> {
                    GameLogger.debug(TAG, "update(): should start jumping")
                    stateMachine.next()
                }
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(ConstVals.PPM.toFloat(), 1.5f * ConstVals.PPM)
        body.drawingColor = Color.GRAY

        val shapes = Array<() -> IDrawableShape?>()
        shapes.add { body.getBounds() }

        val feetFixture =
            Fixture(body, FixtureType.FEET, GameRectangle().setSize(0.5f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        body.addFixture(feetFixture)
        shapes.add { feetFixture }

        val headFixture =
            Fixture(body, FixtureType.HEAD, GameRectangle().setSize(0.5f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        headFixture.offsetFromBodyAttachment.y = body.getHeight() / 2f
        body.addFixture(headFixture)
        shapes.add { headFixture }

        val shieldFixture =
            Fixture(body, FixtureType.SHIELD, GameRectangle().setSize(0.25f * ConstVals.PPM, 1.25f * ConstVals.PPM))
        body.addFixture(shieldFixture)
        shapes.add { shieldFixture }

        body.preProcess.put(ConstKeys.DEFAULT) {
            when (direction) {
                Direction.UP, Direction.DOWN -> body.physics.velocity.x = 0f
                else -> body.physics.velocity.y = 0f
            }

            val gravity = (if (body.isSensing(BodySense.FEET_ON_GROUND)) GROUND_GRAVITY else GRAVITY)
                .times(ConstVals.PPM * gravityScalar)
            GravityUtils.setGravity(body, gravity)

            shieldFixture.setActive(shielded)
            shieldFixture.offsetFromBodyAttachment.x = SHIELD_OFFSET * ConstVals.PPM * when (direction) {
                Direction.UP, Direction.LEFT -> facing.value
                else -> -facing.value
            }

            HeadUtils.stopJumpingIfHitHead(body)
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = shapes, debug = true))

        return BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        )
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite().also { sprite -> sprite.setSize(2f * ConstVals.PPM) })
        .preProcess { _, sprite ->
            sprite.hidden = damageBlink

            sprite.setFlip(isFacing(Facing.LEFT), false)

            val rotation = when (direction) {
                Direction.UP, Direction.DOWN -> 0f
                Direction.LEFT -> 90f
                Direction.RIGHT -> 270f
            }
            sprite.setOriginCenter()
            sprite.rotation = rotation

            val position = when (direction) {
                Direction.UP -> Position.BOTTOM_CENTER
                Direction.DOWN -> Position.TOP_CENTER
                Direction.LEFT -> Position.CENTER_RIGHT
                Direction.RIGHT -> Position.CENTER_LEFT
            }
            val bodyPosition = body.getPositionPoint(position)
            sprite.setPosition(bodyPosition, position)

            when (direction) {
                Direction.LEFT -> sprite.translateX(0.15f * ConstVals.PPM)
                Direction.RIGHT -> sprite.translateX(-0.15f * ConstVals.PPM)
                else -> {}
            }
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier {
                    animationKey(
                        type = type,
                        state = if (frozen) SniperJoeState.FROZEN else currentState
                    )
                }
                .setOnChangeKeyListener { _, oldKey, currentKey ->
                    GameLogger.debug(TAG, "defineAnimationsComponent(): currentKey=$currentKey, oldKey=$oldKey")
                }
                .applyToAnimations { animations ->
                    animDefs.forEach { entry1 ->
                        val type = entry1.key
                        val map = entry1.value
                        map.forEach { entry2 ->
                            val key = entry2.key
                            val (rows, columns, durations, loop) = entry2.value
                            val fullKey = "${type.name.lowercase()}/$key"
                            try {
                                animations.put(fullKey, Animation(regions[fullKey], rows, columns, durations, loop))
                            } catch (e: Exception) {
                                throw Exception(
                                    "Failed to put animation: fullKey=$fullKey, regions=${regions.keys().toGdxArray()}",
                                    e
                                )
                            }
                        }
                    }
                }
                .build()
        )
        .build()

    private fun buildStateMachine() = EnumStateMachineBuilder
        .create<SniperJoeState>()
        .initialState(SniperJoeState.IDLE)
        .onChangeState(this::onChangeState)
        // idle
        .transition(SniperJoeState.IDLE, SniperJoeState.FROZEN) { frozen }
        .transition(SniperJoeState.IDLE, SniperJoeState.JUMP) { shouldStartJumping() }
        .transition(SniperJoeState.IDLE, SniperJoeState.TURN) { shouldStartTurning() }
        .transition(SniperJoeState.IDLE, SniperJoeState.SHOOT) { true }
        // turn
        .transition(SniperJoeState.TURN, SniperJoeState.FROZEN) { frozen }
        .transition(SniperJoeState.TURN, SniperJoeState.IDLE) { true }
        // jump
        .transition(SniperJoeState.JUMP, SniperJoeState.FROZEN) { frozen }
        .transition(SniperJoeState.JUMP, SniperJoeState.IDLE) { shouldEndJumping() }
        // shoot
        .transition(SniperJoeState.SHOOT, SniperJoeState.FROZEN) { frozen }
        .transition(SniperJoeState.SHOOT, SniperJoeState.JUMP) { shouldStartJumping() }
        .transition(SniperJoeState.SHOOT, SniperJoeState.TURN) { shouldStartTurning() }
        .transition(SniperJoeState.SHOOT, SniperJoeState.IDLE) { true }
        // frozen
        .transition(SniperJoeState.FROZEN, SniperJoeState.IDLE) { true }
        // build
        .build()

    private fun onChangeState(current: SniperJoeState, previous: SniperJoeState) {
        GameLogger.debug(TAG, "onChangeState(): current=$current, previous=$previous")

        if (previous != SniperJoeState.FROZEN) {
            val timer = stateTimers[previous]
            timer?.reset()
        }

        when (previous) {
            SniperJoeState.TURN -> FacingUtils.setFacingOf(this)
            SniperJoeState.FROZEN -> {
                IceShard.spawn5(body.getCenter())
                damageTimer.reset()
            }
            SniperJoeState.JUMP -> jumpCooldown.reset()
            else -> {}
        }

        when (current) {
            SniperJoeState.JUMP -> jump()
            SniperJoeState.FROZEN -> requestToPlaySound(SoundAsset.ICE_SHARD_1_SOUND, false)
            else -> {}
        }
    }

    private fun shouldStartTurning() =
        currentState == SniperJoeState.IDLE && facing != FacingUtils.getPreferredFacingFor(this)

    private fun shouldStartJumping() =
        canJump && jumpCooldown.isFinished() &&
            body.physics.velocity.y <= 0f &&
            body.isSensing(BodySense.FEET_ON_GROUND) &&
            when (direction) {
                Direction.UP -> targetPlayer.body.getY() > body.getMaxY() &&
                    targetPlayer.body.getX() <= body.getMaxX() &&
                    targetPlayer.body.getMaxX() >= body.getX()
                Direction.DOWN -> targetPlayer.body.getMaxY() < body.getY() &&
                    targetPlayer.body.getX() <= body.getMaxX() &&
                    targetPlayer.body.getMaxX() >= body.getX()
                Direction.LEFT -> targetPlayer.body.getMaxX() < body.getX() &&
                    targetPlayer.body.getY() <= body.getMaxY() &&
                    targetPlayer.body.getMaxY() >= body.getY()
                Direction.RIGHT -> targetPlayer.body.getX() > body.getMaxX() &&
                    targetPlayer.body.getY() <= body.getMaxY() &&
                    targetPlayer.body.getMaxY() >= body.getY()
            }

    private fun jump() {
        val impulse = GameObjectPools.fetch(Vector2::class)

        when (direction) {
            Direction.UP -> impulse.set(0f, JUMP_IMPULSE)
            Direction.DOWN -> impulse.set(0f, -JUMP_IMPULSE)
            Direction.LEFT -> impulse.set(-JUMP_IMPULSE, 0f)
            Direction.RIGHT -> impulse.set(JUMP_IMPULSE, 0f)
        }

        body.physics.velocity.set(impulse).scl(ConstVals.PPM.toFloat())
    }

    private fun shouldEndJumping() = body.isSensing(BodySense.FEET_ON_GROUND) && body.physics.velocity.y <= 0f

    private fun shoot() {
        val spawn = GameObjectPools.fetch(Vector2::class)
        when (direction) {
            Direction.UP -> spawn.set(SHOOT_OFFSET_X * facing.value, -SHOOT_OFFSET_Y)
            Direction.DOWN -> spawn.set(SHOOT_OFFSET_X * facing.value, SHOOT_OFFSET_Y)
            Direction.LEFT -> spawn.set(SHOOT_OFFSET_Y, SHOOT_OFFSET_X * facing.value)
            Direction.RIGHT -> spawn.set(-SHOOT_OFFSET_Y, -SHOOT_OFFSET_X * facing.value)
        }
        spawn.scl(ConstVals.PPM.toFloat()).add(body.getCenter())

        val trajectory = GameObjectPools.fetch(Vector2::class)

        val props = props(
            ConstKeys.OWNER pairTo this,
            ConstKeys.POSITION pairTo spawn,
            ConstKeys.TRAJECTORY pairTo trajectory,
            ConstKeys.DIRECTION pairTo direction
        )

        when (type) {
            SniperJoeType.ORANGE, SniperJoeType.CANDY_CANE -> {
                when (direction) {
                    Direction.UP, Direction.DOWN ->
                        trajectory.set(BULLET_SPEED * ConstVals.PPM * facing.value, 0f)
                    Direction.LEFT ->
                        trajectory.set(0f, BULLET_SPEED * ConstVals.PPM * facing.value)
                    Direction.RIGHT ->
                        trajectory.set(0f, -BULLET_SPEED * ConstVals.PPM * facing.value)
                }
                if (scaleBullet) trajectory.scl(gravityScalar)

                val bullet = MegaEntityFactory.fetch(Bullet::class)!!
                bullet.spawn(props)

                if (overlapsGameCamera()) requestToPlaySound(SoundAsset.ENEMY_BULLET_SOUND, false)
            }

            SniperJoeType.SNOW -> {
                trajectory.x = SNOWBALL_X * ConstVals.PPM * facing.value
                trajectory.y = SNOWBALL_Y * ConstVals.PPM

                val gravity = GameObjectPools.fetch(Vector2::class).set(0f, -SNOWBALL_GRAV * ConstVals.PPM)
                props.put(ConstKeys.GRAVITY, gravity)
                props.put(ConstKeys.GRAVITY_ON, true)

                val snowball = MegaEntityFactory.fetch(Snowball::class)!!
                snowball.spawn(props)

                if (overlapsGameCamera()) requestToPlaySound(SoundAsset.CHILL_SHOOT_SOUND, false)
            }

            SniperJoeType.FIRE -> {
                trajectory.x = FIREBALL_X * ConstVals.PPM * facing.value

                val rotation = if (isFacing(Facing.LEFT)) 90f else 270f
                props.put(ConstKeys.ROTATION, rotation)

                val fireball = MegaEntityFactory.fetch(MagmaGoop::class)!!
                fireball.spawn(props)

                if (overlapsGameCamera()) requestToPlaySound(SoundAsset.BLAST_2_SOUND, false)
            }
        }
    }
}
