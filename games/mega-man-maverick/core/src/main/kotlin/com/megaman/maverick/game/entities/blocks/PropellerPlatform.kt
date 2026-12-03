package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IMotionEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.motion.MotionComponent
import com.maverick.game.engine.motion.Trajectory
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.assets.TextureAsset
import com.maverick.game.engine.events.EventType
import com.maverick.game.engine.utils.extensions.getCenter
import com.maverick.game.engine.utils.misc.DirectionPositionMapper
import com.maverick.game.engine.world.body.FixtureType
import com.maverick.game.engine.world.body.getPositionPoint
import com.maverick.game.engine.world.body.setEntity
import com.maverick.game.engine.entities.blocks.Block

class PropellerPlatform(services: MegaServices) : Block(services), IMotionEntity, ISpritesEntity, IAnimatedEntity,
    IDamagerEntity, IEventListener, IDirectional {

    companion object {
        const val TAG = "PropellerPlatform"

        private const val BODY_WIDTH = 2f
        private const val BODY_HEIGHT = 0.5f

        private const val DAMAGER_WIDTH = 1.5f
        private const val DAMAGER_HEIGHT = 0.5f
        private const val DAMAGER_OFFSET_Y = 0.75f

        private var region: TextureRegion? = null
    }

    override val eventKeyMask = objectSetOf<Any>(
        EventType.LEVEL_RESET, EventType.BEGIN_ROOM_TRANS, EventType.END_ROOM_TRANS
    )
    override lateinit var direction: Direction

    var hidden = false

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (region == null) region = services.assets.getTextureRegion(TextureAsset.PLATFORMS_1.source, TAG)
        super.init()
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
        addComponent(MotionComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        spawnProps.put(ConstKeys.CULL_OUT_OF_BOUNDS, false)
        super.onSpawn(spawnProps)

        putProperty("${ConstKeys.FEET}_${ConstKeys.SOUND}", false)

        val center = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
        val bounds = GameRectangle().setSize(BODY_WIDTH * ConstVals.PPM, BODY_HEIGHT * ConstVals.PPM).setCenter(center)
        body.set(bounds)

        when {
            spawnProps.containsKey(ConstKeys.DIRECTION) -> {
                var direction = spawnProps.get(ConstKeys.DIRECTION)
                if (direction is String) direction = Direction.valueOf(direction.uppercase())
                this.direction = direction as Direction
            }
            else -> direction = Direction.UP
        }

        val trajectory = Trajectory(spawnProps.get(ConstKeys.TRAJECTORY) as String, ConstVals.PPM)
        val motionDefinition = MotionComponent.MotionDefinition(
            motion = trajectory,
            function = { value, _ -> body.physics.velocity.set(value) },
            onReset = { body.set(bounds) },
            doUpdate = bodyComponent.doUpdate
        )
        putMotionDefinition(ConstKeys.TRAJECTORY, motionDefinition)

        hidden = false

        services.events.addListener(this)
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        clearMotionDefinitions()
        services.events.removeListener(this)
    }

    override fun onEvent(event: Event) {
        when (event.key) {
            EventType.BEGIN_ROOM_TRANS -> {
                hidden = true
                resetMotionComponent()
            }

            EventType.END_ROOM_TRANS -> hidden = false
            EventType.LEVEL_RESET -> resetMotionComponent()
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val component = super.defineBodyComponent()
        val body = component.body

        val damagerFixture = Fixture(
            body,
            FixtureType.DAMAGER,
            GameRectangle().setSize(DAMAGER_WIDTH * ConstVals.PPM, DAMAGER_HEIGHT * ConstVals.PPM)
        )
        damagerFixture.offsetFromBodyAttachment.y = -DAMAGER_OFFSET_Y * ConstVals.PPM
        damagerFixture.setEntity(this)
        body.addFixture(damagerFixture)
        addDebugShapeSupplier { damagerFixture }

        return component
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(2f * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            val position = DirectionPositionMapper.getPosition(direction)
            val bodyPosition = body.getPositionPoint(position)
            sprite.setPosition(bodyPosition, position)

            sprite.setOriginCenter()
            sprite.rotation = direction.rotation

            sprite.hidden = hidden
        }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val animation = Animation(region!!, 1, 8, 0.05f, true)
        val animator = Animator(animation)
        return AnimationsComponent(this, animator)
    }
}
