package com.megaman.maverick.game.world.collisions

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.world.WorldSystem
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.maverick.game.engine.world.contacts.ContactRuleDispatcher
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.blocks.DrillableBlock
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.state.PlayPhase
import com.megaman.maverick.game.entities.state.PlayPhaseComponent
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.state.Performance
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk

private const val PPM = ConstVals.PPM.toFloat()
private const val RUN_SPEED = 6f
private const val PRESS_SPEED = 10f
private const val FLOOR_CELLS = 6
private const val RUN_SECONDS = 0.5f

private class SeamDeltaSequence(val name: String, val deltas: FloatArray)

private val SEAM_DELTA_SEQUENCES = arrayOf(
    SeamDeltaSequence("30 fps", floatArrayOf(1f / 30f)),
    SeamDeltaSequence("60 fps", floatArrayOf(1f / 60f)),
    SeamDeltaSequence("90 fps", floatArrayOf(1f / 90f)),
    SeamDeltaSequence("mixed", floatArrayOf(1f / 60f, 1f / 30f, 1f / 90f, 1f / 45f, 1f / 60f))
)

private const val SLIDE_SPEED = 4f
private const val SLIDE_SECONDS = 0.4f
private const val JUMP_SECONDS = 0.3f

// Each press moves the body into the wall by less than COVER_TOLERANCE (0.32 px) per step at MEDIUM or faster, like
// the x speed of a wall slide as it decays.
private val SLOW_PRESS_SPEEDS = floatArrayOf(0.1f, 0.5f, 1f)

private enum class SeamBlockKind { DRILLABLE, PLAIN, FILTERS_RUNNER }

private class SeamBlockSpec(val kind: SeamBlockKind, val x: Float, val y: Float)

private fun floorSpecs(drillable: Boolean) = Array<SeamBlockSpec>().apply {
    for (cell in 0 until FLOOR_CELLS)
        add(SeamBlockSpec(if (drillable) SeamBlockKind.DRILLABLE else SeamBlockKind.PLAIN, cell.toFloat(), -1f))
}

private fun wallSpecs(x: Float, vararg kinds: SeamBlockKind) = Array<SeamBlockSpec>().apply {
    for (row in kinds.indices) add(SeamBlockSpec(kinds[row], x, row.toFloat()))
}

private fun wallSpecsTopDown(x: Float, vararg kinds: SeamBlockKind) = wallSpecs(x, *kinds).apply { reverse() }

private class SeamRunner(services: MegaServices) : MegaGameEntity(services), IBodyEntity {

    var speedX = 0f
    var speedY = -PRESS_SPEED * PPM

