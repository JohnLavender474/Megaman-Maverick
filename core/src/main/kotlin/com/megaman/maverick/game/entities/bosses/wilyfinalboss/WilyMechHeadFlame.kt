package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.maverick.game.engine.common.extensions.gdxArrayOf

/**
 * The damager of a rocket flame under the phase 3 head (owner, 2026-12-24: as a fist's flame, it hurts while it is
 * drawn). The boxes are in art px from the nozzle pixel of the flame ([WilyShipThrusterFlame.anchorX],
 * [WilyShipThrusterFlame.anchorY]), y down. Each is traced from `phase_1/thruster_down_s` and `_m` and lies inside both
 * frames of the flicker, so the thin tip is left out. The flames of the phase 1 ship have no damager.
 */
object WilyMechHeadFlame {

    /** The most boxes of one flame. */
    const val MAX_BOXES = 3

    private val SMALL = gdxArrayOf(
        WilyMechFistBox(-5f, 0f, 6f, 8f),
        WilyMechFistBox(-3f, 8f, 4f, 10f)
    )

    private val MEDIUM = gdxArrayOf(
        WilyMechFistBox(-5f, 0f, 6f, 11f),
        WilyMechFistBox(-3f, 11f, 4f, 15f),
        WilyMechFistBox(-2f, 15f, 3f, 17f)
    )

    /** The boxes of a flame of [tier]; the head burns no [WilyShipFlameTier.L]. */
    fun boxes(tier: WilyShipFlameTier) = if (tier == WilyShipFlameTier.S) SMALL else MEDIUM
}
