package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils

/**
 * The timeline of a replacement fist, in seconds from its spawn: the socket under the shoulder pod sparks and steams with
 * its lamp blinking and its hatch rolls up (the cue), the folded fist (a cube, frame 0 of `fist/unfold`) is pushed down
 * out of the hole in [NOTCHES] notches, it unfolds into the fist under the socket, its rocket catches and it drops past
 * its rest place, then it recoils up and settles at [END]. Places are art px of the left fist ([WilyMechFistMotion]).
 * Nothing in it hurts.
 */
object WilyMechFistRespawn {

    const val CUE_DUR = 0.45f
    const val NOTCHES = 3
    const val NOTCH_DUR = 0.12f

    /** A notch moves the cube half of its way at once, and the rest after this time. */
    private const val NOTCH_HALF_DUR = 0.04f
    const val PUSH_END = CUE_DUR + NOTCHES * NOTCH_DUR

    /** `fist/unfold`: frame 0 is the cube; the others play once it is free, and the lit fist follows the last one. */
    const val UNFOLD_REGION = "phase_3/mech/fist/unfold"
    const val UNFOLD_FRAMES = 6
    private const val UNFOLD_FRAME_DUR = 0.07f
    const val IGNITE_TIME = PUSH_END + (UNFOLD_FRAMES - 1) * UNFOLD_FRAME_DUR
    const val DROP_DUR = 0.1f
    const val DROP_END = IGNITE_TIME + DROP_DUR
    const val RECOIL_DUR = 0.22f
    const val END = DROP_END + RECOIL_DUR

    /**
     * The socket: a housing of 38 x 23 art px at (13, 103) of the body cell, drawn into `body/light`, `body/wreck` and
     * `body/reactor_glow`. Its hole is 30 x 14 at (17, 107); the cube is 26 x 21, at (17, 2) of its fist cell.
     */
    const val SOCKET_CENTER_X = 32f
    const val SOCKET_BOTTOM_Y = 126f

    /**
     * `socket/hatch`, the lit housing with its hatch open, drawn over the body: the hatch rolls up over the waiting
     * cube (frames 0 to 2), a frame per half notch shows the part of the cube in the hole and the push rod (3 to 7),
     * then the empty hole (8) and the hatch rolling down (9, 10). The cube itself draws under the body, so only its
     * part under the housing shows; [CUBE_TOPS] and the frames must agree.
     */
    const val HATCH_REGION = "phase_3/mech/socket/hatch"
    const val HATCH_FRAMES = 11
    const val HATCH_CELL_WIDTH = 38
    const val HATCH_CELL_HEIGHT = 23
    const val HATCH_X = 13f
    const val HATCH_Y = 103f
    private const val HATCH_OPEN_FRAMES = 3
    private const val HATCH_CLOSE_FRAMES = 2
    private const val HATCH_FRAME_DUR = 0.06f
    private const val HATCH_OPEN_TIME = CUE_DUR - HATCH_OPEN_FRAMES * HATCH_FRAME_DUR
    private const val HATCH_EMPTY_FRAME = 8

    /** The cube's top per half notch, from its place in the hole to its free place under the socket. */
    private val CUBE_TOPS = floatArrayOf(100f, 105f, 110f, 115f, 120f, 125f, 129f)

    /** The fist's top row in its cell. */
    private const val FIST_TOP_IN_CELL = 2f
    private const val REST_CELL_Y = WilyMechFistMotion.REST_Y - WilyMechFistMotion.SIDE_CENTER_IN_CELL_Y
    private const val DROP_CELL_Y = REST_CELL_Y + 6f

    /** At the top of the recoil the fist's top is still 2 art px under the socket. */
    private const val RECOIL_CELL_Y = REST_CELL_Y - 1f

    /** The lamp in the socket's lower lip. */
    const val LAMP_CENTER_X = 32f
    const val LAMP_TOP_Y = 122f
    const val LAMP_WIDTH = 6
    const val LAMP_HEIGHT = 2
    private const val LAMP_BLINK_INTERVAL = 0.06f

    /** The sparks (the link spark of the stand-up) jump over these points of the socket, x and y in turn. */
    const val SPARKS = 2
    private const val SPARK_DUR = WilyMechStandUp.LINK_SPARK_FRAMES * WilyMechStandUp.LINK_SPARK_FRAME_DUR
    private val SPARK_POINTS = floatArrayOf(15f, 106f, 48f, 122f, 32f, 125f, 48f, 106f, 15f, 122f)

