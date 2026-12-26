package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Interpolation
import com.badlogic.gdx.math.MathUtils

private const val PIECE_PUSH_DUR = 0.07f
private const val PIECE_CLAMP_TIME = 1.1f
private const val PIECE_CLAMP_DUR = 0.03f
private const val PIECE_MOVE_STRIDE = 4

/**
 * A piece of a replacement fist (the design's "block"): the dormant fist ([WilyMechFistPowerOn.DORMANT_FRAME]) cut on
 * its own seams, columns 17 and 42 and row 20 of the fist cell, so no piece changes size and the 4 pieces in their
 * places are that fist, pixel for pixel. Only the lower cube's top row is closed with outline; the skull cube draws
 * over it with the fist's own row.
 *
 * [moves] are the piece's pushes as (start, duration, x, y) in seconds and art px of the left fist's room
 * ([WilyMechFistMotion]): the top left that the piece is pushed to, at a constant speed and with a hard stop. The first
 * entry is where it waits in the pod. A piece moves sideways only once it is under the socket; a bar ends 2 art px
 * outside its place, and the clamp at [WilyMechFistRespawn.CLAMP_TIME] brings it to [seatedX].
 */
enum class WilyMechFistPiece(
    val region: String,
    val width: Int,
    val height: Int,
    val seatedX: Float,
    private val moves: FloatArray
) {
    ROCKET_BAR(
        region = "phase_3/mech/fist_piece/rocket_bar",
        width = 14,
        height = 32,
        seatedX = 6f,
        moves = floatArrayOf(
            0f, 0f, 19f, 89f,
            0.36f, PIECE_PUSH_DUR, 19f, 132f,
            0.47f, PIECE_PUSH_DUR, 4f, 132f
        )
    ),
    FINGER_BAR(
        region = "phase_3/mech/fist_piece/finger_bar",
        width = 18,
        height = 43,
        seatedX = 44f,
        moves = floatArrayOf(
            0f, 0f, 27f, 64f,
            0.47f, PIECE_PUSH_DUR, 27f, 78f,
            0.56f, PIECE_PUSH_DUR, 27f, 129f,
            0.67f, PIECE_PUSH_DUR, 46f, 129f
        )
    ),
    LOWER_CUBE(
        region = "phase_3/mech/fist_piece/lower_cube",
        width = 26,
        height = 25,
        seatedX = 19f,
        moves = floatArrayOf(
            0f, 0f, 19f, 82f,
            0.67f, PIECE_PUSH_DUR, 19f, 96f,
            0.76f, PIECE_PUSH_DUR, 19f, 147f
        )
    ),
    SKULL_CUBE(
        region = "phase_3/mech/fist_piece/skull_cube",
        width = 26,
        height = 19,
        seatedX = 19f,
        moves = floatArrayOf(
            0f, 0f, 19f, 88f,
            0.85f, PIECE_PUSH_DUR, 19f, 102f,
            0.94f, PIECE_PUSH_DUR, 19f, 129f
        )
    );

    /** The time at which the piece stops at its place under the socket. */
    val arrivalTime = moves[moves.size - PIECE_MOVE_STRIDE] + moves[moves.size - PIECE_MOVE_STRIDE + 1]

    fun x(time: Float): Float {
        if (time < PIECE_CLAMP_TIME) return place(
            time = time,
            offset = 2
        )
        val p = ((time - PIECE_CLAMP_TIME) / PIECE_CLAMP_DUR).coerceAtMost(1f)
        return MathUtils.round(MathUtils.lerp(moves[moves.size - 2], seatedX, p)).toFloat()
    }

    fun y(time: Float) = place(
        time = time,
        offset = 3
    )

    private fun place(time: Float, offset: Int): Float {
        var move = 0
        while (move + PIECE_MOVE_STRIDE < moves.size && moves[move + PIECE_MOVE_STRIDE] <= time) move += PIECE_MOVE_STRIDE
        val to = moves[move + offset]
        if (move == 0) return to
        val p = ((time - moves[move]) / moves[move + 1]).coerceAtMost(1f)
        return MathUtils.round(MathUtils.lerp(moves[move - PIECE_MOVE_STRIDE + offset], to, p)).toFloat()
    }
}

