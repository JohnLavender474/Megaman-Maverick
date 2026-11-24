package com.megaman.maverick.game.players.bots

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.input.InputFrame
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.controllers.MegaControllerButton
import com.megaman.maverick.game.pathfinding.ground.GroundGraph
import com.megaman.maverick.game.pathfinding.ground.GroundLink
import com.megaman.maverick.game.pathfinding.ground.GroundLinkKind
import com.megaman.maverick.game.pathfinding.ground.GroundPath
import kotlin.math.abs

interface PathBrainContext {

    val paused: Boolean
    val botLive: Boolean
    val leaderLive: Boolean
    val botOnGround: Boolean
    val path: GroundPath?

    fun botFeet(out: Vector2): Vector2
}

class PathBrain(private val context: PathBrainContext) : BotBrain {

    companion object {
        const val TAG = "PathBrain"
        const val LINK_TIME_BASE = 1f
        const val LINK_TIME_PER_ROW = 0.1f
        const val POSITION_JUMP_DISTANCE = 4f
        const val ROW_EPSILON = 0.25f
        const val LANDING_STEER_DISTANCE = 0.25f

        private val LEFT_BIT = 1L shl MegaControllerButton.LEFT.index
        private val RIGHT_BIT = 1L shl MegaControllerButton.RIGHT.index
    }

    var currentLink: GroundLink? = null
        private set

    private var linkGraph: GroundGraph? = null
    private var linkTime = 0f
    private var waitingForSearch = false
    private var searchCountAtWait = 0
    private val feet = Vector2()
    private val lastFeet = Vector2()
    private var hasLastFeet = false

    override fun reset() {
        dropLink()
        hasLastFeet = false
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
        val graph = path?.graph
        if (path == null || graph == null) {
            dropLink()
            return 0L
        }
        if (waitingForSearch) {
            if (path.searchCount == searchCountAtWait) return 0L
            waitingForSearch = false
        }
        if (linkGraph !== graph) dropLink()

        updateLink(path, graph, standingNode(graph))
        // TODO: test line of sight to P1 with WorldQuery when no path reaches P1 (178d)
        val link = currentLink ?: return 0L

        linkTime += delta
        if (linkTime > timeLimit(graph, link)) {
            dropLink()
            waitForNewSearch()
            return 0L
        }
        return heldFor(graph, link)
    }

    private fun updateLink(path: GroundPath, graph: GroundGraph, node: Int) {
        val link = currentLink
        if (link != null && node != GroundGraph.NO_NODE) {
            if (node == link.to) setLink(graph, linkFrom(path, node))
            else if (node != link.from) dropLink()
        }
        if (currentLink != null || !context.botOnGround) return

        // TODO: read threats near the path from BotView before the bot takes a link (178d)
        val next = if (node == GroundGraph.NO_NODE) {
            if (path.links.isEmpty) null else path.links.first()
        } else linkFrom(path, node)
        setLink(graph, next)
    }

    private fun linkFrom(path: GroundPath, node: Int): GroundLink? {
        for (i in 0 until path.links.size) if (path.links[i].from == node) return path.links[i]
        return null
    }

    private fun setLink(graph: GroundGraph, link: GroundLink?) {
        currentLink = link
        linkGraph = if (link == null) null else graph
        linkTime = 0f
    }

    private fun dropLink() {
        currentLink = null
        linkGraph = null
        linkTime = 0f
    }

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

    private fun timeLimit(graph: GroundGraph, link: GroundLink) =
        LINK_TIME_BASE + abs(graph.nodeY(link.from) - graph.nodeY(link.to)) * LINK_TIME_PER_ROW

    private fun heldFor(graph: GroundGraph, link: GroundLink): Long {
        val fromX = graph.nodeX(link.from)
        return when (link.kind) {
            GroundLinkKind.WALK -> sideBit(graph.nodeX(link.to) - fromX)
            GroundLinkKind.FALL -> {
                // TODO: check the landing area with WorldQuery before the bot walks off a ledge (178d)
                if (context.botOnGround) return sideBit(link.landingColumn - fromX)
                val dx = (link.landingColumn + 0.5f) * graph.cellSize - feet.x
                if (abs(dx) <= LANDING_STEER_DISTANCE * ConstVals.PPM) 0L else sideBit(dx)
            }
        }
    }

    private fun sideBit(dx: Int) = if (dx > 0) RIGHT_BIT else LEFT_BIT

    private fun sideBit(dx: Float) = if (dx > 0f) RIGHT_BIT else LEFT_BIT
}
