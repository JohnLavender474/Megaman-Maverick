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
    const val TURN_FRAME_DUR = 0.06f

    /** From the closed fist to the open palm with its shutter closed. */
    const val OPEN_REGION = "${PREFIX}open"
    const val OPEN_STRIP_FRAMES = 6
    const val OPEN_FIRST_FRAME = 0
    const val OPEN_FRAMES = 4
    const val OPEN_FRAME_DUR = 0.08f

    // TODO: take the frames of the new `pop` strip when the redrawn hand is merged (077j, request 5)
    /** The shutter opens and the eye comes out to its settled place; backward it goes in again. */
    const val POP_REGION = OPEN_REGION
    const val POP_STRIP_FRAMES = OPEN_STRIP_FRAMES
    const val POP_FIRST_FRAME = OPEN_FIRST_FRAME + OPEN_FRAMES
    const val POP_FRAMES = 2
    const val POP_FRAME_DUR = 0.125f

    /** The open hand under the layers of the eye. */
    const val PALM_REGION = "${PREFIX}palm"

    /** The layers of the eye, in a cell of their own on the hand's cell. */
    const val EYE_CELL_SIZE = 32
    const val EYE_CELL_X = 30f
    const val EYE_CELL_Y = 28f
    const val LOOK_REGION = "${EYE_PREFIX}look"
    const val SHOOT_REGION = "${EYE_PREFIX}shoot"
    const val CHARGE_FRAMES = 4

    /** In place of the ball at a hit: the white star, then the squint. */
    const val HURT_REGION = "${EYE_PREFIX}hurt"
    const val HURT_FRAMES = 2
    const val HURT_FLASH_DUR = 0.05f

    /** Over the ball at low health. */
    const val DAMAGE_REGION = "${EYE_PREFIX}bloodshot"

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

    private val WRIST = WilyMechFistBox(13f, 56f, 51f, 64f)
    private val CUFF = WilyMechFistBox(16f, 64f, 48f, 73f)
    private val NOZZLE = WilyMechFistBox(21f, 72f, 43f, 78f)
    private val THUMB = WilyMechFistBox(4f, 37f, 13f, 61f)

    /** The palm on the side away from the eye, and its strip under the eye. */
    private val PALM = WilyMechFistBox(13f, 35f, 37f, 56f)
    private val PALM_UNDER_EYE = WilyMechFistBox(37f, 54f, 51f, 56f)

    /** The shutter in the socket, and the lids of an eye that a hit has closed: where the eye takes no hit. */
    private val SHUTTER = WilyMechFistBox(37f, 35f, 56f, 54f)
    private val OPEN_FINGERS = WilyMechFistBox(11f, 6f, 53f, 35f)

    /** The metal in each of the [OPEN_FRAMES] from the closed fist on. */
    private val OPENING_SHIELDS = gdxArrayOf(
        bothSides(WilyMechFistBox(13f, 27f, 51f, 64f), CUFF, NOZZLE),
        bothSides(
            WilyMechFistBox(13f, 27f, 51f, 40f),
            WilyMechFistBox(7f, 46f, 14f, 60f),
            PALM, SHUTTER, PALM_UNDER_EYE, WRIST, CUFF, NOZZLE
        ),
        bothSides(
            WilyMechFistBox(13f, 17f, 51f, 34f), THUMB, PALM, SHUTTER, PALM_UNDER_EYE, WRIST, CUFF, NOZZLE
        ),
        bothSides(OPEN_FINGERS, THUMB, PALM, SHUTTER, PALM_UNDER_EYE, WRIST, CUFF, NOZZLE)
    )

    /** The metal of the open hand around an eye that takes hits. */
    private val SHIELDS_AROUND_EYE = bothSides(OPEN_FINGERS, THUMB, PALM, PALM_UNDER_EYE, WRIST, CUFF, NOZZLE)

    /** The most shields of one frame. */
    const val MAX_SHIELDS = 8

    private val EYE_BOX = bothSides(
        WilyMechFistBox(EYE_X - EYE_RADIUS, EYE_Y - EYE_RADIUS, EYE_X + EYE_RADIUS, EYE_Y + EYE_RADIUS)
    )

    /** The x of the flipped cell of the right fist. */
    fun mirrored(x: Float, side: WilyMechSide) = if (side == WilyMechSide.LEFT) x else CELL_WIDTH - x

    /** The shields of the hand in frame [openFrame] of its opening (0: the closed fist), with its shutter closed. */
    fun openingShields(openFrame: Int, side: WilyMechSide): Array<WilyMechFistBox> =
        OPENING_SHIELDS[openFrame].of(side)

    fun shieldsAroundEye(side: WilyMechSide) = SHIELDS_AROUND_EYE.of(side)

    /** The box around the settled eye. */
    fun eyeBox(side: WilyMechSide): WilyMechFistBox = EYE_BOX.of(side)[0]

    /** The place of the muzzle for [look], from the cell's left edge and top. */
    fun muzzleX(look: WilyMechPalmLook, side: WilyMechSide) = mirrored(
        x = EYE_X + MUZZLE_DISTANCE * MathUtils.cosDeg(look.degrees),
        side = side
    )

    fun muzzleY(look: WilyMechPalmLook) = EYE_Y - MUZZLE_DISTANCE * MathUtils.sinDeg(look.degrees)

    private fun bothSides(vararg boxes: WilyMechFistBox) = HandBoxes(gdxArrayOf(*boxes))

    /** The boxes of the left hand, and the same ones in the flipped cell of the right hand. */
    private class HandBoxes(private val left: Array<WilyMechFistBox>) {

        private val right = left.mapBoxes { it.mirrored(CELL_WIDTH) }

        fun of(side: WilyMechSide) = if (side == WilyMechSide.LEFT) left else right
    }
}
