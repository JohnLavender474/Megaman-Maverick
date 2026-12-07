package com.megaman.maverick.game.players.bots

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.input.InputFrame
import com.maverick.game.engine.pathfinding.PathMove
import com.maverick.game.engine.pathfinding.PathResult
import com.maverick.game.engine.pathfinding.PathStep
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.controllers.MegaControllerButton
import com.megaman.maverick.game.pathfinding.ground.GroundGraph
import com.megaman.maverick.game.utils.OwnedArray
import kotlin.math.abs

interface PathBrainContext {

    val paused: Boolean
    val botLive: Boolean
    val leaderLive: Boolean
    val botOnGround: Boolean
    val path: PathResult?
    val graph: GroundGraph?
    // TODO: temporary; replaced by the exit goal of the GoalSource (178j)
    val leaderExitSide: Direction?

    fun botFeet(out: Vector2): Vector2
}

class PathBrain(private val context: PathBrainContext, private val logChanges: Boolean = false) : BotBrain {

    companion object {
        const val TAG = "PathBrain"
        const val LINK_TIME_BASE = 1f
        const val LINK_TIME_PER_ROW = 0.1f
        const val POSITION_JUMP_DISTANCE = 4f
        const val ROW_EPSILON = 0.25f
        const val LANDING_STEER_DISTANCE = 0.25f

        private const val NO_LINK = -1
        private val LEFT_BIT = 1L shl MegaControllerButton.LEFT.index
        private val RIGHT_BIT = 1L shl MegaControllerButton.RIGHT.index
    }

    var hasLink = false
        private set

    val currentLinkStart: PathStep
        get() {
            check(hasLink) { "PathBrain has no current link; read hasLink first" }
            return linkStart
        }

    val currentLinkEnd: PathStep
        get() {
            check(hasLink) { "PathBrain has no current link; read hasLink first" }
            return linkEnd
        }

    private val linkStart = PathStep()
    private val linkEnd = PathStep()
    private var linkGraph: GroundGraph? = null
    private var linkTime = 0f
    private var waitingForSearch = false
    private var searchCountAtWait = 0
    private val feet = Vector2()
    private val lastFeet = Vector2()
    private var hasLastFeet = false
    private val loggedSteps = OwnedArray { PathStep() }
    private var loggedSearchCount = -1
    private var loggedGoalColumn = Int.MIN_VALUE
    private var loggedGoalRow = Int.MIN_VALUE
    private val logText = StringBuilder()
    private var pushingTo: Direction? = null

    override fun reset() {
        dropLink("reset")
        hasLastFeet = false
        pushingTo = null
        waitForNewSearch()
    }

    override fun held(leaderFrame: InputFrame, delta: Float): Long {
        if (context.paused) return 0L
        if (!context.botLive || !context.leaderLive) {
            reset()
            return 0L
        }

        context.botFeet(feet)
        if (hasLastFeet && feet.dst(lastFeet) > POSITION_JUMP_DISTANCE * ConstVals.PPM) reset()
        lastFeet.set(feet)
        hasLastFeet = true

        val path = context.path
        val graph = context.graph
        if (path == null || graph == null) {
            dropLink("no path")
            return 0L
        }
        if (logChanges) logPathChanges(path)
        if (waitingForSearch) {
            if (path.searchCount == searchCountAtWait) return 0L
            waitingForSearch = false
        }
        if (linkGraph !== graph) dropLink("new graph")

        val node = standingNode(graph)
        updateLink(path, graph, node)
        // TODO: test line of sight to P1 with WorldQuery when no path reaches P1 (178d)
        if (!hasLink) return pushToExit(path, graph, node)
        pushingTo = null

        linkTime += delta
        if (linkTime > timeLimit()) {
            dropLink("gave up after the time limit")
            waitForNewSearch()
            return 0L
        }
        return heldFor(graph)
    }

    // TODO: the bot pushes to a side exit only from P1's cell, which it reaches by WALK and FALL; an exit that needs a
    //  jump, a ladder or another move needs the exit as the goal (178j) and the links that reach it (178c), with this
    //  push as the last step
    private fun pushToExit(path: PathResult, graph: GroundGraph, node: Int): Long {
        val side = context.leaderExitSide
        val atGoal = node != GroundGraph.NO_NODE &&
            graph.nodeX(node) == path.goalColumn && graph.nodeY(node) == path.goalRow
        if (side == null || !atGoal || !context.botOnGround) {
            pushingTo = null
            return 0L
        }
        if (logChanges && pushingTo != side) GameLogger.log(TAG, "push to exit $side")
        pushingTo = side
        return when (side) {
            Direction.LEFT -> LEFT_BIT
            Direction.RIGHT -> RIGHT_BIT
            Direction.UP, Direction.DOWN -> throw IllegalStateException(
                "PathBrain cannot push to a $side exit; a room exit that holds the players is a left or right edge"
            )
        }
    }

    private fun updateLink(path: PathResult, graph: GroundGraph, node: Int) {
        if (hasLink && node != GroundGraph.NO_NODE) {
            val column = graph.nodeX(node)
            val row = graph.nodeY(node)
            if (isCell(linkEnd, column, row)) setLink(path, graph, linkFrom(path, column, row))
            else if (!isCell(linkStart, column, row)) dropLink("off the link")
        }
        if (hasLink || !context.botOnGround) return

        // TODO: read threats near the path from BotView before the bot takes a link (178d)
        val next = if (node == GroundGraph.NO_NODE) firstLinkNearFeet(path, graph)
        else linkFrom(path, graph.nodeX(node), graph.nodeY(node))
        setLink(path, graph, next)
    }

