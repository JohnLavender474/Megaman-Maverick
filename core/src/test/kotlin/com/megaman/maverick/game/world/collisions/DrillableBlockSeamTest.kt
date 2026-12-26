package com.megaman.maverick.game.world.collisions

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.world.WorldSystem
import com.maverick.game.engine.world.WorldWrap
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.container.IWorldContainer
import com.maverick.game.engine.world.container.LooseQuadtreeWorldContainer
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.maverick.game.engine.world.contacts.ContactRuleDispatcher
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.DELTA_SEQUENCES
import com.megaman.maverick.game.DeltaSequence
import com.megaman.maverick.game.DeltaSequenceStepper
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.blocks.DrillableBlock
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.enemies.stubDrillTankRegions
import com.megaman.maverick.game.entities.state.PlayPhase
import com.megaman.maverick.game.entities.state.PlayPhaseComponent
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.state.Performance
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.addBlockFilter
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.clearAllMocks

private const val PPM = ConstVals.PPM.toFloat()
private const val RUN_SPEED = 6f
private const val PRESS_SPEED = 10f
private const val FLOOR_CELLS = 6
private const val RUN_SECONDS = 0.5f
private const val SLIDE_SPEED = 4f
private const val SLIDE_SECONDS = 0.4f
private const val JUMP_SECONDS = 0.3f

private val PRESS_SPEEDS_BELOW_COVER_TOLERANCE = floatArrayOf(0.1f, 0.5f, 1f)

private enum class SeamBlockKind { DRILLABLE, PLAIN, FILTERS_RUNNER }

private enum class SeamContainer {
    GRID,
    QUADTREE;

    /** The quadtree is made like that of `MegaLevelScreen` for a 16 by 16 tile world, so its depth is 4. */
    fun create(): IWorldContainer = when (this) {
        GRID -> SimpleGridWorldContainer(ConstVals.PPM)
        QUADTREE -> LooseQuadtreeWorldContainer(
            ppm = ConstVals.PPM,
            worldMinX = -4f * ConstVals.PPM,
            worldMinY = -4f * ConstVals.PPM,
            worldMaxX = 12f * ConstVals.PPM,
            worldMaxY = 12f * ConstVals.PPM,
            maxDepth = 4,
            loosenessFactor = 1.5f
        )
    }
}

private class SeamBlockSpec(val kind: SeamBlockKind, val x: Float, val y: Float)

private fun floorSpecs(usesDrillableBlocks: Boolean) = Array<SeamBlockSpec>().apply {
    for (cell in 0 until FLOOR_CELLS)
        add(
            SeamBlockSpec(
                kind = if (usesDrillableBlocks) SeamBlockKind.DRILLABLE else SeamBlockKind.PLAIN,
                x = cell.toFloat(),
                y = -1f
            )
        )
}

private fun wallSpecs(x: Float, vararg kinds: SeamBlockKind) = Array<SeamBlockSpec>().apply {
    for (row in kinds.indices) add(
        SeamBlockSpec(
            kind = kinds[row],
            x = x,
            y = row.toFloat()
        )
    )
}

private fun wallSpecsTopDown(x: Float, vararg kinds: SeamBlockKind) = wallSpecs(x, *kinds).apply { reverse() }

private class SeamRunner(services: MegaServices) : MegaGameEntity(services), IBodyEntity {

    companion object {
        const val TAG = "SeamRunner"
    }

    var speedX = 0f
    var speedY = -PRESS_SPEED * PPM
    var blockFilter: ((IGameEntity, IGameEntity) -> Boolean)? = null

