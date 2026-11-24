package com.megaman.maverick.game.pathfinding

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.world.IWorldBodies
import com.maverick.game.engine.world.pathfinding.BodyCellsSnapshot
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.levels.LevelState
import java.util.concurrent.atomic.AtomicInteger

class PathServices(val levelState: LevelState, private val worldBodies: IWorldBodies) {

    private val snapshots = Array<SharedBodyCellsSnapshot>()
    private var snapshot: SharedBodyCellsSnapshot? = null
    private var snapshotFrameId = -1L

    fun acquireBodyCellsSnapshot(): SharedBodyCellsSnapshot? {
        if (levelState.worldContainer == null) return null
        val frameId = Gdx.graphics.frameId
        var current = snapshot
        if (current == null || frameId != snapshotFrameId) {
            current = freeSnapshot() ?: SharedBodyCellsSnapshot(BodyCellsSnapshot(ConstVals.PPM)).also { snapshots.add(it) }
            current.cells.fill(worldBodies)
            snapshot = current
            snapshotFrameId = frameId
        }
        current.users.incrementAndGet()
        return current
    }

    private fun freeSnapshot(): SharedBodyCellsSnapshot? {
        for (i in 0 until snapshots.size) if (snapshots[i].users.get() == 0) return snapshots[i]
        return null
    }
}

class SharedBodyCellsSnapshot internal constructor(val cells: BodyCellsSnapshot) {

    internal val users = AtomicInteger()

    fun release() {
        users.decrementAndGet()
    }
}
