package com.megaman.maverick.game.drawables.backgrounds

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * The light that reaches the hangar background: up to [CAPACITY] circles of 3 brightness bands. It holds the last
 * lights for [HOLD] s after their sender stops, then shrinks them away. Pure: all values are in one unit of the
 * caller, and it draws nothing.
 */
class HangarLights {

    companion object {
        const val CAPACITY = 8
        const val LEVELS = 3
        const val HOLD = 0.15f
        const val FADE_STEP = 0.06f
        const val FADE_STEPS = 5

        /** The radius of the band of level 1, 2 and 3, as a share of the light's radius. */
        private val BANDS = floatArrayOf(1f, 0.64f, 0.36f)

        /** Every second row ends this many NES px earlier, which gives a one-row comb as the dithered edge. */
        private const val INTERLACE = 6
    }

    private val xs = FloatArray(CAPACITY)
    private val ys = FloatArray(CAPACITY)
    private val radii = FloatArray(CAPACITY)
    private val caps = IntArray(CAPACITY)

    private var incoming = 0
    private var held = 0
    private var sinceLight = 0f

    /** The number of lights that shine now. */
    val size: Int
        get() = if (incoming > 0) incoming else if (fadeStep() < FADE_STEPS) held else 0

    /** Call before the lights of a frame: the first [add] of the frame replaces the held lights. */
    fun begin() {
        incoming = 0
    }

    fun add(x: Float, y: Float, radius: Float, cap: Int) {
        if (incoming == CAPACITY) return
        xs[incoming] = x
        ys[incoming] = y
        radii[incoming] = radius
        caps[incoming] = cap
        incoming++
    }

    fun end(delta: Float) {
        if (incoming > 0) {
            held = incoming
            sinceLight = 0f
        } else sinceLight += delta
    }

    fun clear() {
        incoming = 0
        held = 0
        sinceLight = 0f
    }

    private fun fadeStep() = if (sinceLight <= HOLD) 0 else floor((sinceLight - HOLD) / FADE_STEP).toInt() + 1

    private fun scale() = 1f - min(fadeStep(), FADE_STEPS).toFloat() / FADE_STEPS

    fun x(index: Int) = xs[index]

    fun y(index: Int) = ys[index]

    fun radius(index: Int) = radii[index] * scale()

    fun cap(index: Int) = ceil(caps[index] * scale()).toInt()

    /**
     * The half width in NES px of the [level] band of a light of [radius] NES px on a row [dy] px from its center, or 0
     * when the band does not reach the row. [row] is the row of the drawing, counted from its top.
     */
    fun halfWidth(radius: Float, level: Int, dy: Int, row: Int): Int {
        val reach = max(0f, radius * BANDS[level - 1] - if (row % 2 != 0) INTERLACE else 0)
        val square = reach * reach - dy * dy
        return if (square <= 0f) 0 else sqrt(square).roundToInt()
    }

    fun bandRadius(radius: Float, level: Int) = radius * BANDS[level - 1]
}
