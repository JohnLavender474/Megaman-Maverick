package com.megaman.maverick.game.weather

import com.badlogic.gdx.maps.MapLayer
import com.badlogic.gdx.maps.MapObject
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.maps.tiled.TiledMap
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.screens.levels.tiled.layers.MegaMapLayerBuilders
import com.megaman.maverick.game.utils.OwnedArray
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

class ShelterField {

    companion object {
        const val LEE = "StormLee"
        const val EXPOSED = "StormExposed"
        const val LEE_TILES = 3
        const val MARGIN_TILES_X = LEE_TILES
        const val MARGIN_TILES_Y = 1
        const val SAMPLES_PER_TILE = 4
        const val SHELTERED_BELOW = 0.25f
        const val BLOCK_MARGIN = ShelterSeeker.REACH + 1f
    }

    private val blocks = OwnedArray { GameRectangle() }
    private val pockets = OwnedArray { GameRectangle() }
    private val lees = OwnedArray { GameRectangle() }
    private val exposed = OwnedArray { GameRectangle() }

    val blockBounds: OwnedArray<GameRectangle>
        get() = blocks
    val pocketBounds: OwnedArray<GameRectangle>
        get() = pockets
    val leeBounds: OwnedArray<GameRectangle>
        get() = lees
    val exposedBounds: OwnedArray<GameRectangle>
        get() = exposed

    private var wind = Facing.LEFT

    private var tileLeft = 0
    private var tileTop = 0
    private var tilesWide = 0
    private var tilesHigh = 0
    private var blockCells = BooleanArray(0)
    private var coverCells = BooleanArray(0)

    private val coverArea = GameRectangle()
    private val blockArea = GameRectangle()
    private val objectBounds = GameRectangle()

    fun load(map: TiledMap, zone: GameRectangle, wind: Facing) {
        blocks.clear()
        pockets.clear()
        lees.clear()
        exposed.clear()
        this.wind = wind

        val ppm = ConstVals.PPM.toFloat()
        val reach = LEE_TILES * ppm
        coverArea.set(zone).translateSize(reach, 0f)
        if (wind == Facing.RIGHT) coverArea.translate(-reach, 0f)
        val margin = BLOCK_MARGIN * ppm
        blockArea.set(zone).translate(-margin, -margin).translateSize(2f * margin, 2f * margin)

        tileLeft = floor(zone.getX() / ppm).toInt() - MARGIN_TILES_X
        tileTop = ceil(zone.getMaxY() / ppm).toInt() + MARGIN_TILES_Y
        tilesWide = ceil(zone.getMaxX() / ppm).toInt() + MARGIN_TILES_X - tileLeft
        tilesHigh = tileTop - (floor(zone.getY() / ppm).toInt() - MARGIN_TILES_Y)
        val cells = tilesWide * tilesHigh
        if (blockCells.size < cells) {
            blockCells = BooleanArray(cells)
            coverCells = BooleanArray(cells)
        }
        blockCells.fill(false, 0, cells)
        coverCells.fill(false, 0, cells)

        val layers = map.layers
        for (i in 0 until layers.count) {
            val layer = layers.get(i)
            if (!layer.isVisible) continue
            when {
                MegaMapLayerBuilders.getLayerKey(layer.name) == ConstKeys.BLOCKS -> loadCovers(layer)
                layer.name == ConstKeys.STORM_SHELTER -> loadOverrides(layer, zone)
            }
        }
        for (i in 0 until blocks.size) markBlockCells(blocks[i])
        for (column in 1 until tilesWide) addPockets(column)
    }

    fun exposedFraction(bounds: GameRectangle): Float {
        val ppm = ConstVals.PPM.toFloat()
        val columns = max(ceil(bounds.getWidth() / ppm * SAMPLES_PER_TILE).toInt(), 1)
        val rows = max(ceil(bounds.getHeight() / ppm * SAMPLES_PER_TILE).toInt(), 1)
        var exposedSamples = 0
        for (column in 0 until columns) {
            val x = bounds.getX() + (column + 0.5f) * bounds.getWidth() / columns
            for (row in 0 until rows) {
                val y = bounds.getY() + (row + 0.5f) * bounds.getHeight() / rows
                if (isExposedAt(x, y)) exposedSamples++
            }
        }
        return exposedSamples.toFloat() / (columns * rows)
    }

    fun isSheltered(bounds: GameRectangle) = exposedFraction(bounds) < SHELTERED_BELOW

    fun overlapsBlock(bounds: GameRectangle) = blocks.any { it.overlaps(bounds) }

    private fun isExposedAt(x: Float, y: Float): Boolean {
        for (i in 0 until exposed.size) if (holds(exposed[i], x, y)) return true
        for (i in 0 until lees.size) if (holds(lees[i], x, y)) return false
        for (i in 0 until pockets.size) if (inPocket(pockets[i], x, y)) return false
        return true
    }

    private fun holds(rect: GameRectangle, x: Float, y: Float) =
        x >= rect.getX() && x < rect.getMaxX() && y >= rect.getY() && y < rect.getMaxY()

    private fun inPocket(pocket: GameRectangle, x: Float, y: Float): Boolean {
        if (!holds(pocket, x, y)) return false
        val distanceFromFace = if (wind == Facing.LEFT) pocket.getMaxX() - x else x - pocket.getX()
        val droop = ConstVals.GAME_PX_PER_NES_PX * StormRoomMap.boundary(
            dx = distanceFromFace / ConstVals.GAME_PX_PER_NES_PX,
            height = pocket.getHeight() / ConstVals.GAME_PX_PER_NES_PX
        )
        return y < pocket.getMaxY() - droop
    }

