package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameLine
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.points.PointsSystem
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.maverick.game.engine.world.WorldSystem
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.IFixture
import com.maverick.game.engine.world.contacts.ContactRuleDispatcher
import com.maverick.game.engine.world.container.SimpleGridWorldContainer
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.enemies.Starkner.StarknerState
import com.megaman.maverick.game.entities.hazards.StarknerBeam
import com.megaman.maverick.game.entities.hazards.StarknerBeam.StarknerBeamStage
import com.megaman.maverick.game.entities.hazards.StarknerBeamLayout
import com.megaman.maverick.game.entities.hazards.layoutStarknerBeam
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.players.WorldGravity
import com.megaman.maverick.game.state.GameMode
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.collisions.MegaCollisionHandler
import com.megaman.maverick.game.world.contacts.MegaContactFilter
import com.megaman.maverick.game.world.contacts.megaContactRules
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private const val FRAME = 1f / 60f
private const val PPM = ConstVals.PPM.toFloat()

class StarknerConstellationTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices

    beforeEach {
        val players = mockk<MegaPlayers>(relaxed = true)
        val container = SimpleGridWorldContainer(ConstVals.PPM)
        val world = WorldSystem(
            ppm = ConstVals.PPM,
            fixedStep = 1f / 150f,
            worldContainerSupplier = { container },
            contactListener = ContactRuleDispatcher(
                megaContactRules(players, WorldGravity(players), GameMode.SINGLE.rules) { _, _ -> false }
            ),
            collisionHandler = MegaCollisionHandler(),
            contactFilter = MegaContactFilter()
        )
        engine = GameEngine(Array<GameSystem>().apply {
            add(world)
            add(PointsSystem())
            add(UpdatablesSystem())
        })
        val camera = OrthographicCamera().apply {
            viewportWidth = 16f * PPM
            viewportHeight = 14f * PPM
            position.set(8f * PPM, 6f * PPM, 0f)
        }
        services = testServices(engine = engine, players = players, gameCamera = CameraView(camera))
        services.levelState.worldContainer = container
        val atlas = mockk<TextureAtlas>()
        every { atlas.findRegion(any()) } returns AtlasRegion(mockk<Texture>(relaxed = true), 0, 0, 64, 64)
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        val target = mockk<IPlayer>(relaxed = true, moreInterfaces = arrayOf(IDirectional::class))
        every { (target as IDirectional).direction } returns Direction.UP
        every { target.getComponent(BodyComponent::class) } returns BodyComponent(Body(BodyType.ABSTRACT))
        every { target.existenceState } returns EntityExistenceState.UNSPAWNED
        every { services.players.targetFor(any()) } returns target
        MegaEntityFactory.init(services)
    }

    afterEach {
        engine.reset()
        MegaEntityFactory.reset()
        val left = Array<MegaGameEntity>()
        EntityType.entries.forEach { type -> MegaGameEntities.getOfType(type).forEach { left.add(it) } }
        left.forEach { MegaGameEntities.remove(it) }
        clearAllMocks(answers = false)
    }

    fun spawn(id: Int, x: Float, y: Float, state: StarknerState = StarknerState.BLUE): Starkner {
        val starkner = Starkner(services)
        starkner.spawn(
            props(
                ConstKeys.ID pairTo id,
                ConstKeys.POSITION pairTo Vector2(x * PPM, y * PPM),
                ConstKeys.STATE pairTo state
            )
        ) shouldBe true
        engine.update(0f)
        return starkner
    }

    fun runFor(seconds: Float) = repeat(MathUtils.round(seconds / FRAME)) { engine.update(FRAME) }

    fun beams() = MegaGameEntities.getOfTag(StarknerBeam.TAG).map { it as StarknerBeam }

    fun damager(beam: StarknerBeam): IFixture = beam.body.getFixtures(Array(), FixtureType.DAMAGER).first()

    /** Runs frames until the first star's link is live, and returns its beam. */
    fun awaitLink(star: Starkner): StarknerBeam {
        var steps = 0
        while (star.beams.isEmpty) {
            engine.update(FRAME)
            steps++
            (steps < 5) shouldBe true
        }
        return star.beams.first()
    }

    describe("the constellation") {
        it("links two stars under 5 tiles, warns for 0.5 s with no damage, then hurts along the line") {
            val first = spawn(1, 5f, 5f)
            val second = spawn(2, 9.75f, 5f, StarknerState.YELLOW)

            val beam = awaitLink(first)
            second.beams.first() shouldBe beam
            beam.stage shouldBe StarknerBeamStage.WARN
            runFor(StarknerBeam.WARN_TIME - 4f * FRAME)
            beam.stage shouldBe StarknerBeamStage.WARN
            damager(beam).isActive() shouldBe false

            runFor(6f * FRAME)
            beam.stage shouldBe StarknerBeamStage.BEAM
            val fixture = damager(beam)
            fixture.isActive() shouldBe true
            val line = fixture.getShape() as GameLine
            val start = Vector2()
            val end = Vector2()
            line.calculateWorldPoints(start, end)
            start shouldBe Vector2(5f * PPM, 5f * PPM)
            end shouldBe Vector2(9.75f * PPM, 5f * PPM)
            beams().size shouldBe 1
        }

        it("does not link two stars between the link and the break distance") {
            val first = spawn(1, 5f, 5f)
            spawn(2, 5f + (StarknerBeam.LINK_DISTANCE + StarknerBeam.BREAK_DISTANCE) / 2f, 5f)

            runFor(0.5f)

            first.beams.isEmpty shouldBe true
            beams().size shouldBe 0
        }

        it("keeps a link up to the break distance, then flickers it out harmlessly and drops it") {
            val first = spawn(1, 5f, 5f)
            val second = spawn(2, 8f, 5f)
            val beam = awaitLink(first)
            runFor(StarknerBeam.WARN_TIME + 2f * FRAME)

            second.body.setCenter((5f + StarknerBeam.BREAK_DISTANCE - 0.02f) * PPM, 5f * PPM)
            runFor(0.2f)
            beam.stage shouldBe StarknerBeamStage.BEAM

            second.body.setCenter((5f + StarknerBeam.BREAK_DISTANCE + 0.05f) * PPM, 5f * PPM)
            engine.update(FRAME)
            beam.stage shouldBe StarknerBeamStage.BREAK
            engine.update(FRAME)
            damager(beam).isActive() shouldBe false
            runFor(StarknerBeam.BREAK_TIME - 4f * FRAME)
            beam.existenceState shouldBe EntityExistenceState.LIVE

            runFor(4f * FRAME)
            first.beams.isEmpty shouldBe true
            second.beams.isEmpty shouldBe true
            beams().size shouldBe 0
        }

        it("snaps the links of a star at once when it dies") {
            val first = spawn(1, 5f, 5f)
            val second = spawn(2, 8f, 5f)
            val third = spawn(3, 5f, 8f)
            awaitLink(first)
            runFor(StarknerBeam.WARN_TIME + 2f * FRAME)
            beams().size shouldBe 3
            val secondBeams = Array<StarknerBeam>(second.beams)

            second.destroy()

            second.beams.isEmpty shouldBe true
            first.beams.size shouldBe 1
            third.beams.size shouldBe 1
            for (beam in secondBeams) {
                beam.existenceState.liveAfterUpdate shouldBe false
                damager(beam).isActive() shouldBe false
            }
            engine.update(0f)
            beams().size shouldBe 1
        }

        it("links no sleeping star and no black hole") {
            val first = spawn(1, 5f, 5f)
            spawn(2, 7f, 5f, StarknerState.SLEEP)
            spawn(3, 5f, 7f, StarknerState.BLACKHOLE)

            runFor(0.4f)

            first.beams.isEmpty shouldBe true
            beams().size shouldBe 0
        }
    }

    describe("the beam pieces") {
        it("keeps every piece on the 2 game px grid and turns them only in 90 degree steps") {
            val layout = StarknerBeamLayout()
            for (step in 0 until 72) {
                val radians = step * 5f * MathUtils.degreesToRadians
                for (length in floatArrayOf(1f, 1.3f, 2.71f, 4.2f, 5.125f)) {
                    val fromX = 101.3f + step
                    val fromY = 57.9f - step
                    layoutStarknerBeam(
                        fromX = fromX,
                        fromY = fromY,
                        toX = fromX + cos(radians) * length * PPM,
                        toY = fromY + sin(radians) * length * PPM,
                        out = layout
                    )
                    (layout.count > 0) shouldBe true
                    for (i in 0 until layout.count) {
                        (layout.x[i] % 2f == 0f) shouldBe true
                        (layout.y[i] % 2f == 0f) shouldBe true
                        (layout.rotation[i] % 90f == 0f) shouldBe true
                    }
                }
            }
        }

        it("uses straight pieces along an axis, turned for a vertical line, and 45 degree pieces on a diagonal") {
            val layout = StarknerBeamLayout()
            layoutStarknerBeam(
                fromX = 0f,
                fromY = 0f,
                toX = 4f * PPM,
                toY = 0f,
                out = layout
            )
            layout.count shouldBe 4
            for (i in 0 until layout.count) {
                layout.diagonal[i] shouldBe false
                layout.rotation[i] shouldBe 0f
                layout.x[i] shouldBe i * PPM
            }

            layoutStarknerBeam(
                fromX = 0f,
                fromY = 0f,
                toX = 0f,
                toY = -3f * PPM,
                out = layout
            )
            layout.count shouldBe 3
            for (i in 0 until layout.count) layout.rotation[i] shouldBe 90f

            layoutStarknerBeam(
                fromX = 0f,
                fromY = 0f,
                toX = -90f,
                toY = 90f,
                out = layout
            )
            layout.count shouldBe 3
            for (i in 0 until layout.count) {
                layout.diagonal[i] shouldBe true
                layout.flipX[i] shouldBe true
                layout.flipY[i] shouldBe false
            }
        }

        it("mixes straight and 45 degree pieces to follow a slope, and gives each half its own star") {
            val layout = StarknerBeamLayout()
            layoutStarknerBeam(
                fromX = 0f,
                fromY = 0f,
                toX = 4f * PPM,
                toY = 2f * PPM,
                out = layout
            )
            var diagonals = 0
            var coveredX = 0f
            var coveredY = 0f
            for (i in 0 until layout.count) {
                if (layout.diagonal[i]) {
                    diagonals++
                    coveredX += 30f
                    coveredY += 30f
                } else coveredX += PPM
            }
            (diagonals in 1 until layout.count) shouldBe true
            (abs(coveredX - 4f * PPM) <= PPM / 2f) shouldBe true
            (abs(coveredY - 2f * PPM) <= PPM / 2f) shouldBe true
            for (i in 0 until layout.count) layout.firstHalf[i] shouldBe (i * 2 < layout.count)
        }
    }
})
