package com.megaman.maverick.game.pathfinding

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.BinaryHeap
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.pathfinding.IPathStrategy
import com.maverick.game.engine.pathfinding.IPathWriter
import com.maverick.game.engine.pathfinding.PathMove
import com.maverick.game.engine.pathfinding.PathResult
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.world.body.getBounds
import java.util.concurrent.Callable
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * A path for the center of a flyer or swimmer with a body of 2 x 2 tiles, over the cell corners of the camera view.
 * Each step is the lower left corner of its cell ([PathResult.stepAnchor] is 0). The first step is where to go now, not
 * the start. With no way to the goal, the path ends at the reachable corner nearest to it.
 */
class TwoTileBodyPathStrategy(
    private val from: () -> Vector2,
    private val to: () -> Vector2,
    private val view: () -> GameRectangle
) : IPathStrategy {

    override fun search(): Callable<IPathWriter> {
        val cells = ViewBlockCells(view())
        for (block in MegaGameEntities.getOfType(EntityType.BLOCK)) {
            val body = (block as IBodyEntity).body
            if (body.physics.collisionOn) cells.addBlock(body.getBounds())
        }

        val start = from()
        val goal = to()
        val search = TwoTileBodySearch(
            cells = cells,
            startX = start.x / ConstVals.PPM,
            startY = start.y / ConstVals.PPM,
            goalColumn = MathUtils.round(goal.x / ConstVals.PPM),
            goalRow = MathUtils.round(goal.y / ConstVals.PPM)
        )
        return Callable {
            search.run()
            IPathWriter { out -> search.writePath(out) }
        }
    }
}

private class ViewBlockCells(view: GameRectangle) {

    companion object {
        private const val EDGE_TOLERANCE = 0.1f
    }

    val minColumn = firstCell(view.getX())
    val minRow = firstCell(view.getY())
    val endColumn = endCell(view.getMaxX())
    val endRow = endCell(view.getMaxY())

    private val columns = endColumn - minColumn
    private val blocked = BooleanArray(columns * (endRow - minRow))

    fun addBlock(bounds: GameRectangle) {
        for (row in max(minRow, firstCell(bounds.getY())) until min(endRow, endCell(bounds.getMaxY())))
            for (column in max(minColumn, firstCell(bounds.getX())) until min(endColumn, endCell(bounds.getMaxX())))
                blocked[indexOf(column, row)] = true
    }

    fun isInView(column: Int, row: Int) = column in minColumn until endColumn && row in minRow until endRow

    fun isBlocked(column: Int, row: Int) = isInView(column, row) && blocked[indexOf(column, row)]

    fun isFree(column: Int, row: Int) = isInView(column, row) && !blocked[indexOf(column, row)]

    private fun indexOf(column: Int, row: Int) = (row - minRow) * columns + column - minColumn

    private fun firstCell(position: Float) = MathUtils.floor(position / ConstVals.PPM + EDGE_TOLERANCE)

    private fun endCell(position: Float) = MathUtils.ceil(position / ConstVals.PPM - EDGE_TOLERANCE)
}

private class CellCorner(val column: Int, val row: Int, cells: ViewBlockCells) : BinaryHeap.Node(0f) {

    var cost = Int.MAX_VALUE
    var previous: CellCorner? = null
    var closed = false
    var blockedCells = 0
        private set
    var cellsOutOfView = 0
        private set
    val coveredCells: Int
        get() = blockedCells + cellsOutOfView

    init {
        for (x in column - 1..column) for (y in row - 1..row) {
            if (!cells.isInView(x, y)) cellsOutOfView++
            else if (cells.isBlocked(x, y)) blockedCells++
        }
    }

    fun isDeeperThan(other: CellCorner) =
        blockedCells > other.blockedCells || cellsOutOfView > other.cellsOutOfView
}

