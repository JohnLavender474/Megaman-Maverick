package com.megaman.maverick.game.screens.levels.blackhole

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.utils.GameObjectPools

class BlackHoleOutlet(val checkpoint: RectangleMapObject, val bounds: GameRectangle)

class BlackHoleOutlets(private val outlets: Array<BlackHoleOutlet> = Array()) {

    /** Compares the checkpoint objects, not their names: a map can have two checkpoints with one name. */
    fun closest(checkpoint: RectangleMapObject, point: Vector2): BlackHoleOutlet? {
        val center = GameObjectPools.fetch(Vector2::class)
        var closest: BlackHoleOutlet? = null
        var closestDistance = Float.MAX_VALUE
        for (index in 0 until outlets.size) {
            val outlet = outlets[index]
            if (outlet.checkpoint !== checkpoint) continue
            val distance = outlet.bounds.getCenter(center).dst2(point)
            if (distance >= closestDistance) continue
            closest = outlet
            closestDistance = distance
        }
        return closest
    }
}
