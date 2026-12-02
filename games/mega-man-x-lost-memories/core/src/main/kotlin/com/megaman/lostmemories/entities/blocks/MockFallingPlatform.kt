package com.megaman.lostmemories.entities.blocks

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.world.body.getEntity
import com.megaman.maverick.game.world.body.getPositionPoint
import kotlin.math.max

class MockFallingPlatform(services: MegaServices) : Block(services), ISpritesEntity, IEventListener {

    companion object {
        const val TAG = "MockFallingPlatform"
        private const val SHAKE_DUR = 0.5f
        private const val FALL_DUR = 2f
        private const val GONE_DUR = 1.5f
        private const val FALL_ACCELERATION = 20f
        private const val MAX_FALL_SPEED = 12f
        private const val SHAKE_OFFSET = 2f
        private var region: TextureRegion? = null
    }

    private enum class MockFallingPlatformState { IDLE, SHAKE, FALL, GONE }

    override val eventKeyMask = objectSetOf<Any>(EventType.LEVEL_RESET)

    private lateinit var state: MockFallingPlatformState
    private val home = GameRectangle()
    private val shakeTimer = Timer(SHAKE_DUR)
    private val fallTimer = Timer(FALL_DUR)
    private val goneTimer = Timer(GONE_DUR)

    override fun init(vararg params: Any) {
        // TODO: temporary art reused from Platforms1/DropperLift/Closed (item 185)
        if (region == null) region =
            services.assets.getTextureRegion(TextureAsset.PLATFORMS_1.source, "DropperLift/Closed")
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineSpritesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.CULL_OUT_OF_BOUNDS, false)
        super.onSpawn(spawnProps)
        home.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        services.events.addListener(this)
        resetToHome()
    }

    override fun onDestroy() {
        super.onDestroy()
        services.events.removeListener(this)
    }

    override fun onEvent(event: Event) {
        if (event.key == EventType.LEVEL_RESET) resetToHome()
    }

    override fun hitByFeet(processState: ProcessState, feetFixture: IFixture) {
        if (state != MockFallingPlatformState.IDLE || feetFixture.getEntity().asPlayer == null) return
        state = MockFallingPlatformState.SHAKE
        shakeTimer.reset()
    }

    private fun resetToHome() {
        state = MockFallingPlatformState.IDLE
        body.set(home)
        body.physics.velocity.setZero()
        body.physics.collisionOn = true
        blockFixture.setActive(true)
        shakeTimer.reset()
        fallTimer.reset()
        goneTimer.reset()
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        when (state) {
            MockFallingPlatformState.IDLE -> body.physics.velocity.setZero()

            MockFallingPlatformState.SHAKE -> {
                shakeTimer.update(delta)
                if (shakeTimer.isFinished()) {
                    state = MockFallingPlatformState.FALL
                    fallTimer.reset()
                }
            }

            MockFallingPlatformState.FALL -> {
                val velocity = body.physics.velocity
                velocity.x = 0f
                velocity.y = max(velocity.y - FALL_ACCELERATION * ConstVals.PPM * delta, -MAX_FALL_SPEED * ConstVals.PPM)
                fallTimer.update(delta)
                if (fallTimer.isFinished()) {
                    state = MockFallingPlatformState.GONE
                    velocity.setZero()
                    body.physics.collisionOn = false
                    blockFixture.setActive(false)
                    goneTimer.reset()
                }
            }

            MockFallingPlatformState.GONE -> {
                goneTimer.update(delta)
                if (goneTimer.isFinished()) resetToHome()
            }
        }
    })

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, -1))
        sprite.setSize(1.5f * ConstVals.PPM, ConstVals.PPM.toFloat())
        sprite.setRegion(region!!)
        val spritesComponent = SpritesComponent(sprite)
        spritesComponent.putPreProcess { _, _ ->
            sprite.setPosition(body.getPositionPoint(Position.TOP_CENTER), Position.TOP_CENTER)
            if (state == MockFallingPlatformState.SHAKE) {
                val step = (shakeTimer.time * 20f).toInt()
                sprite.translateX(if (step % 2 == 0) SHAKE_OFFSET else -SHAKE_OFFSET)
            }
            sprite.hidden = state == MockFallingPlatformState.GONE
        }
        return spritesComponent
    }
}