    override fun init(vararg params: Any) {
        super.init()
        val body = Body(BodyType.DYNAMIC)
        body.setSize(
            width = PPM,
            height = 1.5f * PPM
        )
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.preProcess.put(ConstKeys.DEFAULT) { body.physics.velocity.set(speedX, speedY) }
        addComponent(BodyComponentCreator.create(this, body))
        addComponent(PlayPhaseComponent(PlayPhase.PRE_PLAY))
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        body.setPosition(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        blockFilter?.let { body.addBlockFilter(it) }
    }

    override fun getType() = EntityType.SPECIAL
}

private class SeamWorld(
    blocks: Array<SeamBlockSpec>,
    fixedStep: Float = Performance.MEDIUM.fixedStep,
    containerKind: SeamContainer = SeamContainer.GRID,
    wrapsAtCells: Int? = null
) {

    val engine: GameEngine
    val services: MegaServices
    val blocks = Array<Block>()

    init {
        val players = MegaPlayers()
        val gravity = WorldGravity(players)
        val container = containerKind.create()
        val world = WorldSystem(
            ppm = ConstVals.PPM,
            fixedStep = fixedStep,
            worldContainerSupplier = { container },
            contactListener = ContactRuleDispatcher(
                megaContactRules(
                    players = players,
                    gravity = gravity,
                    rules = GameMode.SINGLE.rules
                ) { _, _ -> false }
            ),
            collisionHandler = MegaCollisionHandler { container },
            contactFilter = MegaContactFilter()
        )
        if (wrapsAtCells != null) world.wrap = WorldWrap(
            region = { out ->
                out.set(
                    x = 0f,
                    y = 0f,
                    width = wrapsAtCells * PPM,
                    height = 100f * PPM
                )
            },
            wraps = { entity -> entity is SeamRunner },
            maxWraps = { WorldWrap.UNLIMITED_WRAPS }
        )
        engine = GameEngine(Array<GameSystem>().apply { add(world) })
        val camera = OrthographicCamera().apply {
            viewportWidth = 100f * PPM
            viewportHeight = 100f * PPM
        }
        services = testServices(
            engine = engine,
            players = players,
            gravity = gravity,
            gameCamera = CameraView(camera)
        )
        services.stubDrillTankRegions()
        MegaEntityFactory.init(services)
        for (index in 0 until blocks.size) {
            val spec = blocks[index]
            val block = if (spec.kind == SeamBlockKind.DRILLABLE) DrillableBlock(services) else Block(services)
            val spawnProps = props(
                ConstKeys.ID pairTo 100 + index,
                ConstKeys.BOUNDS pairTo GameRectangle(
                    x = spec.x * PPM,
                    y = spec.y * PPM,
                    width = PPM,
                    height = PPM
                ),
                ConstKeys.CULL_OUT_OF_BOUNDS pairTo false
            )
            if (spec.kind == SeamBlockKind.FILTERS_RUNNER) spawnProps.put(
                key = ConstKeys.BLOCK_FILTERS,
                value = SeamRunner.TAG
            )
            block.spawn(spawnProps) shouldBe true
            this.blocks.add(block)
        }
        engine.update(0f)
    }

    fun move(
        sequence: DeltaSequence,
        start: Vector2,
        speedX: Float,
        speedY: Float,
        seconds: Float,
        blockFilter: ((IGameEntity, IGameEntity) -> Boolean)? = null
    ): SeamRunner {
        val runner = SeamRunner(services)
        runner.blockFilter = blockFilter
        runner.spawn(props(ConstKeys.POSITION pairTo Vector2(start.x * PPM, start.y * PPM))) shouldBe true
        engine.update(0f)
        runner.speedX = speedX * PPM
        runner.speedY = speedY * PPM
        val stepper = DeltaSequenceStepper(engine)
        while (stepper.time < seconds) stepper.step(sequence)
        return runner
    }

    fun dispose() {
        engine.reset()
        MegaEntityFactory.reset()
        clearAllMocks(answers = false)
    }

    fun run(sequence: DeltaSequence, toRight: Boolean) = move(
        sequence = sequence,
        start = Vector2(if (toRight) 0f else FLOOR_CELLS - 1f, 0f),
        speedX = if (toRight) RUN_SPEED else -RUN_SPEED,
        speedY = -PRESS_SPEED,
        seconds = RUN_SECONDS
    )
}

class DrillableBlockSeamTest : DescribeSpec({

    var world: SeamWorld? = null

    afterEach {
        world?.dispose()
        world = null
    }

    fun newWorld(usesDrillableBlocks: Boolean, container: SeamContainer = SeamContainer.GRID) =
        SeamWorld(
            blocks = floorSpecs(usesDrillableBlocks),
            containerKind = container
        ).also { world = it }

    fun newWorld(
        blocks: Array<SeamBlockSpec>,
        fixedStep: Float = Performance.MEDIUM.fixedStep,
        container: SeamContainer = SeamContainer.GRID,
        wrapsAtCells: Int? = null
    ) = SeamWorld(
        blocks = blocks,
        fixedStep = fixedStep,
        containerKind = container,
        wrapsAtCells = wrapsAtCells
    ).also { world = it }

    fun slideDownWall(sequence: DeltaSequence, wallOnLeft: Boolean, vararg kinds: SeamBlockKind): SeamRunner {
        val wallX = if (wallOnLeft) 0f else 1f
        val runnerX = if (wallOnLeft) 1f else 0f
        val speedX = if (wallOnLeft) -PRESS_SPEED else PRESS_SPEED
        return newWorld(wallSpecs(wallX, *kinds)).move(
            sequence = sequence,
            start = Vector2(runnerX, 2.2f),
            speedX = speedX,
            speedY = -SLIDE_SPEED,
            seconds = SLIDE_SECONDS
        )
    }

    val frameSlack = SLIDE_SPEED * 2f / 30f
    val drillableWall = arrayOf(SeamBlockKind.DRILLABLE, SeamBlockKind.DRILLABLE, SeamBlockKind.DRILLABLE)

    fun crossedDistance(runner: SeamRunner, toRight: Boolean) =
        if (toRight) runner.body.getMaxX() / PPM - 1f else (FLOOR_CELLS - 1f) - runner.body.getX() / PPM

    fun crossesEverySeamOfDrillableFloor(sequence: DeltaSequence, container: SeamContainer) {
        for (toRight in listOf(true, false)) {
            val runner = newWorld(
                usesDrillableBlocks = true,
                container = container
            ).run(
                sequence = sequence,
                toRight = toRight
            )
            withClue("toRight=$toRight body=${runner.body.getBounds(GameRectangle())}") {
                crossedDistance(
                    runner = runner,
                    toRight = toRight
                ) shouldBe (RUN_SPEED * RUN_SECONDS plusOrMinus RUN_SPEED * 2f / 30f)
                runner.body.getY() shouldBe (0f plusOrMinus 0.01f)
            }
            world!!.dispose()
            world = null
        }
    }

    describe("a body that runs and presses down across the seams of a floor of blocks") {
        for (sequence in DELTA_SEQUENCES) {
            it("crosses every seam of drillable blocks both ways (${sequence.name})") {
                crossesEverySeamOfDrillableFloor(
                    sequence = sequence,
                    container = SeamContainer.GRID
                )
            }

            it("still catches on a seam of plain blocks: the fix is only for drillable blocks (${sequence.name})") {
                var caughtOnSeam = false
                for (toRight in listOf(true, false)) {
                    val runner = newWorld(usesDrillableBlocks = false).run(
                        sequence = sequence,
                        toRight = toRight
                    )
                    val distance = crossedDistance(
                        runner = runner,
                        toRight = toRight
                    )
                    if (distance < 0.1f) caughtOnSeam = true
                    world!!.dispose()
                    world = null
                }
                caughtOnSeam.shouldBeTrue()
            }
        }
    }

    describe("a body that slides or jumps along a wall of drillable blocks") {
        for (sequence in DELTA_SEQUENCES) {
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
                    .move(
                        sequence = sequence,
                        start = Vector2(1f, 0.2f),
                        speedX = -PRESS_SPEED,
                        speedY = SLIDE_SPEED,
                        seconds = JUMP_SECONDS
                    )
                withClue("body=${runner.body.getBounds(GameRectangle())}") {
                    runner.body.getY() / PPM shouldBe ((0.2f + SLIDE_SPEED * JUMP_SECONDS) plusOrMinus frameSlack)
                    runner.body.getX() / PPM shouldBe (1f plusOrMinus 0.01f)
                }
            }

            it("lands on the top of a ledge when it falls onto the outer corner (${sequence.name})") {
                val ledge = Array<SeamBlockSpec>().apply {
                    for (cell in 0 until 3) add(
                        SeamBlockSpec(
                            kind = SeamBlockKind.DRILLABLE,
                            x = cell.toFloat(),
                            y = 0f
                        )
                    )
                }
                val runner = newWorld(ledge).move(
                    sequence = sequence,
                    start = Vector2(3.05f, 1.3f),
                    speedX = -SLIDE_SPEED,
                    speedY = -2f * SLIDE_SPEED,
                    seconds = 0.2f
                )
                withClue("body=${runner.body.getBounds(GameRectangle())}") {
                    runner.body.getY() / PPM shouldBe (1f plusOrMinus 0.01f)
                    (runner.body.getX() / PPM < 2.5f).shouldBeTrue()
                }
            }

            it("bumps its head when a diagonal jump reaches the ledge underside before its side (${sequence.name})") {
                val ledge = Array<SeamBlockSpec>().apply {
                    for (cell in 0 until 3) add(
                        SeamBlockSpec(
                            kind = SeamBlockKind.DRILLABLE,
                            x = cell.toFloat(),
                            y = 2f
                        )
                    )
                }
                val runner = newWorld(ledge).move(
                    sequence = sequence,
                    start = Vector2(3.416f, 0.308f),
                    speedX = -2f * SLIDE_SPEED,
                    speedY = SLIDE_SPEED,
                    seconds = 0.1f
                )
                withClue("body=${runner.body.getBounds(GameRectangle())}") {
                    runner.body.getMaxY() / PPM shouldBe (2f plusOrMinus 0.01f)
                    (runner.body.getX() / PPM < 3f).shouldBeTrue()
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
                val runner = newWorld(wall).move(
                    sequence = sequence,
                    start = Vector2(1f, 2.02f),
                    speedX = -PRESS_SPEED,
                    speedY = -SLIDE_SPEED,
                    seconds = 0.1f
                )
                withClue("body=${runner.body.getBounds(GameRectangle())}") {
                    runner.body.getY() / PPM shouldBe (2f plusOrMinus 0.01f)
                }
            }

            it("stands on a drillable block when the body itself lets the block above through (${sequence.name})") {
                val wall = wallSpecs(0f, SeamBlockKind.DRILLABLE, SeamBlockKind.DRILLABLE, SeamBlockKind.PLAIN)
                val runner = newWorld(wall).move(
                    sequence = sequence,
                    start = Vector2(1f, 2.02f),
                    speedX = -PRESS_SPEED,
                    speedY = -SLIDE_SPEED,
                    seconds = 0.1f,
                    blockFilter = { block, _ -> (block as IBodyEntity).body.getY() >= 2f * PPM }
                )
                withClue("body=${runner.body.getBounds(GameRectangle())}") {
                    runner.body.getY() / PPM shouldBe (2f plusOrMinus 0.01f)
                }
            }

            it("catches on the open top of the block below a broken middle block (${sequence.name})") {
                val seamWorld = newWorld(wallSpecs(0f, *drillableWall))
                seamWorld.blocks[1].destroy()
                seamWorld.engine.update(0f)
                val runner = seamWorld.move(
                    sequence = sequence,
                    start = Vector2(1f, 2.2f),
                    speedX = -PRESS_SPEED,
                    speedY = -SLIDE_SPEED,
                    seconds = SLIDE_SECONDS
                )
                withClue("body=${runner.body.getBounds(GameRectangle())}") {
                    runner.body.getY() / PPM shouldBe (1f plusOrMinus 0.01f)
                }
            }
        }
    }

    describe("a body that presses slowly on a wall of drillable blocks") {
        val sequence = DELTA_SEQUENCES[1]
        for (performance in Performance.entries) {
            for (pressSpeed in PRESS_SPEEDS_BELOW_COVER_TOLERANCE) {
                for (wallOnLeft in listOf(true, false)) {
                    for (blocksAddedTopDown in listOf(false, true)) {
                        val case = "wallOnLeft=$wallOnLeft, press=$pressSpeed, " +
                            "blocksAddedTopDown=$blocksAddedTopDown, $performance"

                        fun wall(x: Float) =
                            if (blocksAddedTopDown) wallSpecsTopDown(x, *drillableWall)
                            else wallSpecs(x, *drillableWall)

                        it("slides down past each seam ($case)") {
                            val wallX = if (wallOnLeft) 0f else 1f
                            val runnerX = if (wallOnLeft) 1f else 0f
                            val speedX = if (wallOnLeft) -pressSpeed else pressSpeed
                            val runner = newWorld(
                                blocks = wall(wallX),
                                fixedStep = performance.fixedStep
                            ).move(
                                sequence = sequence,
                                start = Vector2(runnerX, 2.2f),
                                speedX = speedX,
                                speedY = -SLIDE_SPEED,
                                seconds = SLIDE_SECONDS
                            )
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
                            val runner = newWorld(
                                blocks = wall(wallX),
                                fixedStep = performance.fixedStep
                            ).move(
                                sequence = sequence,
                                start = Vector2(runnerX, 0.2f),
                                speedX = speedX,
                                speedY = SLIDE_SPEED,
                                seconds = JUMP_SECONDS
                            )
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

    describe("a body on the loose quadtree world container of the levels") {
        val container = SeamContainer.QUADTREE

        for (sequence in DELTA_SEQUENCES) {
            it("crosses every seam of a drillable floor both ways (${sequence.name})") {
                crossesEverySeamOfDrillableFloor(
                    sequence = sequence,
                    container = container
                )
            }

            for (blocksAddedTopDown in listOf(false, true)) {
                fun wall(x: Float) =
                    if (blocksAddedTopDown) wallSpecsTopDown(x, *drillableWall) else wallSpecs(x, *drillableWall)

                it("jumps up past each seam of a wall (blocksAddedTopDown=$blocksAddedTopDown, ${sequence.name})") {
                    val runner = newWorld(
                        blocks = wall(0f),
                        container = container
                    ).move(
                        sequence = sequence,
                        start = Vector2(1f, 0.2f),
                        speedX = -PRESS_SPEED,
                        speedY = SLIDE_SPEED,
                        seconds = JUMP_SECONDS
                    )
                    withClue("body=${runner.body.getBounds(GameRectangle())}") {
                        runner.body.getY() / PPM shouldBe ((0.2f + SLIDE_SPEED * JUMP_SECONDS) plusOrMinus frameSlack)
                        runner.body.getX() / PPM shouldBe (1f plusOrMinus 0.01f)
                    }
                }
            }
        }
    }

    describe("a body in a world that wraps at the edge of a room of six tiles") {
        for (sequence in DELTA_SEQUENCES) {
            it("runs over the edge and across the seams of a drillable floor (${sequence.name})") {
                val runner = newWorld(
                    blocks = floorSpecs(usesDrillableBlocks = true),
                    wrapsAtCells = FLOOR_CELLS
                ).move(
                    sequence = sequence,
                    start = Vector2(0.5f, 0f),
                    speedX = -RUN_SPEED,
                    speedY = -PRESS_SPEED,
                    seconds = RUN_SECONDS
                )
                withClue("body=${runner.body.getBounds(GameRectangle())}") {
                    runner.body.getY() shouldBe (0f plusOrMinus 0.01f)
                    runner.body.getX() / PPM shouldBe
                        ((0.5f - RUN_SPEED * RUN_SECONDS + FLOOR_CELLS) plusOrMinus RUN_SPEED * 2f / 30f)
                }
            }

            for (toRight in listOf(true, false)) {
                it("slides down a drillable wall across the edge (toRight=$toRight, ${sequence.name})") {
                    val lastCell = FLOOR_CELLS - 1f
                    val runnerX = if (toRight) lastCell else 0f
                    val runner = newWorld(
                        blocks = wallSpecs(if (toRight) 0f else lastCell, *drillableWall),
                        wrapsAtCells = FLOOR_CELLS
                    ).move(
                        sequence = sequence,
                        start = Vector2(runnerX, 2.2f),
                        speedX = if (toRight) PRESS_SPEED else -PRESS_SPEED,
                        speedY = -SLIDE_SPEED,
                        seconds = SLIDE_SECONDS
                    )
                    withClue("body=${runner.body.getBounds(GameRectangle())} wrapCount=${runner.body.wrapCount}") {
                        runner.body.getX() / PPM shouldBe (runnerX plusOrMinus 0.01f)
                        runner.body.getY() / PPM shouldBe
                            ((2.2f - SLIDE_SPEED * SLIDE_SECONDS) plusOrMinus frameSlack)
                        runner.body.wrapCount shouldBe 0
                    }
                }
            }
        }
    }
})
