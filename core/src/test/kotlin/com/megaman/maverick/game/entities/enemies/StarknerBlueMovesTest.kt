package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.points.PointsSystem
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.enemies.Starkner.StarknerPhase
import com.megaman.maverick.game.entities.enemies.Starkner.StarknerState
import com.megaman.maverick.game.oneRegionAtlas
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.body.getCenter
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk
import kotlin.math.abs

private const val FRAME = 1f / 60f
private const val PPM = ConstVals.PPM.toFloat()

class StarknerBlueMovesTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices
    lateinit var playerBody: Body
    lateinit var camera: OrthographicCamera

    beforeEach {
        engine = GameEngine(Array<GameSystem>().apply {
            add(PointsSystem())
            add(UpdatablesSystem())
        })
        // The swim and the orbit keep the star in the camera view; this view holds every path of these tests.
        camera = OrthographicCamera().apply {
            viewportWidth = 400f * PPM
            viewportHeight = 400f * PPM
        }
        services = testServices(
            engine = engine,
            players = mockk<MegaPlayers>(relaxed = true),
            gameCamera = CameraView(camera)
        )
        val atlas = oneRegionAtlas()
        every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
        playerBody = Body(BodyType.ABSTRACT)
        val target = mockk<IPlayer>(relaxed = true, moreInterfaces = arrayOf(IDirectional::class))
        every { (target as IDirectional).direction } returns Direction.UP
        every { target.getComponent(BodyComponent::class) } returns BodyComponent(playerBody)
        every { target.existenceState } returns EntityExistenceState.LIVE
        every { services.players.targetFor(any()) } returns target
        MegaEntityFactory.init(services)
    }

    afterEach {
        engine.reset()
        MegaEntityFactory.reset()
        clearAllMocks(answers = false)
    }

    fun spawn(moves: String, position: Vector2): Starkner {
        val starkner = Starkner(services)
        starkner.spawn(
            props(
                ConstKeys.ID pairTo 401,
                ConstKeys.POSITION pairTo position,
                ConstKeys.STATE pairTo StarknerState.BLUE,
                ConstKeys.MOVES pairTo moves
            )
        ) shouldBe true
        engine.update(0f)
        return starkner
    }

    fun runUntil(starkner: Starkner, phase: StarknerPhase) {
        var steps = 0
        while (starkner.phase != phase) {
            engine.update(FRAME)
            steps++
            (steps < 2000) shouldBe true
        }
    }

    fun center(starkner: Starkner) = Vector2(starkner.body.getCenter())

    /** Runs the current move in a view of 12 x 8 tiles around (0, 0), and returns whether the star met its edge. */
    fun staysInSmallView(starkner: Starkner): Boolean {
        val maxX = 6f * PPM - starkner.body.getWidth() / 2f
        val maxY = 4f * PPM - starkner.body.getHeight() / 2f
        var metEdge = false
        while (starkner.phase == StarknerPhase.MOVE) {
            engine.update(FRAME)
            val now = center(starkner)
            (abs(now.x) <= maxX + 0.01f) shouldBe true
            (abs(now.y) <= maxY + 0.01f) shouldBe true
            metEdge = metEdge || abs(now.x) >= maxX - 0.01f || abs(now.y) >= maxY - 0.01f
        }
        return metEdge
    }

    describe("a move near the camera edge") {
        listOf("swim", "orbit").forEach { move ->
            it("keeps the star in the view in the $move") {
                camera.viewportWidth = 12f * PPM
                camera.viewportHeight = 8f * PPM
                playerBody.setCenter(4.5f * PPM, 3.5f * PPM)
                val starkner = spawn(
                    moves = move,
                    position = Vector2(-4f * PPM, 3.5f * PPM)
                )
                runUntil(starkner, StarknerPhase.MOVE)

                staysInSmallView(starkner) shouldBe true
            }
        }
    }

    describe("the swim") {
        it("waves around the line to the player within the amplitude, and ends about 2.5 tiles from the player") {
            val starkner = spawn(
                moves = "swim",
                position = Vector2(10f * PPM, 6f * PPM)
            )
            runUntil(starkner, StarknerPhase.MOVE)
            val start = center(starkner)
            val target = Vector2(playerBody.getCenter())
            val along = Vector2(target).sub(start).nor()
            var maxSway = 0f
            val stepLengths = ArrayList<Float>()
            var last = center(starkner)

            while (starkner.phase == StarknerPhase.MOVE) {
                engine.update(FRAME)
                val now = center(starkner)
                val offset = Vector2(now).sub(start)
                maxSway = maxOf(maxSway, abs(offset.crs(along)))
                stepLengths.add(now.dst(last))
                last = now
            }

            (maxSway <= Starkner.SWIM_AMPLITUDE * PPM + 0.01f) shouldBe true
            (maxSway > Starkner.SWIM_AMPLITUDE * PPM * 0.5f) shouldBe true
            last.dst(target) shouldBe (Starkner.SWIM_END_DISTANCE * PPM plusOrMinus 0.1f * PPM)
            val moving = stepLengths.filter { it > 0f }
            (moving.max() > moving.min() * 3f) shouldBe true
        }

        it("ends at once when the star is already near the player") {
            val starkner = spawn(
                moves = "swim",
                position = Vector2(1f * PPM, 0f)
            )
            runUntil(starkner, StarknerPhase.MOVE)

            engine.update(FRAME)

            starkner.phase shouldBe StarknerPhase.RECOVER
        }
    }

    describe("the orbit") {
        it("circles at 3 tiles, tightens to about 1.6 tiles, then lunges through the player's spot") {
            val starkner = spawn(
                moves = "orbit",
                position = Vector2(4f * PPM, 0f)
            )
            runUntil(starkner, StarknerPhase.MOVE)
            val target = Vector2(playerBody.getCenter())
            val circleFrames = Math.round((Starkner.ORBIT_ENTER_TIME + Starkner.ORBIT_TIGHTEN_TIME) / FRAME)
            val enterFrames = Math.round(Starkner.ORBIT_ENTER_TIME / FRAME)
            val radii = ArrayList<Float>()
            repeat(circleFrames) {
                engine.update(FRAME)
                radii.add(center(starkner).dst(target))
            }

            radii[enterFrames - 1] shouldBe (Starkner.ORBIT_START_RADIUS * PPM plusOrMinus 0.05f * PPM)
            radii.last() shouldBe (Starkner.ORBIT_END_RADIUS * PPM plusOrMinus 0.05f * PPM)
            radii.subList(enterFrames, radii.size).zipWithNext().all { (a, b) -> b <= a + 0.01f } shouldBe true

            val stop = center(starkner)
            var closest = Float.MAX_VALUE
            var last = stop
            while (starkner.phase == StarknerPhase.MOVE) {
                engine.update(FRAME)
                last = center(starkner)
                closest = minOf(closest, last.dst(target))
            }

            (closest < 0.25f * PPM) shouldBe true
            (Vector2(last).sub(target).dot(Vector2(stop).sub(target)) < 0f) shouldBe true
            last.dst(target) shouldBe (Starkner.ORBIT_LUNGE_OVERSHOOT * PPM plusOrMinus 0.05f * PPM)
        }

        it("draws on whole NES px and turns only in 90° steps while it spins") {
            val starkner = spawn(
                moves = "orbit",
                position = Vector2(4.3f * PPM, 0.7f)
            )
            runUntil(starkner, StarknerPhase.MOVE)
            val sprites = starkner.getComponent(SpritesComponent::class)!!
            val star = sprites.sprites[Starkner.TAG]

            repeat(120) {
                engine.update(FRAME)
                sprites.preProcess(FRAME)

                (abs(star.x % 2f) < 0.001f) shouldBe true
                (abs(star.y % 2f) < 0.001f) shouldBe true
                (abs(star.rotation % 90f) < 0.001f) shouldBe true
            }
        }
    }

    describe("the recover") {
        it("holds still for 0.3 s before the next idle") {
            val starkner = spawn(
                moves = "swim",
                position = Vector2()
            )
            runUntil(starkner, StarknerPhase.RECOVER)

            engine.update(Starkner.RECOVER_DUR - 0.05f)
            starkner.phase shouldBe StarknerPhase.RECOVER
            engine.update(0.1f)
            starkner.phase shouldBe StarknerPhase.IDLE
        }
    }
})
