package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf

/**
 * The damager of a phase 3 fist's rocket flame (owner, 2026-12-23: as the flame of `RocketPlatform`, it always hurts).
 * While the fist shows its steady blue glow or its red jet, boxes that cover the drawn flame hurt on touch, whatever the
 * body does; the one exception is the turn of a fist that comes out of the floor (`WilyMechFist.comesOutOfFloor`). A
 * rocket that coughs or sputters ([WilyMechFistPowerOn]) hurts nobody. The flame is no block, no push and no target.
 *
 * The boxes are in art px from the top left of the left fist's cell; the right fist's cell is flipped, and the flame of
 * a down fist is the same strip a quarter turn clockwise. Each is traced from the frames: the white and the light blue
 * of the glow (`fist/glow`, its calm and its flaring frames), and the white, the yellow and the red of the jet
 * (`fist/jet`, its steady frames). Left out are the loose sparks, the single pixels of the tips, the flicker of the
 * glow and the 2 burst frames of the jet's ignition (0.06 s). A dive fist has its own strips and boxes, which go down
 * the slant of its flame in steps (`fist_dive/glow`, its flaring frames, and `fist_dive/jet`).
 *
 * The flame leaves the nozzle straight backward, under the line of the fist's top. The fist's block ends at the wide
 * body ([WilyMechFistHull]), so nothing holds a player up over the flame: he meets it as he falls past the cuff. The
 * blue boxes start 2 art px inside the nozzle, so that they also catch one who falls along the edge of the block.
 */
object WilyMechFistFlame {

    /** The most boxes of one flame. */
    const val MAX_BOXES = 6

    /**
     * The calm blue glow. It ends 2 art px before the longest tongue, so that it leaves the wall beside a moved-away
     * fist ([WilyMechFistMotion.MOVE_AWAY_X]) free for a climber.
     */
    private val SIDE_CALM = gdxArrayOf(
        WilyMechFistBox(-2f, 14f, 6f, 28f),
        WilyMechFistBox(-5f, 16f, -2f, 26f)
    )

    /** The blue glow as it flares in a hold: the thick root and the tongues. */
    private val SIDE_FLARE = gdxArrayOf(
        WilyMechFistBox(-6f, 13f, 6f, 29f),
        WilyMechFistBox(-14f, 16f, -6f, 25f)
    )

    /** The red jet, from the nozzle to the tip 42 art px behind it: the nozzle's flame, the body and the tongue. */
    private val SIDE_RED = gdxArrayOf(
        WilyMechFistBox(-14f, 9f, 4f, 40f),
        WilyMechFistBox(-26f, 16f, -14f, 32f),
        WilyMechFistBox(-38f, 22f, -26f, 26f)
    )

    /** The flare of the left dive fist: the root, the tongues and the low corner of the nozzle. */
    private val DIVE_FLARE = gdxArrayOf(
        WilyMechFistBox(30f, 26f, 44f, 38f),
        WilyMechFistBox(27f, 22f, 36f, 30f),
        WilyMechFistBox(34f, 38f, 40f, 41f)
    )

    /** The jet of the left dive fist: the body, the low corner of the nozzle, the two edges, the tongue in 2 steps. */
    private val DIVE_RED = gdxArrayOf(
        WilyMechFistBox(22f, 18f, 46f, 40f),
        WilyMechFistBox(31f, 32f, 42f, 42f),
        WilyMechFistBox(46f, 22f, 49f, 28f),
        WilyMechFistBox(26f, 34f, 32f, 45f),
        WilyMechFistBox(18f, 14f, 32f, 19f),
        WilyMechFistBox(13f, 9f, 19f, 14f)
    )

    /** The y of a side fist's cell that is x 0 of the down fist's, per strip: they turn about different points. */
    private const val BLUE_TURN = 42f
    private const val RED_TURN = 48f

    private val CALM = boxes(
        side = SIDE_CALM,
        dive = null,
        turn = BLUE_TURN
    )
    private val FLARE = boxes(
        side = SIDE_FLARE,
        dive = DIVE_FLARE,
        turn = BLUE_TURN
    )
    private val RED = boxes(
        side = SIDE_RED,
        dive = DIVE_RED,
        turn = RED_TURN
    )

    /** The mouth of a side fist's nozzle: its edge and its middle, which are x and y of the cell. */
    private const val SIDE_MOUTH_X = 4f
    private const val SIDE_MOUTH_Y = 21f

    /** The calm glow of an upright hand, straight down from its nozzle; both hands have it at the cell's middle. */
    val UPRIGHT_CALM = SIDE_CALM.mapBoxes { box ->
        WilyMechFistBox(
            left = WilyMechPalmPose.NOZZLE_X + box.top - SIDE_MOUTH_Y,
            top = WilyMechPalmPose.NOZZLE_Y + SIDE_MOUTH_X - box.right,
            right = WilyMechPalmPose.NOZZLE_X + box.bottom - SIDE_MOUTH_Y,
            bottom = WilyMechPalmPose.NOZZLE_Y + SIDE_MOUTH_X - box.left
        )
    }

    /** The calm glow of the left dive fist (`fist_dive/glow`), upside down on the nozzle of a half-turned hand. */
    private val HALF_TURNED_CALM = gdxArrayOf(
        WilyMechFistBox(0f, 65f, 13f, 71f),
        WilyMechFistBox(2f, 61f, 9f, 65f),
        WilyMechFistBox(1f, 71f, 7f, 73f)
    )
    private val HALF_TURNED_CALM_RIGHT = HALF_TURNED_CALM.mapBoxes { it.mirrored(WilyMechPalmPose.CELL_WIDTH) }

    /** The boxes of the hand of [side] halfway through its turn upright or back. */
    fun halfTurnedCalm(side: WilyMechSide) =
        if (side == WilyMechSide.LEFT) HALF_TURNED_CALM else HALF_TURNED_CALM_RIGHT

    private fun boxes(
        side: Array<WilyMechFistBox>,
        dive: Array<WilyMechFistBox>?,
        turn: Float
    ) = WilyMechFistBoxes(
        left = side,
        right = side.mapBoxes { it.mirrored() },
        down = side.mapBoxes { box ->
            WilyMechFistBox(
                left = turn - box.bottom,
                top = box.left,
                right = turn - box.top,
                bottom = box.right
            )
        },
        dive = dive
    )

    /**
     * The boxes of a side, down or dive fist in [pose] for the fist of [side]: the red jet ([isRed]), or the blue glow,
     * long while it [isFlaring]. A dive fist shows its glow only in a hold, so it has no calm one.
     */
    fun boxes(pose: WilyMechFistPose, isRed: Boolean, isFlaring: Boolean, side: WilyMechSide): Array<WilyMechFistBox> {
        val boxes = when {
            isRed -> RED
            isFlaring -> FLARE
            else -> CALM
        }
        return boxes.of(
            pose = pose,
            side = side
        )
    }
}
