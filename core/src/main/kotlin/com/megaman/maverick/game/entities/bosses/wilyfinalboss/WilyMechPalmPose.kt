package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf

/**
 * The 5 looks of the eye in the palm, in the order of the frames of `eye/look` and `eye/shoot`: lines of sight at
 * [degrees] over level, toward the side that the palm faces. [chargeRegion] is the look's charge strip.
 */
enum class WilyMechPalmLook(val degrees: Float, chargeName: String) {
    LEVEL(0f, "level"),
    UP(28f, "up"),
    UP_STEEP(56f, "up_steep"),
    DOWN(-28f, "down"),
    DOWN_STEEP(-56f, "down_steep");

    val chargeRegion = "${WilyMechPalmPose.EYE_PREFIX}charge_$chargeName"

    companion object {
        private const val LEVEL_LIMIT = 14f
        private const val STEEP_LIMIT = 42f

        /** The look nearest to the line of sight [degrees] over level. */
        fun nearest(degrees: Float) = when {
            degrees > STEEP_LIMIT -> UP_STEEP
            degrees > LEVEL_LIMIT -> UP
            degrees < -STEEP_LIMIT -> DOWN_STEEP
            degrees < -LEVEL_LIMIT -> DOWN
            else -> LEVEL
        }
    }
}

/**
 * The art of a phase 3 fist's open palm (`phase_3/mech/fist_palm/`): its strips, cells, anchors, frame times and boxes,
 * and nothing else, so that a redrawn strip changes only this file. All places are art px from the top left of the
 * hand's cell, y down, for the left fist, whose palm faces right; the right fist flips each cell ([mirrored]).
 */
object WilyMechPalmPose {

    private const val PREFIX = "phase_3/mech/fist_palm/"
    const val EYE_PREFIX = "${PREFIX}eye/"

    /** The hand's cell, one for all of its strips. */
    const val CELL_WIDTH = 64
    const val CELL_HEIGHT = 80

    /** The point of the hand's cell that lies on the fist's center: the side fist turns upright about it. */
    const val CENTER_IN_CELL_X = 32f
    const val CENTER_IN_CELL_Y = 47.5f

    /** The side fist at 45 degrees, then the closed upright fist, both white. */
    const val TURN_REGION = "${PREFIX}turn"
    const val TURN_FRAMES = 2
    const val TURN_FRAME_DUR = 0.1f

    /** From the closed fist to the open palm, whose eye is flush behind its shut shutter. */
    const val OPEN_REGION = "${PREFIX}open"
    const val OPEN_FRAMES = 4
    const val OPEN_FRAME_DUR = 0.07f

    /**
     * The way out of the eye, over the palm: flush, pressed in, half out, too far, back, settled. The shutter is shut
     * in all of them.
     */
    const val POP_REGION = "${EYE_PREFIX}pop"
    val POP_FRAME_DURS = floatArrayOf(0.12f, 0.07f, 0.03f, 0.05f, 0.04f, 0.06f)

    /** The way in, in frames of the pop: settled, half out, pressed in, flush. */
    val RETRACT_FRAMES = intArrayOf(5, 2, 1, 0)
    val RETRACT_FRAME_DURS = floatArrayOf(0.06f, 0.04f, 0.05f, 0.08f)

    /** The open hand under the layers of the eye. */
    const val PALM_REGION = "${PREFIX}palm"

    /** The layers of the eye, in a cell of their own on the hand's cell. */
    const val EYE_CELL_SIZE = 32
    const val EYE_CELL_X = 30f
    const val EYE_CELL_Y = 28f
    const val LOOK_REGION = "${EYE_PREFIX}look"
    const val SHOOT_REGION = "${EYE_PREFIX}shoot"
    const val SHOOT_FRAME_DUR = 0.08f

    /** The charge: its first frames once, then the last two in turn, as the sign of the shot. */
    const val CHARGE_FRAMES = 4
    const val CHARGE_HELD_FRAME = CHARGE_FRAMES - 2
    const val CHARGE_FRAME_DUR = 0.12f
    const val CHARGE_FLICKER_DUR = 0.08f

    /** In place of the ball at a hit: the white flash, then the dark housing with a flickering sensor line in turn. */
    const val HURT_REGION = "${EYE_PREFIX}hurt"
    const val HURT_FRAMES = 3
    const val HURT_FLASH_DUR = 0.05f
    const val HURT_FRAME_DUR = 0.06f

