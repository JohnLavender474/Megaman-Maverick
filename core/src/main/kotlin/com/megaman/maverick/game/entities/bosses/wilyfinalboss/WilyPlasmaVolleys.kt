package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.utils.OwnedArray

sealed interface WilyPlasmaVolleyPattern {

    /** Fixed directions; each is scaled by the pellet speed as it is (a diagonal flies faster than a straight one). */
    class Spread(val directions: Array<Vector2>) : WilyPlasmaVolleyPattern

    class AimedAtPlayer(val angleOffsetsDeg: Array<Float>) : WilyPlasmaVolleyPattern
}

/**
 * A volley of the lazor attack. It fires as the sway of the ship reaches [swayDegrees]: 0 is the start in the middle of
 * the room, 90 and 450 are the turns at the first wall, 270 is the turn at the other one, and the attack ends at 540.
 */
class WilyLazorVolley(val swayDegrees: Float, val pattern: WilyPlasmaVolleyPattern)

class WilyPlasmaVolleys(private val speed: Float) {

    private val trajectories = OwnedArray { Vector2() }
    private val aim = Vector2()

    /** The returned list is reused (cleared) by the next call. */
    fun trajectories(pattern: WilyPlasmaVolleyPattern, mouth: Vector2, target: Vector2): OwnedArray<Vector2> {
        trajectories.clear()
        when (pattern) {
            is WilyPlasmaVolleyPattern.Spread -> for (i in 0 until pattern.directions.size)
                trajectories.add().set(pattern.directions[i]).scl(speed * ConstVals.PPM)

            is WilyPlasmaVolleyPattern.AimedAtPlayer -> {
                aim.set(target).sub(mouth)
                if (aim.isZero) aim.set(0f, -1f)
                aim.nor().scl(speed * ConstVals.PPM)
                for (i in 0 until pattern.angleOffsetsDeg.size)
                    trajectories.add().set(aim).rotateDeg(pattern.angleOffsetsDeg[i])
            }
        }
        return trajectories
    }
}
