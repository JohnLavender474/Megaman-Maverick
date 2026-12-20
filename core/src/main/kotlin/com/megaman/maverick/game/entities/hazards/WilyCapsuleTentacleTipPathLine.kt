package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.utils.OwnedArray
import kotlin.math.abs

/**
 * The dashed line along the path that one Wily capsule claw's tip is about to take, in game px: from the tip's place
 * through the planned points, in order. A dash starts every [DASH_PERIOD] along the path, and the dashes march toward
 * the path's end at [MARCH_SPEED], so the line shows the direction. A dash lies along the x or the y axis, whichever
 * its part of the path is closer to, and its center snaps to the NES px grid, so a slanted path reads as a staircase
 * of dashes with no pixel off the grid. Past [DASH_CAPACITY] dashes the line ends.
 */
class WilyCapsuleTentacleTipPathLine {

    companion object {
        const val DASH_CAPACITY = 64
        const val DASH_LENGTH = 4f * ConstVals.GAME_PX_PER_NES_PX
        const val DASH_THICKNESS = 2f * ConstVals.GAME_PX_PER_NES_PX
        const val DASH_PERIOD = 8f * ConstVals.GAME_PX_PER_NES_PX
        const val MARCH_SPEED = 32f * ConstVals.GAME_PX_PER_NES_PX
    }

    private val points = OwnedArray { Vector2() }
    private val dashCenters = Array<Vector2>(DASH_CAPACITY).also { for (i in 0 until DASH_CAPACITY) it.add(Vector2()) }
    private val dashesAlongX = BooleanArray(DASH_CAPACITY)
    private var marchTime = 0f

    /** The dashes that [update] placed. */
    var dashCount = 0
        private set

    /** Starts a new path; the first point added is the tip's place. */
    fun clear() {
        points.clear()
        dashCount = 0
    }

    fun addPoint(x: Float, y: Float) {
        points.add().set(x, y)
    }

    fun dashCenter(index: Int, out: Vector2): Vector2 = out.set(dashCenters[index])

    /** The dash at [index] lies along the x axis; else along the y axis. */
    fun dashAlongX(index: Int) = dashesAlongX[index]

    /** Marches the dashes on and places them along the points added since [clear]. */
    fun update(delta: Float) {
        marchTime = (marchTime + delta) % (DASH_PERIOD / MARCH_SPEED)
        dashCount = 0
        val total = pathLength()
        if (total <= 0f) return
        var start = marchTime * MARCH_SPEED - DASH_PERIOD
        while (start < total && dashCount < DASH_CAPACITY) {
            val from = maxOf(start, 0f)
            val to = minOf(start + DASH_LENGTH, total)
            if (to - from >= DASH_LENGTH / 2f) placeDash((from + to) / 2f)
            start += DASH_PERIOD
        }
    }

    private fun pathLength(): Float {
        var total = 0f
        for (i in 1 until points.size) total += points[i - 1].dst(points[i])
        return total
    }

    /** Puts the next dash at [distance] along the path, snapped to whole NES px. */
    private fun placeDash(distance: Float) {
        var left = distance
        for (i in 1 until points.size) {
            val a = points[i - 1]
            val b = points[i]
            val length = a.dst(b)
            if (left > length && i < points.size - 1) {
                left -= length
                continue
            }
            val ratio = if (length > 0f) (left / length).coerceIn(0f, 1f) else 0f
            val nesPx = ConstVals.GAME_PX_PER_NES_PX
            dashCenters[dashCount].set(
                MathUtils.round(MathUtils.lerp(a.x, b.x, ratio) / nesPx) * nesPx,
                MathUtils.round(MathUtils.lerp(a.y, b.y, ratio) / nesPx) * nesPx
            )
            dashesAlongX[dashCount] = abs(b.x - a.x) >= abs(b.y - a.y)
            dashCount++
            return
        }
    }
}
