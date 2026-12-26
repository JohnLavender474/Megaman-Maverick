package com.megaman.maverick.game.entities.bosses.wilyfinalboss

/**
 * The unstable light that the phase 2 capsule casts on the hangar background: overlapping circles around the body
 * center, which together read as one uneven glow. Each flicker step changes the size of the whole glow and of each
 * circle on its own. All sizes are NES px.
 */
object WilyCapsuleLight {

    const val CAP = 2
    const val STEP_DUR = 0.08f

    /** From the body center: this far to the right and this far down. Circle 0 is the core. */
    private val CIRCLE_X = intArrayOf(0, -17, 6, 19, 11, -11)
    private val CIRCLE_Y = intArrayOf(0, -8, -18, -2, 15, 16)
    private val CIRCLE_RADIUS = intArrayOf(56, 51, 44, 50, 45, 53)

    private val GLOW_FLICKER = intArrayOf(0, -3, 2, 0, -6, -2, 3, -1, -10, -4, 1)

    /** Its length shares no factor with [GLOW_FLICKER], so the two repeat together only after [STEPS]. */
    private val CIRCLE_FLICKER = intArrayOf(0, 4, -5, 2, -7, 5, -2)
    private const val CIRCLE_FLICKER_SHIFT = 3

    val CIRCLES = CIRCLE_RADIUS.size
    val STEPS = GLOW_FLICKER.size * CIRCLE_FLICKER.size
    val LOOP_DUR = STEPS * STEP_DUR

    fun x(circle: Int) = CIRCLE_X[circle]

    fun y(circle: Int) = CIRCLE_Y[circle]

    fun step(clock: Float) = (clock / STEP_DUR).toInt()

    fun radius(circle: Int, step: Int): Int {
        val glow = CIRCLE_RADIUS[circle] + GLOW_FLICKER[step % GLOW_FLICKER.size]
        if (circle == 0) return glow
        return glow + CIRCLE_FLICKER[(step + circle * CIRCLE_FLICKER_SHIFT) % CIRCLE_FLICKER.size]
    }
}
