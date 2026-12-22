package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.splitAndFlatten
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.utils.misc.NesPixelGrid

/**
 * The tear in space that a player drops out of after the fall through the black hole library: it opens over
 * [OPEN_TIME], flickers for [HOLD_TIME] and closes again.
 */
class BlackHoleTear(services: MegaServices) : MegaGameEntity(services), ISpritesEntity {

    companion object {
        const val TAG = "BlackHoleTear"
        const val OPEN_TIME = 0.4f
        const val HOLD_TIME = 0.6f
        const val CLOSE_TIME = 0.3f
        internal const val OPEN_FRAMES = 5
        internal const val FRAMES = 8
        internal const val FLICKER_TIME = 0.08f
        private const val WIDTH = 48f
        private const val HEIGHT = 32f
        /** Under the player's body (1). */
        private const val PRIORITY = 0
        private val regions = Array<TextureRegion>()

        internal fun frameAt(time: Float): Int {
            val closing = time - OPEN_TIME - HOLD_TIME
            return when {
                time < OPEN_TIME -> MathUtils.floor(time / OPEN_TIME * OPEN_FRAMES)
                closing < 0f ->
                    OPEN_FRAMES + MathUtils.floor((time - OPEN_TIME) / FLICKER_TIME) % (FRAMES - OPEN_FRAMES)
                else -> maxOf(OPEN_FRAMES - 1 - MathUtils.floor(closing / CLOSE_TIME * OPEN_FRAMES), 0)
            }
        }
    }

    private val timer = Timer(OPEN_TIME + HOLD_TIME + CLOSE_TIME)
    private val center = Vector2()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) services.assets.getTextureAtlas(TextureAsset.BLACK_HOLE_LIBRARY.source)
            .findRegion("Tear")
            .splitAndFlatten(
                rows = 1,
                columns = FRAMES,
                out = regions
            )
        super.init()
        addComponent(defineSpritesComponent())
        addComponent(UpdatablesComponent({ delta ->
            timer.update(delta)
            if (timer.isFinished()) destroy()
        }))
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        NesPixelGrid.snap(center.set(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!))
        timer.reset()
    }

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            TAG,
            GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, PRIORITY)).also {
                it.setSize(WIDTH * NesPixelGrid.PIXEL, HEIGHT * NesPixelGrid.PIXEL)
                it.setOriginCenter()
            }
        )
        .preProcess { _, sprite ->
            sprite.setRegion(regions[frameAt(timer.time)])
            sprite.setCenter(center)
            sprite.rotation = services.gravity.direction.rotation
        }
        .build()

    override fun getType() = EntityType.DECORATION
}