/**
 * The timeline of a replacement fist, in seconds from its spawn. The socket under the shoulder pod sparks and steams
 * with its lamp blinking and its hatch rolls up over the waiting rocket bar (the cue). The pod then pushes out the 4
 * pieces of the fist ([WilyMechFistPiece]): the rocket bar, which slides to the wall side, the finger bar, which slides
 * to the other side, the lower cube between them, and the skull cube on top. The bars clamp in and the seams flash
 * ([CLAMP_TIME]); the whole fist, still dormant, takes over and powers on ([IGNITE_TIME], [WilyMechFistPowerOn]) as it
 * drops past its rest height, then recoils up and settles, live, at [END]. The pieces lock under the socket, at the
 * launch place; the whole fist slides from there to its rest place, off the wall, as it drops and recoils. Places are
 * art px of the left fist ([WilyMechFistMotion]). Nothing in it hurts, and the pieces and the fist show the dormant art
 * until the power-on.
 */
object WilyMechFistRespawn {

    const val CUE_DUR = 0.36f
    const val CLAMP_TIME = PIECE_CLAMP_TIME
    const val IGNITE_TIME = 1.2f
    const val DROP_DUR = 0.1f
    const val DROP_END = IGNITE_TIME + DROP_DUR
    const val RECOIL_DUR = 0.22f
    const val END = DROP_END + RECOIL_DUR

    /** The pieces in the order that the pod pushes them out. */
    val PIECES = WilyMechFistPiece.entries.toTypedArray()

    /**
     * The socket: a housing of 38 x 23 art px at (13, 103) of the body cell, drawn into `body/light` and
     * `body/reactor_glow`. Its hole is 30 x 14 at (17, 107), wider than each piece. A piece shows in the open part of
     * the hole and under the socket, never over the housing: its lower lip (rows [HOLE_BOTTOM_Y] until
     * [SOCKET_BOTTOM_Y]) covers it.
     */
    const val SOCKET_CENTER_X = 32f
    const val SOCKET_BOTTOM_Y = 126f
    const val HOLE_BOTTOM_Y = 121f

    /**
     * `socket/hatch`, the lit housing with its hatch open over the empty hole, drawn over the body: 5, 10 and 14 rows
     * open from the bottom ([HATCH_OPEN_ROWS]). The hatch rolls up in the cue and down once the rocket has caught.
     */
    const val HATCH_REGION = "phase_3/mech/socket/hatch"
    const val HATCH_FRAMES = 3
    const val HATCH_CELL_WIDTH = 38
    const val HATCH_CELL_HEIGHT = 23
    const val HATCH_X = 13f
    const val HATCH_Y = 103f
    private const val HATCH_FRAME_DUR = 0.06f
    private const val HATCH_OPEN_TIME = CUE_DUR - HATCH_FRAMES * HATCH_FRAME_DUR
    private val HATCH_OPEN_ROWS = intArrayOf(5, 10, 14)

    /**
     * The seams of the whole fist under the socket, as (x, y, width, height): they flash white from the end of the
     * clamp until the rocket catches.
     */
    const val SEAMS = 3
    private val SEAM_LINES = floatArrayOf(19f, 130f, 1f, 36f, 44f, 130f, 1f, 41f, 20f, 147f, 24f, 1f)
    private const val SEAM_STRIDE = 4

    private const val LOCK_CELL_X = WilyMechFistMotion.LAUNCH_X - WilyMechFistMotion.SIDE_CENTER_IN_CELL_X
    private const val REST_CELL_X = WilyMechFistMotion.REST_X - WilyMechFistMotion.SIDE_CENTER_IN_CELL_X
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

    /** The sparks jump over these points of the socket, x and y in turn. */
    const val SPARKS = 2
    const val SPARK_REGION = "phase_3/mech/socket/spark"
    const val SPARK_CELL_SIZE = 16
    const val SPARK_FRAMES = 3
    private const val SPARK_FRAME_DUR = 0.06f
    private const val SPARK_DUR = SPARK_FRAMES * SPARK_FRAME_DUR
    private val SPARK_POINTS = floatArrayOf(15f, 106f, 48f, 122f, 32f, 125f, 48f, 106f, 15f, 122f)

    /** The steam blows down out of each side of the socket. */
    const val STEAMS = 2
    const val STEAM_OFFSET_X = 15f
    const val STEAM_FRAMES = 4
    private const val STEAM_FRAME_DUR = 0.08f
    private const val STEAM_DUR = STEAM_FRAMES * STEAM_FRAME_DUR

    /** The left of the whole fist's cell, on a whole art px: from where the pieces lock to the rest place. */
    fun cellX(time: Float): Float {
        val p = ((time - IGNITE_TIME) / (END - IGNITE_TIME)).coerceIn(0f, 1f)
        return MathUtils.round(Interpolation.smooth.apply(LOCK_CELL_X, REST_CELL_X, p)).toFloat()
    }

