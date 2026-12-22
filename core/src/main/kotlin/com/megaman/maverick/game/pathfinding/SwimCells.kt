package com.megaman.maverick.game.pathfinding

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.hazards.SeaMine
import com.megaman.maverick.game.entities.sensors.Death
import com.megaman.maverick.game.entities.special.Water
import com.megaman.maverick.game.utils.GameObjectPools
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * The cells of the camera view where a swimmer can be: covered by [Water], with no block, hazard or [Death] area. A cell
 * out of the view is not open and not closed, because the blocks and the water there are not spawned.
 */
class SwimCells(private val hazardMargin: Float, private val mineMargin: Float) {

    companion object {
        private const val EDGE_TOLERANCE = 0.02f
        private const val LINE_STEP = 0.25f
        private const val CLOSED_PART_TOLERANCE = 0.005f
    }

    private var column = 0
    private var row = 0
    private var columns = 0
    private var rows = 0
    private var open = BooleanArray(0)

    private val cell = GameRectangle()
    private val nextArea = GameRectangle()

    fun refresh(view: GameRectangle) {
        column = firstCell(view.getX())
        row = firstCell(view.getY())
        columns = endCell(view.getMaxX()) - column
        rows = endCell(view.getMaxY()) - row
        if (open.size < columns * rows) open = BooleanArray(columns * rows)

        for (y in row until row + rows) for (x in column until column + columns) open[indexOf(x, y)] = isWater(x, y)
        for (block in MegaGameEntities.getOfType(EntityType.BLOCK)) close(block as IBodyEntity, 0f)
        for (hazard in MegaGameEntities.getOfType(EntityType.HAZARD))
            if (hazard is IBodyEntity) close(hazard, if (hazard is SeaMine) mineMargin else hazardMargin)
        for (sensor in MegaGameEntities.getOfType(EntityType.SENSOR)) if (sensor is Death) close(sensor, hazardMargin)
    }

    fun clear() {
        columns = 0
        rows = 0
    }

    fun copy(): SwimCells {
        val copy = SwimCells(hazardMargin = hazardMargin, mineMargin = mineMargin)
        copy.column = column
        copy.row = row
        copy.columns = columns
        copy.rows = rows
        copy.open = open.copyOf()
        return copy
    }

    fun isOpen(x: Int, y: Int) = isInView(x, y) && open[indexOf(x, y)]

    /** True when the move takes a swimmer deeper into cells where it cannot be; it can always move out of them. */
    fun entersClosedCells(from: GameRectangle, to: GameRectangle) =
        closedPart(to, countsOutOfView = false) > closedPart(from, countsOutOfView = false) + CLOSED_PART_TOLERANCE

    fun leavesOpenCells(from: GameRectangle, to: GameRectangle) =
        closedPart(to, countsOutOfView = true) > closedPart(from, countsOutOfView = true) + CLOSED_PART_TOLERANCE

    fun isLineOpen(area: GameRectangle, target: Vector2): Boolean {
        val start = area.getCenter(GameObjectPools.fetch(Vector2::class))
        val steps = ceil(start.dst(target) / (LINE_STEP * ConstVals.PPM)).toInt()
        nextArea.set(area)
        for (i in 1..steps) {
            val progress = i.toFloat() / steps
            nextArea.setCenter(
                MathUtils.lerp(start.x, target.x, progress),
                MathUtils.lerp(start.y, target.y, progress)
            )
            if (leavesOpenCells(area, nextArea)) return false
        }
        return true
    }

    private fun closedPart(area: GameRectangle, countsOutOfView: Boolean): Float {
        var part = 0f
        for (y in firstCell(area.getY()) until endCell(area.getMaxY()))
            for (x in firstCell(area.getX()) until endCell(area.getMaxX())) {
                if (isOpen(x, y) || (!countsOutOfView && !isInView(x, y))) continue

                val left = max(area.getX(), x * ConstVals.PPM.toFloat())
                val right = min(area.getMaxX(), (x + 1) * ConstVals.PPM.toFloat())
                val bottom = max(area.getY(), y * ConstVals.PPM.toFloat())
                val top = min(area.getMaxY(), (y + 1) * ConstVals.PPM.toFloat())
                part += (right - left) * (top - bottom)
            }
        return part / (area.getWidth() * area.getHeight())
    }

    private fun isWater(x: Int, y: Int): Boolean {
        cell.set(x * ConstVals.PPM.toFloat(), y * ConstVals.PPM.toFloat(), ConstVals.PPM.toFloat(), ConstVals.PPM.toFloat())
        cell.translate(EDGE_TOLERANCE * ConstVals.PPM, EDGE_TOLERANCE * ConstVals.PPM)
        cell.translateSize(-2f * EDGE_TOLERANCE * ConstVals.PPM, -2f * EDGE_TOLERANCE * ConstVals.PPM)
        for (water in MegaGameEntities.getOfTag(Water.TAG)) if ((water as Water).covers(cell)) return true
        return false
    }

    private fun close(entity: IBodyEntity, margin: Float) {
        if (!entity.body.physics.collisionOn) return
        val bounds = entity.body.getBounds(cell)
        val pad = margin * ConstVals.PPM
        for (y in max(row, firstCell(bounds.getY() - pad)) until min(row + rows, endCell(bounds.getMaxY() + pad)))
            for (x in max(column, firstCell(bounds.getX() - pad)) until
                min(column + columns, endCell(bounds.getMaxX() + pad))) open[indexOf(x, y)] = false
    }

    private fun isInView(x: Int, y: Int) = x >= column && x < column + columns && y >= row && y < row + rows

    private fun indexOf(x: Int, y: Int) = (y - row) * columns + x - column

    private fun firstCell(position: Float) = MathUtils.floor(position / ConstVals.PPM + EDGE_TOLERANCE)

    private fun endCell(position: Float) = MathUtils.ceil(position / ConstVals.PPM - EDGE_TOLERANCE)
}
