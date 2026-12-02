package com.megaman.maverick.game.pathfinding.ground

import com.badlogic.gdx.utils.ObjectSet

class GroundGraphObjectNames(
    val oneWayBlocks: ObjectSet<String> = ObjectSet(),
    val deathSensors: ObjectSet<String> = ObjectSet(),
    val deathHazards: ObjectSet<String> = ObjectSet()
) {

    companion object {
        val NONE = GroundGraphObjectNames()
    }
}
