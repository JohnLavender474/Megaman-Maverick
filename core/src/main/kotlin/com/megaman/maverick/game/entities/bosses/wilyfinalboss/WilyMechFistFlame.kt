package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf

/**
 * The damager of a phase 3 fist's rocket flame (owner, 2026-12-23: as the flame of `RocketPlatform`, it always hurts).
 * While the fist shows its blue glow or its red jet, boxes that cover the drawn flame hurt on touch, whatever the body
 * does. It is no block, no push and no target.
 *
 * The boxes are in art px from the top left of the left fist's cell; the right fist's cell is flipped, and the flame of
 * a down fist is the same strip a quarter turn clockwise. Each is traced from the frames: the white and the light blue
 * that the calm frames of the glow share (`fist/glow`), and the white, the yellow and the red of the jet (`fist/jet`,
 * its steady frames). Left out are the loose sparks, the single pixels of the tip beyond the tongue, the flicker of the
 * glow and the 2 burst frames of the jet's ignition (0.06 s).
 *
 * The fist's block ends at the wide body ([WilyMechFistHull]), so nothing holds a player up in a flame. The glow curls
 * round the rocket end to the top of the fist: one who walks there meets [SIDE_BLUE]'s first box while his feet are
 * still on the metal. A flame that only leaves straight backward needs the spine box alone: he then meets it as he
 * steps off the block.
 */
object WilyMechFistFlame {

    /** The most boxes of one flame. */
    const val MAX_BOXES = 3

    /**
     * The blue glow: the curl over the top, the spine behind the nozzle, and the curl under the fist. The lower curl
     * ends at the block's bottom, so the clearance under each lane holds.
     */
    private val SIDE_BLUE = gdxArrayOf(
        WilyMechFistBox(1f, -3f, 16f, 8f),
        WilyMechFistBox(-1f, 8f, 6f, 34f),
        WilyMechFistBox(1f, 34f, 16f, 45f)
    )

    /** The red jet, from the nozzle to the tip 42 art px behind it: the nozzle's flame, the body and the tongue. */
    private val SIDE_RED = gdxArrayOf(
        WilyMechFistBox(-14f, 9f, 4f, 40f),
        WilyMechFistBox(-26f, 16f, -14f, 32f),
        WilyMechFistBox(-38f, 22f, -26f, 26f)
    )

    /** The y of a side fist's cell that is x 0 of the down fist's, per strip: they turn about different points. */
    private const val BLUE_TURN = 42f
    private const val RED_TURN = 48f

    private val BLUE = boxes(
        side = SIDE_BLUE,
        turn = BLUE_TURN
    )
    private val RED = boxes(
        side = SIDE_RED,
        turn = RED_TURN
    )

    private fun boxes(side: Array<WilyMechFistBox>, turn: Float) = WilyMechFistBoxes(
        left = side,
        right = side.mapBoxes { it.mirrored() },
        down = side.mapBoxes { box ->
            WilyMechFistBox(
                left = turn - box.bottom,
                top = box.left,
                right = turn - box.top,
                bottom = box.right
            )
        }
    )

    /** The boxes of a fist in [pose] with the red jet ([red]) or the blue glow, for the fist of [side]. */
    fun boxes(pose: WilyMechFistPose, red: Boolean, side: WilyMechSide) = (if (red) RED else BLUE).of(
        pose = pose,
        side = side
    )
}
