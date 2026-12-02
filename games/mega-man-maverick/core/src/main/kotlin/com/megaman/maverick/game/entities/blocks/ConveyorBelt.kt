package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.OrderedMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimator
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.interfaces.UpdateFunction
import com.maverick.game.engine.common.objects.GamePair
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IDrawableShapesEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.animations.AnimationDef
import com.maverick.game.engine.assets.TextureAsset
import com.maverick.game.engine.utils.VelocityAlteration
import com.maverick.game.engine.utils.VelocityAlterationType
import com.maverick.game.engine.world.body.FixtureType
import com.maverick.game.engine.world.body.Receivers
import com.maverick.game.engine.world.body.getBody
import com.maverick.game.engine.world.body.setEntity
import com.maverick.game.engine.world.body.setReceiver
import com.maverick.game.engine.entities.blocks.Block

class ConveyorBelt(services: MegaServices) : Block(services), ISpritesEntity, IAnimatedEntity, IDrawableShapesEntity,
    IDirectional {

    companion object {
        const val TAG = "ConveyorBelt"
        const val DEFAULT_TYPE = "default"
        const val GREEN_TYPE = "green"
        const val LAB_TYPE = "lab"
        private const val FORCE_IMPULSE = 20f
        private const val FORCE_MAX = 30f
        private val regions = ObjectMap<String, TextureRegion>()
        private val animDefs = ObjectMap<String, AnimationDef>()
    }

    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }

    private var forceFixture: Fixture? = null

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.PLATFORMS_1.source)

            regions.put("lLeft", atlas.findRegion("$TAG/LeftPart-MoveLeft"))
            regions.put("lRight", atlas.findRegion("$TAG/LeftPart-MoveRight"))
            regions.put("rLeft", atlas.findRegion("$TAG/RightPart-MoveLeft"))
            regions.put("rRight", atlas.findRegion("$TAG/RightPart-MoveRight"))
            regions.put("middle", atlas.findRegion("$TAG/MiddlePart"))

            regions.put("lLeft_green", atlas.findRegion("$TAG/LeftPart-MoveLeft-Green"))
            regions.put("lRight_green", atlas.findRegion("$TAG/LeftPart-MoveRight-Green"))
            regions.put("rLeft_green", atlas.findRegion("$TAG/RightPart-MoveLeft-Green"))
            regions.put("rRight_green", atlas.findRegion("$TAG/RightPart-MoveRight-Green"))
            regions.put("mLeft_green", atlas.findRegion("$TAG/MiddlePart-MoveLeft-Green"))
            regions.put("mRight_green", atlas.findRegion("$TAG/MiddlePart-MoveRight-Green"))

            regions.put("lLeft_lab", atlas.findRegion("$TAG/LeftPart-MoveLeft-Lab"))
            regions.put("lRight_lab", atlas.findRegion("$TAG/LeftPart-MoveRight-Lab"))
            regions.put("rLeft_lab", atlas.findRegion("$TAG/RightPart-MoveLeft-Lab"))
            regions.put("rRight_lab", atlas.findRegion("$TAG/RightPart-MoveRight-Lab"))
            regions.put("mLeft_lab", atlas.findRegion("$TAG/MiddlePart-MoveLeft-Lab"))
            regions.put("mRight_lab", atlas.findRegion("$TAG/MiddlePart-MoveRight-Lab"))
        }
        if (animDefs.isEmpty) {
            animDefs.put(DEFAULT_TYPE, AnimationDef(1, 2, 0.075f))
            animDefs.put(GREEN_TYPE, AnimationDef(2, 2, 0.075f))
            animDefs.put(LAB_TYPE, AnimationDef(2, 2, 0.075f))
        }

        super.init()

        addComponent(defineUpdatablesComponent())

        forceFixture = Fixture(body, FixtureType.FORCE, GameRectangle())
        forceFixture!!.offsetFromBodyAttachment.y = ConstVals.PPM / 8f
        forceFixture!!.setEntity(this)
        body.addFixture(forceFixture!!)
        addDebugShapeSupplier debug@{
            forceFixture!!.drawingColor = if (forceFixture!!.isActive()) Color.BLUE else Color.GRAY
            return@debug forceFixture!!
        }
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.CULL_OUT_OF_BOUNDS, false)
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val bounds = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!
        (forceFixture!!.rawShape as GameRectangle).setSize(
            bounds.getWidth() - ConstVals.PPM / 4f,
            bounds.getHeight()
        )

        val left = spawnProps.get(ConstKeys.LEFT, Boolean::class)!!

        var forceX = FORCE_IMPULSE * ConstVals.PPM
        if (left) forceX = -forceX

        forceFixture!!.setReceiver(Receivers.VELOCITY_ALTERATION) { fixture, delta, _ ->
            val body = fixture.getBody()
            if (direction == Direction.UP) when {
                (left && body.physics.velocity.x <= -FORCE_MAX * ConstVals.PPM) ||
                    (!left && body.physics.velocity.x >= FORCE_MAX * ConstVals.PPM) -> VelocityAlteration.addNone()
                else -> VelocityAlteration(forceX = forceX * delta, actionX = VelocityAlterationType.ADD)
            } else when {
                (left && body.physics.velocity.x >= FORCE_MAX * ConstVals.PPM) ||
                    (!left && body.physics.velocity.x <= -FORCE_MAX * ConstVals.PPM) -> VelocityAlteration.addNone()
                else -> VelocityAlteration(forceX = -forceX * delta, actionX = VelocityAlterationType.ADD)
            }
        }

        val type = spawnProps.getOrDefault(ConstKeys.TYPE, DEFAULT_TYPE, String::class)

        val sprites = OrderedMap<Any, GameSprite>()
        val preProcess = OrderedMap<Any, UpdateFunction<GameSprite>>()
        val animators = Array<GamePair<() -> GameSprite, IAnimator>>()
        val numParts = (bounds.getWidth() / ConstVals.PPM).toInt()
        for (i in 0 until numParts) {
            val part = if (i == 0) "left" else if (i == numParts - 1) "right" else "middle $i"
            var regionKey = when (part) {
                "left" -> if (left) "lLeft" else "lRight"
                "right" -> if (left) "rLeft" else "rRight"
                else -> when (type) {
                    DEFAULT_TYPE -> "middle"
                    GREEN_TYPE, LAB_TYPE -> if (left) "mLeft" else "mRight"
                    else -> throw IllegalArgumentException("Illegal type: $type")
                }
            }

            if (type != DEFAULT_TYPE) regionKey = "${regionKey}_${type}"

            val region = regions[regionKey]
            val animDef = animDefs[type]
            val animation = Animation(region, animDef.rows, animDef.cols, animDef.durations, true)

            val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, -1))
            sprite.setBounds(
                bounds.getX() + i * ConstVals.PPM,
                bounds.getY(),
                ConstVals.PPM.toFloat(),
                ConstVals.PPM.toFloat()
            )

            sprites.put(part, sprite)

            preProcess.put(part) { _, _ ->
                sprite.setOriginCenter()
                sprite.rotation = direction.rotation
            }

            animators.add({ sprite } pairTo Animator(animation))
        }

        addComponent(SpritesComponent(sprites))
        addComponent(AnimationsComponent(animators))
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({
        direction = services.gravity.direction
    })
}