    override fun init(vararg params: Any) {
        super.init()
        val body = Body(BodyType.DYNAMIC)
        body.setSize(PPM, 1.5f * PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.preProcess.put(ConstKeys.DEFAULT) { body.physics.velocity.set(speedX, speedY) }
        addComponent(BodyComponentCreator.create(this, body))
        addComponent(PlayPhaseComponent(PlayPhase.PRE_PLAY))
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        body.setPosition(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
    }

    override fun getType() = EntityType.SPECIAL
}

private class SeamWorld(
    seamFix: Boolean,
    blocks: Array<SeamBlockSpec>,
    fixedStep: Float = Performance.MEDIUM.fixedStep
) {

    val engine: GameEngine
    val services: MegaServices
    val blocks = Array<Block>()

    init {
        val players = MegaPlayers()
        val gravity = WorldGravity(players)
        val container = SimpleGridWorldContainer(ConstVals.PPM)
        val world = WorldSystem(
            ppm = ConstVals.PPM,
            fixedStep = fixedStep,
            worldContainerSupplier = { container },
            contactListener = ContactRuleDispatcher(
                megaContactRules(players, gravity, GameMode.SINGLE.rules) { _, _ -> false }
            ),
            collisionHandler = MegaCollisionHandler(seamFix = seamFix, worldContainerSupplier = { container }),
            contactFilter = MegaContactFilter()
        )
        engine = GameEngine(Array<GameSystem>().apply { add(world) })
        val camera = OrthographicCamera().apply {
            viewportWidth = 100f * PPM
            viewportHeight = 100f * PPM
        }
        services = testServices(engine = engine, players = players, gravity = gravity, gameCamera = CameraView(camera))
        val texture = mockk<Texture>(relaxed = true)
        every { texture.width } returns 1024
        every { texture.height } returns 1024
        val atlas = mockk<TextureAtlas>()
        every { atlas.findRegion(any()) } returns AtlasRegion(texture, 0, 0, 64, 64)
        every { atlas.findRegion(any(), any()) } returns AtlasRegion(texture, 0, 0, 64, 64)
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        MegaEntityFactory.init(services)
        for (index in 0 until blocks.size) {
            val spec = blocks[index]
            val block = if (spec.kind == SeamBlockKind.DRILLABLE) DrillableBlock(services) else Block(services)
            val spawnProps = props(
                ConstKeys.ID pairTo 100 + index,
                ConstKeys.BOUNDS pairTo GameRectangle(spec.x * PPM, spec.y * PPM, PPM, PPM),
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
            )
            if (spec.kind == SeamBlockKind.FILTERS_RUNNER) spawnProps.put(ConstKeys.BLOCK_FILTERS, "SeamRunner")
            block.spawn(spawnProps) shouldBe true
            this.blocks.add(block)
        }
        engine.update(0f)
    }

    fun move(
        sequence: SeamDeltaSequence,
        start: Vector2,
        speedX: Float,
        speedY: Float,
        seconds: Float
    ): SeamRunner {
        val runner = SeamRunner(services)
        runner.spawn(props(ConstKeys.POSITION pairTo Vector2(start.x * PPM, start.y * PPM))) shouldBe true
        engine.update(0f)
        runner.speedX = speedX * PPM
        runner.speedY = speedY * PPM
        var time = 0f
        var frame = 0
        while (time < seconds) {
            val delta = sequence.deltas[frame % sequence.deltas.size]
            engine.update(delta)
            time += delta
            frame++
        }
        return runner
    }

    fun dispose() {
        engine.reset()
        MegaEntityFactory.reset()
        clearAllMocks(answers = false)
    }

    fun run(sequence: SeamDeltaSequence, toRight: Boolean, path: Array<Vector2>? = null): SeamRunner {
        val runner = SeamRunner(services)
        val startX = if (toRight) 0f else (FLOOR_CELLS - 1f) * PPM
        runner.spawn(props(ConstKeys.POSITION pairTo Vector2(startX, 0f))) shouldBe true
        engine.update(0f)
        runner.speedX = (if (toRight) RUN_SPEED else -RUN_SPEED) * PPM
        var time = 0f
        var frame = 0
        while (time < RUN_SECONDS) {
            val delta = sequence.deltas[frame % sequence.deltas.size]
            engine.update(delta)
            time += delta
            frame++
            path?.add(Vector2(runner.body.getX(), runner.body.getY()))
        }
        return runner
    }
}

class DrillableBlockSeamTest : DescribeSpec({

    var world: SeamWorld? = null

    afterEach {
        world?.dispose()
        world = null
    }

    fun newWorld(seamFix: Boolean, drillable: Boolean) = SeamWorld(seamFix, floorSpecs(drillable)).also { world = it }

    fun newWorld(blocks: Array<SeamBlockSpec>, fixedStep: Float = Performance.MEDIUM.fixedStep) =
        SeamWorld(seamFix = true, blocks = blocks, fixedStep = fixedStep).also { world = it }

    fun slideDownWall(sequence: SeamDeltaSequence, wallOnLeft: Boolean, vararg kinds: SeamBlockKind): SeamRunner {
        val wallX = if (wallOnLeft) 0f else 1f
        val runnerX = if (wallOnLeft) 1f else 0f
        val speedX = if (wallOnLeft) -PRESS_SPEED else PRESS_SPEED
        return newWorld(wallSpecs(wallX, *kinds)).move(sequence, Vector2(runnerX, 2.2f), speedX, -SLIDE_SPEED, SLIDE_SECONDS)
    }

    val frameSlack = SLIDE_SPEED * 2f / 30f
    val drillableWall = arrayOf(SeamBlockKind.DRILLABLE, SeamBlockKind.DRILLABLE, SeamBlockKind.DRILLABLE)

    fun crossedDistance(runner: SeamRunner, toRight: Boolean) =
        if (toRight) runner.body.getMaxX() / PPM - 1f else (FLOOR_CELLS - 1f) - runner.body.getX() / PPM

    describe("a body that runs and presses down across the seams of drillable floor blocks") {
        for (sequence in SEAM_DELTA_SEQUENCES) {
            it("crosses every seam both ways with --seamFix on (${sequence.name})") {
                for (toRight in listOf(true, false)) {
                    val runner = newWorld(seamFix = true, drillable = true).run(sequence, toRight)
                    withClue("toRight=$toRight body=${runner.body.getBounds(GameRectangle())}") {
                        crossedDistance(runner, toRight) shouldBe
                            (RUN_SPEED * RUN_SECONDS plusOrMinus RUN_SPEED * 2f / 30f)
                        runner.body.getY() shouldBe (0f plusOrMinus 0.01f)
                    }
                    world!!.dispose()
                    world = null
                }
            }

            it("catches on a seam with --seamFix off (${sequence.name})") {
                var caught = false
                for (toRight in listOf(true, false)) {
                    val runner = newWorld(seamFix = false, drillable = true).run(sequence, toRight)
                    if (crossedDistance(runner, toRight) < 0.1f) caught = true
                    world!!.dispose()
                    world = null
                }
                caught.shouldBeTrue()
            }
        }

        for (toRight in listOf(true, false)) {
            it("moves as on plain blocks with --seamFix off, and plain blocks ignore --seamFix (toRight=$toRight)") {
                val sequence = SEAM_DELTA_SEQUENCES[3]
                val paths = Array<Array<Vector2>>()
                for ((seamFix, drillable) in listOf(false to true, false to false, true to false)) {
                    val path = Array<Vector2>()
                    newWorld(seamFix, drillable).run(sequence, toRight, path)
                    paths.add(path)
                    world!!.dispose()
                    world = null
                }
                paths[1].size shouldBe paths[0].size
                paths[2].size shouldBe paths[0].size
                for (index in 0 until paths[0].size) {
                    withClue("frame $index") {
                        paths[0][index] shouldBe paths[1][index]
                        paths[2][index] shouldBe paths[1][index]
                    }
                }
            }
        }
    }

    describe("a body that slides or jumps along a wall of drillable blocks with --seamFix on") {
        for (sequence in SEAM_DELTA_SEQUENCES) {
            for (wallOnLeft in listOf(true, false)) {
                it("slides down past each seam (wallOnLeft=$wallOnLeft, ${sequence.name})") {
                    val runner = slideDownWall(sequence, wallOnLeft, *drillableWall)
                    withClue("body=${runner.body.getBounds(GameRectangle())}") {
                        runner.body.getY() / PPM shouldBe
                            ((2.2f - SLIDE_SPEED * SLIDE_SECONDS) plusOrMinus frameSlack)
                        runner.body.getX() / PPM shouldBe ((if (wallOnLeft) 1f else 0f) plusOrMinus 0.01f)
                    }
                }
            }

            it("jumps up past each seam (${sequence.name})") {
                val runner = newWorld(wallSpecs(0f, *drillableWall))
                    .move(sequence, Vector2(1f, 0.2f), -PRESS_SPEED, SLIDE_SPEED, JUMP_SECONDS)
                withClue("body=${runner.body.getBounds(GameRectangle())}") {
                    runner.body.getY() / PPM shouldBe ((0.2f + SLIDE_SPEED * JUMP_SECONDS) plusOrMinus frameSlack)
                    runner.body.getX() / PPM shouldBe (1f plusOrMinus 0.01f)
                }
            }

            it("lands on the top of a ledge when it falls onto the outer corner (${sequence.name})") {
                val ledge = Array<SeamBlockSpec>().apply {
                    for (cell in 0 until 3) add(SeamBlockSpec(SeamBlockKind.DRILLABLE, cell.toFloat(), 0f))
                }
                val runner = newWorld(ledge).move(sequence, Vector2(3.05f, 1.3f), -SLIDE_SPEED, -2f * SLIDE_SPEED, 0.2f)
                withClue("body=${runner.body.getBounds(GameRectangle())}") {
                    runner.body.getY() / PPM shouldBe (1f plusOrMinus 0.01f)
                    (runner.body.getX() / PPM < 2.5f).shouldBeTrue()
                }
            }

            it("slides down past a plain block that covers the top of a drillable block (${sequence.name})") {
                val runner = slideDownWall(
                    sequence, wallOnLeft = true, SeamBlockKind.DRILLABLE, SeamBlockKind.DRILLABLE, SeamBlockKind.PLAIN
                )
                runner.body.getY() / PPM shouldBe ((2.2f - SLIDE_SPEED * SLIDE_SECONDS) plusOrMinus frameSlack)
            }

            it("stands on a drillable block when the block above it lets the body through (${sequence.name})") {
                val wall = wallSpecs(0f, SeamBlockKind.DRILLABLE, SeamBlockKind.DRILLABLE, SeamBlockKind.FILTERS_RUNNER)
                val runner = newWorld(wall).move(sequence, Vector2(1f, 2.02f), -PRESS_SPEED, -SLIDE_SPEED, 0.1f)
                withClue("body=${runner.body.getBounds(GameRectangle())}") {
                    runner.body.getY() / PPM shouldBe (2f plusOrMinus 0.01f)
                }
            }

            it("catches on the open top of the block below a broken middle block (${sequence.name})") {
                val seamWorld = newWorld(wallSpecs(0f, *drillableWall))
                seamWorld.blocks[1].destroy()
                seamWorld.engine.update(0f)
                val runner = seamWorld.move(sequence, Vector2(1f, 2.2f), -PRESS_SPEED, -SLIDE_SPEED, SLIDE_SECONDS)
                withClue("body=${runner.body.getBounds(GameRectangle())}") {
                    runner.body.getY() / PPM shouldBe (1f plusOrMinus 0.01f)
                }
            }
        }
    }
    describe("a body that presses slowly on a wall of drillable blocks with --seamFix on") {
        val sequence = SEAM_DELTA_SEQUENCES[1]
        val drillableKinds = arrayOf(SeamBlockKind.DRILLABLE, SeamBlockKind.DRILLABLE, SeamBlockKind.DRILLABLE)
        for (performance in Performance.entries) {
            for (pressSpeed in SLOW_PRESS_SPEEDS) {
                for (wallOnLeft in listOf(true, false)) {
                    for (topDown in listOf(false, true)) {
                        val case = "wallOnLeft=$wallOnLeft, press=$pressSpeed, topDown=$topDown, $performance"

                        fun wall(x: Float) =
                            if (topDown) wallSpecsTopDown(x, *drillableKinds) else wallSpecs(x, *drillableKinds)

                        it("slides down past each seam ($case)") {
                            val wallX = if (wallOnLeft) 0f else 1f
                            val runnerX = if (wallOnLeft) 1f else 0f
                            val speedX = if (wallOnLeft) -pressSpeed else pressSpeed
                            val runner = newWorld(wall(wallX), performance.fixedStep)
                                .move(sequence, Vector2(runnerX, 2.2f), speedX, -SLIDE_SPEED, SLIDE_SECONDS)
                            withClue("body=${runner.body.getBounds(GameRectangle())}") {
                                runner.body.getY() / PPM shouldBe
                                    ((2.2f - SLIDE_SPEED * SLIDE_SECONDS) plusOrMinus frameSlack)
                                runner.body.getX() / PPM shouldBe (runnerX plusOrMinus 0.01f)
                            }
                        }

                        it("jumps up past each seam ($case)") {
                            val wallX = if (wallOnLeft) 0f else 2f
                            val runnerX = 1f
                            val speedX = if (wallOnLeft) -pressSpeed else pressSpeed
                            val runner = newWorld(wall(wallX), performance.fixedStep)
                                .move(sequence, Vector2(runnerX, 0.2f), speedX, SLIDE_SPEED, JUMP_SECONDS)
                            withClue("body=${runner.body.getBounds(GameRectangle())}") {
                                runner.body.getY() / PPM shouldBe
                                    ((0.2f + SLIDE_SPEED * JUMP_SECONDS) plusOrMinus frameSlack)
                                runner.body.getX() / PPM shouldBe (runnerX plusOrMinus 0.01f)
                            }
                        }
                    }
                }
            }
        }
    }
})
