package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.extensions.toGdxArray
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Loop
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.TimeMarkedRunnable
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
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
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.projectiles.ExplodingBall
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.misc.DirectionPositionMapper
import com.megaman.maverick.game.utils.misc.FacingUtils
import com.megaman.maverick.game.world.body.*

class PopupCanon(services: MegaServices) : AbstractEnemy(services, size = Size.MEDIUM), IAnimatedEntity,
    IFaceable, IDirectional {

    companion object {
        const val TAG = "PopupCanon"

        private const val BODY_WIDTH = 1.25f
        private const val BODY_HEIGHT = 1.75f
        private const val DAMAGER_WIDTH = 1.15f

        private const val SHOOT_X = 8f
        private const val SHOOT_Y = 2.5f

        private const val REST_DUR = 0.75f

        private const val TRANS_DUR = 0.6f

        private const val SHOOT_DUR = 0.25f
        private const val SHOOT_OFFSET_X = 0.5f
        private const val SHOOT_OFFSET_Y = 0.25f

        private const val BALL_GRAVITY = 22.5f
        private const val DEFAULT_BALL_GRAVITY_SCALAR = 1f

        private val regions = ObjectMap<String, TextureRegion>()
        private val STATE_KEYS = PopupCanonState.entries.map { it.name.lowercase() }.toTypedArray()
    }

    private enum class PopupCanonState { REST, RISE, SHOOT, FALL }

    override lateinit var direction: Direction
    override lateinit var facing: Facing

    private val canMove: Boolean
        get() = !services.gameCamera.rotating

    private val loop = Loop(PopupCanonState.entries.toGdxArray())

    private val timers = objectMapOf(
        "rest" pairTo Timer(REST_DUR),
        "rise" pairTo Timer(
            TRANS_DUR, gdxArrayOf(
                TimeMarkedRunnable(0f) { transState = Size.SMALL },
                TimeMarkedRunnable(0.25f) { transState = Size.MEDIUM },
                TimeMarkedRunnable(0.5f) { transState = Size.LARGE }
            )),
        "fall" pairTo Timer(
            TRANS_DUR, gdxArrayOf(
                TimeMarkedRunnable(0f) { transState = Size.LARGE },
                TimeMarkedRunnable(0.25f) { transState = Size.MEDIUM },
                TimeMarkedRunnable(0.5f) { transState = Size.SMALL }
            )),
        "shoot" pairTo Timer(SHOOT_DUR, gdxArrayOf(TimeMarkedRunnable(0.25f) { shoot() }))
    )
    private var ballGravityScalar = DEFAULT_BALL_GRAVITY_SCALAR

    private lateinit var transState: Size

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
            regions.put("rest", atlas.findRegion("$TAG/Down"))
            regions.put("trans", atlas.findRegion("$TAG/Rise"))
            regions.put("shoot", atlas.findRegion("$TAG/Up"))
        }
        super.init()
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        loop.reset()
        timers.values().forEach { it.reset() }

        ballGravityScalar = spawnProps.getOrDefault(
            "${ConstKeys.GRAVITY}_${ConstKeys.SCALAR}",
            DEFAULT_BALL_GRAVITY_SCALAR,
            Float::class
        )

        direction =
            Direction.valueOf(spawnProps.getOrDefault(ConstKeys.DIRECTION, ConstKeys.UP, String::class).uppercase())
        if (direction.isVertical()) body.setSize(
            width = BODY_WIDTH * ConstVals.PPM,
            height = BODY_HEIGHT * ConstVals.PPM
        ) else body.setSize(
            width = BODY_HEIGHT * ConstVals.PPM,
            height = BODY_WIDTH * ConstVals.PPM
        )

        val position = DirectionPositionMapper.getInvertedPosition(direction)
        val bounds = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!
        body.positionOnPoint(bounds.getPositionPoint(position), position)

        FacingUtils.setFacingOf(this)

        transState = Size.SMALL
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }

    private fun shoot() {
        val offset = GameObjectPools.fetch(Vector2::class)
        when (direction) {
            Direction.UP -> offset.set(SHOOT_OFFSET_X * facing.value, SHOOT_OFFSET_Y)
            Direction.DOWN -> offset.set(SHOOT_OFFSET_X * -facing.value, -SHOOT_OFFSET_Y)
            Direction.LEFT -> offset.set(-SHOOT_OFFSET_Y, SHOOT_OFFSET_X * facing.value)
            Direction.RIGHT -> offset.set(SHOOT_OFFSET_Y, SHOOT_OFFSET_X * -facing.value)
        }.scl(ConstVals.PPM.toFloat())

        val spawn = body.getCenter().add(offset)

        val impulse = GameObjectPools.fetch(Vector2::class)
        when (direction) {
            Direction.UP -> impulse.set(SHOOT_X * facing.value, SHOOT_Y)
            Direction.DOWN -> impulse.set(SHOOT_X * -facing.value, -SHOOT_Y)
            Direction.LEFT -> impulse.set(-SHOOT_Y, SHOOT_X * facing.value)
            Direction.RIGHT -> impulse.set(SHOOT_Y, SHOOT_X * -facing.value)
        }.scl(ConstVals.PPM.toFloat())

        val gravity = GameObjectPools.fetch(Vector2::class)
        gravity.set(0f, -BALL_GRAVITY).scl(ballGravityScalar * ConstVals.PPM.toFloat())

        val explodingBall = MegaEntityFactory.fetch(ExplodingBall::class)!!
        explodingBall.spawn(
            props(
                ConstKeys.POSITION pairTo spawn,
                ConstKeys.IMPULSE pairTo impulse,
                ConstKeys.GRAVITY pairTo gravity
            )
        )

        requestToPlaySound(SoundAsset.CHILL_SHOOT_SOUND, false)
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            if (!canMove) return@add

            val state = loop.getCurrent()
            if (state != PopupCanonState.SHOOT) FacingUtils.setFacingOf(this)

            val timer = timers.get(state.name.lowercase())
            timer.update(delta)
            if (timer.isFinished()) {
                timer.reset()
                loop.next()
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val bodyFixture = Fixture(body, FixtureType.BODY, GameRectangle(body))
        body.addFixture(bodyFixture)

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameRectangle())
        body.addFixture(damagerFixture)
        debugShapes.add { damagerFixture }

        val damageableFixture = Fixture(body, FixtureType.DAMAGEABLE, GameRectangle(body))
        body.addFixture(damageableFixture)
        debugShapes.add { if (damageableFixture.isActive()) damageableFixture.getShape() else null }

        body.preProcess.put(ConstKeys.DEFAULT) {
            val height = when (transState) {
                Size.LARGE -> 1.5f
                Size.MEDIUM -> 1f
                Size.SMALL -> 0.25f
            } * ConstVals.PPM

            val shift = when (transState) {
                Size.LARGE -> 0f
                Size.MEDIUM -> -0.25f
                Size.SMALL -> -0.525f
            } * ConstVals.PPM

            val damagerBounds = damagerFixture.rawShape as GameRectangle
            val damageableBounds = damageableFixture.rawShape as GameRectangle
            if (direction.isVertical()) {
                damagerBounds.setSize(
                    width = DAMAGER_WIDTH * ConstVals.PPM,
                    height = height
                )
                damageableBounds.setSize(
                    width = body.getWidth(),
                    height = height
                )
            } else {
                damagerBounds.setSize(
                    width = height,
                    height = DAMAGER_WIDTH * ConstVals.PPM
                )
                damageableBounds.setSize(
                    width = height,
                    height = body.getHeight()
                )
            }
            (bodyFixture.rawShape as GameRectangle).setSize(
                width = body.getWidth(),
                height = body.getHeight()
            )

            when (direction) {
                Direction.UP -> damagerFixture.offsetFromBodyAttachment.set(0f, shift)
                Direction.DOWN -> damagerFixture.offsetFromBodyAttachment.set(0f, -shift)
                Direction.LEFT -> damagerFixture.offsetFromBodyAttachment.set(-shift, 0f)
                Direction.RIGHT -> damagerFixture.offsetFromBodyAttachment.set(shift, 0f)
            }
            damageableFixture.offsetFromBodyAttachment.set(damagerFixture.offsetFromBodyAttachment)
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(2f * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.setOriginCenter()
            sprite.rotation = direction.rotation

            val position = DirectionPositionMapper.getPosition(direction).opposite()
            sprite.setPosition(body.getPositionPoint(position), position)

            sprite.hidden = damageBlink

            when (direction) {
                Direction.UP, Direction.DOWN -> sprite.setFlip(isFacing(Facing.RIGHT), false)
                Direction.LEFT, Direction.RIGHT -> sprite.setFlip(false, isFacing(Facing.RIGHT))
            }
        }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = { STATE_KEYS[loop.getCurrent().ordinal] }
        val animations = objectMapOf<String, IAnimation>(
            "frozen" pairTo Animation(regions.get("rest")),
            "rest" pairTo Animation(regions.get("rest")),
            "rise" pairTo Animation(regions.get("trans"), 2, 3, 0.1f, false),
            "shoot" pairTo Animation(regions.get("shoot")),
            "fall" pairTo Animation(regions.get("trans"), 2, 3, 0.1f, false).reversed()
        )
        val animator = Animator(keySupplier, animations)
        return AnimationsComponent(this, animator)
    }
}