    /** Over the ball at low health, one frame per look: a crack over the housing, where a spark flickers now and then. */
    const val CRACKED_REGION = "${EYE_PREFIX}cracked"
    const val SPARK_REGION = "${EYE_PREFIX}spark"
    const val SPARK_FRAMES = 2
    const val SPARK_FRAME_DUR = 0.05f
    const val SPARK_DUR = 0.2f
    const val SPARK_PERIOD = 0.9f

    /** Over the ball: the shutter half open, as it opens and closes. Its shut frame equals the last one of the pop. */
    const val SHUTTER_REGION = "${EYE_PREFIX}shutter"
    const val SHUTTER_FRAMES = 2
    const val SHUTTER_HALF_FRAME = 1
    const val SHUTTER_MOVE_DUR = 0.04f

    /** The settled eye. */
    const val EYE_X = 46.5f
    const val EYE_Y = 44.5f
    const val EYE_RADIUS = 9.5f

    /** The orb leaves the eye this far from its center, along its look, under a flash. */
    const val MUZZLE_DISTANCE = 10f
    const val MUZZLE_REGION = "phase_3/palm_orb/muzzle"
    const val MUZZLE_CELL_SIZE = 24
    const val MUZZLE_FRAMES = 3
    const val MUZZLE_FRAME_DUR = 0.05f

    /** The mouth of the nozzle: the flame leaves it straight down. */
    const val NOZZLE_X = 32f
    const val NOZZLE_Y = 78f

    /** The top left of the dive fist's glow cell, upside down, on the nozzle of the hand halfway through its turn. */
    const val HALF_TURNED_GLOW_X = -30f
    const val HALF_TURNED_GLOW_Y = -13f

    private val WRIST = WilyMechFistBox(13f, 56f, 51f, 64f)
    private val CUFF = WilyMechFistBox(16f, 64f, 48f, 73f)
    private val NOZZLE = WilyMechFistBox(21f, 72f, 43f, 78f)
    private val STANDING_FINGERS = WilyMechFistBox(13f, 16f, 51f, 35f)
    private val OUTER_FINGERS = WilyMechFistBox(10f, 2f, 54f, 17f)

    /** The thumb in each of the [OPEN_FRAMES]; the open one has an outer part, an inner part and a joint. */
    private val THUMB = arrayOf(
        arrayOf(WilyMechFistBox(9f, 19f, 14f, 48f)),
        arrayOf(WilyMechFistBox(7f, 21f, 19f, 57f)),
        arrayOf(WilyMechFistBox(4f, 23f, 21f, 57f)),
        arrayOf(
            WilyMechFistBox(2f, 24f, 16f, 38f),
            WilyMechFistBox(6f, 37f, 22f, 51f),
            WilyMechFistBox(11f, 46f, 22f, 57f)
        )
    )
    private val OPEN_THUMB = THUMB[OPEN_FRAMES - 1]

    /** The palm while the eye is flush; else its side away from the eye, and its strip under the eye. */
    private val FLUSH_PALM = WilyMechFistBox(13f, 33f, 51f, 56f)
    private val PALM = WilyMechFistBox(13f, 35f, 37f, 56f)
    private val PALM_UNDER_EYE = WilyMechFistBox(37f, 54f, 51f, 56f)

    /** The metal in each of the [OPEN_FRAMES] from the closed fist on. */
    private val OPENING_SHIELDS = gdxArrayOf(
        bothSides(STANDING_FINGERS, *THUMB[0], FLUSH_PALM, WRIST, CUFF, NOZZLE),
        bothSides(WilyMechFistBox(13f, 11f, 51f, 35f), *THUMB[1], FLUSH_PALM, WRIST, CUFF, NOZZLE),
        bothSides(WilyMechFistBox(13f, 2f, 51f, 35f), *THUMB[2], FLUSH_PALM, WRIST, CUFF, NOZZLE),
        bothSides(STANDING_FINGERS, OUTER_FINGERS, *OPEN_THUMB, FLUSH_PALM, WRIST, CUFF, NOZZLE)
    )

