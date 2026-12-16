package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import kotlin.math.max

/**
 * The light that the Wily ship casts on the hangar background. All sizes are NES px; the cap is the brightest level
 * (1 to 3) that a light reaches.
 */
object WilyShipLight {

    const val FULL_CAP = 3
    const val CAPSULE_RADIUS = 64
    const val CAPSULE_CAP = 2

    /** The hover nozzles from the ship draw center: this far to each side and this far down. */
    const val NOZZLE_X = 64
    const val NOZZLE_Y = 35

    private const val MIN_RADIUS = 20

    /** The drawn ship width of each swoop frame as a share of the hover width. */
    private val SWOOP_SCALE = floatArrayOf(0.06f, 0.10f, 0.19f, 0.25f, 0.38f, 0.61f, 0.78f, 1f, 1.3f, 1.95f)
    private val SWOOP_CAP = intArrayOf(1, 1, 1, 2, 2, 3, 3, 3, 3, 3)
    private const val FLY_OUT_FIRST_FRAME = 8

    fun radius(tier: WilyShipFlameTier) = when (tier) {
        WilyShipFlameTier.S -> 80
        WilyShipFlameTier.M -> 96
        WilyShipFlameTier.L -> 112
    }

    fun swoopScale(frame: Int) = SWOOP_SCALE[frame.coerceIn(0, SWOOP_SCALE.lastIndex)]

    fun swoopRadius(frame: Int) =
        max(MIN_RADIUS, (radius(WilyShipFlameTier.L) * swoopScale(frame) + 0.5f).toInt())

    fun swoopCap(frame: Int) = SWOOP_CAP[frame.coerceIn(0, SWOOP_CAP.lastIndex)]

    /** The fly-out shows the ship of the last swoop frames. */
    fun flyOutFrame(frame: Int) = FLY_OUT_FIRST_FRAME + frame
}
