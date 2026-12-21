package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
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
import com.megaman.maverick.game.entities.enemies.starkner.starknerPanicSpot
import com.megaman.maverick.game.players.MegaPlayers
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.body.getCenter
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.clearAllMocks
import io.mockk.every
import io.mockk.mockk

private const val FRAME = 1f / 60f
private const val PPM = ConstVals.PPM.toFloat()
private const val VIEW_WIDTH = 16f
private const val VIEW_HEIGHT = 14f

class StarknerPanicTest : DescribeSpec({

    describe("starknerPanicSpot") {
        val view = GameRectangle(0f, 0f, 16f, 14f)

        it("gives the nearest spot the inset inside the view") {
            starknerPanicSpot(Vector2(30f, 6f), view, 2f, Vector2()) shouldBe Vector2(14f, 6f)
            starknerPanicSpot(Vector2(-5f, 20f), view, 2f, Vector2()) shouldBe Vector2(2f, 12f)
        }

        it("keeps a spot that is already inside the inset") {
            starknerPanicSpot(Vector2(8f, 7f), view, 2f, Vector2()) shouldBe Vector2(8f, 7f)
        }

        it("gives the view's middle on an axis too small for the inset") {
            starknerPanicSpot(Vector2(30f, 20f), GameRectangle(0f, 0f, 3f, 14f), 2f, Vector2()) shouldBe
                Vector2(1.5f, 12f)
        }
    }

    describe("the panic") {
        lateinit var engine: GameEngine
        lateinit var services: MegaServices

        beforeEach {
            engine = GameEngine(Array<GameSystem>().apply {
                add(PointsSystem())
                add(UpdatablesSystem())
            })
            val camera = OrthographicCamera().apply {
                viewportWidth = VIEW_WIDTH * PPM
                viewportHeight = VIEW_HEIGHT * PPM
                position.set(VIEW_WIDTH * PPM / 2f, VIEW_HEIGHT * PPM / 2f, 0f)
            }
            services = testServices(
                engine = engine,
                players = mockk<MegaPlayers>(relaxed = true),
                gameCamera = CameraView(camera)
            )
            val atlas = mockk<TextureAtlas>()
            every { atlas.findRegion(any()) } returns AtlasRegion(mockk<Texture>(relaxed = true), 0, 0, 64, 64)
            every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
            val playerBody = Body(BodyType.ABSTRACT, 3f * PPM, 2f * PPM, PPM, 1.5f * PPM)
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

        it("races a star left off screen back into the view before its cull time") {
            val starkner = Starkner(services)
            starkner.spawn(
                props(
                    ConstKeys.ID pairTo 402,
                    ConstKeys.POSITION pairTo Vector2(30f * PPM, 6f * PPM),
                    ConstKeys.STATE pairTo StarknerState.BLUE,
                    ConstKeys.MOVES pairTo "swim"
                )
            ) shouldBe true
            engine.update(0f)
            starkner.phase shouldBe StarknerPhase.IDLE

            var time = 0f
            while (starkner.phase == StarknerPhase.IDLE) {
                engine.update(FRAME)
                time += FRAME
            }
            starkner.phase shouldBe StarknerPhase.PANIC
            time shouldBe (Starkner.PANIC_AFTER plusOrMinus 2f * FRAME)

            while (starkner.phase == StarknerPhase.PANIC) {
                engine.update(FRAME)
                time += FRAME
                (time < Starkner.CULL_TIME) shouldBe true
            }
            starkner.phase shouldBe StarknerPhase.RECOVER
            val center = starkner.body.getCenter()
            center.x shouldBe ((VIEW_WIDTH - Starkner.PANIC_INSET) * PPM plusOrMinus 0.01f)
            center.y shouldBe (6f * PPM plusOrMinus 0.01f)
        }

        it("leaves a star in view alone") {
            val starkner = Starkner(services)
            starkner.spawn(
                props(
                    ConstKeys.ID pairTo 403,
                    ConstKeys.POSITION pairTo Vector2(12f * PPM, 6f * PPM),
                    ConstKeys.STATE pairTo StarknerState.BLUE,
                    ConstKeys.MOVES pairTo "swim"
                )
            ) shouldBe true
            engine.update(0f)
            repeat(60) {
                engine.update(FRAME)
                starkner.phase shouldBe StarknerPhase.IDLE
            }
        }
    }
})
