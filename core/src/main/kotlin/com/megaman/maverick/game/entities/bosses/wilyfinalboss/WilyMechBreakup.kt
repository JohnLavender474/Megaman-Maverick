package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2

/**
 * A chunk of the breaking mech. [x], [y] is its top left in the cell of its [part], in art px (y down); [velocityX],
 * [velocityY] is its start speed in art px per second, y down.
 */
class WilyMechBreakupPiece(
    val part: WilyMechBreakupPart,
    val number: Int,
    val width: Int,
    val height: Int,
    val x: Int,
    val y: Int,
    val velocityX: Float,
    val velocityY: Float
)

/**
 * An assembly of the breaking mech: it cracks in the 2 frames of its split strip from [splitTime] on, then falls apart
 * into the pieces of [pieceRegion] at [releaseTime]. The times of the [HEAD] count on the skull's clock
 * ([WilyMechBreakup.skullTime]).
 */
enum class WilyMechBreakupPart(
    val splitRegion: String,
    val pieceRegion: String,
    val cellWidth: Int,
    val cellHeight: Int,
    val splitTime: Float,
    val releaseTime: Float
) {
    BODY(
        splitRegion = "phase_3/mech/destruction/body_split",
        pieceRegion = "phase_3/mech/destruction/body",
        cellWidth = WilyMechPose.BODY_CELL_WIDTH,
        cellHeight = WilyMechPose.BODY_CELL_HEIGHT,
        splitTime = 1.8f,
        releaseTime = 2.44f
    ),
    PLATE(
        splitRegion = "phase_3/mech/destruction/plate_split",
        pieceRegion = "phase_3/mech/destruction/plate",
        cellWidth = WilyMechJawPlate.CELL_WIDTH,
        cellHeight = WilyMechJawPlate.CELL_HEIGHT,
        splitTime = 1.7f,
        releaseTime = 2.06f
    ),
    HEAD(
        splitRegion = "phase_3/mech/destruction/head_split",
        pieceRegion = "phase_3/mech/destruction/head",
        cellWidth = WilyMechPose.HEAD_CELL_SIZE,
        cellHeight = WilyMechPose.HEAD_CELL_SIZE,
        splitTime = 2.92f,
        releaseTime = 3.4f
    );

    /** The frame of the split strip at [time], or -1 when the assembly is still whole or in pieces. */
    fun splitFrame(time: Float) = when {
        time < splitTime || time >= releaseTime -> -1
        time < (splitTime + releaseTime) / 2f -> 0
        else -> 1
    }
}

/**
 * The end of the phase 3 mech after the last hit, which `WilyMechDestruction` draws: ruptures walk over the mech, the
 * jaw plate and the body crack and fall apart, then the skull cracks and goes up in the nova, out of which Dr. Wily
 * flies. Times are seconds since the last hit; places are art px from the top left of the boss room, y down. All of it
 * is only for show.
 */
object WilyMechBreakup {

    const val RUPTURE_REGION = "phase_3/mech/destruction/rupture"
    const val RUPTURE_CELL = 48
    const val RUPTURE_FRAMES = 7
    private const val RUPTURE_FRAME_DUR = 0.05f

    const val NOVA_REGION = "phase_3/mech/destruction/nova"
    const val NOVA_CELL = 160
    const val NOVA_FRAMES = 12
    private const val NOVA_FRAME_DUR = 0.06f

    /** The strip of a puff of an ember trail: a ball of fire that shrinks and goes out. */
    const val EMBER_TRAIL_REGION = "phase_3/mech/fx/ember_trail"
    const val EMBER_TRAIL_CELL = 16
    const val EMBER_TRAIL_FRAMES = 5
    private const val EMBER_TRAIL_FRAME_DUR = 0.05f

    /** The time, x and y of each rupture on the body and the plate. */
    private val RUPTURES = floatArrayOf(
        0.6f, 32f, 82f,
        0.81f, 224f, 81f,
        1.03f, 89f, 120f,
        1.23f, 170f, 119f,
        1.45f, 27f, 49f,
        1.58f, 229f, 49f,
        1.8f, 128f, 148f,
        2.02f, 128f, 133f,
        2.28f, 32f, 95f,
        2.34f, 224f, 95f,
        2.42f, 96f, 112f,
        2.49f, 160f, 114f
    )

    /** The time on the skull's clock of each rupture on the skull, and its x and y from the skull's center. */
    private val SKULL_RUPTURES = floatArrayOf(
        3.25f, -36f, 2f,
        3.3f, 36f, 2f
    )
    private val MECH_RUPTURE_COUNT = RUPTURES.size / 3
    val RUPTURE_COUNT = MECH_RUPTURE_COUNT + SKULL_RUPTURES.size / 3

    /** The stock explosions of a boss defeat end where the ruptures start. */
    const val FIRST_RUPTURE_TIME = 0.6f

