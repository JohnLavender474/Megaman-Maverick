package com.megaman.maverick.game.pathfinding

import com.maverick.game.engine.common.objects.IntPair
import com.maverick.game.engine.pathfinding.IPathStrategy
import com.maverick.game.engine.pathfinding.IPathWriter
import com.maverick.game.engine.pathfinding.heuristics.EuclideanHeuristic
import com.maverick.game.engine.world.pathfinding.WorldPathfinder
import java.util.concurrent.Callable

/**
 * With no path to the target, the path ends at the reachable cell nearest to it. The owner of [cells] refreshes them; a
 * search copies them.
 */
class SwimPathStrategy(
    private val cells: SwimCells,
    private val startCoordinateSupplier: () -> IntPair,
    private val targetCoordinateSupplier: () -> IntPair
) : IPathStrategy {

    private val heuristic = EuclideanHeuristic()

    override fun search(): Callable<IPathWriter> {
        val searchCells = cells.copy()
        val target = targetCoordinateSupplier()
        val targetColumn = target.x
        val targetRow = target.y
        val pathfinder = WorldPathfinder(
            start = startCoordinateSupplier(),
            target = target,
            cells = null,
            worldWidth = Int.MAX_VALUE,
            worldHeight = Int.MAX_VALUE,
            allowDiagonal = false,
            allowOutOfWorldBounds = true,
            filter = { x, y, _ -> searchCells.isOpen(x, y) },
            heuristic = heuristic,
            returnBestPathOnFailure = true
        )
        return Callable<IPathWriter> { FlyerPathWriter(pathfinder.call(), targetColumn, targetRow) }
    }
}
