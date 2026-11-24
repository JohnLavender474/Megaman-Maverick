package com.megaman.maverick.game.pathfinding

import com.maverick.game.engine.pathfinding.IPathStrategy
import com.maverick.game.engine.pathfinding.IPathWriter
import com.maverick.game.engine.pathfinding.IPathfinder
import com.maverick.game.engine.pathfinding.PathMove
import com.maverick.game.engine.pathfinding.PathResult
import com.maverick.game.engine.pathfinding.PathfinderParams
import com.maverick.game.engine.pathfinding.PathfinderResult
import com.maverick.game.engine.pathfinding.heuristics.EuclideanHeuristic
import com.maverick.game.engine.pathfinding.heuristics.IHeuristic
import com.maverick.game.engine.world.pathfinding.WorldPathfinder
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.utils.DynamicBodyHeuristic
import java.util.concurrent.Callable

class FlyerPathStrategy(
    private val pathServices: PathServices,
    private val params: PathfinderParams
) : IPathStrategy {

    private val defaultHeuristic = EuclideanHeuristic()

    override fun search(): Callable<IPathWriter> {
        val heuristic = params.getOrDefaultProperty(ConstKeys.HEURISTIC, defaultHeuristic, IHeuristic::class)
        val tiledMapResult = pathServices.levelState.tiledMapLoadResult!!
        val start = params.startCoordinateSupplier()
        val target = params.targetCoordinateSupplier()
        val allowDiagonal = params.allowDiagonal()
        val allowOutOfWorldBounds = params.getOrDefaultProperty(ConstKeys.ALLOW_OUT_OF_BOUNDS, true, Boolean::class)
        val maxIterations = params.getOrDefaultProperty(
            ConstKeys.ITERATIONS,
            ConstVals.DEFAULT_PATHFINDING_MAX_ITERATIONS,
            Int::class
        )
        val maxDistance = params.getOrDefaultProperty(
            ConstKeys.DISTANCE,
            ConstVals.DEFAULT_PATHFINDING_MAX_DISTANCE,
            Int::class
        )
        val returnBestPathOnFailure = params.getOrDefaultProperty(
            ConstKeys.DEFAULT,
            ConstVals.DEFAULT_RETURN_BEST_PATH,
            Boolean::class
        )

        val snapshot = pathServices.acquireBodyCellsSnapshot()
        val cells = snapshot?.cells
        if (heuristic is DynamicBodyHeuristic) heuristic.cells = cells

        val pathfinder = WorldPathfinder(
            start = start,
            target = target,
            cells = cells,
            worldWidth = tiledMapResult.worldWidth,
            worldHeight = tiledMapResult.worldHeight,
            allowDiagonal = allowDiagonal,
            allowOutOfWorldBounds = allowOutOfWorldBounds,
            filter = params.filter,
            heuristic = heuristic,
            maxIterations = maxIterations,
            maxDistance = maxDistance,
            returnBestPathOnFailure = returnBestPathOnFailure
        )
        val searchCall: IPathfinder = if (snapshot == null) pathfinder else SnapshotPathfinder(pathfinder, snapshot)
        val targetColumn = target.x
        val targetRow = target.y
        return Callable<IPathWriter> { FlyerPathWriter(searchCall.call(), targetColumn, targetRow) }
    }
}

private class FlyerPathWriter(
    private val result: PathfinderResult,
    private val targetColumn: Int,
    private val targetRow: Int
) : IPathWriter {

    override fun writeTo(out: PathResult) {
        out.goalColumn = targetColumn
        out.goalRow = targetRow
        val path = result.path
        if (path == null || path.isEmpty) return
        for (i in 0 until path.size) {
            val cell = path[i]
            out.addStep(cell.x, cell.y, if (i == path.size - 1) PathMove.NONE else PathMove.FLY)
        }
    }
}

// TODO: a search that is cancelled before it starts, or that the executor rejects, never runs `call`, so its snapshot
//  stays in use and the pool grows by one; the cached thread pool starts each task at once and the timeout is 500 ms,
//  so this does not happen today (docs/issues/2026-11-09-per-frame-allocations-hot-paths.md, short contract)
private class SnapshotPathfinder(
    private val pathfinder: IPathfinder,
    private val snapshot: SharedBodyCellsSnapshot
) : IPathfinder {

    override fun call(): PathfinderResult = try {
        pathfinder.call()
    } finally {
        snapshot.release()
    }
}
