package com.megaman.maverick.game.entities.utils

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.IntArray
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.world.body.IBody
import com.maverick.game.engine.world.container.IWorldContainer
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.blocks.CameraEdgeBlock
import com.megaman.maverick.game.levels.LevelState
import com.megaman.maverick.game.world.body.BodyLabel
import com.megaman.maverick.game.world.body.getEntity
import com.megaman.maverick.game.world.body.hasBodyLabel

/**
 * Splits an area into the rectangles that no solid block covers, so that a sprite can wrap around blocks: the sprite
 * draws one cropped piece per rectangle. The pieces are in whole art px of [artPx] game px, from the left and the
 * bottom of the area. A block edge between art px hides the art px it touches.
 *
 * Only the cells inside a block are cut; a block shields nothing behind it. A sprite on a thin platform shows on both
 * sides of it, with a gap the height of the platform, so its art seems to pass through the platform. The blocks that
 * cut are the [Block] bodies with collision on, apart from [CameraEdgeBlock] and the one-way (`COLLIDE_DOWN_ONLY`)
 * blocks.
 *
 * [update] queries the world each call, so a moving block cuts the sprite where it is at that moment. Call it after
 * the world step (a sprite pre-process does), or the cut lags one frame behind a moving block.
 */
class BlockCutout(private val levelState: LevelState, private val artPx: Int) {

    /** A rectangle of the area that no block covers, in art px from the left ([column]) and the bottom ([row]). */
    class Piece(var column: Int = 0, var row: Int = 0, var columns: Int = 0, var rows: Int = 0)

    val pieces = Array<Piece>()

    private val piecePool = Array<Piece>()
    private val area = GameRectangle()
    private val bounds = GameRectangle()
    private var areaColumns = 0
    private var areaRows = 0

    /** Four ints per block found: first column, end column (exclusive), first row, end row (exclusive). */
    private val blockCells = IntArray()
    private val cuts = IntArray()
    private val openRows = IntArray()
    private val lastOpenRows = IntArray()

    private val collectAction: (IBody, IWorldContainer) -> Boolean = { body, _ ->
        if (cutsSprite(body)) addBlock(body.getBounds(bounds))
        true
    }

    fun update(area: GameRectangle) {
        this.area.set(area)
        areaColumns = MathUtils.round(area.getWidth() / artPx)
        areaRows = MathUtils.round(area.getHeight() / artPx)
        blockCells.clear()
        val container = levelState.worldContainer
        if (container != null) {
            val ppm = ConstVals.PPM.toFloat()
            container.forEachBody(
                minX = MathUtils.floor(area.getX() / ppm),
                minY = MathUtils.floor(area.getY() / ppm),
                maxX = MathUtils.floor(area.getMaxX() / ppm),
                maxY = MathUtils.floor(area.getMaxY() / ppm),
                action = collectAction
            )
        }

        buildPieces()
    }

    private fun cutsSprite(body: IBody): Boolean {
        if (!body.physics.collisionOn || body.hasBodyLabel(BodyLabel.COLLIDE_DOWN_ONLY)) return false
        val entity = body.getEntity()
        return entity is Block && entity !is CameraEdgeBlock && body.getBounds(bounds).overlaps(area)
    }

    private fun addBlock(block: GameRectangle) {
        val firstColumn = MathUtils.floor((block.getX() - area.getX()) / artPx).coerceIn(0, areaColumns)
        val endColumn = MathUtils.ceil((block.getMaxX() - area.getX()) / artPx).coerceIn(0, areaColumns)
        val firstRow = MathUtils.floor((block.getY() - area.getY()) / artPx).coerceIn(0, areaRows)
        val endRow = MathUtils.ceil((block.getMaxY() - area.getY()) / artPx).coerceIn(0, areaRows)
        if (firstColumn >= endColumn || firstRow >= endRow) return
        blockCells.add(firstColumn, endColumn, firstRow, endRow)
    }

    /** Cuts the columns at each block edge, then keeps the open rows of each column band; equal bands merge. */
    private fun buildPieces() {
        piecePool.addAll(pieces)
        pieces.clear()
        cuts.clear()
        cuts.add(0, areaColumns)
        for (i in 0 until blockCells.size step 4) cuts.add(blockCells[i], blockCells[i + 1])
        cuts.sort()
        lastOpenRows.clear()
        var bandStart = 0
        var bandEnd = 0
        var i = 0
        while (i < cuts.size - 1) {
            val start = cuts[i]
            val end = cuts[i + 1]
            i++
            if (start == end) continue

            findOpenRows(
                startColumn = start,
                endColumn = end
            )
            if (bandEnd == start && sameRows(
                a = openRows,
                b = lastOpenRows
            )) {
                bandEnd = end
                continue
            }
            addBand(
                startColumn = bandStart,
                endColumn = bandEnd
            )
            bandStart = start
            bandEnd = end
            lastOpenRows.clear()
            lastOpenRows.addAll(openRows)
        }
        addBand(
            startColumn = bandStart,
            endColumn = bandEnd
        )
    }

    /** Fills [openRows] with pairs of first row and end row (exclusive) that no block covers in these columns. */
    private fun findOpenRows(startColumn: Int, endColumn: Int) {
        openRows.clear()
        openRows.add(0, areaRows)
        for (b in 0 until blockCells.size step 4) {
            if (blockCells[b] > startColumn || blockCells[b + 1] < endColumn) continue
            subtractRows(
                firstRow = blockCells[b + 2],
                endRow = blockCells[b + 3]
            )
        }
    }

    private fun subtractRows(firstRow: Int, endRow: Int) {
        var r = 0
        while (r < openRows.size) {
            val openStart = openRows[r]
            val openEnd = openRows[r + 1]
            if (endRow <= openStart || firstRow >= openEnd) {
                r += 2
                continue
            }
            openRows.removeRange(r, r + 1)
            var inserted = 0
            if (openStart < firstRow) {
                openRows.insert(r, openStart)
                openRows.insert(r + 1, firstRow)
                inserted += 2
            }
            if (endRow < openEnd) {
                openRows.insert(r + inserted, endRow)
                openRows.insert(r + inserted + 1, openEnd)
                inserted += 2
            }
            r += inserted
        }
    }

    private fun sameRows(a: IntArray, b: IntArray): Boolean {
        if (a.size != b.size) return false
        for (k in 0 until a.size) if (a[k] != b[k]) return false
        return true
    }

    private fun addBand(startColumn: Int, endColumn: Int) {
        if (startColumn >= endColumn) return
        for (r in 0 until lastOpenRows.size step 2) {
            val piece = if (piecePool.isEmpty) Piece() else piecePool.pop()
            piece.column = startColumn
            piece.columns = endColumn - startColumn
            piece.row = lastOpenRows[r]
            piece.rows = lastOpenRows[r + 1] - lastOpenRows[r]
            pieces.add(piece)
        }
    }
}
