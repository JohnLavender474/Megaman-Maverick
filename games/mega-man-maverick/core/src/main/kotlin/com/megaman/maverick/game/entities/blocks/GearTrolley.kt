package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IMotionEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.motion.MotionComponent
import com.maverick.game.engine.motion.MotionComponent.MotionDefinition
import com.maverick.game.engine.motion.Trajectory
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.assets.TextureAsset
import com.maverick.game.engine.events.EventType
import com.maverick.game.engine.utils.extensions.getCenter
import com.maverick.game.engine.world.body.getCenter
import com.maverick.game.engine.entities.blocks.Block

class GearTrolley(services: MegaServices) : Block(services), IMotionEntity, ISpritesEntity, IEventListener {

    companion object {
        private var region: TextureRegion? = null

        private const val WIDTH = 1.25f
        private const val HEIGHT = 0.35f
    }

    override val eventKeyMask = objectSetOf<Any>(
        EventType.LEVEL_RESET, EventType.BEGIN_ROOM_TRANS, EventType.END_ROOM_TRANS
    )

    override fun init(vararg params: Any) {
        super.init()
        if (region == null) region =
            services.assets.getTextureRegion(TextureAsset.PLATFORMS_1.source, "GearTrolleyPlatform")
        addComponent(defineSpritesCompoent())
        addComponent(defineAnimationsComponent())
        addComponent(MotionComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.CULL_OUT_OF_BOUNDS, false)
        super.onSpawn(spawnProps)

        services.events.addListener(this)

        val spawn = (spawnProps.get(ConstKeys.BOUNDS) as GameRectangle).getCenter()
        val bounds = GameRectangle().setSize(WIDTH * ConstVals.PPM, HEIGHT * ConstVals.PPM)
        bounds.setBottomCenterToPoint(spawn)
        body.set(bounds)

        val trajectory = Trajectory(spawnProps.get(ConstKeys.TRAJECTORY) as String, ConstVals.PPM)
        val motionDefinition = MotionDefinition(motion = trajectory,
            function = { value, _ -> body.physics.velocity.set(value) },
            onReset = { body.set(bounds) })

        putMotionDefinition(ConstKeys.TRAJECTORY, motionDefinition)
    }

    override fun onDestroy() {
        super.onDestroy()
        services.events.removeListener(this)
    }

    override fun onEvent(event: Event) {
        when (event.key) {
            EventType.BEGIN_ROOM_TRANS -> {
                defaultSprite.hidden = true
                resetMotionComponent()
            }

            EventType.END_ROOM_TRANS -> defaultSprite.hidden = false
            EventType.LEVEL_RESET -> resetMotionComponent()
        }
    }

    private fun defineSpritesCompoent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, -1))
        sprite.setSize(1.5f * ConstVals.PPM)
        val spritesComponent = SpritesComponent(sprite)
        spritesComponent.putPreProcess { _, _ ->
            sprite.setPosition(body.getCenter(), Position.CENTER)
            sprite.translateY(-ConstVals.PPM / 16f)
        }
        return spritesComponent
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val animation = Animation(region!!, 1, 2, 0.15f, true)
        val animator = Animator(animation)
        return AnimationsComponent(this, animator)
    }
}