    /** Each spike goes while the ball of its shoulder's rupture covers most of it. */
    const val LEFT_SPIKE_GONE_TIME = 1.55f
    const val RIGHT_SPIKE_GONE_TIME = 1.68f

    /** On the skull's clock: the barrels blow off, the skull goes up in the nova, Dr. Wily flies out of it. */
    const val BARRELS_GONE_TIME = 3.38f
    const val NOVA_TIME = 3.4f
    const val WILY_EXIT_TIME = 3.64f

    /** On the skull's clock: the last piece of the skull is gone. */
    const val END_TIME = NOVA_TIME + 0.88f

    /** The flames on the two reactors: from their ruptures until the body falls apart. */
    val REACTOR_FLAMES = floatArrayOf(1.18f, 89f, 114f, 1.38f, 170f, 114f)

    /** Art px per second squared. */
    private const val GRAVITY = 490f
    private const val PIECE_BLINK_START = 0.58f
    private const val PIECE_BLINK_INTERVAL = 0.056f
    private const val PIECE_LIFE = 0.88f

    /** Added to the start speed of each piece of a skull that lies on the floor. */
    private const val GROUNDED_LIFT = -145f

    /** The pilot window goes in the nova before Dr. Wily flies out. */
    private const val PILOT_WINDOW_NUMBER = 7
    private const val PILOT_WINDOW_LIFE = 0.06f

    /** The big chunks leave a trail of embers, one after another. */
    const val TRAIL_PUFFS = 5
    private const val TRAIL_START = 0.03f
    private const val TRAIL_INTERVAL = 0.08f
    private const val TRAIL_RISE = 14f

    val PIECES = arrayOf(
        body(number = 1, width = 56, height = 56, x = 0, y = 48, velocityX = -166f, velocityY = -104f),
        body(number = 2, width = 72, height = 48, x = 0, y = 80, velocityX = -119f, velocityY = 38f),
        body(number = 3, width = 80, height = 64, x = 40, y = 48, velocityX = -137f, velocityY = -37f),
        body(number = 4, width = 64, height = 56, x = 72, y = 16, velocityX = -83f, velocityY = -142f),
        body(number = 5, width = 64, height = 56, x = 120, y = 16, velocityX = 67f, velocityY = -150f),
        body(number = 6, width = 72, height = 72, x = 136, y = 32, velocityX = 148f, velocityY = -68f),
        body(number = 7, width = 56, height = 48, x = 200, y = 48, velocityX = 182f, velocityY = -116f),
        body(number = 8, width = 72, height = 48, x = 184, y = 80, velocityX = 123f, velocityY = 30f),
        body(number = 9, width = 64, height = 64, x = 56, y = 96, velocityX = -87f, velocityY = 50f),
        body(number = 10, width = 64, height = 72, x = 96, y = 64, velocityX = 28f, velocityY = -64f),
        body(number = 11, width = 72, height = 40, x = 96, y = 120, velocityX = -23f, velocityY = 76f),
        body(number = 12, width = 64, height = 64, x = 136, y = 96, velocityX = 81f, velocityY = 55f),
        plate(number = 1, height = 80, x = 0, y = 8, velocityX = -176f, velocityY = -91f),
        plate(number = 2, height = 80, x = 24, y = 8, velocityX = 164f, velocityY = -121f),
        plate(number = 3, height = 32, x = 0, y = 72, velocityX = -82f, velocityY = 19f),
        plate(number = 4, height = 32, x = 24, y = 72, velocityX = 94f, velocityY = 46f),
        head(number = 1, width = 32, height = 32, x = 8, y = 24, velocityX = -244f, velocityY = -118f),
        head(number = 2, width = 40, height = 40, x = 24, y = 16, velocityX = -151f, velocityY = -209f),
        head(number = 3, width = 40, height = 32, x = 48, y = 16, velocityX = 43f, velocityY = -252f),
        head(number = 4, width = 32, height = 48, x = 72, y = 16, velocityX = 174f, velocityY = -185f),
        head(number = 5, width = 32, height = 40, x = 88, y = 24, velocityX = 250f, velocityY = -80f),
        head(number = 6, width = 40, height = 40, x = 24, y = 48, velocityX = -211f, velocityY = 28f),
        head(number = 7, width = 32, height = 40, x = 48, y = 40, velocityX = -64f, velocityY = -120f),
        head(number = 8, width = 40, height = 40, x = 64, y = 48, velocityX = 211f, velocityY = 60f),
        head(number = 9, width = 40, height = 32, x = 32, y = 72, velocityX = -127f, velocityY = 100f),
        head(number = 10, width = 40, height = 32, x = 56, y = 72, velocityX = 93f, velocityY = 120f)
    )

    /** The indices in [PIECES] of the chunks with a trail: shoulders, hull top and flanks, plate halves, skull. */
    val TRAILED_PIECES = intArrayOf(0, 3, 4, 6, 8, 11, 12, 13, 17, 19)

