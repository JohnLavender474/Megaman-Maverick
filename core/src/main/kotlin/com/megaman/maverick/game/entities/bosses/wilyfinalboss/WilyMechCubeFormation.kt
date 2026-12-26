package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf

/**
 * Where the cubes of phase 3 (`WilyMechCube`) form: centers in art px of the standing mech ([WilyMechPose]), in pairs
 * left and right, clear of the fists that moved away ([WilyMechFistMotion.MOVE_AWAY_X]). The last pair, a fallback for a
 * card with many cubes, is where the fists rest between the cards. Two orders take turns. A place too near Mega Man is left out, so a cube
 * never forms on him and always has a flight that he can read.
 */
object WilyMechCubeFormation {

    /** Art px from Mega Man's center to a cube's center, at least: 3.5 tiles. */
    private const val MIN_PLAYER_DISTANCE = 56f

    private val ORDERS = gdxArrayOf(
        gdxArrayOf(
            Vector2(92f, 132f), Vector2(164f, 132f), Vector2(56f, 80f), Vector2(200f, 80f),
            Vector2(24f, 100f), Vector2(232f, 100f), Vector2(40f, 144f), Vector2(216f, 144f)
        ),
        gdxArrayOf(
            Vector2(232f, 100f), Vector2(24f, 100f), Vector2(164f, 132f), Vector2(92f, 132f),
            Vector2(200f, 80f), Vector2(56f, 80f), Vector2(216f, 144f), Vector2(40f, 144f)
        )
    )

    /** Fills [out] with up to [count] places for Mega Man at [player] (art px); the places are shared, not copies. */
    fun places(order: Int, count: Int, player: Vector2, out: Array<Vector2>): Array<Vector2> {
        out.clear()
        val places = ORDERS[order % ORDERS.size]
        for (i in 0 until places.size) {
            if (out.size == count) break
            if (places[i].dst(player) >= MIN_PLAYER_DISTANCE) out.add(places[i])
        }
        return out
    }
}
