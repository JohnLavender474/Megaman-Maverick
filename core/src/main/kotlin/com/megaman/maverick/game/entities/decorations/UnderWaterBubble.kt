package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Speed
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.setToDirection
import com.maverick.game.engine.common.extensions.stepped
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.special.Mud
import com.megaman.maverick.game.utils.extensions.getRotatedBounds

class UnderWaterBubble(services: MegaServices) : MegaGameEntity(services), ICullableEntity, ISpritesEntity,
    IDirectional {

    companion object {
        const val TAG = "UnderWaterBubble"
        private const val SLOW_SPEED = 2.5f
        private const val FAST_SPEED = 8f
        private const val TIME_TO_FADE = 0.5f
        private var region: TextureRegion? = null
    }

    override lateinit var direction: Direction

    private val position = Vector2()
    private val velocity = Vector2()

    private val fadeTimer = Timer(TIME_TO_FADE)

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (region == null) region = services.assets.getTextureRegion(TextureAsset.DECORATIONS_1.source, TAG)
        super.init()
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
        addComponent(defineUpdatablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        position.set(spawn)

        direction = spawnProps.get(ConstKeys.DIRECTION, Direction::class)!!

        val speed = spawnProps.get(ConstKeys.SPEED, Speed::class)
        if (speed != null)
            velocity
                .setToDirection(direction)
                .scl((if (speed == Speed.SLOW) SLOW_SPEED else FAST_SPEED) * ConstVals.PPM)

        fadeTimer.reset()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        velocity.setZero()
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        position.add(velocity.x * delta, velocity.y * delta)

        if (!services.gameCamera.getRotatedBounds().contains(position)) {
            GameLogger.debug(TAG, "update(): out of game cam, destroy")
            destroy()
            return@UpdatablesComponent
        }

        fadeTimer.update(delta)
        if (fadeTimer.isFinished()) {
            GameLogger.debug(TAG, "update(): finish fading, destroy")
            destroy()
        }
    })

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.FOREGROUND, 2))
        sprite.setSize(2f * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.setOriginCenter()
            sprite.rotation = direction.rotation

            sprite.setCenter(position)

            val alpha = 1f - fadeTimer.getRatio().stepped(10)
            // a bubble draws above the mud, so under the surface it turns into its own black silhouette
            val shade = if (Mud.isSubmerged(position)) 0f else 1f
            sprite.setColor(shade, shade, shade, alpha)
        }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val animation = Animation(region!!, 2, 1, 0.1f, true)
        val animator = Animator(animation)
        return AnimationsComponent(this, animator)
    }

    override fun getType() = EntityType.DECORATION
}
