package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.TimeMarkedRunnable
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.MudSurface
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.decorations.Splash
import com.megaman.maverick.game.entities.decorations.Splash.SplashType
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.special.Mud
import com.megaman.maverick.game.entities.state.MudReaction
import com.megaman.maverick.game.entities.state.MudReactionComponent
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*
import kotlin.math.abs
import kotlin.math.exp

class CanonHopper(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IFaceable, IFreezableEntity {

    companion object {
        const val TAG = "CanonHopper"
        private const val MUD_EFFECT = "mud_effect"

        private const val STAND_DUR = 1f
        private const val SHOOT_TIME = 0.5f

        private const val GRAVITY = 22.5f
        private const val GROUND_GRAVITY = 1.5f
        private val STANDARD_GRAVITY = StandardGravity(
            ground = GROUND_GRAVITY,
            air = GRAVITY
        )

        private const val BULLET_SPEED = 10f

        private const val JUMP_X = 5f
        private const val JUMP_Y = 8f

        private const val SKATE_FRICTION = 3f
        private const val SKATE_STOP_SPEED = 0.25f
        private const val SKATE_BLOCKED_RATIO = 0.1f

        private const val MUD_STAND_FRAME_DUR = 0.2f
        private const val SKATE_FRAME_DUR = 0.1f
        private const val MUD_EFFECT_BELOW_FEET = 4f

        private val regions = ObjectMap<String, TextureRegion>()
    }

    private enum class CanonHopperState { STAND, HOP, SKATE }

    override lateinit var facing: Facing

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    private val freezeHandler = FreezableEntityHandler(this)

    private var currentState = CanonHopperState.STAND

    private val standTimer = Timer(STAND_DUR).addRunnables(TimeMarkedRunnable(SHOOT_TIME) { shoot() })

    private lateinit var mudStandAnimation: Animation
    private lateinit var skateAnimation: Animation
    private lateinit var mudStandRingsAnimation: Animation
    private lateinit var skateWakeAnimation: Animation
    private var skateLastX = 0f

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            for (key in arrayOf("stand", "hop", "frozen", "mud_stand", "skate", "mud_stand_rings", "skate_wake"))
                regions.put(key, atlas.findRegion("$TAG/$key"))
        }
        super.init()
        addComponent(MudReactionComponent(MudReaction.SKATE))
        mudStandAnimation = Animation(regions["mud_stand"], 1, 2, MUD_STAND_FRAME_DUR, true)
        skateAnimation = Animation(regions["skate"], 1, 2, SKATE_FRAME_DUR, true)
        mudStandRingsAnimation = Animation(regions["mud_stand_rings"], 1, 2, MUD_STAND_FRAME_DUR, true)
        skateWakeAnimation = Animation(regions["skate_wake"], 1, 2, SKATE_FRAME_DUR, true)
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getPositionPoint(Position.BOTTOM_CENTER)
        body.setBottomCenterToPoint(spawn)

        currentState = CanonHopperState.STAND
        standTimer.reset()

        frozen = false
        facing = FacingUtils.getPreferredFacingFor(this)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        frozen = false
    }

    private fun shoot() {
        val spawn = body.getCenter().add(0.75f * ConstVals.PPM * facing.value, 0.25f * ConstVals.PPM)

        val trajectory = GameObjectPools.fetch(Vector2::class).set(BULLET_SPEED * ConstVals.PPM * facing.value, 0f)

        val bullet = MegaEntityFactory.fetch(Bullet::class)!!
        bullet.spawn(
            props(
                ConstKeys.OWNER pairTo this,
                ConstKeys.POSITION pairTo spawn,
                ConstKeys.TRAJECTORY pairTo trajectory
            )
        )

        requestToPlaySound(SoundAsset.ENEMY_BULLET_SOUND, false)
    }

    private fun jump() =
        body.physics.velocity.set(JUMP_X * ConstVals.PPM * facing.value, JUMP_Y * ConstVals.PPM)

    private fun isOnMud() =
        body.isSensing(BodySense.FEET_ON_GROUND) && body.getFeetBlocks().any { it is MudSurface }

    private fun stand() {
        currentState = CanonHopperState.STAND
        standTimer.reset()
    }

    private fun splashOnMud() {
        val position = body.getPositionPoint(Position.BOTTOM_CENTER)
        MegaEntityFactory.fetch(Splash::class)!!.spawn(
            props(
                ConstKeys.POSITION pairTo position,
                ConstKeys.TYPE pairTo SplashType.MUD
            )
        )
    }

    private fun updateSkate(delta: Float) {
        if (!body.isSensing(BodySense.FEET_ON_GROUND)) {
            currentState = CanonHopperState.HOP
            return
        }
        if (!isOnMud()) {
            body.physics.velocity.x = 0f
            stand()
            return
        }

        val expectedMove = abs(body.physics.velocity.x) * delta
        val blocked = abs(body.getX() - skateLastX) < expectedMove * SKATE_BLOCKED_RATIO
        skateLastX = body.getX()

        body.physics.velocity.x *= exp(-SKATE_FRICTION * delta)
        if (blocked || abs(body.physics.velocity.x) < SKATE_STOP_SPEED * ConstVals.PPM) {
            body.physics.velocity.x = 0f
            stand()
        }
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            freezeHandler.update(delta)

            if (frozen) {
                body.physics.velocity.x = 0f
                return@add
            }

            when (currentState) {
                CanonHopperState.STAND -> {
                    facing = if (targetPlayer.body.getX() < body.getX()) Facing.LEFT else Facing.RIGHT

                    standTimer.update(delta)

                    if (standTimer.isFinished()) {
                        jump()
                        currentState = CanonHopperState.HOP
                        standTimer.reset()
                    }
                }
                CanonHopperState.HOP ->
                    if (body.isSensing(BodySense.FEET_ON_GROUND) && body.physics.velocity.y <= 0f) {
                        if (isOnMud()) {
                            currentState = CanonHopperState.SKATE
                            skateLastX = body.getX()
                            splashOnMud()
                        } else stand()
                    }
                CanonHopperState.SKATE -> updateSkate(delta)
            }

            mudStandAnimation.update(delta)
            skateAnimation.update(delta)
            mudStandRingsAnimation.update(delta)
            skateWakeAnimation.update(delta)
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.setSize(1.5f * ConstVals.PPM, ConstVals.PPM.toFloat())

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val feetFixture =
            Fixture(body, FixtureType.FEET, GameRectangle().setSize(1.25f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        body.addFixture(feetFixture)
        feetFixture.drawingColor = Color.GREEN
        debugShapes.add { feetFixture }

        val headFixture =
            Fixture(body, FixtureType.HEAD, GameRectangle().setSize(1.25f * ConstVals.PPM, 0.1f * ConstVals.PPM))
        headFixture.offsetFromBodyAttachment.y = body.getHeight() / 2f
        body.addFixture(headFixture)
        headFixture.drawingColor = Color.ORANGE
        debugShapes.add { headFixture }

        body.preProcess.put(ConstKeys.GRAVITY, STANDARD_GRAVITY)
        body.preProcess.put(ConstKeys.DEFAULT) {
            if (body.isSensing(BodySense.HEAD_TOUCHING_BLOCK) && body.physics.velocity.y > 0f)
                body.physics.velocity.y = 0f

            if (body.physics.velocity.y <= 0f && body.isSensing(BodySense.FEET_ON_GROUND) && !isOnMud())
                body.physics.velocity.x = 0f
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER, FixtureType.DAMAGEABLE)
        )
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite().also { sprite -> sprite.setSize(2f * ConstVals.PPM) })
        .preProcess { _, sprite ->
            val onMud = isOnMud()
            val region = when {
                frozen -> regions["frozen"]
                currentState == CanonHopperState.SKATE -> skateAnimation.getCurrentRegion()
                currentState == CanonHopperState.STAND && onMud -> mudStandAnimation.getCurrentRegion()
                currentState == CanonHopperState.HOP -> regions["hop"]
                else -> regions["stand"]
            }
            sprite.setRegion(region)

            sprite.hidden = damageBlink

            sprite.setFlip(isFacing(Facing.LEFT), false)

            val position = when {
                frozen || currentState != CanonHopperState.HOP -> Position.BOTTOM_CENTER
                else -> Position.CENTER
            }
            sprite.setPosition(body.getPositionPoint(position), position)
        }
        .sprite(MUD_EFFECT, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, Mud.SURFACE_DECOR_PRIORITY)))
        .preProcess { _, sprite -> updateMudEffect(sprite) }
        .build()

    private fun updateMudEffect(sprite: GameSprite) {
        val skating = currentState == CanonHopperState.SKATE
        sprite.hidden = frozen || damageBlink || !isOnMud() || currentState == CanonHopperState.HOP
        if (sprite.hidden) return

        val region = if (skating) skateWakeAnimation.getCurrentRegion() else mudStandRingsAnimation.getCurrentRegion()
        sprite.setRegion(region)
        sprite.setSize(2f * region.regionWidth, 2f * region.regionHeight)
        sprite.setFlip(isFacing(Facing.LEFT), false)

        val bottom = body.getPositionPoint(Position.BOTTOM_CENTER)
        val x = when {
            !skating -> bottom.x - sprite.width / 2f
            isFacing(Facing.RIGHT) -> body.getX() - sprite.width
            else -> body.getMaxX()
        }
        sprite.setPosition(x, bottom.y - MUD_EFFECT_BELOW_FEET)
    }
}
