package com.megaman.maverick.game.weather

/** The quads of one storm frame, in draw order, one run per [StormSheetLayer]. Positions are as in [StormRects]. */
class StormQuads {

    companion object {
        private const val STRIDE = 8
        private const val INITIAL_CAPACITY = 1024
    }

    var size = 0
        private set

    private var values = IntArray(INITIAL_CAPACITY * STRIDE)
    private val starts = IntArray(StormSheetLayer.entries.size)
    private val ends = IntArray(StormSheetLayer.entries.size)

    fun clear() {
        size = 0
        starts.fill(0)
        ends.fill(0)
    }

    fun beginLayer(layer: StormSheetLayer) {
        starts[layer.ordinal] = size
    }

    fun endLayer(layer: StormSheetLayer) {
        ends[layer.ordinal] = size
    }

    fun start(layer: StormSheetLayer) = starts[layer.ordinal]

    fun end(layer: StormSheetLayer) = ends[layer.ordinal]

    fun isEmpty(layer: StormSheetLayer) = start(layer) == end(layer)

    fun add(sheet: StormSheet, frame: Int, sheetX: Int, sheetY: Int, left: Int, top: Int, width: Int, height: Int) {
        val i = size * STRIDE
        if (i == values.size) values = values.copyOf(2 * values.size)
        values[i] = sheet.ordinal
        values[i + 1] = frame
        values[i + 2] = sheetX
        values[i + 3] = sheetY
        values[i + 4] = left
        values[i + 5] = top
        values[i + 6] = width
        values[i + 7] = height
        size++
    }

    fun sheetOrdinal(index: Int) = values[index * STRIDE]

    fun frame(index: Int) = values[index * STRIDE + 1]

    fun sheetX(index: Int) = values[index * STRIDE + 2]

    fun sheetY(index: Int) = values[index * STRIDE + 3]

    fun left(index: Int) = values[index * STRIDE + 4]

    fun top(index: Int) = values[index * STRIDE + 5]

    fun width(index: Int) = values[index * STRIDE + 6]

    fun height(index: Int) = values[index * STRIDE + 7]
}
