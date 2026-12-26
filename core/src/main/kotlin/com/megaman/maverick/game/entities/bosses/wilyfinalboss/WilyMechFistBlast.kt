package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.entities.decorations.FallingPieceDef
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * A junk piece of a destroyed fist, cut from the fist's own art: the strip `phase_3/mech/fist_junk/<key>` has 3 looks
 * (as on the left fist, as on the right fist, as on a down fist), and the piece keeps the look of its fist
 * ([FallingPieceDef.WILY_FIST_JUNK], [WilyMechFistBlast.lookAngle]). ([sideX], [sideY]) and ([downX], [downY]) are
 * where the piece sits on a left side fist and on a down fist, in art px from the fist's center, y down: it starts
 * there and flies away from the center. [speedScale] makes a heavy piece slower.
 */
enum class WilyMechFistJunkPiece(
    val key: String,
    val sideX: Float,
    val sideY: Float,
    val downX: Float,
    val downY: Float,
    val speedScale: Float
) {
    FINGER_A("finger_a", 19f, -17f, -16.5f, 19f, 0.9f),
    FINGER_B("finger_b", 19f, -8f, -7.5f, 19f, 0.9f),
    FINGER_C("finger_c", 19f, 1.5f, 2f, 19f, 0.9f),
    FINGER_D("finger_d", 19f, 12f, 12f, 19f, 0.9f),
    SKULL("skull", 2.5f, -10.5f, -3f, 2f, 0.8f),
    VENT("vent", 2.5f, 6.5f, -15.5f, 2.5f, 0.8f),
    CUFF("cuff", -18f, -2.5f, -2.5f, -18f, 0.8f),
    ARMOR_WHITE("armor_white", -10f, -13f, -2.5f, -10f, 0.9f),
    ARMOR_ORANGE("armor_orange", -10f, 6f, -15.5f, -10f, 0.9f),
    NOZZLE("nozzle", -25f, -2.5f, -2.5f, -25f, 1f),
    BOLT_A("bolt", 16f, -16.5f, -16.5f, 16f, 1f),
    BOLT_B("bolt", 16f, 2.5f, 2.5f, 16f, 1f),
    BOLT_C("bolt", 16f, 12f, 12f, 16f, 1f);

    val region = WilyMechFistBlast.JUNK_REGION_PREFIX + key
}

/**
 * The explosion of a destroyed fist of the phase 3 mech, which `WilyMechFistExplosion` draws: the fist flashes white
 * and cracks on its seams ([crackFrame]), a white star blasts over it and opens into rings of orbs that fly apart
 * ([blastFrame]), embers fly out of it ([emberFrame]), and the junk pieces fly out and fall off the screen
 * ([pieceVelocity]). Times are seconds from the fist's end; places are art px from the fist's center. All of it is only
 * for show.
 */
object WilyMechFistBlast {

    const val SIDE_CRACK_REGION = "phase_3/mech/fist/crack"
    const val DOWN_CRACK_REGION = "phase_3/mech/fist_down/crack"
    const val BLAST_REGION = "phase_3/mech/fx/fist_blast"
    const val EMBER_REGION = WilyMechBreakup.EMBER_TRAIL_REGION
    const val JUNK_REGION_PREFIX = "phase_3/mech/fist_junk/"

    /** The crack: the white shape of the fist, then its 4 parts 2 art px apart, each for 2 frames of the game. */
    const val CRACK_FRAMES = 2
    private const val CRACK_FRAME_DUR = 2f / 60f

    /**
     * The blast starts over the parted fist: a white star, the largest star, a ring that opens, then rings of ringed
     * orbs that fly apart and blink out.
     */
    const val BLAST_FRAMES = 8
    const val BLAST_CELL = 96
    const val BLAST_START = CRACK_FRAME_DUR
    private const val BLAST_FRAME_DUR = 0.05f

    /** The junk shows when the crack ends: it is then clear of the fist's shape. */
    const val JUNK_SHOW_DELAY = CRACK_FRAMES * CRACK_FRAME_DUR

    /** The embers: balls of fire that leave the blast, rise, shrink and go out. */
    const val EMBERS = 6
    const val EMBER_FRAMES = 5
    const val EMBER_CELL = 16
    private const val EMBER_FRAME_DUR = 0.07f
    private const val EMBER_RISE = 14f
    private val EMBER_STARTS = floatArrayOf(0.13f, 0.17f, 0.21f, 0.25f, 0.29f, 0.33f)

    /** Where each ember starts, and its speed in art px per second, y up. */
    private val EMBER_PLACES = floatArrayOf(-22f, 10f, 26f, 16f, -8f, -18f, 30f, -8f, -30f, -6f, 6f, 26f)
    private val EMBER_SPEEDS = floatArrayOf(-50f, 30f, 60f, 40f, -20f, -30f, 70f, -10f, -70f, 0f, 10f, 60f)

    /** When the last frame of the explosion has ended. */
    const val DURATION = 0.33f + EMBER_FRAMES * EMBER_FRAME_DUR