    private fun loadCovers(layer: MapLayer) {
        val objects = layer.objects
        for (i in 0 until objects.count) {
            val mapObject = objects.get(i)
            loadBlock(mapObject)
            val stormCover = stormCoverOf(mapObject, layer)
            val isCover = when (mapObject.name) {
                null, Block.TAG -> stormCover != false
                else -> stormCover == true
            }
            if (!isCover) continue
            if (mapObject !is RectangleMapObject) throw IllegalArgumentException(
                "Map object ${describe(mapObject, layer)} has ${ConstKeys.STORM_COVER}=true, but only a rectangle " +
                    "can be storm cover. Remove the property or draw the cover as a rectangle."
            )
            objectBounds.set(mapObject.rectangle)
            if (objectBounds.overlaps(coverArea)) markCoverCells(objectBounds)
        }
    }

    // TODO: only rectangles are blocks here, so a slope (a polygon) is no floor for the shelter seeker and a moving
    //  block counts at its map place; no storm room has either (item 078i, #480)
    private fun loadBlock(mapObject: MapObject) {
        if (mapObject !is RectangleMapObject) return
        objectBounds.set(mapObject.rectangle)
        if (objectBounds.overlaps(blockArea)) blocks.add().set(objectBounds)
    }

    private fun markCoverCells(cover: GameRectangle) {
        val tile = ConstVals.PPM.toFloat()
        for (row in 0 until tilesHigh) for (column in 0 until tilesWide) {
            val centerX = (tileLeft + column + 0.5f) * tile
            val centerY = (tileTop - row - 0.5f) * tile
            if (cover.contains(centerX, centerY)) coverCells[row * tilesWide + column] = true
        }
    }

    private fun markBlockCells(block: GameRectangle) {
        val nesPx = ConstVals.GAME_PX_PER_NES_PX
        val left = floor(block.getX() / nesPx).toInt()
        val right = ceil(block.getMaxX() / nesPx).toInt()
        val top = ceil(block.getMaxY() / nesPx).toInt()
        val bottom = floor(block.getY() / nesPx).toInt()
        val tilePx = StormRoomMap.NES_PX_PER_TILE
        val half = tilePx / 2
        for (row in 0 until tilesHigh) {
            val centerRow = tileTop * tilePx - (row * tilePx + half)
            if (centerRow > top || centerRow <= bottom) continue
            for (column in 0 until tilesWide) {
                val centerColumn = (tileLeft + column) * tilePx + half
                if (centerColumn >= left && centerColumn < right) blockCells[row * tilesWide + column] = true
            }
        }
    }

    private fun windColumn(column: Int) = if (wind == Facing.RIGHT) tilesWide - 1 - column else column

    private fun isFace(row: Int, column: Int) =
        coverCells[row * tilesWide + windColumn(column)] && !blockCells[row * tilesWide + windColumn(column - 1)]

    private fun addPockets(column: Int) {
        var row = 0
        while (row < tilesHigh) {
            if (!isFace(row, column)) {
                row++
                continue
            }
            val firstRow = row
            while (row < tilesHigh && isFace(row, column)) row++
            var leeTiles = 0
            while (leeTiles < LEE_TILES && column - leeTiles - 1 >= 0 &&
                !blockCells[(row - 1) * tilesWide + windColumn(column - leeTiles - 1)]
            ) leeTiles++
            addPocket(column, firstRow, row, leeTiles)
        }
    }

    private fun addPocket(column: Int, firstRow: Int, endRow: Int, leeTiles: Int) {
        val tile = ConstVals.PPM.toFloat()
        val faceX = if (wind == Facing.LEFT) tileLeft + column else tileLeft + tilesWide - column
        val x = if (wind == Facing.LEFT) faceX - leeTiles else faceX
        pockets.add().set(x * tile, (tileTop - endRow) * tile, leeTiles * tile, (endRow - firstRow) * tile)
    }

    private fun loadOverrides(layer: MapLayer, zone: GameRectangle) {
        val objects = layer.objects
        for (i in 0 until objects.count) {
            val mapObject = objects.get(i)
            val target = when (mapObject.name) {
                LEE -> lees
                EXPOSED -> exposed
                else -> throw IllegalArgumentException(
                    "Map object ${describe(mapObject, layer)} is in the layer ${ConstKeys.STORM_SHELTER}, which " +
                        "takes only rectangles named $LEE or $EXPOSED. Rename it or move it to another layer."
                )
            }
            if (mapObject !is RectangleMapObject) throw IllegalArgumentException(
                "Map object ${describe(mapObject, layer)} must be a rectangle. Draw it as a rectangle."
            )
            objectBounds.set(mapObject.rectangle)
            if (objectBounds.overlaps(zone)) target.add().set(objectBounds)
        }
    }

    private fun stormCoverOf(mapObject: MapObject, layer: MapLayer): Boolean? {
        val value = mapObject.properties.get(ConstKeys.STORM_COVER) ?: return null
        if (value !is Boolean) throw IllegalArgumentException(
            "Map object ${describe(mapObject, layer)} has ${ConstKeys.STORM_COVER}=$value. " +
                "Make it a bool property (true or false)."
        )
        return value
    }

    private fun describe(mapObject: MapObject, layer: MapLayer) =
        "${mapObject.name} (id=${mapObject.properties.get(ConstKeys.ID)}, layer=${layer.name})"
}
