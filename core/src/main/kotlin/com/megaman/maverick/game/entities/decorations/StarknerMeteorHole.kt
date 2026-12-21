package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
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
import com.megaman.maverick.game.entities.utils.GroundProbe
import com.megaman.maverick.game.utils.misc.NesPixelGrid

/**
 * The crater that the red Starkner's meteor leaves in the floor. It stays until the level clears its entities. The
 * star in the ground draws behind the terrain, so its part under the floor top is hidden, and this crater, in front
 * of the terrain, shows the pit around it. It is cut off where the floor ends and at the face of a higher block.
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
        /** Thinner than a column, so that a rounding error at a block's edge does not add a column. */
        private const val PROBE_WIDTH = 1f
        /** Keeps the probes off the floor top, which the caller rounds to a whole px. */
        private const val PROBE_GAP = 1f
        private var region: TextureRegion? = null
    }

    private val floorTop = Vector2()
    private val probeArea = GameRectangle()
    private var firstColumn = 0
    private var endColumn = 0

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (region == null) region = services.assets.getTextureAtlas(TextureAsset.DECORATIONS_1.source).findRegion(TAG)
        super.init()
        addComponent(defineSpritesComponent())
    }

    /**
     * Spawns with [ConstKeys.POSITION], the point of the floor top under the crater's center, and [ConstKeys.PROBE],
     * the [GroundProbe] that finds how far the floor runs.
     */
    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        floorTop.set(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        fitToFloor(spawnProps.get(ConstKeys.PROBE, GroundProbe::class)!!)
    }

    /** Finds the columns of the art, in NES px, that lie on the floor with no break from the center out. */
    private fun fitToFloor(probe: GroundProbe) {
        firstColumn = WIDTH / 2
        endColumn = WIDTH / 2
        while (firstColumn > 0 && isOnFloor(firstColumn - 1, probe)) firstColumn--
        while (endColumn < WIDTH && isOnFloor(endColumn, probe)) endColumn++
    }

    private fun isOnFloor(column: Int, probe: GroundProbe): Boolean {
        val x = columnX(column) + (NesPixelGrid.PIXEL - PROBE_WIDTH) / 2f
        probeArea.set(x, floorTop.y - NesPixelGrid.PIXEL, PROBE_WIDTH, PROBE_GAP)
        if (!probe.overlapsBlockingSolid(probeArea)) return false
        val rimHeight = (HEIGHT - FLOOR_ROW) * NesPixelGrid.PIXEL
        probeArea.set(x, floorTop.y + PROBE_GAP, PROBE_WIDTH, rimHeight - PROBE_GAP)
        return !probe.overlapsBlockingSolid(probeArea)
    }

    private fun columnX(column: Int) =
        NesPixelGrid.snap(floorTop.x - WIDTH / 2f * NesPixelGrid.PIXEL) + column * NesPixelGrid.PIXEL

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, PRIORITY)))
        .preProcess { _, sprite ->
            val columns = endColumn - firstColumn
            sprite.hidden = columns == 0
            sprite.setRegion(region!!, firstColumn, 0, columns, HEIGHT)
            sprite.setSize(columns * NesPixelGrid.PIXEL, HEIGHT * NesPixelGrid.PIXEL)
            sprite.setPosition(
                columnX(firstColumn),
                NesPixelGrid.snap(floorTop.y - FLOOR_ROW * NesPixelGrid.PIXEL)
            )
        }
        .build()

    override fun getType() = EntityType.DECORATION
}
