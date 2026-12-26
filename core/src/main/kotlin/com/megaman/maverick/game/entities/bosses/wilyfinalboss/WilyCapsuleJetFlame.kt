package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals

/**
 * The damagers of a jet flame under the phase 2 capsule (owner, 2026-12-25: as the flames of the phase 3 fists, it hurts
 * while it is drawn). The boxes are in NES px from the top left of the jet's cell ([WilyCapsuleFx.JET_CELLS]), y down.
 * They are traced from `phase_2/thrusters/idle` and `burst` under the nozzle (cell y 8), and each lies inside both frames
 * of the flicker, so the thin tip is left out.
 */
object WilyCapsuleJetFlame {

    /** The most boxes of one flame. */
    const val MAX_BOXES = 4

    private val IDLE = gdxArrayOf(
        WilyMechFistBox(3f, 8f, 13f, 12f),
        WilyMechFistBox(4f, 12f, 12f, 14f),
        WilyMechFistBox(5f, 14f, 11f, 16f)
    )

    private val BURST = gdxArrayOf(
        WilyMechFistBox(3f, 8f, 13f, 14f),
        WilyMechFistBox(4f, 14f, 12f, 18f),
        WilyMechFistBox(5f, 18f, 11f, 20f),
        WilyMechFistBox(6f, 20f, 10f, 22f)
    )

    /** The boxes of the flame that [strip] draws, [WilyCapsuleFxStrip.JET_IDLE] or [WilyCapsuleFxStrip.JET_BURST]. */
    fun boxes(strip: WilyCapsuleFxStrip) = when (strip) {
        WilyCapsuleFxStrip.JET_IDLE -> IDLE
        WilyCapsuleFxStrip.JET_BURST -> BURST
        else -> throw IllegalArgumentException("WilyCapsuleJetFlame: $strip is not a jet strip")
    }

    /**
     * Sets [box] to the size of [flameBox] of the jet on [side] (0 left, 1 right), and [offset] to its center from the
     * body center, for a frame drawn centered [frameAboveBody] game px above the body center. All values out are game px.
     */
    fun place(flameBox: WilyMechFistBox, side: Int, frameAboveBody: Float, box: GameRectangle, offset: Vector2) {
        val px = ConstVals.GAME_PX_PER_NES_PX
        val centerX = WilyCapsuleFx.JET_CELLS[side * 2] + (flameBox.left + flameBox.right) / 2f
        val centerY = WilyCapsuleFx.JET_CELLS[side * 2 + 1] + (flameBox.top + flameBox.bottom) / 2f
        box.setSize(
            width = (flameBox.right - flameBox.left) * px,
            height = (flameBox.bottom - flameBox.top) * px
        )
        WilyCapsuleHitShapes.frameOffset(
            x = centerX,
            y = centerY,
            frameAboveBody = frameAboveBody,
            out = offset
        )
    }
}
