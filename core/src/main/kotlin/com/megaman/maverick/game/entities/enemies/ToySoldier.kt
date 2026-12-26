package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.*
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
import com.megaman.maverick.game.entities.projectiles.ToyCork
import com.megaman.maverick.game.entities.utils.DrawableShapesComponentBuilder
import com.megaman.maverick.game.entities.utils.GroundAhead
import com.megaman.maverick.game.entities.utils.GroundProbe
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushKind
import kotlin.math.abs

class ToySoldier(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IAnimatedEntity, IFaceable {

    companion object {
        const val TAG = "ToySoldier"

        const val AIM_DURATION = 0.5f
        private const val SHOOT_DURATION = 0.7f
        private val SHOT_TIMES = floatArrayOf(0.05f, 0.4f)
        private const val SHOOT_COOLDOWN = 2f

        private const val MARCH_SPEED = 1.5f
        private const val LEDGE_LEAD = 0.1f
        private const val MAX_STEP_DOWN = 0.1f

        private const val SIGHT_RANGE = 7.5f
        private const val SIGHT_HEIGHT = 1.5f

        private const val SHOT_SPEED = 7f
        private const val SHOT_OFFSET_X = 0.7f
        private const val SHOT_OFFSET_Y = 0.25f
        private const val SHOT_LANE_HEIGHT = 0.25f

        private const val WIDTH = 0.75f
        private const val HEIGHT = 1.5f
        private val STANDARD_GRAVITY = StandardGravity(
            ground = 1.5f,
            air = 37.5f,
            holdsSpeedIntoGround = true
        )

        private val animDefs = orderedMapOf(
            "stand" pairTo AnimationDef(),
            "march" pairTo AnimationDef(1, 4, 0.15f, true),
            "aim" pairTo AnimationDef(1, 2, 0.15f, false),
            "shoot" pairTo AnimationDef(1, 2, gdxArrayOf(0.1f, 0.25f), true)
        )
        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class ToySoldierState { MARCH, AIM, SHOOT }

    override var facing = Facing.RIGHT

    private var state = ToySoldierState.MARCH
    private var marching = false
    private val aimTimer = Timer(AIM_DURATION)
    private val shootTimer = Timer(SHOOT_DURATION).also { timer ->
        SHOT_TIMES.forEach { time -> timer.addRunnable(TimeMarkedRunnable(time) { shoot() }) }
    }
    private val shootCooldown = Timer(SHOOT_COOLDOWN)

    private val groundProbe = GroundProbe(
        owner = this,
        levelState = services.levelState
    )
    private val shotLane = GameRectangle()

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
        state = ToySoldierState.MARCH
        marching = false
        aimTimer.reset()
        shootTimer.reset()
        shootCooldown.setToEnd()
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            marching = false
            when (state) {
                ToySoldierState.MARCH -> {
                    shootCooldown.update(delta)
                    if (shootCooldown.isFinished() && seesPlayer()) {
                        aimTimer.reset()
                        state = ToySoldierState.AIM
                    } else march()
                }
                ToySoldierState.AIM -> {
                    aimTimer.update(delta)
                    if (aimTimer.isFinished()) {
                        shootTimer.reset()
                        state = ToySoldierState.SHOOT
                    }
                }
                ToySoldierState.SHOOT -> {
                    shootTimer.update(delta)
                    if (shootTimer.isFinished()) {
                        shootCooldown.reset()
                        state = ToySoldierState.MARCH
                    }
                }
            }
            body.physics.velocity.x = if (marching) MARCH_SPEED * movementScalar * ConstVals.PPM * facing.value else 0f
        }
    }

    private fun march() {
        if (!body.isSensing(BodySense.FEET_ON_GROUND)) return
        if (!hasFloorAhead()) {
            swapFacing()
            if (!hasFloorAhead()) return
        }
        marching = true
    }

    private fun hasFloorAhead(): Boolean {
        val ahead = groundProbe.checkAhead(
            facing = facing,
            direction = Direction.UP,
            lead = LEDGE_LEAD * ConstVals.PPM,
            maxDrop = MAX_STEP_DOWN * ConstVals.PPM
        )
        return ahead == GroundAhead.FLOOR
    }

    private fun seesPlayer(): Boolean {
        if (!body.isSensing(BodySense.FEET_ON_GROUND) || !overlapsGameCamera()) return false
        val center = body.getCenter()
        val target = targetPlayer.body.getCenter()
        val ahead = (target.x - center.x) * facing.value
        if (ahead <= 0f || ahead > SIGHT_RANGE * ConstVals.PPM) return false
        if (abs(target.y - center.y) >= SIGHT_HEIGHT * ConstVals.PPM) return false
        val laneHeight = SHOT_LANE_HEIGHT * ConstVals.PPM
        shotLane.set(
            x = minOf(center.x, target.x),
            y = center.y + SHOT_OFFSET_Y * ConstVals.PPM - laneHeight / 2f,
            width = ahead,
            height = laneHeight
        )
        return !groundProbe.overlapsBlockingSolid(shotLane)
    }

    private fun shoot() {
        GameLogger.debug(TAG, "shoot()")
        val position = body.getCenter().add(
            SHOT_OFFSET_X * facing.value * ConstVals.PPM,
            SHOT_OFFSET_Y * ConstVals.PPM
        )
        val trajectory = GameObjectPools.fetch(Vector2::class).set(SHOT_SPEED * facing.value * ConstVals.PPM, 0f)
        MegaEntityFactory.fetch(ToyCork::class)!!.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.POSITION pairTo position,
                ConstKeys.TRAJECTORY pairTo trajectory
            )
        )
        if (overlapsGameCamera()) requestToPlaySound(SoundAsset.ENEMY_BULLET_SOUND, false)
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(WIDTH * ConstVals.PPM, HEIGHT * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.drawingColor = Color.GRAY

        val feetFixture = Fixture(
            body = body,
            type = FixtureType.FEET,
            rawShape = GameRectangle().setSize(WIDTH * ConstVals.PPM, 0.1f * ConstVals.PPM)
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

    private fun animationKey() = when (state) {
        ToySoldierState.MARCH -> if (marching) "march" else "stand"
        ToySoldierState.AIM -> "aim"
        ToySoldierState.SHOOT -> "shoot"
    }

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { animationKey() }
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
