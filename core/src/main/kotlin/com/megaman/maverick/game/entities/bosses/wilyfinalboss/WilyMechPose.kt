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
    const val BODY_LIGHT_FRAMES = 5

    /** The `body/light` frame of the dark silhouette that lies low in the hangar until phase 3. */
    const val LYING_SILHOUETTE_FRAME = 0

    /** The lying body is this many art px lower than the standing one. */
    const val LYING_OFFSET_Y = 96

    /** The bottom left of the body cell in game px, for the boss [room]; [lying] moves it [LYING_OFFSET_Y] down. */
    fun bodyCellBottomLeft(room: GameRectangle, lying: Boolean, out: Vector2): Vector2 {
        val top = if (lying) LYING_OFFSET_Y else 0
        return out.set(room.getX(), room.getMaxY() - (top + BODY_CELL_HEIGHT) * ConstVals.GAME_PX_PER_NES_PX)
    }
}
