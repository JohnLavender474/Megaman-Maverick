package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.pairTo

/**
 * The hitboxes of the whole phase 1 ship per drawn pose, in art px from the hull frame center, for the unflipped art
 * (nose left). Each box is a damager; a shielded box is a shield too. A shielded box never covers the head circle.
 */
object WilyShipHitboxes {

    private val HOVER_PARTS = gdxArrayOf(
        bare(-64, 64, -44, 20),
        bare(-39, 39, 20, 28),
        bare(-29, -21, 28, 40),
        bare(21, 29, 28, 40),
        bare(-6, 6, 28, 51),
        bare(-71, -64, 5, 17),
        bare(64, 71, 5, 17),
        bare(-46, -30, -49, -44),
        bare(30, 46, -49, -44),
        shielded(-84, -48, -38, 5),
        shielded(48, 84, -38, 5),
        shielded(-117, -84, -17, 0),
        shielded(84, 117, -17, 0)
    )

    /** The chin per jaw step, from closed (0) to fully dropped. */
    private val JAWS = gdxArrayOf(
        bare(-20, 20, -51, -44),
        bare(-19, 19, -58, -44),
        bare(-22, 22, -64, -44),
        bare(-22, 22, -66, -44),
        bare(-22, 22, -68, -44)
    )

    private val HOVER_BY_JAW_STEP = Array<Array<WilyShipBreakupBox>>().also { tables ->
        for (i in 0 until JAWS.size) tables.add(Array(HOVER_PARTS).also { it.add(JAWS[i]) })
    }

    /** The left side hangs low. */
    val TILT = gdxArrayOf(
        bare(-64, 48, -44, 14),
        bare(-42, 68, 9, 24),
        bare(-26, 21, 24, 30),
        bare(-14, 17, -49, -44),
        bare(-41, -25, -52, -44),
        bare(-34, -25, 24, 38),
        bare(22, 36, 24, 34),
        bare(16, 25, 34, 44),
        bare(-11, 1, 30, 51),
        bare(-72, -64, -1, 10),
        shielded(-80, -48, -45, -1),
        shielded(48, 84, -31, 9),
        shielded(-118, -80, -25, -10),
        shielded(84, 118, -2, 14)
    )

    val SIDE_FLIGHT = gdxArrayOf(
        bare(-73, 16, -35, 15),
        bare(-64, 16, -54, -35),
        bare(-58, 26, 15, 27),
        bare(-53, -44, 25, 38),
        bare(-9, -1, 25, 38),
        bare(-102, -73, -15, -7),
        shielded(16, 75, -14, 22),
        shielded(16, 63, -29, -14),
        shielded(16, 50, -40, -29),
        shielded(16, 38, -50, -40),
        shielded(49, 77, 22, 52),
        shielded(75, 101, -14, -5),
        shielded(75, 84, 9, 14)
    )

    val MAX_BOXES = maxOf(HOVER_PARTS.size + 1, TILT.size, SIDE_FLIGHT.size)

    private val MOUTH_STEPS = intArrayOf(0, 1, 2, 1, 0)
    private val MISSILE_STEPS = intArrayOf(0, 1, 2, 3, 4, 4, 4, 4, 4, 4, 4, 4, 4, 4, 3, 2, 1, 0)

    /** The jaw step of each frame of the animations that open the jaw. */
    private val JAW_STEPS_BY_KEY: ObjectMap<String, IntArray> = objectMapOf(
        "phase_1/open_mouth" pairTo MOUTH_STEPS,
        "phase_1/open_mouth_frozen" pairTo MOUTH_STEPS,
        "phase_1/volley_mouth" pairTo MOUTH_STEPS,
        "phase_1/volley_mouth_frozen" pairTo MOUTH_STEPS,
        "phase_1/shoot_missiles" pairTo MISSILE_STEPS,
        "phase_1/shoot_missiles_frozen" pairTo MISSILE_STEPS,
        "phase_1/shoot_missiles_up" pairTo MISSILE_STEPS,
        "phase_1/shoot_missiles_up_frozen" pairTo MISSILE_STEPS
    )

    fun jawStep(animationKey: String?, frame: Int): Int {
        if (animationKey == null) return 0
        val steps = JAW_STEPS_BY_KEY.get(animationKey) ?: return 0
        return steps[frame]
    }

    fun hover(jawStep: Int): Array<WilyShipBreakupBox> = HOVER_BY_JAW_STEP[jawStep]

    fun jaw(jawStep: Int): WilyShipBreakupBox = JAWS[jawStep]

    private fun bare(minX: Int, maxX: Int, minY: Int, maxY: Int) = WilyShipBreakupBox(
        minX = minX,
        maxX = maxX,
        minY = minY,
        maxY = maxY,
        hasShield = false
    )

    private fun shielded(minX: Int, maxX: Int, minY: Int, maxY: Int) = WilyShipBreakupBox(
        minX = minX,
        maxX = maxX,
        minY = minY,
        maxY = maxY,
        hasShield = true
    )
}