    /** The metal of the open hand in each frame of the pop, with the ball behind its shut shutter. */
    private val POP_SHIELDS = gdxArrayOf(
        OPENING_SHIELDS[OPEN_FRAMES - 1],
        OPENING_SHIELDS[OPEN_FRAMES - 1],
        shieldsWithBall(42.5f),
        shieldsWithBall(48.5f),
        shieldsWithBall(45.5f),
        shieldsWithBall(EYE_X)
    )

    /** The metal of the open hand around an eye that takes hits. */
    private val SHIELDS_AROUND_EYE = bothSides(
        STANDING_FINGERS, OUTER_FINGERS, *OPEN_THUMB, PALM, PALM_UNDER_EYE, WRIST, CUFF, NOZZLE
    )

    /**
     * The block of the hand in each of the [OPEN_FRAMES]: the fingers, the palm, the wrist and the cuff. The thumb is
     * no part of it: with it nobody would fit between the hand and its wall at the hover place. As it is, 18 art px
     * are free there, 16.5 at the end of the drift, so Mega Man (16) climbs out between the two. The eye sticks out of
     * the front by 5.
     */
    private val BLOCKS = gdxArrayOf(
        bothSides(WilyMechFistBox(14f, 16f, 51f, 73f)),
        bothSides(WilyMechFistBox(14f, 11f, 51f, 73f)),
        bothSides(WilyMechFistBox(14f, 2f, 51f, 73f)),
        bothSides(WilyMechFistBox(14f, 2f, 51f, 73f))
    )

    /** The most shields of one frame. */
    const val MAX_SHIELDS = 11

    private val EYE_BOX = bothSides(
        WilyMechFistBox(
            left = EYE_X - EYE_RADIUS,
            top = EYE_Y - EYE_RADIUS,
            right = EYE_X + EYE_RADIUS,
            bottom = EYE_Y + EYE_RADIUS
        )
    )

    /** The x of the flipped cell of the right fist. */
    fun mirrored(x: Float, side: WilyMechSide) = if (side == WilyMechSide.LEFT) x else CELL_WIDTH - x

    /** The block of the hand in frame [openFrame] of its opening (0: the closed fist). */
    fun block(openFrame: Int, side: WilyMechSide): WilyMechFistBox = BLOCKS[openFrame].of(side)[0]

    /** The shields of the hand in frame [openFrame] of its opening (0: the closed fist). */
    fun openingShields(openFrame: Int, side: WilyMechSide): Array<WilyMechFistBox> =
        OPENING_SHIELDS[openFrame].of(side)

    /** The shields of the open hand in frame [popFrame] of the pop; the last one: settled, with a shut shutter. */
    fun popShields(popFrame: Int, side: WilyMechSide): Array<WilyMechFistBox> = POP_SHIELDS[popFrame].of(side)

    fun shieldsAroundEye(side: WilyMechSide) = SHIELDS_AROUND_EYE.of(side)

    /** The box around the settled eye. */
    fun eyeBox(side: WilyMechSide): WilyMechFistBox = EYE_BOX.of(side)[0]

    /** The place of the muzzle for [look], from the cell's left edge and top. */
    fun muzzleX(look: WilyMechPalmLook, side: WilyMechSide) = mirrored(
        x = EYE_X + MUZZLE_DISTANCE * MathUtils.cosDeg(look.degrees),
        side = side
    )

    fun muzzleY(look: WilyMechPalmLook) = EYE_Y - MUZZLE_DISTANCE * MathUtils.sinDeg(look.degrees)

    private fun shieldsWithBall(ballX: Float) = bothSides(
        STANDING_FINGERS, OUTER_FINGERS, *OPEN_THUMB, PALM, PALM_UNDER_EYE, WRIST, CUFF, NOZZLE,
        WilyMechFistBox(
            left = ballX - EYE_RADIUS,
            top = EYE_Y - EYE_RADIUS,
            right = ballX + EYE_RADIUS,
            bottom = EYE_Y + EYE_RADIUS
        )
    )

    private fun bothSides(vararg boxes: WilyMechFistBox) = HandBoxes(gdxArrayOf(*boxes))

    /** The boxes of the left hand, and the same ones in the flipped cell of the right hand. */
    private class HandBoxes(private val left: Array<WilyMechFistBox>) {

        private val right = left.mapBoxes { it.mirrored(CELL_WIDTH) }

        fun of(side: WilyMechSide) = if (side == WilyMechSide.LEFT) left else right
    }
}
