package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.utils.OwnedArray

sealed interface WilyPlasmaVolleyPattern {

    /** Fixed directions; each is scaled by the pellet speed as it is (a diagonal flies faster than a straight one). */
    class Spread(val directions: Array<Vector2>) : WilyPlasmaVolleyPattern

    class AimedAtPlayer(val angleOffsetsDeg: Array<Float>) : WilyPlasmaVolleyPattern

    /** A slot of the cycle with no pellets: a breather for the player. */
    data object Rest : WilyPlasmaVolleyPattern
}

class WilyPlasmaVolleyDef(val patterns: Array<WilyPlasmaVolleyPattern>, val delay: Float)

class WilyPlasmaVolleys(private val speed: Float) {

    private val trajectories = OwnedArray { Vector2() }
    private val aim = Vector2()
    private var volleyIndex = 0

    fun reset() {
        volleyIndex = 0
    }

    fun nextIsRest(def: WilyPlasmaVolleyDef) = def.patterns[volleyIndex % def.patterns.size] == WilyPlasmaVolleyPattern.Rest

    /** Takes the next slot of the cycle if it is a rest, and tells whether it did. */
    fun takeRest(def: WilyPlasmaVolleyDef): Boolean {
        if (!nextIsRest(def)) return false
        advance(def)
        return true
    }

    /** The returned list is reused (cleared) by the next call. */
    fun next(def: WilyPlasmaVolleyDef, mouth: Vector2, target: Vector2): OwnedArray<Vector2> {
        trajectories.clear()
        val pattern = def.patterns[volleyIndex % def.patterns.size]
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

            WilyPlasmaVolleyPattern.Rest -> {}
        }
        advance(def)
        return trajectories
    }

    private fun advance(def: WilyPlasmaVolleyDef) {
        volleyIndex = (volleyIndex + 1) % def.patterns.size
    }
}
