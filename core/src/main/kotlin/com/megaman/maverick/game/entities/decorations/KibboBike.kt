package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.orderedMapOf
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.entities.utils.getStandardEventCullingLogic
import com.megaman.maverick.game.utils.AnimationUtils
import com.megaman.maverick.game.world.body.getPositionPoint
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.StandardGravity
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.isSensing
import kotlin.math.abs
import kotlin.math.sign

class KibboBike(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IAnimatedEntity,
    ICullableEntity, IFaceable {

    companion object {
        const val TAG = "KibboBike"

        private const val GROUND_DECEL = 16f

        private const val GRAVITY = 56.25f
        private const val GROUND_GRAVITY = 0.15f
        private val STANDARD_GRAVITY = StandardGravity(
            ground = GROUND_GRAVITY,
            air = GRAVITY
        )

        private const val BODY_WIDTH = 2f
        private const val BODY_HEIGHT = 1.5f
        private const val FEET_WIDTH = 0.5f
        private const val SPRITE_SIZE = 4f

        private val animDefs = orderedMapOf(
            "ride" pairTo AnimationDef(
                rows = 2,
                cols = 1,
                duration = 0.1f,
                loop = true
            ),
            "jump" pairTo AnimationDef(
                rows = 2,
                cols = 1,
                duration = 0.1f,
                loop = true
            ),
            "park" pairTo AnimationDef()
        )
        private val regions = ObjectMap<String, TextureRegion>()
    }

    override lateinit var facing: Facing

    private val animations = ObjectMap<String, IAnimation>()

    private val cullOnEvents = getStandardEventCullingLogic(this)
    private val cullOutOfBounds = getGameCameraCullingLogic(this)

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) AnimationUtils.loadRegions(
            tag = TAG,
            atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source),
            keys = animDefs.keys(),
            regions = regions
        )
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
        addComponent(defineUpdatablesComponent())
        addComponent(CullablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        body.setBottomCenterToPoint(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        facing = spawnProps.get(ConstKeys.FACING, Facing::class)!!
        body.physics.velocity.set(spawnProps.get(ConstKeys.VELOCITY, Float::class)!!, 0f)
        cullOnEvents.reset()
        cullOutOfBounds.reset()
        putCullable(
            key = ConstKeys.CULL_EVENTS,
            cullable = cullOnEvents
        )
        putCullable(
            key = ConstKeys.CULL_OUT_OF_BOUNDS,
            cullable = cullOutOfBounds
        )
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (body.isSensing(BodySense.FEET_ON_GROUND)) {
            val velocityX = body.physics.velocity.x
            val decel = GROUND_DECEL * ConstVals.PPM * delta
            body.physics.velocity.x = if (abs(velocityX) <= decel) 0f else velocityX - decel * sign(velocityX)
        }
    })

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(
            width = BODY_WIDTH * ConstVals.PPM,
            height = BODY_HEIGHT * ConstVals.PPM
        )
        body.physics.applyFrictionX = false
        body.drawingColor = Color.GRAY
        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val leftFixture = Fixture(
            body = body,
            type = FixtureType.SIDE,
            rawShape = GameRectangle().setSize(0.1f * ConstVals.PPM)
        )
        leftFixture.putProperty(
            key = ConstKeys.SIDE,
            p = ConstKeys.LEFT
        )
        leftFixture.offsetFromBodyAttachment.x = -body.getWidth() / 2f
        body.addFixture(leftFixture)
        debugShapes.add { leftFixture }

        val rightFixture = Fixture(
            body = body,
            type = FixtureType.SIDE,
            rawShape = GameRectangle().setSize(0.1f * ConstVals.PPM)
        )
        rightFixture.putProperty(
            key = ConstKeys.SIDE,
            p = ConstKeys.RIGHT
        )
        rightFixture.offsetFromBodyAttachment.x = body.getWidth() / 2f
        body.addFixture(rightFixture)
        debugShapes.add { rightFixture }

        val feetFixture = Fixture(
            body = body,
            type = FixtureType.FEET,
            rawShape = GameRectangle().setSize(
                width = FEET_WIDTH * ConstVals.PPM,
                height = 0.1f * ConstVals.PPM
            )
        )
        feetFixture.offsetFromBodyAttachment.y = -body.getHeight() / 2f
        body.addFixture(feetFixture)
        debugShapes.add { feetFixture }

        body.preProcess.put(ConstKeys.GRAVITY, STANDARD_GRAVITY)
        body.preProcess.put(ConstKeys.DEFAULT) {
            val velocityX = body.physics.velocity.x
            if ((velocityX < 0f && body.isSensing(BodySense.SIDE_TOUCHING_BLOCK_LEFT)) ||
                (velocityX > 0f && body.isSensing(BodySense.SIDE_TOUCHING_BLOCK_RIGHT))
            ) body.physics.velocity.x = 0f
        }

        addComponent(
            DrawableShapesComponent(
                debugShapeSuppliers = debugShapes,
                debug = true
            )
        )
        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            key = TAG,
            sprite = GameSprite().also { sprite -> sprite.setSize(SPRITE_SIZE * ConstVals.PPM) }
        )
        .preProcess { _, sprite ->
            sprite.setFlip(isFacing(Facing.RIGHT), false)
            val position = Position.BOTTOM_CENTER
            sprite.setPosition(
                p = body.getPositionPoint(position),
                pos = position
            )
        }
        .build()

    private fun animationKey() = when {
        !body.isSensing(BodySense.FEET_ON_GROUND) -> "jump"
        body.physics.velocity.x == 0f -> "park"
        else -> "ride"
    }

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            Animator(
                keySupplier = { animationKey() },
                animations = buildAnimations()
            )
        )
        .build()

    private fun buildAnimations(): ObjectMap<String, IAnimation> {
        AnimationUtils.loadAnimationDefs(
            animDefs = animDefs,
            animations = animations,
            regions = regions
        )
        return animations
    }

    override fun getType() = EntityType.DECORATION
}
