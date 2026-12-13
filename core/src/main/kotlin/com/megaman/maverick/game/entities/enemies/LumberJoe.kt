package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.equalsAny
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.TimeMarkedRunnable
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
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
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.*
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.projectiles.Axe
import com.megaman.maverick.game.entities.projectiles.MagmaWave
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.utils.MegaUtilMethods
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*

class LumberJoe(services: MegaServices) : AbstractEnemy(services, size = Size.MEDIUM), IAnimatedEntity, IFireableEntity,
    IFaceable, IFreezableEntity {

    companion object {
        const val TAG = "LumberJoe"

        private const val STAND_DUR = 1f
        private const val THROW_DUR = 0.5f
        private const val THROW_TIME = 0.125f
        private const val COOLDOWN_DUR = 1.75f
        private const val BURN_DUR = 0.5f

        private const val AXES_BEFORE_COOLDOWN = 3

        private const val JUMP_SENSOR_WIDTH = 1f
        private const val JUMP_SENSOR_HEIGHT = 4f

        private const val JUMP_IMPULSE = 15f

        private const val GRAVITY = 22.5f
        private const val GROUND_GRAVITY = 1.5f
        private val STANDARD_GRAVITY = StandardGravity(
            ground = GROUND_GRAVITY,
            air = GRAVITY
        )

        private const val GROUND_FRICTION_X = 5f
        private const val AIR_FRICTION_X = 1f

        private const val AXE_MAX_IMPULSE_X = 30f
        private const val AXE_IMPULSE_Y = 20f

        private const val SHIELD_OFFSET = 0.75f

        private const val THROW_SHIELDED_BUT_EXPOSED_INDEX = 1

        private const val SHIELDED_REGION_SUFFIX = "_shielded"

        private val animDefs = orderedMapOf(
            "frozen" pairTo AnimationDef(),
            "stand" pairTo AnimationDef(2, 1, gdxArrayOf(0.5f, 0.15f), true),
            "cooldown" pairTo AnimationDef(2, 1, gdxArrayOf(0.25f, 0.25f), true),
            "throw" pairTo AnimationDef(3, 1, gdxArrayOf(0.125f, 0.25f, 0.125f), false),
            "burn" pairTo AnimationDef(2, 1, 0.05f, true),
            "jump" pairTo AnimationDef(),
        )

        private val regions = ObjectMap<String, TextureRegion>()

        private val ANIMATION_KEYS = LumberJoeState.entries.map { state ->
            val key = state.name.lowercase()
            arrayOf(key, "${key}${SHIELDED_REGION_SUFFIX}")
        }.toTypedArray()

        private fun animationKey(state: LumberJoeState, hasShield: Boolean) =
            ANIMATION_KEYS[state.ordinal][if (hasShield) 1 else 0]
    }

    private enum class LumberJoeState { STAND, JUMP, THROW, COOLDOWN, BURN }

    override lateinit var facing: Facing

    override var burning: Boolean
        get() = !stateTimers[LumberJoeState.BURN].isFinished()
        set(value) {
            if (value) stateTimers[LumberJoeState.BURN].reset()
            else stateTimers[LumberJoeState.BURN].setToEnd()
        }

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(this)

    private lateinit var stateMachine: StateMachine<LumberJoeState>
    private val currentState: LumberJoeState
        get() = stateMachine.getCurrentElement()
    private val stateTimers = OrderedMap<LumberJoeState, Timer>()
    private var axesThrown = 0
    private var hasShield = true

    private val jumpSensor =
        GameRectangle().setSize(JUMP_SENSOR_WIDTH * ConstVals.PPM, JUMP_SENSOR_HEIGHT * ConstVals.PPM)

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")

        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            animDefs.keys().forEach { key ->
                gdxArrayOf(key, "${key}$SHIELDED_REGION_SUFFIX").forEach {
                    try {
                        regions.put(it, atlas.findRegion("$TAG/$it")!!)
                    } catch (e: Exception) {
                        throw Exception("Failed to add animation for key=$it", e)
                    }
                }
            }
        }

        if (stateTimers.isEmpty) {
            stateTimers.put(LumberJoeState.STAND, Timer(STAND_DUR))
            stateTimers.put(
                LumberJoeState.THROW,
                Timer(THROW_DUR).addRunnables(TimeMarkedRunnable(THROW_TIME) { throwAxe() })
            )
            stateTimers.put(LumberJoeState.COOLDOWN, Timer(COOLDOWN_DUR))
            stateTimers.put(LumberJoeState.BURN, Timer(BURN_DUR))
        }

        super.init()

        stateMachine = buildStateMachine()

        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val position = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
        body.setBottomCenterToPoint(position)

        facing = when {
            spawnProps.containsKey(ConstKeys.FACING) ->
                Facing.valueOf(spawnProps.get(ConstKeys.FACING, String::class)!!.uppercase())

            else -> FacingUtils.getPreferredFacingFor(this)
        }

        val initImpulseX = spawnProps.getOrDefault("${ConstKeys.IMPULSE}_${ConstKeys.X}", 0f, Float::class)
        val initImpulseY = spawnProps.getOrDefault("${ConstKeys.IMPULSE}_${ConstKeys.Y}", 0f, Float::class)
        body.physics.velocity.set(initImpulseX * facing.value, initImpulseY).scl(ConstVals.PPM.toFloat())

        stateMachine.reset()
        stateTimers.forEach { entry ->
            val state = entry.key
            val timer = entry.value
            if (state == LumberJoeState.BURN) timer.setToEnd() else timer.reset()
        }

        axesThrown = 0

        hasShield = true

        frozen = false
        burning = false
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        frozen = false
    }

    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        GameLogger.debug(TAG, "takeDamageFrom(): damager=$damager")
        val damaged = super.takeDamageFrom(damager)
        if (damaged && damager is IFireEntity) {
            burning = true
            requestToPlaySound(SoundAsset.ATOMIC_FIRE_SOUND, false)
        }
        return damaged
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            freezeHandler.update(delta)

            if (frozen) {
                body.physics.velocity.x = 0f
                return@add
            }

            jumpSensor.setBottomCenterToPoint(body.getPositionPoint(Position.TOP_CENTER))

            when {
                frozen -> return@add
                currentState != LumberJoeState.BURN && isBurning() -> {
                    GameLogger.debug(TAG, "update(): start burning")
                    stateMachine.next()
                }
                currentState.equalsAny(LumberJoeState.STAND, LumberJoeState.COOLDOWN) -> FacingUtils.setFacingOf(this)
            }

            when (currentState) {
                LumberJoeState.JUMP -> if (shouldStopJump()) {
                    GameLogger.debug(TAG, "update(): should stop jumping")
                    stateMachine.next()
                }
                else -> {
                    val timer = stateTimers[currentState]
                    timer.update(delta)

                    if (timer.isFinished()) {
                        if (currentState != LumberJoeState.BURN) {
                            GameLogger.debug(TAG, "update(): reset timer: currentState=$currentState")
                            timer.reset()
                        }

                        stateMachine.next()
                    }
                }
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(ConstVals.PPM.toFloat(), 1.5f * ConstVals.PPM)
        body.drawingColor = Color.GRAY

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val feetFixture =
            Fixture(body, FixtureType.FEET, GameRectangle().setSize(0.8f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        body.addFixture(feetFixture)

        val headFixture =
            Fixture(body, FixtureType.HEAD, GameRectangle().setSize(0.8f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        headFixture.offsetFromBodyAttachment.y = body.getHeight() / 2f
        body.addFixture(headFixture)

        val shieldFixture = Fixture(
            body,
            FixtureType.SHIELD,
            GameRectangle().setSize(0.5f * ConstVals.PPM, ConstVals.PPM.toFloat())
        )
        shieldFixture.setReceiver(Receivers.HIT_BY_PROJECTILE) { projectile ->
            if (projectile is IFireEntity) {
                GameLogger.debug(TAG, "defineBodyComponent(): hit by fireball, start burning")
                burning = true
                if (projectile is MagmaWave) projectile.disintegrating = true
            }
        }
        shieldFixture.putProperty(ConstKeys.DIRECTION, Direction.UP)
        body.addFixture(shieldFixture)
        shieldFixture.drawingColor = Color.BLUE
        debugShapes.add { if (shieldFixture.isActive()) shieldFixture else null }

        body.preProcess.put(ConstKeys.GRAVITY, STANDARD_GRAVITY)
        body.preProcess.put(ConstKeys.DEFAULT) {
            shieldFixture.setActive(isShielded())
            shieldFixture.offsetFromBodyAttachment.x = SHIELD_OFFSET * ConstVals.PPM * facing.value

            if (body.isSensing(BodySense.HEAD_TOUCHING_BLOCK) && body.physics.velocity.y > 0f)
                body.physics.velocity.y = 0f

            body.physics.defaultFrictionOnSelf.x =
                if (body.isSensing(BodySense.FEET_ON_GROUND)) GROUND_FRICTION_X else AIR_FRICTION_X
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        )
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite().also { sprite -> sprite.setSize(2.5f * ConstVals.PPM) })
        .preProcess { _, sprite ->
            val position = Position.BOTTOM_CENTER
            sprite.setPosition(body.getPositionPoint(position), position)
            sprite.setFlip(isFacing(Facing.RIGHT), false)
            sprite.hidden = damageBlink
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier keySupplier@{
                    if (frozen) return@keySupplier if (hasShield) "frozen_shielded" else "frozen"

                    if (currentState == LumberJoeState.BURN) return@keySupplier when {
                        body.isSensing(BodySense.FEET_ON_GROUND) ->
                            if (hasShield) "burn${SHIELDED_REGION_SUFFIX}" else "burn"

                        hasShield -> "burn_jump${SHIELDED_REGION_SUFFIX}"
                        else -> "burn_jump"
                    }

                    return@keySupplier animationKey(
                        state = currentState,
                        hasShield = hasShield
                    )
                }
                .applyToAnimations { animations ->
                    animDefs.forEach { entry ->
                        var key = entry.key
                        val def = entry.value

                        gdxArrayOf(key, "${key}$SHIELDED_REGION_SUFFIX").forEach {
                            try {
                                animations.put(
                                    it,
                                    Animation(regions[it]!!, def.rows, def.cols, def.durations, def.loop)
                                )
                            } catch (e: Exception) {
                                throw Exception("Failed to add animation for key=$it", e)
                            }
                        }
                    }
                }
                .build()
        )
        .build()

    private fun isShielded(): Boolean {
        if (!hasShield) return false

        if (currentState == LumberJoeState.THROW) {
            val animator = animators[TAG] as Animator

            val key = "${LumberJoeState.THROW.name.lowercase()}${SHIELDED_REGION_SUFFIX}"
            if (animator.currentKey != key) return false

            val index = animator.animations[key].getIndex()
            return index != THROW_SHIELDED_BUT_EXPOSED_INDEX
        }

        return true
    }

    private fun isBurning() = !stateTimers[LumberJoeState.BURN].isFinished()

    private fun buildStateMachine() = EnumStateMachineBuilder.create<LumberJoeState>()
        .triggerChangeWhenSameElement(false)
        .onChangeState(this::onChangeState)
        .initialState(LumberJoeState.JUMP)
        // stand
        .transition(LumberJoeState.STAND, LumberJoeState.BURN) { isBurning() }
        .transition(LumberJoeState.STAND, LumberJoeState.JUMP) { shouldJump() }
        .transition(LumberJoeState.STAND, LumberJoeState.THROW) { true }
        // jump
        .transition(LumberJoeState.JUMP, LumberJoeState.BURN) { isBurning() }
        .transition(LumberJoeState.JUMP, LumberJoeState.STAND) { shouldStopJump() }
        // throw
        .transition(LumberJoeState.THROW, LumberJoeState.BURN) { isBurning() }
        .transition(LumberJoeState.THROW, LumberJoeState.COOLDOWN) { shouldCooldown() }
        .transition(LumberJoeState.THROW, LumberJoeState.STAND) { true }
        // cooldown
        .transition(LumberJoeState.COOLDOWN, LumberJoeState.BURN) { isBurning() }
        .transition(LumberJoeState.COOLDOWN, LumberJoeState.JUMP) { !body.isSensing(BodySense.FEET_ON_GROUND) }
        .transition(LumberJoeState.COOLDOWN, LumberJoeState.STAND) { true }
        // burn
        .transition(LumberJoeState.BURN, LumberJoeState.STAND) { true }
        // build
        .build()

    private fun onChangeState(current: LumberJoeState, previous: LumberJoeState) {
        GameLogger.debug(TAG, "onChangeState(): current=$current, previous=$previous")

        when (current) {
            LumberJoeState.JUMP -> jump()
            LumberJoeState.THROW -> axesThrown++
            LumberJoeState.COOLDOWN -> axesThrown = 0
            else -> {}
        }

        if (previous == LumberJoeState.BURN && hasShield) {
            GameLogger.debug(TAG, "onChangeState(): previous is BURN and had shield: set to have no shield")
            hasShield = false
        }
    }

    private fun shouldCooldown() = axesThrown >= AXES_BEFORE_COOLDOWN

    private fun shouldJump() =
        players.anyLive { player -> player.body.getBounds().overlaps(jumpSensor) } ||
            !body.isSensing(BodySense.FEET_ON_GROUND)

    private fun shouldStopJump() = body.isSensing(BodySense.FEET_ON_GROUND) && body.physics.velocity.y <= 0f

    private fun jump() {
        GameLogger.debug(TAG, "jump()")

        body.physics.velocity.set(0f, JUMP_IMPULSE * ConstVals.PPM)
    }

    private fun throwAxe() {
        GameLogger.debug(TAG, "throwAxe()")

        val impulse = MegaUtilMethods.calculateJumpImpulse(
            body.getPositionPoint(Position.TOP_CENTER),
            targetPlayer.body.getPositionPoint(Position.BOTTOM_CENTER),
            AXE_IMPULSE_Y * ConstVals.PPM,
            horizontalScalar = 1.25f,
        )
        impulse.x = impulse.x.coerceIn(-AXE_MAX_IMPULSE_X * ConstVals.PPM, AXE_MAX_IMPULSE_X * ConstVals.PPM)

        val spawn = body.getCenter().add(-0.25f * ConstVals.PPM * facing.value, ConstVals.PPM.toFloat())

        val axe = MegaEntityFactory.fetch(Axe::class)!!
        axe.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.POSITION pairTo spawn,
                ConstKeys.IMPULSE pairTo impulse
            )
        )
    }
}