    private fun body(number: Int, width: Int, height: Int, x: Int, y: Int, velocityX: Float, velocityY: Float) =
        WilyMechBreakupPiece(
            part = WilyMechBreakupPart.BODY,
            number = number,
            width = width,
            height = height,
            x = x,
            y = y,
            velocityX = velocityX,
            velocityY = velocityY
        )

    private fun plate(number: Int, height: Int, x: Int, y: Int, velocityX: Float, velocityY: Float) =
        WilyMechBreakupPiece(
            part = WilyMechBreakupPart.PLATE,
            number = number,
            width = 40,
            height = height,
            x = x,
            y = y,
            velocityX = velocityX,
            velocityY = velocityY
        )

    private fun head(number: Int, width: Int, height: Int, x: Int, y: Int, velocityX: Float, velocityY: Float) =
        WilyMechBreakupPiece(
            part = WilyMechBreakupPart.HEAD,
            number = number,
            width = width,
            height = height,
            x = x,
            y = y,
            velocityX = velocityX,
            velocityY = velocityY
        )

    /** The skull's beats wait for a head that lands late: seconds of the wait for a landing at [landingTime]. */
    fun skullDelay(landingTime: Float) = (landingTime - WilyMechBreakupPart.HEAD.splitTime).coerceAtLeast(0f)

    /** The skull's clock at [time]: every beat of the skull runs [skullDelay] seconds late. */
    fun skullTime(time: Float, skullDelay: Float) = time - skullDelay

    /** When rupture [index] starts. */
    fun ruptureTime(index: Int, skullDelay: Float) =
        if (index < MECH_RUPTURE_COUNT) RUPTURES[index * 3]
        else SKULL_RUPTURES[(index - MECH_RUPTURE_COUNT) * 3] + skullDelay

    /** Puts the center of rupture [index] in [out], for a skull with its center at ([skullX], [skullY]). */
    fun rupturePlace(index: Int, skullX: Float, skullY: Float, out: Vector2): Vector2 {
        if (index < MECH_RUPTURE_COUNT) return out.set(RUPTURES[index * 3 + 1], RUPTURES[index * 3 + 2])
        val first = (index - MECH_RUPTURE_COUNT) * 3
        return out.set(skullX + SKULL_RUPTURES[first + 1], skullY + SKULL_RUPTURES[first + 2])
    }

    /** The frame of the rupture strip [age] seconds after its start, or -1 before it and after it. */
    fun ruptureFrame(age: Float) = frameAt(
        age = age,
        frameDur = RUPTURE_FRAME_DUR,
        frames = RUPTURE_FRAMES
    )

    /** The frame of the nova strip [age] seconds after its start, or -1 before it and after it. */
    fun novaFrame(age: Float) = frameAt(
        age = age,
        frameDur = NOVA_FRAME_DUR,
        frames = NOVA_FRAMES
    )

    private fun frameAt(age: Float, frameDur: Float, frames: Int): Int {
        if (age < 0f) return -1
        val frame = (age / frameDur).toInt()
        return if (frame < frames) frame else -1
    }

    /** True while [piece] shows [age] seconds after its release: it blinks at the end of its life. */
    fun pieceShown(piece: WilyMechBreakupPiece, age: Float): Boolean {
        val isPilotWindow = piece.part == WilyMechBreakupPart.HEAD && piece.number == PILOT_WINDOW_NUMBER
        if (age < 0f || age >= if (isPilotWindow) PILOT_WINDOW_LIFE else PIECE_LIFE) return false
        return age < PIECE_BLINK_START || ((age - PIECE_BLINK_START) / PIECE_BLINK_INTERVAL).toInt() % 2 == 1
    }

    /** Puts in [out] how far [piece] is from its start [age] seconds after its release; [isGrounded]: off the floor. */
    fun pieceOffset(piece: WilyMechBreakupPiece, age: Float, isGrounded: Boolean, out: Vector2): Vector2 {
        val lift = if (isGrounded && piece.part == WilyMechBreakupPart.HEAD) GROUNDED_LIFT else 0f
        return out.set(piece.velocityX * age, (piece.velocityY + lift) * age + 0.5f * GRAVITY * age * age)
    }

    /** The age of a piece at which it leaves its ember number [puff]. */
    fun puffAge(puff: Int) = TRAIL_START + puff * TRAIL_INTERVAL

    /** The frame of an ember that is [age] seconds old, or -1 before it and after it. */
    fun puffFrame(age: Float) = frameAt(
        age = age,
        frameDur = EMBER_TRAIL_FRAME_DUR,
        frames = EMBER_TRAIL_FRAMES
    )

    /** How far an ember that is [age] seconds old has risen. */
    fun puffRise(age: Float) = TRAIL_RISE * age
}
