package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.push.PushHazard
import com.megaman.maverick.game.world.push.PushHazardPhase
import com.megaman.maverick.game.world.push.PushKind
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every
import io.mockk.mockk

private const val PPM = ConstVals.PPM.toFloat()
private const val STEP = 1f / 30f
private const val FRAME_SIZE = 64
private const val FRAMES = 4
private const val WINDOW_CENTER_X = 11f * PPM
private const val WINDOW_ID = 1439

private object CoveringStorm : PushHazard {

    override val pushKind = PushKind.STORM

    override fun covers(point: Vector2) = true

    override fun findNearestCover(bounds: GameRectangle, out: GameRectangle) = false
}

private fun stubAtlas(services: MegaServices) {
    val texture = mockk<Texture>(relaxed = true)
    every { texture.width } returns 256
    every { texture.height } returns 128
    val atlas = mockk<TextureAtlas>()
    every { atlas.regions } returns Array()
    every { atlas.findRegion(any()) } returns AtlasRegion(texture, 0, FRAME_SIZE, 10, 2)
    every { atlas.findRegion("Decor/window") } returns AtlasRegion(texture, 0, 0, FRAMES * FRAME_SIZE, FRAME_SIZE)
    every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
}

class PumpworksWindowTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices

    beforeEach {
        engine = GameEngine(Array<GameSystem>().apply { add(UpdatablesSystem()) })
        services = testServices(engine = engine)
        stubAtlas(services)
    }

    afterEach { engine.reset() }

    fun PumpworksWindow.show(id: Int = WINDOW_ID) {
        val spawned = spawn(
            props(
                ConstKeys.ID pairTo id,
                ConstKeys.BOUNDS pairTo GameRectangle(WINDOW_CENTER_X - PPM, 4f * PPM, 2f * PPM, 2f * PPM),
                SpawnType.SPAWN_ROOM pairTo "room"
            )
        )
        spawned shouldBe true
        engine.update(0f)
    }

    fun PumpworksWindow.sprites() = getComponent(SpritesComponent::class)!!.sprites.values().toList()

    fun PumpworksWindow.sash(): GameSprite = sprites().first { it.priority.value == PUMPWORKS_WHEEL_PRIORITY }

    fun PumpworksWindow.openStep() = sash().regionX / FRAME_SIZE

    fun PumpworksWindow.grainLefts(): List<Float> {
        val batch = mockk<Batch>(relaxed = true)
        val lefts = mutableListOf<Float>()
        every {
            batch.draw(any<TextureRegion>(), any(), any(), any(), any(), any(), any(), any(), any(), any())
        } answers { lefts.add(arg<Float>(1)) }
        sprites().first { it.priority == SandstormDecor.PRIORITY }.draw(batch)
        return lefts
    }

    fun PumpworksWindow.openSteps(seconds: Float) = (0 until Math.round(seconds / STEP)).map {
        engine.update(STEP)
        openStep()
    }

    fun sendPhase(phase: PushHazardPhase) {
        services.events.submitEvent(
            Event(
                EventType.PUSH_HAZARD_PHASE,
                props(
                    ConstKeys.SOURCE pairTo CoveringStorm,
                    ConstKeys.PHASE pairTo phase,
                    ConstKeys.DIRECTION pairTo Facing.RIGHT
                )
            )
        )
        services.events.run()
    }

    describe("a window of the pumpworks") {

        it("is open on its first frame, with sand along the way of the grains") {
            for (id in WINDOW_ID until WINDOW_ID + 5) withClue("window $id") {
                val window = PumpworksWindow(services)
                window.show(id)

                window.openStep() shouldBeGreaterThan 0
                window.grainLefts().min() shouldBeLessThan WINDOW_CENTER_X - PumpworksWindow.GRAIN_REACH / 4f
            }
        }

        it("rattles between two open steps and blows sand all the time") {
            val window = PumpworksWindow(services)
            window.show()

            val steps = mutableSetOf<Int>()
            repeat(5) { second ->
                steps.addAll(window.openSteps(1f))
                withClue("after ${second + 1} s") { window.grainLefts().shouldNotBeEmpty() }
            }

            steps.size shouldBe 2
            steps.min() shouldBeGreaterThan 0
        }

        it("creaks the same way on each visit, and not as another window") {
            val window = PumpworksWindow(services)
            window.show()
            val first = window.openSteps(4f)
            window.destroy()
            engine.update(0f)
            window.show()
            val again = window.openSteps(4f)
            val other = PumpworksWindow(services)
            other.show(WINDOW_ID + 1)

            again shouldBe first
            other.openSteps(4f) shouldNotBe first
        }

        it("does not react to the phases of a storm") {
            val calm = PumpworksWindow(services)
            calm.show()
            val calmSteps = calm.openSteps(3f)
            calm.destroy()
            engine.update(0f)

            val window = PumpworksWindow(services)
            window.show()
            val phases = listOf(PushHazardPhase.WARNING, PushHazardPhase.ACTIVE, PushHazardPhase.CLEAR)
            val steps = phases.flatMap { phase ->
                sendPhase(phase)
                val phaseSteps = window.openSteps(1f)
                withClue("sand at $phase") {
                    window.grainLefts().shouldNotBeEmpty()
                    window.grainLefts().max() shouldBeLessThanOrEqual WINDOW_CENTER_X
                }
                phaseSteps
            }

            steps shouldBe calmSteps
        }
    }
})
