package com.megaman.maverick.game.grains

import com.maverick.game.engine.common.random.GameRandom
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Builds a pile of grains into a [GrainGrid] from a seeded random: 1 or more cosine mounds, each with its own
 * center, width, rise and lean, roughened by a smooth noise and cut down so that neighbouring columns differ by at
 * most 1 grain, as the grid would settle them. Shades: a lit top, strata bands with a dithered edge, a darker base,
 * and a darker side on slopes that face right (the light comes from the upper left).
 */
class GrainPileBuilder {

    private var profile = FloatArray(0)
    private var heights = IntArray(0)
    private var knots = FloatArray(0)

    /**
     * @param mounds the count of mounds, or null for a random count up to [GrainPileDef.maxMounds]
     * @param lean from -1 (long side to the right) to 1 (long side to the left), or null for a random lean
     * @param roughness the share of a mound's height that the noise can add or take, or null for the def's
     * @return the count of grains added; a cell that is not empty keeps what it holds
     */
    fun build(
        grid: GrainGrid,
        random: GameRandom,
        left: Int,
        bottom: Int,
        columns: Int,
        maxRows: Int,
        shades: Int,
        mounds: Int?,
        lean: Float?,
        roughness: Float?,
        def: GrainPileDef
    ): Int {
        require(columns > 0 && maxRows > 0) { "A pile must be at least 1 x 1 cells: columns=$columns, rows=$maxRows" }
        require(shades > 0) { "A pile needs at least 1 shade: shades=$shades" }
        ensureCapacity(
            columns = columns,
            def = def
        )
        val moundCount = mounds ?: random.nextInt(
            min = 1,
            maxInclusive = def.maxMounds
        )
        require(moundCount > 0) { "A pile needs at least 1 mound: mounds=$moundCount" }
        profile.fill(0f, 0, columns)
        for (m in 0 until moundCount) addMound(
            random = random,
            columns = columns,
            maxRows = maxRows,
            lean = lean ?: random.nextFloat(
                min = -def.maxLean,
                max = def.maxLean
            ),
            def = def
        )
        val knotCount = columns / def.noiseColumns + 2
        for (k in 0 until knotCount) knots[k] = random.nextFloat(
            min = -1f,
            max = 1f
        )
        val noiseShare = roughness ?: def.roughness
        for (c in 0 until columns) {
            val noise = noiseAt(
                column = c,
                def = def
            )
            val rough = profile[c] * (1f + noiseShare * noise)
            heights[c] = min(maxRows, max(0, rough.roundToInt()))
        }
        for (c in 0 until columns) heights[c] = min(heights[c], (if (c == 0) 0 else heights[c - 1]) + 1)
        for (c in columns - 1 downTo 0) heights[c] = min(heights[c], (if (c == columns - 1) 0 else heights[c + 1]) + 1)

        var added = 0
        for (c in 0 until columns) for (r in 0 until heights[c]) {
            val shade = shadeOf(
                column = c,
                row = r,
                gridRow = bottom + r,
                shades = shades,
                def = def
            )
            if (grid.addGrain(
                    x = left + c,
                    y = bottom + r,
                    shade = shade
                )
            ) added++
        }
        return added
    }

    private fun addMound(random: GameRandom, columns: Int, maxRows: Int, lean: Float, def: GrainPileDef) {
        val center = random.nextFloat(
            min = 0.15f,
            max = 0.85f
        ) * columns
        val halfWidth = random.nextFloat(
            min = def.minMoundHalfWidth,
            max = def.maxMoundHalfWidth
        ) * columns
        val rise = random.nextFloat(
            min = def.minMoundRise,
            max = 1f
        ) * maxRows
        val leftHalf = max(halfWidth * (1f + lean), 1f)
        val rightHalf = max(halfWidth * (1f - lean), 1f)
        for (c in 0 until columns) {
            val offset = c + 0.5f - center
            val share = abs(offset) / if (offset < 0f) leftHalf else rightHalf
            if (share >= 1f) continue
            profile[c] = max(profile[c], rise * 0.5f * (1f + cos(PI.toFloat() * share)))
        }
    }

    private fun noiseAt(column: Int, def: GrainPileDef): Float {
        val k = column / def.noiseColumns
        val t = (column % def.noiseColumns).toFloat() / def.noiseColumns
        return knots[k] + (knots[k + 1] - knots[k]) * t
    }

    private fun shadeOf(column: Int, row: Int, gridRow: Int, shades: Int, def: GrainPileDef): Int {
        val lightest = shades - 1
        val checker = (column + gridRow) % 2 == 0
        val noise = noiseAt(
            column = column,
            def = def
        )
        val bandRow = gridRow + (noise * def.bandWobble).roundToInt()
        var band = Math.floorDiv(bandRow, def.bandRows)
        if (Math.floorMod(bandRow, def.bandRows) == 0 && checker) band--
        val depth = heights[column] - 1 - row
        var shade = when {
            depth == 0 -> lightest
            depth == 1 && checker -> lightest
            else -> lightest - 1 - Math.floorMod(band, 2)
        }
        if (row < def.baseRows || (row == def.baseRows && checker)) shade--
        if (column > 0 && heights[column] < heights[column - 1]) shade--
        return shade.coerceIn(0, lightest)
    }

    private fun ensureCapacity(columns: Int, def: GrainPileDef) {
        if (profile.size < columns) {
            profile = FloatArray(columns)
            heights = IntArray(columns)
        }
        val knotCount = columns / def.noiseColumns + 2
        if (knots.size < knotCount) knots = FloatArray(knotCount)
    }
}