private class TwoTileBodySearch(
    private val cells: ViewBlockCells,
    private val startX: Float,
    private val startY: Float,
    private val goalColumn: Int,
    private val goalRow: Int
) {

    companion object {
        private val NEIGHBOR_DX = intArrayOf(-1, 1, 0, 0, -1, 1, -1, 1)
        private val NEIGHBOR_DY = intArrayOf(0, 0, -1, 1, -1, 1, 1, -1)
        private const val STRAIGHT_NEIGHBORS = 4

        private const val STRAIGHT_COST = 10
        private const val DIAGONAL_COST = 14
        private const val NEAR_BLOCK_COST = 10
        private const val COVERED_CELL_COST = 100

        private const val WIDE_LINE = 2.8f
        private const val NARROW_LINE = 1.8f
        private const val NARROW_LINE_STEPS = 2
        private const val LINE_SAMPLE = 0.25f
        private const val ON_PATH_DISTANCE = 0.2f
    }

    private val columns = cells.endColumn - cells.minColumn + 1
    private val corners = arrayOfNulls<CellCorner>(columns * (cells.endRow - cells.minRow + 1))
    private val open = BinaryHeap<CellCorner>()
    private val path = Array<CellCorner>()
    private var firstStep = 0

    fun run() {
        var corner: CellCorner? = findEnd()
        while (corner != null) {
            path.add(corner)
            corner = corner.previous
        }
        path.reverse()
        firstStep = findFirstStep()
    }

    fun writePath(out: PathResult) {
        out.goalColumn = goalColumn
        out.goalRow = goalRow
        out.stepAnchor = 0f
        for (i in firstStep until path.size)
            out.addStep(
                column = path[i].column,
                row = path[i].row,
                move = if (i == path.size - 1) PathMove.NONE else PathMove.FLY
            )
    }

    private fun findEnd(): CellCorner {
        val start = cornerAt(
            column = MathUtils.round(startX).coerceIn(cells.minColumn, cells.endColumn),
            row = MathUtils.round(startY).coerceIn(cells.minRow, cells.endRow)
        )!!
        start.cost = 0
        open.add(start, 0f)

        var best = start
        while (open.size > 0) {
            val corner = open.pop()
            corner.closed = true
            if (isBetterEnd(corner = corner, best = best)) best = corner
            if (corner.column == goalColumn && corner.row == goalRow) break
            for (i in NEIGHBOR_DX.indices) visitNeighbor(corner = corner, neighborIndex = i)
        }
        return best
    }

    private fun visitNeighbor(corner: CellCorner, neighborIndex: Int) {
        val column = corner.column + NEIGHBOR_DX[neighborIndex]
        val row = corner.row + NEIGHBOR_DY[neighborIndex]
        val neighbor = cornerAt(column = column, row = row) ?: return
        if (neighbor.closed || neighbor.isDeeperThan(corner)) return

        val diagonal = neighborIndex >= STRAIGHT_NEIGHBORS
        if (diagonal) {
            if (cornerAt(column = column, row = corner.row)!!.isDeeperThan(corner)) return
            if (cornerAt(column = corner.column, row = row)!!.isDeeperThan(corner)) return
        }

        var cost = corner.cost + if (diagonal) DIAGONAL_COST else STRAIGHT_COST
        if (isNearBlock(column = column, row = row)) cost += NEAR_BLOCK_COST
        cost += COVERED_CELL_COST * neighbor.coveredCells
        if (cost >= neighbor.cost) return

        val alreadyOpen = neighbor.previous != null
        neighbor.cost = cost
        neighbor.previous = corner
        if (alreadyOpen) open.setValue(neighbor, cost.toFloat()) else open.add(neighbor, cost.toFloat())
    }

    private fun cornerAt(column: Int, row: Int): CellCorner? {
        if (column !in cells.minColumn..cells.endColumn || row !in cells.minRow..cells.endRow) return null
        val index = (row - cells.minRow) * columns + column - cells.minColumn
        return corners[index] ?: CellCorner(column = column, row = row, cells = cells).also { corners[index] = it }
    }

    private fun isNearBlock(column: Int, row: Int): Boolean {
        for (x in column - 2..column + 1) for (y in row - 2..row + 1) if (!cells.isFree(x, y)) return true
        return false
    }

    private fun isBetterEnd(corner: CellCorner, best: CellCorner): Boolean {
        if (corner.coveredCells != best.coveredCells) return corner.coveredCells < best.coveredCells
        return goalDistance2(corner) < goalDistance2(best)
    }

    private fun goalDistance2(corner: CellCorner): Int {
        val x = corner.column - goalColumn
        val y = corner.row - goalRow
        return x * x + y * y
    }

    private fun findFirstStep(): Int {
        var step = 0
        while (step + 1 < path.size && isLineFree(end = path[step + 1], size = WIDE_LINE)) step++
        if (step > 0) return step

        while (step + 1 < path.size &&
            step < NARROW_LINE_STEPS &&
            isLineFree(end = path[step + 1], size = NARROW_LINE)
        ) step++
        if (step == 0 && path.size > 1 && isOnFirstLine()) return 1
        return step
    }

    private fun isLineFree(end: CellCorner, size: Float): Boolean {
        val length = Vector2.dst(startX, startY, end.column.toFloat(), end.row.toFloat())
        val samples = max(1, ceil(length / LINE_SAMPLE).toInt())
        for (i in 1..samples) {
            val progress = i.toFloat() / samples
            val x = MathUtils.lerp(startX, end.column.toFloat(), progress)
            val y = MathUtils.lerp(startY, end.row.toFloat(), progress)
            if (!isAreaFree(x = x, y = y, halfSize = size / 2f)) return false
        }
        return true
    }

    private fun isAreaFree(x: Float, y: Float, halfSize: Float): Boolean {
        for (column in MathUtils.floor(x - halfSize) until MathUtils.ceil(x + halfSize))
            for (row in MathUtils.floor(y - halfSize) until MathUtils.ceil(y + halfSize))
                if (!cells.isFree(column, row)) return false
        return true
    }

    /** Without this rule he turns back to the first corner at each search when no free line leads to the second one. */
    private fun isOnFirstLine(): Boolean {
        val lineX = (path[1].column - path[0].column).toFloat()
        val lineY = (path[1].row - path[0].row).toFloat()
        val x = startX - path[0].column
        val y = startY - path[0].row
        val progress = MathUtils.clamp((x * lineX + y * lineY) / (lineX * lineX + lineY * lineY), 0f, 1f)
        return Vector2.dst(x, y, lineX * progress, lineY * progress) <= ON_PATH_DISTANCE
    }
}