    /** The top of the whole fist's cell, on a whole art px: the pieces lock at its rest height. */
    fun cellY(time: Float): Float {
        val y = when {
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

    /** The frame of `socket/hatch`, or -1 while the body's closed hatch shows. */
    fun hatchFrame(time: Float): Int = when {
        time < HATCH_OPEN_TIME -> -1
        time < IGNITE_TIME -> ((time - HATCH_OPEN_TIME) / HATCH_FRAME_DUR).toInt().coerceAtMost(HATCH_FRAMES - 1)
        else -> {
            val frame = ((time - IGNITE_TIME) / HATCH_FRAME_DUR).toInt()
            if (frame < HATCH_FRAMES - 1) HATCH_FRAMES - 2 - frame else -1
        }
    }

    /** The top row of the hole that the hatch leaves open; [HOLE_BOTTOM_Y] while it is closed. */
    fun holeOpenTopY(time: Float): Float {
        val frame = hatchFrame(time)
        return if (frame < 0) HOLE_BOTTOM_Y else HOLE_BOTTOM_Y - HATCH_OPEN_ROWS[frame]
    }

    /** The piece with rows in the hole, or null: the pod holds one piece in the hole at a time. */
    fun pieceInHole(time: Float): WilyMechFistPiece? {
        for (i in 0 until PIECES.size) {
            val y = PIECES[i].y(time)
            if (y < HOLE_BOTTOM_Y && y + PIECES[i].height > HOLE_BOTTOM_Y - HATCH_OPEN_ROWS[HATCH_FRAMES - 1])
                return PIECES[i]
        }
        return null
    }

    /**
     * True when the first or the last piece of [PIECES] (the order of the pushes, so of the arrivals) stops at its
     * place under the socket between the times [from] and [to]: the bump sounds twice, not four times (owner,
     * 2026-12-22: the bumps ran into the clamp and the jet).
     */
    fun bumpIn(from: Float, to: Float) =
        WilyMechStandUp.beatIn(
            time = PIECES.first().arrivalTime,
            from = from,
            to = to
        ) ||
            WilyMechStandUp.beatIn(
                time = PIECES.last().arrivalTime,
                from = from,
                to = to
            )

    /** The separate pieces show until the rocket catches; from then the whole fist does. */
    fun piecesShown(time: Float) = time < IGNITE_TIME

    fun seamsFlash(time: Float) = time >= CLAMP_TIME + PIECE_CLAMP_DUR && time < IGNITE_TIME

    fun seamX(index: Int) = SEAM_LINES[index * SEAM_STRIDE]

    fun seamY(index: Int) = SEAM_LINES[index * SEAM_STRIDE + 1]

    fun seamWidth(index: Int) = SEAM_LINES[index * SEAM_STRIDE + 2].toInt()

    fun seamHeight(index: Int) = SEAM_LINES[index * SEAM_STRIDE + 3].toInt()

    /** Seconds into the power-on beat ([WilyMechFistPowerOn]), negative before it: it ends at [END]. */
    fun powerOnTime(time: Float) = time - IGNITE_TIME

    fun lampBright(time: Float) = (time / LAMP_BLINK_INTERVAL).toInt() % 2 == 0

    /** The frame of spark [index] of [SPARKS], or -1; the second one joins halfway through the cue, which ends both. */
    fun sparkFrame(index: Int, time: Float): Int {
        val t = sparkTime(
            index = index,
            time = time
        )
        if (t < 0f || time >= CUE_DUR) return -1
        return (t % SPARK_DUR / SPARK_FRAME_DUR).toInt()
            .coerceAtMost(SPARK_FRAMES - 1)
    }

    fun sparkX(index: Int, time: Float) = SPARK_POINTS[sparkPoint(
        index = index,
        time = time
    )]

    fun sparkY(index: Int, time: Float) = SPARK_POINTS[sparkPoint(
        index = index,
        time = time
    ) + 1]

    /**
     * The frame of the steam on side [index] of the socket, or -1: a puff per side in the cue, the second one late so
     * that it ends with the cue, then both burst as the bars clamp.
     */
    fun steamFrame(index: Int, time: Float): Int {
        val t = if (time >= CLAMP_TIME) time - CLAMP_TIME else time - index * (CUE_DUR - STEAM_DUR)
        if (t < 0f) return -1
        val frame = (t / STEAM_FRAME_DUR).toInt()
        return if (frame < STEAM_FRAMES) frame else -1
    }

    private fun sparkTime(index: Int, time: Float) = time - index * CUE_DUR / 2f

    private fun sparkPoint(index: Int, time: Float): Int {
        val jump = (sparkTime(
            index = index,
            time = time
        ) / SPARK_DUR).toInt()
        return (jump * 2 + index) % (SPARK_POINTS.size / 2) * 2
    }
}
