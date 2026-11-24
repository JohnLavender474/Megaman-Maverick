package com.megaman.maverick.game.pathfinding.ground

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.diagnostics.RuntimeDiagnostics
import com.maverick.game.engine.pathfinding.IPathStrategy
import java.util.concurrent.Callable
import kotlin.math.abs

class GroundPathStrategy(
    private val graphSupplier: () -> GroundGraph?,
    private val from: () -> Vector2,
    private val to: () -> Vector2,
    private val diagnostics: RuntimeDiagnostics? = null
) : IPathStrategy<GroundPath> {

    companion object {
        const val TAG = "GroundPathStrategy"

        private val SIDE_COLUMN_OFFSETS = intArrayOf(0, -1, 1)
    }

    override val runsInline = true

    private val path = GroundPath()
    private val callable = Callable { runSearch() }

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

    override fun search(): Callable<GroundPath> = callable

    private fun runSearch(): GroundPath {
        diagnostics?.beginEntry(TAG)
        path.links.clear()
        path.searchCount++
        val graph = graphSupplier()
        path.graph = graph
        if (graph != null) findPath(graph)
        diagnostics?.endEntry()
        return path
    }

    private fun findPath(graph: GroundGraph) {
        prepare(graph)
        val fromPosition = from()
        val start = findStandingNode(graph, fromPosition.x, fromPosition.y)
        if (start == GroundGraph.NO_NODE) return
        val toPosition = to()
        val goal = findStandingNode(graph, toPosition.x, toPosition.y)
        if (goal == GroundGraph.NO_NODE) {
            goalX = MathUtils.floor(toPosition.x / graph.cellSize)
            goalY = MathUtils.floor(toPosition.y / graph.cellSize)
        } else {
            goalX = graph.nodeX(goal)
            goalY = graph.nodeY(goal)
        }
        path.goalColumn = goalX
        path.goalRow = goalY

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
            path.links.add(link)
            node = link.from
        }
        path.links.reverse()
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
