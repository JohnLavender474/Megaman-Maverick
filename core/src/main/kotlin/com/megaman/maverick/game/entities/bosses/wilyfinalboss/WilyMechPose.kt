package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals

/**
 * The places of the phase 3 mech's parts in the art of `phase_3/mech/`. Art px are NES px (2 game px), counted from the
 * top left of the boss room (256 x 224 art px); the standing body cell has its top left there.
 */
object WilyMechPose {

    const val BODY_LIGHT_REGION = "phase_3/mech/body/light"
    const val BODY_CELL_WIDTH = 256
    const val BODY_CELL_HEIGHT = 160

    /** Frames of `body/light` and `spike/light`: 0 lying silhouette, 1 standing in shadow, 2 rim, 3 half, 4 lit. */
    const val LIGHT_FRAMES = 5
    const val LYING_SILHOUETTE_FRAME = 0

    const val SPIKE_LIGHT_REGION = "phase_3/mech/spike/light"
    const val SPIKE_CELL_WIDTH = 32
    const val SPIKE_CELL_HEIGHT = 56

    /** The left spike's cell; the right spike is the left one flipped, its cell at [SPIKE_RIGHT_X]. */
    const val SPIKE_LEFT_X = 11
    const val SPIKE_RIGHT_X = 213
    const val SPIKE_Y = 3

    /** The lying mech is this many art px lower than the standing one. */
    const val LYING_OFFSET_Y = 96

    /**
     * The bottom left in game px of a part's cell whose top left is at art px ([x], [y]) of the standing mech and whose
     * height is [height] art px, for the boss [room]; [lying] moves it [LYING_OFFSET_Y] down.
     */
    fun cellBottomLeft(room: GameRectangle, x: Int, y: Int, height: Int, lying: Boolean, out: Vector2): Vector2 {
        val top = y + if (lying) LYING_OFFSET_Y else 0
        val px = ConstVals.GAME_PX_PER_NES_PX
        return out.set(room.getX() + x * px, room.getMaxY() - (top + height) * px)
    }
}
