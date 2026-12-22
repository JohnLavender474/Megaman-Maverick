package com.maverick.game.engine.world.container

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.LongMap
import com.badlogic.gdx.utils.ObjectIntMap
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.MinsAndMaxes
import com.maverick.game.engine.world.body.IBody
import com.maverick.game.engine.world.body.IFixture

/** A cell is an `Array` in insertion order with no duplicate guard: add a body or a fixture once between clears. */
class SimpleGridWorldContainer(
    var ppm: Int,
    var bufferOffset: Int = 0,
    var adjustForExactGridMatch: Boolean = true,
    var floatRoundingError: Float = MathUtils.FLOAT_ROUNDING_ERROR
) : IWorldContainer {

    private companion object {
        const val INITIAL_CELL_CAPACITY = 4
        const val MIN_KEPT_CELLS = 1024
        const val MAX_KEPT_CELLS_PER_FILLED_CELL = 4
    }

    private val bodyMap = LongMap<Array<IBody>>()
    private val fixtureMap = LongMap<Array<IFixture>>()
    private val filledBodyCells = Array<Array<IBody>>()
    private val filledFixtureCells = Array<Array<IFixture>>()

    private val reusableGameRect = GameRectangle()
    private val reusableMnMs = MinsAndMaxes()

    private val bodyStamps = ObjectIntMap<IBody>()
    private val fixtureStamps = ObjectIntMap<IFixture>()
    private var bodyStamp = 0
    private var fixtureStamp = 0

    private val bodyCellPool = Array<Array<IBody>>()
    private val fixtureCellPool = Array<Array<IFixture>>()

    // cells are addressed by signed coordinates that can go negative, so both halves of the key must
    // survive round-tripping; a `Long` covers the full `Int` range on each axis with no offset games
    private fun packKey(column: Int, row: Int) = (column.toLong() shl 32) or (row.toLong() and 0xFFFFFFFFL)

    private fun adjustCoordinateIfNeeded(value: Float, isMinValue: Boolean) =
        if (adjustForExactGridMatch && MathUtils.isEqual(value % 1f, 0f, floatRoundingError)) {
            if (isMinValue) value + floatRoundingError
            else value - floatRoundingError
        } else value

    private fun getMinsAndMaxes(bounds: GameRectangle, out: MinsAndMaxes): MinsAndMaxes {
        val adjustedMinX = adjustCoordinateIfNeeded(bounds.getX(), true)
        val adjustedMinY = adjustCoordinateIfNeeded(bounds.getY(), true)
        val adjustedMaxX = adjustCoordinateIfNeeded(bounds.getMaxX(), false)
        val adjustedMaxY = adjustCoordinateIfNeeded(bounds.getMaxY(), false)

        val minX = MathUtils.floor(adjustedMinX / ppm.toFloat()) - bufferOffset
        val minY = MathUtils.floor(adjustedMinY / ppm.toFloat()) - bufferOffset
        val maxX = MathUtils.floor(adjustedMaxX / ppm.toFloat()) + bufferOffset
        val maxY = MathUtils.floor(adjustedMaxY / ppm.toFloat()) + bufferOffset

        return out.set(minX, minY, maxX, maxY)
    }

    override fun addBody(body: IBody): Boolean {
        val bounds = body.getBounds(reusableGameRect)
        val (minX, minY, maxX, maxY) = getMinsAndMaxes(bounds, reusableMnMs)
        for (column in minX..maxX) for (row in minY..maxY) {
            val key = packKey(column, row)
            var cell = bodyMap.get(key)
            if (cell == null) {
                cell = if (bodyCellPool.isEmpty) Array<IBody>(INITIAL_CELL_CAPACITY) else bodyCellPool.pop()
                bodyMap.put(key, cell)
            }
            if (cell.isEmpty) filledBodyCells.add(cell)
            cell.add(body)
        }
        return true
    }

    override fun addFixture(fixture: IFixture): Boolean {
        val bounds = fixture.getShape().getBoundingRectangle(reusableGameRect)
        val (minX, minY, maxX, maxY) = getMinsAndMaxes(bounds, reusableMnMs)
        for (column in minX..maxX) for (row in minY..maxY) {
            val key = packKey(column, row)
            var cell = fixtureMap.get(key)
            if (cell == null) {
                cell = if (fixtureCellPool.isEmpty) Array<IFixture>(INITIAL_CELL_CAPACITY) else fixtureCellPool.pop()
                fixtureMap.put(key, cell)
            }
            if (cell.isEmpty) filledFixtureCells.add(cell)
            cell.add(fixture)
        }
        return true
    }

    override fun forEachBody(x: Int, y: Int, action: (IBody, IWorldContainer) -> Boolean): Boolean {
        val bodies = bodyMap.get(packKey(x, y)) ?: return true
        for (i in 0 until bodies.size) if (!action(bodies[i], this)) return false
        return true
    }

    override fun forEachBody(
        minX: Int,
        minY: Int,
        maxX: Int,
        maxY: Int,
        action: (IBody, IWorldContainer) -> Boolean
    ): Boolean {
        val stamp = ++bodyStamp
        for (column in minX..maxX) for (row in minY..maxY) {
            val bodies = bodyMap.get(packKey(column, row)) ?: continue
            for (i in 0 until bodies.size) {
                val body = bodies[i]
                if (bodyStamps.get(body, 0) == stamp) continue
                if (!action(body, this)) return false
                bodyStamps.put(body, stamp)
            }
        }
        return true
    }

    override fun forEachFixture(x: Int, y: Int, action: (IFixture, IWorldContainer) -> Boolean): Boolean {
        val fixtures = fixtureMap.get(packKey(x, y)) ?: return true
        for (i in 0 until fixtures.size) if (!action(fixtures[i], this)) return false
        return true
    }

    override fun forEachFixture(
        minX: Int,
        minY: Int,
        maxX: Int,
        maxY: Int,
        action: (IFixture, IWorldContainer) -> Boolean
    ): Boolean {
        val stamp = ++fixtureStamp
        for (column in minX..maxX) for (row in minY..maxY) {
            val fixtures = fixtureMap.get(packKey(column, row)) ?: continue
            for (i in 0 until fixtures.size) {
                val fixture = fixtures[i]
                if (fixtureStamps.get(fixture, 0) == stamp) continue
                if (!action(fixture, this)) return false
                fixtureStamps.put(fixture, stamp)
            }
        }
        return true
    }

    override fun clear() {
        bodyStamps.clear()
        fixtureStamps.clear()
        bodyStamp = 0
        fixtureStamp = 0

        clearCells(
            map = bodyMap,
            filledCells = filledBodyCells,
            cellPool = bodyCellPool
        )
        clearCells(
            map = fixtureMap,
            filledCells = filledFixtureCells,
            cellPool = fixtureCellPool
        )
    }

    /**
     * An emptied cell stays in [map] for the next fill. The cells of places that the player left pile up there, so
     * past the limit all of them go back to [cellPool].
     */
    private fun <T> clearCells(map: LongMap<Array<T>>, filledCells: Array<Array<T>>, cellPool: Array<Array<T>>) {
        val maxKeptCells = maxOf(MIN_KEPT_CELLS, filledCells.size * MAX_KEPT_CELLS_PER_FILLED_CELL)
        for (i in 0 until filledCells.size) filledCells[i].clear()
        filledCells.clear()
        if (map.size <= maxKeptCells) return
        map.forEach { cellPool.add(it.value) }
        map.clear()
    }

    override fun getBodies(
        x: Int,
        y: Int,
        out: MutableCollection<IBody>,
        filter: ((body: IBody, container: IWorldContainer) -> Boolean)?
    ): Boolean {
        val bodies = bodyMap.get(packKey(x, y)) ?: return true
        for (i in 0 until bodies.size) {
            val body = bodies[i]
            if (filter == null || filter(body, this)) out.add(body)
        }
        return true
    }

    // exposed for tests: the limit on the kept cells is invisible from the outside

    internal fun getOccupiedBodyCellCount() = filledBodyCells.size

    internal fun getOccupiedFixtureCellCount() = filledFixtureCells.size

    internal fun getKeptBodyCellCount() = bodyMap.size

    internal fun getKeptFixtureCellCount() = fixtureMap.size

    internal fun getPooledBodyCellCount() = bodyCellPool.size

    internal fun getPooledFixtureCellCount() = fixtureCellPool.size

    override fun toString(): String {
        val bodies = StringBuilder()
        bodyMap.forEach {
            if (it.value.size == 0) return@forEach
            if (bodies.isNotEmpty()) bodies.append(", ")
            bodies.append(cellToString(it.key)).append('=').append(it.value.size).append(" bodies")
        }

        val fixtures = StringBuilder()
        fixtureMap.forEach {
            if (it.value.size == 0) return@forEach
            if (fixtures.isNotEmpty()) fixtures.append(", ")
            fixtures.append(cellToString(it.key)).append('=').append(it.value.size).append(" fixtures")
        }

        return "SimpleGridWorldContainer{\n" +
            "\tppm=$ppm,\n" +
            "\tbodies=[$bodies],\n" +
            "\tfixtures=[$fixtures]\n" +
            "}"
    }

    private fun cellToString(key: Long) = "(${(key shr 32).toInt()},${key.toInt()})"
}
