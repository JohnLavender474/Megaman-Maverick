package com.megaman.maverick.game.pathfinding

import com.maverick.game.engine.world.IWorldBodies
import com.maverick.game.engine.world.pathfinding.BodyCellsSnapshot
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.levels.LevelState

class PathServices(val levelState: LevelState, private val worldBodies: IWorldBodies) {

    fun takeBodyCellsSnapshot(): BodyCellsSnapshot? {
        if (levelState.worldContainer == null) return null
        // TODO: bottleneck: each flyer search makes a new grid and walks every world body; on master one grid per frame was shared through a reference-counted pool (178b, owner chose the simple form 2026-11-24)
        val snapshot = BodyCellsSnapshot(ConstVals.PPM)
        snapshot.fill(worldBodies)
        return snapshot
    }
}
