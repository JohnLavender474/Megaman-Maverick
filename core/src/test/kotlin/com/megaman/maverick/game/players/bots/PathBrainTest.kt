package com.megaman.maverick.game.players.bots

import com.badlogic.gdx.maps.MapLayer
import com.badlogic.gdx.maps.MapLayers
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.entities.GameEntity
import com.maverick.game.engine.input.InputFrameBuilder
import com.maverick.game.engine.pathfinding.PathMove
import com.maverick.game.engine.pathfinding.PathResult
import com.maverick.game.engine.pathfinding.PathfindingComponent
import com.maverick.game.engine.pathfinding.SimplePathfindingSystem
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.controllers.MegaControllerButton
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.pathfinding.ground.GroundGraph
import com.megaman.maverick.game.pathfinding.ground.GroundGraphBuilder
import com.megaman.maverick.game.pathfinding.ground.GroundPathStrategy
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

private val CELL = ConstVals.PPM.toFloat()
private val LEFT = 1L shl MegaControllerButton.LEFT.index
private val RIGHT = 1L shl MegaControllerButton.RIGHT.index
private const val STEP = 1f / 60f

private fun graph(vararg rowsTopFirst: String): GroundGraph {
    val layers = MapLayers()
    val blocks = MapLayer()
    blocks.name = ConstKeys.BLOCKS
    layers.add(blocks)
    val height = rowsTopFirst.size
    rowsTopFirst.forEachIndexed { index, row ->
        val y = height - 1 - index
        row.forEachIndexed { x, char ->
            if (char != '#') return@forEachIndexed
            val block = RectangleMapObject(x * CELL, y * CELL, CELL, CELL)
            block.name = null
            blocks.objects.add(block)
        }
    }
    return GroundGraphBuilder.build(
        layers, rowsTopFirst[0].length, height, CELL, MegamanValues.GROUND_MOVE_PROFILE
    )
}

private class SearchEntity(engine: GameEngine) : GameEntity(engine) {
    override fun onSpawn(spawnProps: Properties) {}

    override fun onDestroy() {}
}

private data class LinkView(val move: PathMove, val fromColumn: Int, val fromRow: Int, val toColumn: Int, val toRow: Int)

private fun PathBrain.link(): LinkView? {
    if (!hasLink) return null
    val start = currentLinkStart
    val end = currentLinkEnd
    return LinkView(start.move, start.column, start.row, end.column, end.row)
}

private class FakePathBrainContext(override val graph: GroundGraph?) : PathBrainContext {
    override var paused = false
    override var botLive = true
    override var leaderLive = true
    override var botOnGround = true
    override var path: PathResult? = null
    override var leaderExitSide: Direction? = null

    val feet = Vector2()
    val leaderFeet = Vector2()
    private var searching = false
    private val component = PathfindingComponent(
        strategy = GroundPathStrategy(graphSupplier = { graph }, from = { feet }, to = { leaderFeet }),
        consumer = {},
        doUpdate = { searching }
    )
    private val engine = GameEngine()

    init {
        val system = SimplePathfindingSystem()
        system.on = true
        engine.systems.add(system)
        val entity = SearchEntity(engine)
        entity.addComponent(component)
        engine.spawn(entity)
        engine.update(0f)
    }

    override fun botFeet(out: Vector2): Vector2 = out.set(feet)

    fun search() {
        searching = true
        engine.update(1f)
        searching = false
        path = component.result
    }

    fun place(feetX: Float, feetY: Float, onGround: Boolean = true) {
        feet.set(feetX * CELL, feetY * CELL)
        botOnGround = onGround
    }
}

private class PathBrainRig(vararg rowsTopFirst: String) {
    val graph = graph(*rowsTopFirst)
    val context = FakePathBrainContext(graph)
    val brain = PathBrain(context)
    private val leaderFrame = InputFrameBuilder(MegaControllerButton.entries).build(0L)

    fun held(delta: Float = STEP) = brain.held(leaderFrame, delta)

    fun start(botX: Float, botY: Float, leaderX: Float, leaderY: Float) {
        context.place(botX, botY)
        context.leaderFeet.set(leaderX * CELL, leaderY * CELL)
        context.search()
    }
}

private fun flatRig() = PathBrainRig("......", "......", "......", "######").also { it.start(0.5f, 1f, 4.5f, 1f) }

