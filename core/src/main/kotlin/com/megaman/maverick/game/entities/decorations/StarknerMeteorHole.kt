package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.utils.misc.NesPixelGrid

/**
 * The crater that the red Starkner's meteor leaves in the floor. It stays until the level clears its entities. The
 * star in the ground draws behind the terrain, so its part under the floor top is hidden, and this crater, in front
 * of the terrain, shows the pit around it.
 */
class StarknerMeteorHole(services: MegaServices) : MegaGameEntity(services), ISpritesEntity {

    companion object {
        const val TAG = "StarknerMeteorHole"
        internal const val WIDTH = 36
        internal const val HEIGHT = 16
        /** The row of the art that lies on the floor top, in NES px up from the art's bottom. */
        internal const val FLOOR_ROW = 10
        /** Under Mega Man (1), the black hole (-1) and its ring (-2). */
        private const val PRIORITY = -3
        private var region: TextureRegion? = null
    }

    private val floorTop = Vector2()

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (region == null) region = services.assets.getTextureAtlas(TextureAsset.DECORATIONS_1.source).findRegion(TAG)
        super.init()
        addComponent(defineSpritesComponent())
    }

    /** Spawns with [ConstKeys.POSITION], the point of the floor top under the crater's center. */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        floorTop.set(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
    }

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, PRIORITY)))
        .preProcess { _, sprite ->
            sprite.setRegion(region!!)
            sprite.setSize(WIDTH * NesPixelGrid.PIXEL, HEIGHT * NesPixelGrid.PIXEL)
            sprite.setPosition(
                NesPixelGrid.snap(floorTop.x - WIDTH / 2f * NesPixelGrid.PIXEL),
                NesPixelGrid.snap(floorTop.y - FLOOR_ROW * NesPixelGrid.PIXEL)
            )
        }
        .build()

    override fun getType() = EntityType.DECORATION
}
