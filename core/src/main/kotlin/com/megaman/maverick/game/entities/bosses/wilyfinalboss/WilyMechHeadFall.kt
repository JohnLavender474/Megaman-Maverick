package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import kotlin.math.sqrt

/**
 * The fall of the head that the last hit catches in its sortie ([WilyMechSortie]): its engines sputter while it shakes
 * in the air ([SPUTTER_DUR]), then it drops to the floor and burns there until the final blast. Places are the head's
 * body center in game px.
 */
object WilyMechHeadFall {

    const val SPUTTER_DUR = 0.4f

    /** Tiles per second squared. */
    const val GRAVITY = 30f

    /** The floor of the room, in art px from its top. */
    const val FLOOR_Y = WilyMechFistMotion.FLOOR_Y

    /** How far the head is under its dock, in art px, when its chin (art y 101 on the dock) is on the floor. */
    const val LANDING_DROP = FLOOR_Y - 101f

    /** From one spark of the dying engines to the next. */
    const val SPARK_INTERVAL = 0.12f

    /** The fires on the fallen head: x and y (up) of each flame's center in art px from the center of the frame. */
    val FLAMES = intArrayOf(-36, 34, 6, 48, 34, 30, -20, -18)

    private const val SHAKE_ART_PX = 1
    private const val SHAKE_INTERVAL = 0.05f
    private const val FLAME_FLICKER_DUR = 0.07f

    /** Seconds from the last hit to the landing. */
    fun duration(start: Vector2, landing: Vector2) =
        SPUTTER_DUR + sqrt(2f * (start.y - landing.y).coerceAtLeast(0f) / (GRAVITY * ConstVals.PPM))

    /** Puts in [out] the place at [time] of the fall from [start] to [landing]. */
    fun center(time: Float, start: Vector2, landing: Vector2, out: Vector2): Vector2 {
        if (time < SPUTTER_DUR) {
            val sign = if ((time / SHAKE_INTERVAL).toInt() % 2 == 0) 1 else -1
            return out.set(start.x + sign * SHAKE_ART_PX * ConstVals.GAME_PX_PER_NES_PX, start.y)
        }
        val fallDuration = duration(
            start = start,
            landing = landing
        ) - SPUTTER_DUR
        val fallTime = time - SPUTTER_DUR
        if (fallTime >= fallDuration) return out.set(landing)
        return out.set(
            MathUtils.lerp(start.x, landing.x, fallTime / fallDuration),
            start.y - 0.5f * GRAVITY * ConstVals.PPM * fallTime * fallTime
        )
    }

    /** True while the thruster flames of the sputtering engines show at [time]: they cut out every other moment. */
    fun flamesShown(time: Float) = time in 0f..SPUTTER_DUR && (time / FLAME_FLICKER_DUR).toInt() % 2 == 1
}
