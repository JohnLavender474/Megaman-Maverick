package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.TimeMarkedRunnable
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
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
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.projectiles.ElfHammer
import com.megaman.maverick.game.entities.utils.DrawableShapesComponentBuilder
import com.megaman.maverick.game.entities.utils.GroundAhead
import com.megaman.maverick.game.entities.utils.GroundProbe
import com.megaman.maverick.game.entities.utils.JumpPlan
import com.megaman.maverick.game.entities.utils.JumpPlanner
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushKind
import kotlin.math.abs

class WorkshopElf(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IAnimatedEntity, IFaceable {

    companion object {
        const val TAG = "WorkshopElf"

        private const val STAND_DURATION = 0.4f
        private const val RUN_DURATION = 1.5f
        private const val HOP_INTERVAL = 0.6f
        private const val MIN_JUMP_DURATION = 0.1f
        private const val THROW_DURATION = 0.6f
        private const val RELEASE_TIME = 0.3f
        private const val THROW_COOLDOWN = 1.5f

        private const val HOLD_DISTANCE = 5f
        private const val NEAR_DISTANCE = 4f
        private const val FAR_DISTANCE = 6f

        private const val RUN_SPEED = 5f
        private const val LEDGE_LEAD = 0.25f
        private const val MAX_STEP_DOWN = 0.1f

        private const val AIR_GRAVITY = 30f
        private const val MAX_SPEED_X = 8f
        private const val MAX_SPEED_Y = 18f
        private const val MAX_JUMP_TIME = 1.5f
        private const val FOOT_PROBE_SIZE = 0.1f
        private const val MIN_JUMP_ADVANCE = 0.5f
        private val HOP_JUMPS = gdxArrayOf(Vector2(RUN_SPEED, 8f))
        private val CROSSING_JUMPS =
            gdxArrayOf(Vector2(3f, 12f), Vector2(4f, 12f), Vector2(5f, 12f), Vector2(6f, 12f), Vector2(7f, 12f))

        private const val THROW_RANGE_X = 9f
        private const val THROW_RANGE_Y = 5f
        private const val THROW_OFFSET_X = 0.4f
        private const val THROW_OFFSET_Y = 0.5f
        private const val HAMMER_SPEED = 8f
        private const val MIN_HAMMER_TIME = 0.6f
        private const val MAX_HAMMER_TIME = 0.9f

        private const val WIDTH = 0.75f
        private const val HEIGHT = 1.25f

        /** Narrower than the body: feet that touch a wall count as feet on the ground, and the elf climbs it. */
        private const val FEET_WIDTH = 0.5f
        private val STANDARD_GRAVITY = StandardGravity(
            ground = 1.5f,
            air = AIR_GRAVITY,
            holdsSpeedIntoGround = true
        )

        private val animDefs = orderedMapOf(
            "stand" pairTo AnimationDef(1, 2, gdxArrayOf(1.5f, 0.15f), true),
            "run" pairTo AnimationDef(1, 4, 0.1f, true),
            "jump" pairTo AnimationDef(),
            "throw" pairTo AnimationDef(1, 3, gdxArrayOf(RELEASE_TIME, 0.1f, 0.2f), false)
        )
        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class WorkshopElfState(val animation: String) {
        STAND("stand"),
        RUN("run"),
        JUMP("jump"),
        THROW("throw")
    }

    override var facing = Facing.RIGHT

    private var state = WorkshopElfState.STAND
    private val stateTimers = objectMapOf(
        WorkshopElfState.STAND pairTo Timer(STAND_DURATION),
        WorkshopElfState.RUN pairTo Timer(RUN_DURATION),
        WorkshopElfState.JUMP pairTo Timer(MIN_JUMP_DURATION),
        WorkshopElfState.THROW pairTo Timer(THROW_DURATION)
            .addRunnable(TimeMarkedRunnable(RELEASE_TIME) { throwHammer() })
    )
    private val hopTimer = Timer(HOP_INTERVAL)
    private val throwCooldown = Timer(THROW_COOLDOWN)

    private val groundProbe = GroundProbe(
        owner = this,
        levelState = services.levelState
    )
    private val jumpPlanner = JumpPlanner(
        owner = this,
        probe = groundProbe,
        gravity = AIR_GRAVITY,
        maxSpeedForward = MAX_SPEED_X,
        maxSpeedUp = MAX_SPEED_Y,
        maxFlightTime = MAX_JUMP_TIME,
        fixedStep = { services.settings.performance.fixedStep }
    )
    private val jumpPlan = JumpPlan()
    private val footArea = GameRectangle()
    private val landsOnBothFeet: (GameRectangle) -> Boolean = { landing ->
        (landing.getX() - body.getX()) * facing.value >= MIN_JUMP_ADVANCE * ConstVals.PPM &&
            landing.getY() >= body.getY() - MAX_STEP_DOWN * ConstVals.PPM &&
            hasGroundUnderFoot(
                x = landing.getX(),
                footY = landing.getY()
            ) &&
            hasGroundUnderFoot(
                x = landing.getMaxX() - FOOT_PROBE_SIZE * ConstVals.PPM,
                footY = landing.getY()
            )
    }

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) AnimationUtils.loadRegions(
            tag = TAG,
            atlas = services.assets.getTextureAtlas(TextureAsset.CHRISTMAS_1.source),
            keys = animDefs.keys(),
            regions = regions
        )
        super.init()
        addComponent(defineAnimationsComponent())
        addComponent(
            PushComponent(
                body = body,
                scales = objectMapOf(PushKind.CONVEYOR pairTo 0f)
            )
        )
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        val bounds = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!
        body.setBottomCenterToPoint(bounds.getPositionPoint(Position.BOTTOM_CENTER))
        FacingUtils.setFacingOf(this)
        setState(WorkshopElfState.STAND)
        hopTimer.reset()
        throwCooldown.setToEnd()
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            val timer = stateTimers[state]
            timer.update(delta)
            if (state != WorkshopElfState.THROW) throwCooldown.update(delta)
            when (state) {
                WorkshopElfState.STAND -> {
                    FacingUtils.setFacingOf(this)
                    if (body.isSensing(BodySense.FEET_ON_GROUND)) body.physics.velocity.x = 0f
                    if (timer.isFinished()) leaveStand()
                }
                WorkshopElfState.RUN -> {
                    hopTimer.update(delta)
                    if (timer.isFinished() || !wantsToRunOn()) setState(WorkshopElfState.STAND) else runOn()
                }
                WorkshopElfState.JUMP -> {
                    val landed = timer.isFinished() && body.isSensing(BodySense.FEET_ON_GROUND) &&
                        body.physics.velocity.y <= 0f
                    if (landed) setState(WorkshopElfState.STAND)
                }
                WorkshopElfState.THROW -> {
                    if (timer.time < RELEASE_TIME) FacingUtils.setFacingOf(this)
                    if (timer.isFinished()) {
                        throwCooldown.reset()
                        setState(WorkshopElfState.STAND)
                    }
                }
            }
        }
    }

    private fun setState(next: WorkshopElfState) {
        GameLogger.debug(TAG, "setState(): state=$state, next=$next")
        state = next
        stateTimers[next].reset()
        if (next == WorkshopElfState.STAND || next == WorkshopElfState.THROW) body.physics.velocity.x = 0f
    }

    private fun leaveStand() {
        if (!body.isSensing(BodySense.FEET_ON_GROUND)) return
        if (throwCooldown.isFinished() && isPlayerInThrowRange()) {
            setState(WorkshopElfState.THROW)
            return
        }
        val distance = playerDistance()
        when {
            distance < NEAR_DISTANCE * ConstVals.PPM -> swapFacing()
            distance <= FAR_DISTANCE * ConstVals.PPM -> {
                stateTimers[WorkshopElfState.STAND].reset()
                return
            }
        }
        setState(WorkshopElfState.RUN)
        runOn()
    }

    private fun runOn() {
        val ahead = groundProbe.checkAhead(
            facing = facing,
            direction = Direction.UP,
            lead = LEDGE_LEAD * ConstVals.PPM,
            maxDrop = MAX_STEP_DOWN * ConstVals.PPM
        )
        if (ahead != GroundAhead.FLOOR) {
            if (!tryJump(CROSSING_JUMPS)) setState(WorkshopElfState.STAND)
            return
        }
        if (hopTimer.isFinished()) {
            hopTimer.reset()
            if (tryJump(HOP_JUMPS)) return
        }
        body.physics.velocity.x = RUN_SPEED * facing.value * ConstVals.PPM
    }

    private fun tryJump(candidates: Array<Vector2>): Boolean {
        val planned = jumpPlanner.plan(
            facing = facing,
            direction = Direction.UP,
            candidates = candidates,
            goal = landsOnBothFeet,
            out = jumpPlan
        )
        if (!planned) return false
        setState(WorkshopElfState.JUMP)
        body.physics.velocity.set(jumpPlan.worldVelocity)
        return true
    }

    private fun hasGroundUnderFoot(x: Float, footY: Float): Boolean {
        val size = FOOT_PROBE_SIZE * ConstVals.PPM
        footArea.set(
            x = x,
            y = footY - size,
            width = size,
            height = size
        )
        return groundProbe.overlapsGround(footArea)
    }

    private fun playerOffsetX() = targetPlayer.body.getCenter().x - body.getCenter().x

    private fun playerDistance() = abs(playerOffsetX())

    private fun wantsToRunOn(): Boolean {
        val runsToPlayer = playerOffsetX() * facing.value > 0f
        val distance = playerDistance()
        return if (runsToPlayer) distance > HOLD_DISTANCE * ConstVals.PPM
        else distance < HOLD_DISTANCE * ConstVals.PPM
    }

    private fun isPlayerInThrowRange(): Boolean {
        val offsetY = targetPlayer.body.getCenter().y - body.getCenter().y
        return overlapsGameCamera() && playerDistance() <= THROW_RANGE_X * ConstVals.PPM &&
            abs(offsetY) <= THROW_RANGE_Y * ConstVals.PPM
    }

    private fun throwHammer() {
        GameLogger.debug(TAG, "throwHammer()")
        val position = body.getCenter().add(
            THROW_OFFSET_X * facing.value * ConstVals.PPM,
            THROW_OFFSET_Y * ConstVals.PPM
        )
        val offset = targetPlayer.body.getCenter().sub(position)
        val time = (abs(offset.x) / (HAMMER_SPEED * ConstVals.PPM)).coerceIn(MIN_HAMMER_TIME, MAX_HAMMER_TIME)
        val impulse = GameObjectPools.fetch(Vector2::class).set(
            offset.x / time,
            offset.y / time + ElfHammer.GRAVITY * ConstVals.PPM * time / 2f
        )
        MegaEntityFactory.fetch(ElfHammer::class)!!.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.POSITION pairTo position,
                ConstKeys.IMPULSE pairTo impulse
            )
        )
        if (overlapsGameCamera()) requestToPlaySound(SoundAsset.WHOOSH_SOUND, false)
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(WIDTH * ConstVals.PPM, HEIGHT * ConstVals.PPM)
        body.physics.velocityClamp.set(MAX_SPEED_X * ConstVals.PPM, MAX_SPEED_Y * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.GRAY

        val feetFixture = Fixture(
            body = body,
            type = FixtureType.FEET,
            rawShape = GameRectangle().setSize(FEET_WIDTH * ConstVals.PPM, 0.1f * ConstVals.PPM)
        )
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        feetFixture.drawingColor = Color.GREEN
        body.addFixture(feetFixture)

        body.preProcess.put(ConstKeys.GRAVITY) { STANDARD_GRAVITY(body) }

        addComponent(
            DrawableShapesComponentBuilder()
                .addDebug { body.getBounds() }
                .addDebug { feetFixture }
                .build()
        )

        return BodyComponentCreator.create(
            entity = this,
            body = body,
            bodyFixtureDefs = BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        )
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite().also { sprite -> sprite.setSize(2f * ConstVals.PPM) })
        .preProcess { _, sprite ->
            sprite.hidden = damageBlink
            sprite.setFlip(isFacing(Facing.LEFT), false)
            sprite.setPosition(body.getPositionPoint(Position.BOTTOM_CENTER), Position.BOTTOM_CENTER)
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { state.animation }
                .applyToAnimations { animations ->
                    AnimationUtils.loadAnimationDefs(
                        animDefs = animDefs,
                        animations = animations,
                        regions = regions
                    )
                }
                .build()
        )
        .build()
}