    /** The sine and the cosine of the 45 degrees between a dive fist and a side fist. */
    private const val DIVE_TURN = 0.70710677f

    /** The speeds of the junk in tiles per second: out from the center, plus [JUNK_LIFT] upward. */
    private const val JUNK_MIN_SPEED = 5f
    private const val JUNK_MAX_SPEED = 12f
    private const val JUNK_LIFT = 5f
    private const val JUNK_SPEED_STEPS = 5

    /** The frame of the crack strip at [age], or -1 when the crack is over. */
    fun crackFrame(age: Float) = if (age < JUNK_SHOW_DELAY) (age / CRACK_FRAME_DUR).toInt() else -1

    /** The frame of the blast strip at [age], or -1 before the blast and after it. */
    fun blastFrame(age: Float): Int {
        if (age < BLAST_START) return -1
        val frame = ((age - BLAST_START) / BLAST_FRAME_DUR).toInt()
        return if (frame < BLAST_FRAMES) frame else -1
    }

    /** The frame of ember [index] at [age], or -1 before it starts and after it ends. */
    fun emberFrame(index: Int, age: Float): Int {
        val time = age - EMBER_STARTS[index]
        if (time < 0f) return -1
        val frame = (time / EMBER_FRAME_DUR).toInt()
        return if (frame < EMBER_FRAMES) frame else -1
    }

    /** The place of ember [index] at [age], in art px from the fist's center, y up; [isMirrored] for a right fist. */
    fun emberPlace(index: Int, age: Float, isMirrored: Boolean, out: Vector2): Vector2 {
        val time = age - EMBER_STARTS[index]
        val x = EMBER_PLACES[index * 2] + EMBER_SPEEDS[index * 2] * time
        val y = EMBER_PLACES[index * 2 + 1] + (EMBER_SPEEDS[index * 2 + 1] + EMBER_RISE) * time
        return out.set(if (isMirrored) -x else x, y)
    }

    /**
     * The spawn angle that gives a `FallingPiece` of [FallingPieceDef.WILY_FIST_JUNK] the look of its fist: the middle
     * of the third of the turn that belongs to the look. An upright hand has the look of a down fist, a dive fist
     * that of its side.
     */
    fun lookAngle(pose: WilyMechFistPose, side: WilyMechSide) = when {
        pose == WilyMechFistPose.DOWN || pose == WilyMechFistPose.UPRIGHT -> 300f
        side == WilyMechSide.RIGHT -> 180f
        else -> 60f
    }

    /**
     * Where [piece] starts, in art px from the fist's center, y up. An upright hand is a down fist turned over, and the
     * places of a dive fist are those of a side fist turned 45 degrees down.
     */
    fun piecePlace(piece: WilyMechFistJunkPiece, pose: WilyMechFistPose, side: WilyMechSide, out: Vector2): Vector2 =
        when {
            pose == WilyMechFistPose.DOWN -> out.set(piece.downX, -piece.downY)
            pose == WilyMechFistPose.UPRIGHT ->
                out.set(if (side == WilyMechSide.RIGHT) -piece.downX else piece.downX, piece.downY)

            pose == WilyMechFistPose.DIVE -> {
                val ahead = (piece.sideX - piece.sideY) * DIVE_TURN
                out.set(
                    if (side == WilyMechSide.RIGHT) -ahead else ahead,
                    -(piece.sideX + piece.sideY) * DIVE_TURN
                )
            }

            side == WilyMechSide.RIGHT -> out.set(-piece.sideX, -piece.sideY)
            else -> out.set(piece.sideX, -piece.sideY)
        }

    /**
     * The start velocity of [piece] in tiles per second, y up: away from the fist's center, plus the lift. A fist that
     * [wasStuck] throws no piece into the surface that held it: the floor under a down fist, the wall ahead of a side
     * fist.
     */
    fun pieceVelocity(
        piece: WilyMechFistJunkPiece,
        pose: WilyMechFistPose,
        side: WilyMechSide,
        wasStuck: Boolean,
        out: Vector2
    ): Vector2 {
        piecePlace(
            piece = piece,
            pose = pose,
            side = side,
            out = out
        )
        val length = sqrt(out.x * out.x + out.y * out.y)
        if (length == 0f) out.set(0f, 1f) else out.scl(1f / length)
        val ratio = (piece.ordinal * 3 % JUNK_SPEED_STEPS) / (JUNK_SPEED_STEPS - 1f)
        out.scl((JUNK_MIN_SPEED + (JUNK_MAX_SPEED - JUNK_MIN_SPEED) * ratio) * piece.speedScale)
        if (wasStuck) when {
            pose == WilyMechFistPose.DOWN -> out.y = abs(out.y)
            side == WilyMechSide.RIGHT -> out.x = abs(out.x)
            else -> out.x = -abs(out.x)
        }
        out.y += JUNK_LIFT
        return out
    }
}