    /** The steam blows down out of each side of the socket. */
    const val STEAMS = 2
    const val STEAM_OFFSET_X = 15f
    const val STEAM_FRAMES = 4
    private const val STEAM_FRAME_DUR = 0.08f
    private const val STEAM_DUR = STEAM_FRAMES * STEAM_FRAME_DUR

    private const val SPUTTER_INTERVAL = 0.04f

    /** The half notches done at [time]: 0 in the cue, 2 per notch, the first of each at the notch's start. */
    private fun halfNotches(time: Float): Int {
        if (time < CUE_DUR) return 0
        if (time >= PUSH_END) return NOTCHES * 2
        val notch = ((time - CUE_DUR) / NOTCH_DUR).toInt()
        val inNotch = time - CUE_DUR - notch * NOTCH_DUR
        return notch * 2 + if (inNotch < NOTCH_HALF_DUR) 1 else 2
    }

    /** The top of the fist's cell, on a whole art px. */
    fun cellY(time: Float): Float {
        val y = when {
            time < PUSH_END -> CUBE_TOPS[halfNotches(time)] - FIST_TOP_IN_CELL
            time < IGNITE_TIME -> REST_CELL_Y
            time < DROP_END -> {
                val p = (time - IGNITE_TIME) / DROP_DUR
                MathUtils.lerp(REST_CELL_Y, DROP_CELL_Y, p * p)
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

    /** The frame of `fist/unfold`, or -1 once the fist is whole. */
    fun unfoldFrame(time: Float) = when {
        time < PUSH_END -> 0
        time < IGNITE_TIME -> (1 + ((time - PUSH_END) / UNFOLD_FRAME_DUR).toInt()).coerceAtMost(UNFOLD_FRAMES - 1)
        else -> -1
    }

    /** The frame of `socket/hatch`, or -1 while the body's closed hatch shows. */
    fun hatchFrame(time: Float): Int = when {
        time < HATCH_OPEN_TIME -> -1
        time < CUE_DUR -> ((time - HATCH_OPEN_TIME) / HATCH_FRAME_DUR).toInt().coerceAtMost(HATCH_OPEN_FRAMES - 1)
        time < PUSH_END -> (HATCH_OPEN_FRAMES - 1 + halfNotches(time)).coerceAtMost(HATCH_EMPTY_FRAME)
        time < IGNITE_TIME -> HATCH_EMPTY_FRAME
        else -> {
            val frame = ((time - IGNITE_TIME) / HATCH_FRAME_DUR).toInt()
            if (frame < HATCH_CLOSE_FRAMES) HATCH_EMPTY_FRAME + 1 + frame else -1
        }
    }

    /** True at the start of a notch between the times [from] and [to]. */
    fun notchIn(from: Float, to: Float): Boolean {
        for (i in 0 until NOTCHES) if (WilyMechStandUp.beatIn(CUE_DUR + i * NOTCH_DUR, from, to)) return true
        return false
    }

    /** True while the mech's body covers the cube; from the last notch it is free under the socket. */
    fun behindMech(time: Float) = time < PUSH_END

    fun ignited(time: Float) = time >= IGNITE_TIME

    /** The rocket glow sputters in the recoil; it burns steadily, and hurts, only once the fist has settled. */
    fun glowSputters(time: Float) = time >= DROP_END && (time / SPUTTER_INTERVAL).toInt() % 2 == 0

    fun lampBright(time: Float) = (time / LAMP_BLINK_INTERVAL).toInt() % 2 == 0

    /** The frame of spark [index] of [SPARKS], or -1; the second one joins halfway through the cue. */
    fun sparkFrame(index: Int, time: Float): Int {
        val t = sparkTime(index, time)
        if (t < 0f || time >= PUSH_END) return -1
        return (t % SPARK_DUR / WilyMechStandUp.LINK_SPARK_FRAME_DUR).toInt()
            .coerceAtMost(WilyMechStandUp.LINK_SPARK_FRAMES - 1)
    }

    fun sparkX(index: Int, time: Float) = SPARK_POINTS[sparkPoint(index, time)]

    fun sparkY(index: Int, time: Float) = SPARK_POINTS[sparkPoint(index, time) + 1]

    /** The frame of the steam on side [index] of the socket, or -1: puffs in turn, then both burst as the cube comes free. */
    fun steamFrame(index: Int, time: Float): Int {
        if (time >= PUSH_END) {
            val frame = ((time - PUSH_END) / STEAM_FRAME_DUR).toInt()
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
