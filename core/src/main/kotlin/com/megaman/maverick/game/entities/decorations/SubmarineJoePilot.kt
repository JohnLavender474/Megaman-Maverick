package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Speed
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.utils.extensions.getRotatedBounds
import com.megaman.maverick.game.world.body.*

/** Joe himself after a mine blast: he swims up, choking, and off the top of the view. */
class SubmarineJoePilot(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IAnimatedEntity,
    ICullableEntity {

    companion object {
        const val TAG = "SubmarineJoePilot"
        private const val REGION = "SubmarineJoe/swim"
        private const val SWIM_SPEED = 5f
        private const val SWAY_SPEED = 1.5f
        private const val SWAY_FREQUENCY = 10f
        private const val BUBBLE_DELAY = 0.2f
        private var region: TextureRegion? = null
    }

    private var flip = false
    private var time = 0f
    private val bubbleDelay = Timer(BUBBLE_DELAY)

    override fun getType() = EntityType.DECORATION

    override fun init(vararg params: Any) {
        if (region == null) region = services.assets.getTextureRegion(TextureAsset.ENEMIES_1.source, REGION)
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(AnimationsComponent(this, Animator(Animation(region!!, 1, 4, 0.1f, true))))
        addComponent(CullablesComponent(objectMapOf(ConstKeys.CULL_OUT_OF_BOUNDS pairTo getGameCameraCullingLogic(this))))
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        body.setCenter(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        flip = spawnProps.get(ConstKeys.FLIP, Boolean::class)!!
        time = 0f
        bubbleDelay.reset()
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        time += delta
        val sway = MathUtils.cos(time * SWAY_FREQUENCY) * SWAY_SPEED
        body.physics.velocity.set(sway, SWIM_SPEED).scl(ConstVals.PPM.toFloat())

        bubbleDelay.update(delta)
        if (bubbleDelay.isFinished()) {
            bubbleDelay.reset()
            spawnBubble()
        }

        if (body.getBounds().getY() > services.gameCamera.getRotatedBounds().getMaxY()) destroy()
    })

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(1.5f * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(2f * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.setCenter(body.getCenter())
            sprite.setFlip(flip, false)
        }
        return component
    }

    private fun spawnBubble() {
        val bubble = MegaEntityFactory.fetch(UnderWaterBubble::class)!!
        bubble.spawn(
            props(
                ConstKeys.SPEED pairTo Speed.SLOW,
                ConstKeys.POSITION pairTo body.getCenter(),
                ConstKeys.DIRECTION pairTo Direction.UP
            )
        )
    }
}
