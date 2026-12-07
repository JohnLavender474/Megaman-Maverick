package com.megaman.maverick.game.pathfinding.ground

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.pathfinding.IPathStrategy
import com.maverick.game.engine.pathfinding.IPathWriter
import com.maverick.game.engine.pathfinding.PathMove
import com.maverick.game.engine.pathfinding.PathResult
import java.util.concurrent.Callable
import kotlin.math.abs

class GroundPathStrategy(
    private val graphSupplier: () -> GroundGraph?,
    private val from: () -> Vector2,
    private val to: () -> Vector2
) : IPathStrategy {

    var resultGraph: GroundGraph? = null
        private set

    override fun search(): Callable<IPathWriter> {
        val graph = graphSupplier()
        val fromPosition = from()
        val toPosition = to()
        val fromX = fromPosition.x
        val fromY = fromPosition.y
        val toX = toPosition.x
        val toY = toPosition.y
        // TODO: bottleneck: each search makes a new GroundSearch with A* arrays sized by the graph (178b, simple form chosen 2026-11-24)
        return Callable {
            val search = GroundSearch(graph, fromX, fromY, toX, toY)
            search.run()
            IPathWriter { out ->
                resultGraph = graph
                search.writePath(out)
            }
        }
    }
}

private class GroundSearch(
    private val graph: GroundGraph?,
    private val fromX: Float,
    private val fromY: Float,
    private val toX: Float,
    private val toY: Float
) {

    companion object {
        private val SIDE_COLUMN_OFFSETS = intArrayOf(0, -1, 1)
    }

    private val links = Array<GroundLink>()

    private var searchedGraph: GroundGraph? = null
    private var costs = IntArray(0)
    private var cameFromLinks = IntArray(0)
    private var closedStamps = IntArray(0)
    private var seenStamps = IntArray(0)
    private var stamp = 0
    private var heapNodes = IntArray(0)
    private var heapScores = IntArray(0)
    private var heapSize = 0
    private var goalX = 0
    private var goalY = 0

    fun run() {
        if (graph != null) findPath(graph)
    }

    fun writePath(out: PathResult) {
        out.goalColumn = goalX
        out.goalRow = goalY
        if (links.isEmpty) return
        val graph = searchedGraph!!
        for (i in 0 until links.size) {
            val link = links[i]
            out.addStep(graph.nodeX(link.from), graph.nodeY(link.from), pathMoveOf(link.kind))
        }
        val last = links.peek()
        out.addStep(graph.nodeX(last.to), graph.nodeY(last.to), PathMove.NONE)
    }

    private fun pathMoveOf(kind: GroundLinkKind) = when (kind) {
        GroundLinkKind.WALK -> PathMove.WALK
        GroundLinkKind.FALL -> PathMove.FALL
    }

    private fun findPath(graph: GroundGraph) {
        prepare(graph)
        val start = findStandingNode(graph, fromX, fromY)
        if (start == GroundGraph.NO_NODE) return
        val goal = findStandingNode(graph, toX, toY)
        if (goal == GroundGraph.NO_NODE) {
            goalX = MathUtils.floor(toX / graph.cellSize)
            goalY = MathUtils.floor(toY / graph.cellSize)
        } else {
            goalX = graph.nodeX(goal)
            goalY = graph.nodeY(goal)
        }

        stamp++
        heapSize = 0
        costs[start] = 0
        cameFromLinks[start] = -1
        seenStamps[start] = stamp
        push(start, heuristic(graph, start))

        var best = start
        while (heapSize > 0) {
            val node = pop()
            if (closedStamps[node] == stamp) continue
            closedStamps[node] = stamp
            if (node == goal) {
                best = node
                break
            }
            if (isCloser(graph, node, best)) best = node

            for (linkIndex in graph.firstLinkOf(node) until graph.endLinkOf(node)) {
                val link = graph.links[linkIndex]
                val next = link.to
                if (closedStamps[next] == stamp) continue
                val cost = costs[node] + link.cost
                if (seenStamps[next] == stamp && cost >= costs[next]) continue
                seenStamps[next] = stamp
                costs[next] = cost
                cameFromLinks[next] = linkIndex
                push(next, cost + heuristic(graph, next))
            }
        }

        var node = best
        while (cameFromLinks[node] != -1) {
            val link = graph.links[cameFromLinks[node]]
            links.add(link)
            node = link.from
        }
        links.reverse()
    }

    private fun isCloser(graph: GroundGraph, node: Int, best: Int): Boolean {
        val nodeDistance = heuristic(graph, node)
        val bestDistance = heuristic(graph, best)
        if (nodeDistance != bestDistance) return nodeDistance < bestDistance
        if (costs[node] != costs[best]) return costs[node] < costs[best]
        return node < best
    }

    private fun heuristic(graph: GroundGraph, node: Int) =
        abs(graph.nodeX(node) - goalX) + abs(graph.nodeY(node) - goalY)

    private fun findStandingNode(graph: GroundGraph, x: Float, y: Float): Int {
        val column = MathUtils.floor(x / graph.cellSize)
        val topRow = minOf(MathUtils.floor(y / graph.cellSize) + 1, graph.height - 1)
        for (row in topRow downTo 0) for (offset in SIDE_COLUMN_OFFSETS) {
            val node = graph.nodeAt(column + offset, row)
            if (node != GroundGraph.NO_NODE) return node
        }
        return GroundGraph.NO_NODE
    }

    private fun prepare(graph: GroundGraph) {
        if (graph === searchedGraph) return
        searchedGraph = graph
        costs = IntArray(graph.nodeCount)
        cameFromLinks = IntArray(graph.nodeCount)
        closedStamps = IntArray(graph.nodeCount)
        seenStamps = IntArray(graph.nodeCount)
        stamp = 0
        heapNodes = IntArray(graph.links.size + 1)
        heapScores = IntArray(graph.links.size + 1)
    }

    private fun isBefore(a: Int, b: Int) =
        heapScores[a] < heapScores[b] || (heapScores[a] == heapScores[b] && heapNodes[a] < heapNodes[b])

    private fun swap(a: Int, b: Int) {
        val node = heapNodes[a]
        heapNodes[a] = heapNodes[b]
        heapNodes[b] = node
        val score = heapScores[a]
        heapScores[a] = heapScores[b]
        heapScores[b] = score
    }

    private fun push(node: Int, score: Int) {
        var index = heapSize++
        heapNodes[index] = node
        heapScores[index] = score
        while (index > 0) {
            val parent = (index - 1) / 2
            if (!isBefore(index, parent)) break
            swap(index, parent)
            index = parent
        }
    }

    private fun pop(): Int {
        val node = heapNodes[0]
        heapSize--
        if (heapSize > 0) {
            heapNodes[0] = heapNodes[heapSize]
            heapScores[0] = heapScores[heapSize]
            var index = 0
            while (true) {
                val left = index * 2 + 1
                val right = left + 1
                var first = index
                if (left < heapSize && isBefore(left, first)) first = left
                if (right < heapSize && isBefore(right, first)) first = right
                if (first == index) break
                swap(index, first)
                index = first
            }
        }
        return node
    }
}