    private fun firstLinkNearFeet(path: PathResult, graph: GroundGraph): Int {
        if (path.size < 2) return NO_LINK
        val start = path[0]
        val column = MathUtils.floor(feet.x / graph.cellSize)
        val row = MathUtils.floor(feet.y / graph.cellSize + ROW_EPSILON)
        if (start.column != column || abs(start.row - row) > 1) return NO_LINK
        return 0
    }

    private fun linkFrom(path: PathResult, column: Int, row: Int): Int {
        for (i in 0 until path.size - 1) if (isCell(path[i], column, row)) return i
        return NO_LINK
    }

    private fun setLink(path: PathResult, graph: GroundGraph, index: Int) {
        if (index == NO_LINK) {
            if (logChanges && hasLink) logNoLink()
            clearLink()
            return
        }
        val from = path[index]
        val to = path[index + 1]
        if (logChanges && !isCurrentLink(from, to)) logLink(from, to)
        linkStart.set(from.column, from.row, from.move)
        linkEnd.set(to.column, to.row, to.move)
        hasLink = true
        linkGraph = graph
        linkTime = 0f
    }

    private fun dropLink(reason: String) {
        if (logChanges && hasLink) GameLogger.log(TAG, "link dropped: $reason")
        clearLink()
    }

    private fun clearLink() {
        hasLink = false
        linkGraph = null
        linkTime = 0f
    }

    private fun isCurrentLink(from: PathStep, to: PathStep) =
        hasLink && isCell(linkStart, from.column, from.row) && linkStart.move == from.move &&
            isCell(linkEnd, to.column, to.row)

    private fun isCell(step: PathStep, column: Int, row: Int) = step.column == column && step.row == row

    private fun waitForNewSearch() {
        waitingForSearch = true
        searchCountAtWait = context.path?.searchCount ?: 0
    }

    private fun standingNode(graph: GroundGraph): Int {
        if (!context.botOnGround) return GroundGraph.NO_NODE
        val column = MathUtils.floor(feet.x / graph.cellSize)
        val row = MathUtils.floor(feet.y / graph.cellSize + ROW_EPSILON)
        return graph.nodeAt(column, row)
    }

    private fun timeLimit() = LINK_TIME_BASE + abs(linkStart.row - linkEnd.row) * LINK_TIME_PER_ROW

    private fun heldFor(graph: GroundGraph): Long {
        val fromX = linkStart.column
        return when (linkStart.move) {
            PathMove.WALK -> sideBit(linkEnd.column - fromX)
            PathMove.FALL -> {
                // TODO: check the landing area with WorldQuery before the bot walks off a ledge (178d)
                if (context.botOnGround) return sideBit(linkEnd.column - fromX)
                val dx = (linkEnd.column + 0.5f) * graph.cellSize - feet.x
                if (abs(dx) <= LANDING_STEER_DISTANCE * ConstVals.PPM) 0L else sideBit(dx)
            }
            PathMove.NONE, PathMove.FLY -> throw IllegalStateException(
                "PathBrain cannot follow a ${linkStart.move} step at (${linkStart.column}, ${linkStart.row}); " +
                    "the bot needs a ground path of WALK and FALL steps"
            )
        }
    }

    private fun logNoLink() {
        logText.setLength(0)
        logText.append("link: none")
        GameLogger.log(TAG, logText.toString())
    }

    private fun logLink(from: PathStep, to: PathStep) {
        logText.setLength(0)
        logText.append("link: ")
        appendLink(from, to)
        GameLogger.log(TAG, logText.toString())
    }

    private fun logPathChanges(path: PathResult) {
        if (path.searchCount == loggedSearchCount) return
        loggedSearchCount = path.searchCount
        if (path.goalColumn != loggedGoalColumn || path.goalRow != loggedGoalRow) {
            loggedGoalColumn = path.goalColumn
            loggedGoalRow = path.goalRow
            GameLogger.log(TAG, "goal: (${path.goalColumn}, ${path.goalRow})")
        }
        if (sameSteps(path)) return
        loggedSteps.clear()
        for (i in 0 until path.size) {
            val step = path[i]
            loggedSteps.add().set(step.column, step.row, step.move)
        }
        val linkCount = maxOf(path.size - 1, 0)
        logText.setLength(0)
        logText.append("path: ").append(linkCount).append(" links")
        for (i in 0 until linkCount) {
            logText.append(if (i == 0) ": " else ", ")
            appendLink(path[i], path[i + 1])
        }
        GameLogger.log(TAG, logText.toString())
    }

    private fun sameSteps(path: PathResult): Boolean {
        if (path.size != loggedSteps.size) return false
        for (i in 0 until path.size) {
            val step = path[i]
            val logged = loggedSteps[i]
            if (!isCell(logged, step.column, step.row) || logged.move != step.move) return false
        }
        return true
    }

    private fun appendLink(from: PathStep, to: PathStep) {
        logText.append(from.move).append(" (").append(from.column).append(", ").append(from.row)
            .append(") -> (").append(to.column).append(", ").append(to.row).append(')')
        if (from.move == PathMove.FALL) logText.append(" landing column ").append(to.column)
    }

    private fun sideBit(dx: Int) = if (dx > 0) RIGHT_BIT else LEFT_BIT

    private fun sideBit(dx: Float) = if (dx > 0f) RIGHT_BIT else LEFT_BIT
}
