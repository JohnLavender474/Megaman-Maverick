package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.MapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.camera.CameraView
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.special.QuickSand
import com.megaman.maverick.game.entities.special.stubStormAtlas
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.weather.ShelterField
import com.megaman.maverick.game.weather.StormRoomMap
import com.megaman.maverick.game.weather.mapLayer
import com.megaman.maverick.game.weather.tileRect
import com.megaman.maverick.game.weather.tiledMap
import com.megaman.maverick.game.world.push.PushHazard
import com.megaman.maverick.game.world.push.PushHazardPhase
import com.megaman.maverick.game.world.push.PushKind
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlin.math.abs

private const val PPM = ConstVals.PPM.toFloat()
private const val STEP = 1f / 60f

private class TestStorm(override val pushKind: PushKind = PushKind.STORM) : PushHazard {

    override fun covers(point: Vector2) = true

    override fun findNearestCover(bounds: GameRectangle, out: GameRectangle) = false
}

private class TumbleweedDraw(
    val left: Float,
    val bottom: Float,
    val width: Float,
    val rotation: Float,
    val alpha: Float
)

class TumbleweedTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices
    lateinit var camera: OrthographicCamera
    val zone = GameRectangle(0f, 0f, 30f * PPM, 14f * PPM)
    val storm = TestStorm()

    beforeEach {
        engine = GameEngine(Array<GameSystem>().apply { add(UpdatablesSystem()) })
        camera = OrthographicCamera()
        camera.viewportWidth = 16f * PPM
        camera.viewportHeight = 14f * PPM
        camera.position.set(8f * PPM, 7f * PPM, 0f)
        services = testServices(
            engine = engine,
            gameCamera = CameraView(camera)
        )
        stubStormAtlas(services)
        MegaEntityFactory.init(services)
    }

    afterEach {
        engine.reset()
        MegaEntityFactory.reset()
    }

    fun roomMap(vararg rocks: MapObject): StormRoomMap {
        val field = ShelterField()
        field.load(tiledMap(mapLayer(ConstKeys.BLOCKS, tileRect(0f, 0f, 30f, 1f), *rocks)), zone, Facing.LEFT)
        return StormRoomMap().apply { build(field, zone, Facing.LEFT) }
    }

    fun tumbleweed(map: StormRoomMap, x: Float): Tumbleweed {
        val weed = Tumbleweed(services)
        weed.spawn(
            props(
                ConstKeys.SOURCE pairTo storm,
                ConstKeys.GRID pairTo map,
                ConstKeys.POSITION pairTo Vector2(x * PPM, PPM),
                ConstKeys.DIRECTION pairTo Facing.LEFT
            )
        ) shouldBe true
        engine.update(0f)
        return weed
    }

    fun sendPhase(phase: PushHazardPhase, source: PushHazard = storm) {
        services.events.submitEvent(
            Event(
                EventType.PUSH_HAZARD_PHASE,
                props(
                    ConstKeys.SOURCE pairTo source,
                    ConstKeys.PHASE pairTo phase,
                    ConstKeys.DIRECTION pairTo Facing.LEFT
                )
            )
        )
        services.events.run()
    }

    fun step(seconds: Float) = repeat(Math.round(seconds / STEP)) { engine.update(STEP) }

    fun Tumbleweed.draws(): Array<TumbleweedDraw> {
        val batch = mockk<Batch>(relaxed = true)
        val draws = Array<TumbleweedDraw>()
        var alpha = 1f
        every { batch.color } returns Color(Color.WHITE)
        every { batch.packedColor } returns Color.WHITE.toFloatBits()
        every { batch.packedColor = any() } answers { alpha = 1f }
        every { batch.setColor(any<Float>(), any(), any(), any()) } answers { alpha = arg(3) }
        every {
            batch.draw(any<TextureRegion>(), any(), any(), any(), any(), any(), any(), any(), any(), any())
        } answers {
            draws.add(
                TumbleweedDraw(
                    left = secondArg(),
                    bottom = thirdArg(),
                    width = arg(5),
                    rotation = arg(9),
                    alpha = alpha
                )
            )
        }
        getComponent(SpritesComponent::class)!!.sprites.values().first().draw(batch)
        return draws
    }

    fun Tumbleweed.drawn() = draws().first()

    fun Tumbleweed.rollIntoWall() {
        var steps = 0
        while (draws().size == 1 && steps++ < 120) engine.update(STEP)
    }

    it("rolls with the wind while a storm is active") {
        val weed = tumbleweed(roomMap(), x = 14f)
        val before = weed.drawn().left
        step(0.2f)
        weed.drawn().left shouldBeLessThan before - 2f * PPM
        weed.existenceState.liveNow shouldBe true
    }

    it("slows to rest on the ground and stays idle when no storm is active, and rolls again when one is") {
        val weed = tumbleweed(roomMap(), x = 14f)
        sendPhase(PushHazardPhase.CLEAR)
        step(Tumbleweed.SETTLE_DURATION + 0.5f)
        val rest = weed.drawn()
        rest.bottom shouldBe (PPM plusOrMinus 0.01f)

        step(1f)
        weed.drawn().left shouldBe (rest.left plusOrMinus 0.01f)
        weed.drawn().bottom shouldBe (rest.bottom plusOrMinus 0.01f)
        weed.existenceState.liveNow shouldBe true

        sendPhase(PushHazardPhase.ACTIVE)
        step(0.1f)
        weed.drawn().left shouldBeLessThan rest.left - PPM
    }

    it("breaks apart at a block face into a puff and its pieces, and is not removed at once") {
        val weed = tumbleweed(roomMap(tileRect(8f, 1f, 1f, 2f)), x = 14f)
        weed.rollIntoWall()
        val draws = weed.draws()
        draws.size shouldBe 1 + Tumbleweed.BREAK_PIECES
        draws.first().width shouldBe Tumbleweed.BREAK_PUFF_SIZE
        for (i in 1 until draws.size) draws[i].width shouldBe Tumbleweed.PIECE_SIZE
        weed.existenceState.liveAfterUpdate shouldBe true
    }

    it("throws its pieces back from the block face, against the wind") {
        val weed = tumbleweed(roomMap(tileRect(8f, 1f, 1f, 2f)), x = 14f)
        weed.rollIntoWall()
        val start = weed.draws()
        step(0.2f)
        val later = weed.draws()
        later.size shouldBe start.size
        for (i in 1 until start.size) {
            later[i].left shouldBeGreaterThan start[i].left + Tumbleweed.PIECE_MIN_SPEED_X * 0.2f - 4f
        }
    }

    it("turns its pieces only in quarter turns, on a fixed frame time") {
        val weed = tumbleweed(roomMap(tileRect(8f, 1f, 1f, 2f)), x = 14f)
        weed.rollIntoWall()
        val turns = ObjectSet<Float>()
        repeat(Math.round(Tumbleweed.PIECE_BLINK_DELAY / STEP)) {
            val draws = weed.draws()
            for (i in 1 until draws.size) {
                val rotation = draws[i].rotation
                abs(rotation % 90f) shouldBe 0f
                turns.add(abs(rotation))
            }
            engine.update(STEP)
        }
        turns.size shouldBeGreaterThan 1
    }

    it("draws its puff and pieces at full alpha and blinks the pieces, with no fade") {
        val weed = tumbleweed(roomMap(tileRect(8f, 1f, 1f, 2f)), x = 14f)
        weed.rollIntoWall()
        var shownFrames = 0
        var hiddenFrames = 0
        repeat(Math.round((Tumbleweed.PIECE_BLINK_DELAY + 0.3f) / STEP)) {
            val draws = weed.draws()
            if (draws.size == 1) hiddenFrames++ else shownFrames++
            draws.forEach { it.alpha shouldBe 1f }
            engine.update(STEP)
        }
        shownFrames shouldBeGreaterThan 0
        hiddenFrames shouldBeGreaterThan 0
    }

    it("keeps its pieces while they have not left the view, and is removed once they have fallen out of it") {
        val weed = tumbleweed(roomMap(tileRect(8f, 1f, 1f, 2f)), x = 14f)
        weed.rollIntoWall()
        camera.position.set(8f * PPM, -20f * PPM, 0f)
        step(1f)
        weed.existenceState.liveAfterUpdate shouldBe true

        camera.position.set(8f * PPM, 7f * PPM, 0f)
        engine.update(STEP)
        weed.existenceState.liveAfterUpdate shouldBe false
    }

    it("rolls on through the pocket of a rock and is not removed there") {
        val map = roomMap(tileRect(14f, 1f, 1f, 2f))
        map.kindAtWorld(13f * PPM, PPM + Tumbleweed.DEF.size / 2f) shouldBe StormRoomMap.POCKET
        val weed = tumbleweed(map, x = 13.5f)
        val before = weed.drawn().left
        step(0.1f)
        weed.existenceState.liveNow shouldBe true
        weed.drawn().left shouldBeLessThan before - PPM
    }

    it("does not roll again for a hazard of another push kind") {
        val weed = tumbleweed(roomMap(), x = 14f)
        sendPhase(PushHazardPhase.CLEAR)
        step(Tumbleweed.SETTLE_DURATION + 0.5f)
        val rest = weed.drawn().left

        sendPhase(
            phase = PushHazardPhase.ACTIVE,
            source = TestStorm(PushKind.FAN)
        )
        step(0.2f)

        weed.drawn().left shouldBe rest
    }

    it("breaks apart when it lands on quicksand") {
        val weed = tumbleweed(roomMap(), x = 14f)
        val sand = QuickSand(services)
        sand.spawn(
            props(
                ConstKeys.BOUNDS pairTo GameRectangle(9f * PPM, 0f, 2f * PPM, PPM),
                ConstKeys.MIN pairTo 0.5f,
                ConstKeys.FALL pairTo -1f,
                ConstKeys.RISE pairTo 1f
            )
        ) shouldBe true
        weed.rollIntoWall()

        weed.draws().size shouldBe 1 + Tumbleweed.BREAK_PIECES
        val puff = weed.draws().first()
        puff.left + puff.width / 2f shouldBeGreaterThan 9f * PPM - 2f
        puff.left + puff.width / 2f shouldBeLessThan 11f * PPM + 2f
    }
})
