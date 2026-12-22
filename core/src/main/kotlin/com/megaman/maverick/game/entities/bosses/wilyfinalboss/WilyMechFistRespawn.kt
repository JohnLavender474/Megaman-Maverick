package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils

/**
 * The timeline of a replacement fist, in seconds from its spawn: the socket under the shoulder pod sparks and steams with
 * its lamp lit (the cue), the new fist is driven down out of the pod in [NOTCHES] notches, one light level each, its rocket
 * catches and it drops past its rest place, then it recoils up and settles at [END]. Places are art px of the left fist
 * ([WilyMechFistMotion]). Nothing in it hurts.
 */
object WilyMechFistRespawn {

    const val CUE_DUR = 0.5f
    const val NOTCHES = 3
    const val NOTCH_DUR = 0.15f
    const val IGNITE_TIME = CUE_DUR + NOTCHES * NOTCH_DUR
    const val DROP_DUR = 0.12f
    const val DROP_END = IGNITE_TIME + DROP_DUR
    const val RECOIL_DUR = 0.28f
    const val END = DROP_END + RECOIL_DUR

    const val SOCKET_CENTER_X = 32f
    const val SOCKET_BOTTOM_Y = 125f

    /** The cell's top where the pod covers the whole fist: higher or lower, a corner of the fist shows beside it. */
    private const val HIDDEN_CELL_Y = 60f
    private const val DRIVEN_CELL_Y = 100f
    private const val REST_CELL_Y = WilyMechFistMotion.REST_Y - WilyMechFistMotion.SIDE_CENTER_IN_CELL_Y
    private const val DROP_CELL_Y = REST_CELL_Y + 8f

    /** At the top of the recoil the fist's top (a px under its cell's top) still meets the socket's bottom. */
    private const val RECOIL_CELL_Y = SOCKET_BOTTOM_Y - 1f

    /** The lamp in the socket. */
    const val LAMP_CENTER_X = 32f
    const val LAMP_TOP_Y = 118f
    const val LAMP_WIDTH = 6
    const val LAMP_HEIGHT = 5
    private const val LAMP_BLINK_INTERVAL = 0.06f

    /** The sparks (the link spark of the stand-up) jump over these points of the socket, x and y in turn. */
    const val SPARKS = 2
    private const val SPARK_DUR = WilyMechStandUp.LINK_SPARK_FRAMES * WilyMechStandUp.LINK_SPARK_FRAME_DUR
    private val SPARK_POINTS = floatArrayOf(18f, 114f, 44f, 123f, 32f, 125f, 46f, 114f, 20f, 123f)

    /** The steam blows down out of each side of the socket. */
    const val STEAMS = 2
    const val STEAM_OFFSET_X = 13f
    const val STEAM_FRAMES = 4
    private const val STEAM_FRAME_DUR = 0.08f
    private const val STEAM_DUR = STEAM_FRAMES * STEAM_FRAME_DUR

    private const val SPUTTER_INTERVAL = 0.04f

    /** The top of the fist's cell, on a whole art px. */
    fun cellY(time: Float): Float {
        val y = when {
            time < CUE_DUR -> HIDDEN_CELL_Y
            time < IGNITE_TIME -> {
                val notches = (time - CUE_DUR) / NOTCH_DUR
                val notch = notches.toInt()
                val p = notches - notch
                MathUtils.lerp(HIDDEN_CELL_Y, DRIVEN_CELL_Y, (notch + p * (2f - p)) / NOTCHES)
            }

            time < DROP_END -> {
                val p = (time - IGNITE_TIME) / DROP_DUR
                MathUtils.lerp(DRIVEN_CELL_Y, DROP_CELL_Y, p * p)
            }

            time < END -> {
                val p = (time - DROP_END) / RECOIL_DUR * 2f
                if (p < 1f) MathUtils.lerp(DROP_CELL_Y, RECOIL_CELL_Y, p * (2f - p))
                else MathUtils.lerp(RECOIL_CELL_Y, REST_CELL_Y, (p - 1f) * (p - 1f))
            }

            else -> REST_CELL_Y
        }
        return MathUtils.round(y).toFloat()
    }

    /** The frame of `fist/light`: hidden in the cue, then a level per notch, lit from the ignition. */
    fun lightFrame(time: Float) = when {
        time < CUE_DUR -> WilyMechPose.LYING_SILHOUETTE_FRAME
        time < IGNITE_TIME -> 1 + ((time - CUE_DUR) / NOTCH_DUR).toInt()
        else -> WilyMechPose.LIT_FRAME
    }.coerceAtMost(WilyMechPose.LIT_FRAME)

    /** True while the mech's body covers the fist; from the drop's end the whole fist is under the socket. */
    fun behindMech(time: Float) = time < DROP_END

    fun ignited(time: Float) = time >= IGNITE_TIME

    /** The rocket glow sputters in the recoil; it burns steadily, and hurts, only once the fist has settled. */
    fun glowSputters(time: Float) = time >= DROP_END && (time / SPUTTER_INTERVAL).toInt() % 2 == 0

    fun lampBright(time: Float) = (time / LAMP_BLINK_INTERVAL).toInt() % 2 == 0

    /** The frame of spark [index] of [SPARKS], or -1; the second one joins halfway through the cue. */
    fun sparkFrame(index: Int, time: Float): Int {
        val t = sparkTime(index, time)
        if (t < 0f || time >= DROP_END) return -1
        return (t % SPARK_DUR / WilyMechStandUp.LINK_SPARK_FRAME_DUR).toInt()
            .coerceAtMost(WilyMechStandUp.LINK_SPARK_FRAMES - 1)
    }

    fun sparkX(index: Int, time: Float) = SPARK_POINTS[sparkPoint(index, time)]

    fun sparkY(index: Int, time: Float) = SPARK_POINTS[sparkPoint(index, time) + 1]

    /** The frame of the steam on side [index] of the socket, or -1: puffs in turn, then both burst at the ignition. */
    fun steamFrame(index: Int, time: Float): Int {
        if (time >= IGNITE_TIME) {
            val frame = ((time - IGNITE_TIME) / STEAM_FRAME_DUR).toInt()
            return if (frame < STEAM_FRAMES) frame else -1
        }
        val t = time - index * STEAM_DUR / STEAMS
        return if (t < 0f) -1 else (t % STEAM_DUR / STEAM_FRAME_DUR).toInt().coerceAtMost(STEAM_FRAMES - 1)
    }

    private fun sparkTime(index: Int, time: Float) = time - index * CUE_DUR / 2f

    private fun sparkPoint(index: Int, time: Float): Int {
        val jump = (sparkTime(index, time) / SPARK_DUR).toInt()
        return (jump * 2 + index) % (SPARK_POINTS.size / 2) * 2
    }
}