private fun dropRig() = PathBrainRig("......", "......", "......", "###...", "######").also {
    it.start(2.5f, 2f, 5.5f, 1f)
}

class PathBrainTest : DescribeSpec({

    describe("PathBrain") {

        it("holds nothing with no path") {
            val rig = PathBrainRig("......", "######")
            rig.context.place(0.5f, 1f)
            rig.held() shouldBe 0L
            rig.brain.link().shouldBeNull()
        }

        it("holds nothing when the bot is already on the node of P1") {
            val rig = PathBrainRig("......", "......", "######").also { it.start(2.5f, 1f, 2.5f, 1f) }
            rig.held() shouldBe 0L
            rig.brain.link().shouldBeNull()
        }

        it("pushes to the side exit of P1 when the bot is on the node of P1") {
            val rig = PathBrainRig("......", "......", "######").also { it.start(5.2f, 1f, 5.5f, 1f) }
            rig.context.leaderExitSide = Direction.RIGHT
            rig.held() shouldBe RIGHT
            rig.brain.link().shouldBeNull()

            rig.context.leaderExitSide = null
            rig.held() shouldBe 0L
        }

        it("pushes left to a left exit") {
            val rig = PathBrainRig("......", "......", "######").also { it.start(0.8f, 1f, 0.5f, 1f) }
            rig.context.leaderExitSide = Direction.LEFT
            rig.held() shouldBe LEFT
        }

        it("does not push when P1 is out of reach and the bot stands under P1") {
            val rig = PathBrainRig("......", "...###", "......", "######").also { it.start(4.5f, 1f, 4.5f, 3f) }
            rig.context.leaderExitSide = Direction.RIGHT
            rig.held() shouldBe 0L
        }

        it("does not push in the air on the node of P1") {
            val rig = PathBrainRig("......", "......", "######").also { it.start(5.2f, 1f, 5.5f, 1f) }
            rig.context.leaderExitSide = Direction.RIGHT
            rig.context.place(5.2f, 1f, onGround = false)
            rig.held() shouldBe 0L
        }

        it("follows a link and does not push while P1 waits at an exit away from the bot") {
            val rig = PathBrainRig("......", "......", "######").also { it.start(0.5f, 1f, 5.5f, 1f) }
            rig.context.leaderExitSide = Direction.LEFT
            rig.held() shouldBe RIGHT
            rig.brain.link().shouldNotBeNull().move shouldBe PathMove.WALK
        }

        it("does not push while paused") {
            val rig = PathBrainRig("......", "......", "######").also { it.start(5.2f, 1f, 5.5f, 1f) }
            rig.context.leaderExitSide = Direction.RIGHT
            rig.context.paused = true
            rig.held() shouldBe 0L
        }

        it("fails fast on an exit that is not a left or right edge") {
            val rig = PathBrainRig("......", "......", "######").also { it.start(5.2f, 1f, 5.5f, 1f) }
            rig.context.leaderExitSide = Direction.UP
            shouldThrow<IllegalStateException> { rig.held() }
        }

        it("walks toward the target of a WALK link and advances on the target node") {
            val rig = flatRig()
            rig.held() shouldBe RIGHT
            val first = rig.brain.link().shouldNotBeNull()
            first.move shouldBe PathMove.WALK
            first.toColumn shouldBe 1

            rig.context.place(1.5f, 1f)
            rig.held() shouldBe RIGHT
            rig.brain.link().shouldNotBeNull().toColumn shouldBe 2
        }

        it("walks left when P1 is on the left") {
            val rig = PathBrainRig("......", "......", "######").also { it.start(4.5f, 1f, 0.5f, 1f) }
            rig.held() shouldBe LEFT
        }

        it("stops at the end of the path") {
            val rig = flatRig()
            rig.held()
            rig.context.place(4.5f, 1f)
            rig.held() shouldBe 0L
            rig.brain.link().shouldBeNull()
        }

        it("walks off the ledge of a FALL link and steers to the landing column in the air") {
            val rig = dropRig()
            rig.held() shouldBe RIGHT
            val fall = rig.brain.link().shouldNotBeNull()
            fall.move shouldBe PathMove.FALL
            fall.toColumn shouldBe 3

            rig.context.place(3.2f, 1.6f, onGround = false)
            rig.held() shouldBe RIGHT
            rig.context.place(3.45f, 1.4f, onGround = false)
            rig.held() shouldBe 0L
            rig.context.place(3.9f, 1.2f, onGround = false)
            rig.held() shouldBe LEFT
            rig.brain.link() shouldBe fall

            rig.context.place(3.5f, 1f)
            rig.held() shouldBe RIGHT
            rig.brain.link().shouldNotBeNull().move shouldBe PathMove.WALK
        }

        it("gives up a link after the time limit and waits for a new path") {
            val rig = flatRig()
            rig.held() shouldBe RIGHT
            val limit = PathBrain.LINK_TIME_BASE
            rig.held(limit / 2f) shouldBe RIGHT
            rig.held(limit) shouldBe 0L
            rig.brain.link().shouldBeNull()
            rig.held() shouldBe 0L

            rig.context.search()
            rig.held() shouldBe RIGHT
        }

        it("gives a FALL link more time for each row of the drop") {
            val rig = PathBrainRig("......", "......", "......", "###...", "......", "......", "######")
            rig.start(2.5f, 4f, 5.5f, 1f)
            rig.held() shouldBe RIGHT
            rig.brain.link().shouldNotBeNull().move shouldBe PathMove.FALL
            rig.held(PathBrain.LINK_TIME_BASE + PathBrain.LINK_TIME_PER_ROW) shouldBe RIGHT
            rig.held(PathBrain.LINK_TIME_PER_ROW * 3f) shouldBe 0L
        }

        it("drops the link on a reset and waits for a new path") {
            val rig = flatRig()
            rig.held() shouldBe RIGHT
            rig.brain.reset()
            rig.brain.link().shouldBeNull()
            rig.held() shouldBe 0L

            rig.context.search()
            rig.held() shouldBe RIGHT
        }

        it("resets on a position jump of the bot") {
            val rig = flatRig()
            rig.held() shouldBe RIGHT
            rig.context.place(0.5f + PathBrain.POSITION_JUMP_DISTANCE + 0.5f, 1f)
            rig.held() shouldBe 0L
            rig.brain.link().shouldBeNull()
        }

        it("does not reset on a normal step") {
            val rig = flatRig()
            rig.held() shouldBe RIGHT
            rig.context.place(0.7f, 1f)
            rig.held() shouldBe RIGHT
        }

        it("resets while the bot is not live, and after its respawn waits for a new path") {
            val rig = flatRig()
            rig.held() shouldBe RIGHT
            rig.context.botLive = false
            rig.held() shouldBe 0L
            rig.brain.link().shouldBeNull()
            rig.context.botLive = true
            rig.held() shouldBe 0L

            rig.context.search()
            rig.held() shouldBe RIGHT
        }

        it("resets while P1 is not live") {
            val rig = flatRig()
            rig.held() shouldBe RIGHT
            rig.context.leaderLive = false
            rig.held() shouldBe 0L
            rig.brain.link().shouldBeNull()
        }

        it("holds nothing while paused and does not count the paused time") {
            val rig = flatRig()
            rig.held() shouldBe RIGHT
            val link = rig.brain.link().shouldNotBeNull()
            rig.context.paused = true
            rig.held(PathBrain.LINK_TIME_BASE * 2f) shouldBe 0L
            rig.brain.link() shouldBe link
            rig.context.paused = false
            rig.held() shouldBe RIGHT
            rig.brain.link() shouldBe link
        }

        it("on ground but on no node, takes no link whose start is away from the bot") {
            val rig = PathBrainRig("......", "......", "......", "######").also { it.start(0.5f, 1f, 5.5f, 1f) }
            rig.context.place(3.5f, 2.5f)
            rig.held() shouldBe 0L
            rig.brain.link().shouldBeNull()
        }

        it("on ground but on no node, takes the first link when its start is in the bot's column within one row") {
            val rig = PathBrainRig("......", "......", "......", "######").also { it.start(0.5f, 1f, 5.5f, 1f) }
            rig.context.place(0.5f, 2f)
            rig.held() shouldBe RIGHT
            rig.brain.link().shouldNotBeNull().fromColumn shouldBe 0
        }

        it("drops the link when the bot lands on a node off the link") {
            val rig = flatRig()
            rig.held() shouldBe RIGHT
            rig.context.place(3.5f, 1f)
            rig.held() shouldBe RIGHT
            rig.brain.link().shouldNotBeNull().fromColumn shouldBe 3
        }
    }
})
