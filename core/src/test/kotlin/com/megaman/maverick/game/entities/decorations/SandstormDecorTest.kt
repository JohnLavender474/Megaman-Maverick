package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.SpritesSystem
import com.maverick.game.engine.screens.levels.tiledmap.TiledMapLoadResult
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.special.SandstormZone
import com.megaman.maverick.game.entities.special.asStormZone
import com.megaman.maverick.game.entities.special.wakeStormZones
import com.megaman.maverick.game.state.Performance
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.weather.StormPhase
import com.megaman.maverick.game.weather.tiledMap
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

private const val PPM = ConstVals.PPM.toFloat()
private val STEP = Performance.MEDIUM.fixedStep
private const val TILE_PX = 32
private const val TELEGRAPH_START = 3f
private const val GUST_START = 4.5f
private const val GUST_END = 7f

private val SWAYING = listOf("lee_end", "lee_bloom", "lee_face", "lee_bud")
private val STILL = listOf("drift_1x1", "drift_2x1_a", "drift_2x1_b", "drift_2x2_a", "drift_2x2_c", "drift_2x2_d")
private val NAMES = SWAYING + STILL
private val TRICKLE = listOf("trickle_pour", "trickle_pile")
private const val TRICKLE_FRAMES = 8
private const val TRICKLE_FRAME_TIME = 0.125f

private fun stubDecorAtlas(services: MegaServices) {
    val texture = mockk<Texture>(relaxed = true)
    every { texture.width } returns 1024
    every { texture.height } returns 1024
    val atlas = mockk<TextureAtlas>()
    every { atlas.findRegion(any()) } returns AtlasRegion(texture, 0, 512, 96, 96)
    NAMES.forEachIndexed { row, name ->
        val width = if (name in SWAYING) 3 * TILE_PX else TILE_PX
        every { atlas.findRegion("Decor/$name") } returns AtlasRegion(texture, 0, row * TILE_PX, width, TILE_PX)
    }
    every { atlas.findRegion("Decor/trickle_pour") } returns
        AtlasRegion(texture, 0, 20 * TILE_PX, TRICKLE_FRAMES * TILE_PX, TILE_PX)
    every { atlas.findRegion("Decor/trickle_pile") } returns AtlasRegion(texture, 0, 21 * TILE_PX, 2 * TILE_PX, TILE_PX)
    every { atlas.regions } returns Array()
    every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
}

class SandstormDecorTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices

    beforeEach {
        engine = GameEngine(Array<GameSystem>().apply {
            add(UpdatablesSystem())
            add(SpritesSystem(collector = {}))
        })
        services = testServices(engine = engine)
        stubDecorAtlas(services)
        services.levelState.tiledMapLoadResult = TiledMapLoadResult(tiledMap(), ObjectMap(), 60, 14, 32, 32)
    }

    afterEach {
        engine.reset()
    }

    fun frame() {
        engine.update(STEP)
        services.events.run()
    }

    fun step(seconds: Float) = repeat(Math.round(seconds / STEP)) { frame() }

    fun spawnZone(offset: Float, x: Float = 0f, zone: SandstormZone = SandstormZone(services)): SandstormZone {
        zone.spawn(
            props(
                ConstKeys.ID pairTo 70,
                ConstKeys.BOUNDS pairTo GameRectangle(x * PPM, 0f, 20f * PPM, 14f * PPM),
                ConstKeys.PHASE pairTo offset
            ).asStormZone()
        ) shouldBe true
        engine.update(0f)
        wakeStormZones(services)
        return zone
    }

    fun spawnDecor(region: String?, x: Float = 5f, y: Float = 1f): SandstormDecor {
        val decor = SandstormDecor(services)
        val spawnProps = props(ConstKeys.BOUNDS pairTo GameRectangle(x * PPM, y * PPM, PPM, PPM))
        if (region != null) spawnProps.put(ConstKeys.REGION, region)
        decor.spawn(spawnProps) shouldBe true
        return decor
    }

    fun SandstormDecor.swayFrame() = defaultSprite.regionX / TILE_PX

    fun SandstormDecor.decorRow() = defaultSprite.regionY / TILE_PX

    fun zoneThenDecor(offset: Float, region: String = "lee_bloom"): SandstormDecor {
        spawnZone(offset)
        frame()
        val decor = spawnDecor(region)
        frame()
        return decor
    }

    fun SandstormDecor.framesAt(times: List<Float>, startTime: Float): List<Int> {
        var now = startTime
        return times.map { time ->
            step(time - now)
            now = time
            swayFrame()
        }
    }

    describe("the region of each decor name") {

        it("draws the region of its name, one tile on the tile grid, in the playground behind the actors") {
            NAMES.forEachIndexed { row, name ->
                val decor = spawnDecor(name, x = 2f * row + 0.1f, y = 1.1f)
                frame()
                withClue(name) {
                    decor.decorRow() shouldBe row
                    decor.swayFrame() shouldBe 0
                    decor.defaultSprite.width shouldBe PPM
                    decor.defaultSprite.height shouldBe PPM
                    decor.defaultSprite.x shouldBe 2f * row * PPM
                    decor.defaultSprite.y shouldBe PPM
                    decor.defaultSprite.priority.section shouldBe DrawingSection.PLAYGROUND
                    decor.defaultSprite.priority.value shouldBeLessThan 0
                }
            }
        }

        it("throws at spawn for an unknown decor name") {
            val decor = spawnDecor("lee_rose")
            shouldThrow<IllegalArgumentException> { frame() }
            MegaGameEntities.remove(decor)
        }

        it("throws at spawn with no decor name") {
            val decor = spawnDecor(region = null)
            shouldThrow<IllegalArgumentException> { frame() }
            MegaGameEntities.remove(decor)
        }
    }

    describe("the sway of a lee decor") {

        it("stays on frame 0 in the calm before the first gust") {
            val decor = zoneThenDecor(offset = 0f)
            decor.framesAt(listOf(0.15f, 0.45f, 0.75f, 1.05f, 2.5f), startTime = 2f * STEP) shouldBe
                listOf(0, 0, 0, 0, 0)
        }

        it("plays frames 0, 1 at 0.3 s in the telegraph") {
            val decor = zoneThenDecor(offset = TELEGRAPH_START)
            decor.framesAt(listOf(0.15f, 0.45f, 0.75f, 1.05f, 1.35f), startTime = 2f * STEP) shouldBe
                listOf(0, 1, 0, 1, 0)
        }

        it("plays frames 0, 1, 2, 1 at 0.2 s in the gust") {
            val decor = zoneThenDecor(offset = GUST_START)
            decor.framesAt(listOf(0.1f, 0.3f, 0.5f, 0.7f, 0.9f, 1.1f, 1.3f), startTime = 2f * STEP) shouldBe
                listOf(0, 1, 2, 1, 0, 1, 2)
        }

        it("plays frames 0, 1 at 0.3 s in the tail after the gust, then stays on frame 0") {
            val start = GUST_END - 0.5f
            val decor = zoneThenDecor(offset = start)
            val calm = listOf(0.15f, 0.45f, 0.75f, 1.05f, 1.65f, 2.25f)
            decor.framesAt(calm.map { 0.5f + it }, startTime = 2f * STEP) shouldBe listOf(0, 1, 0, 1, 0, 0)
        }

        it("learns the phase of a zone that spawns after it") {
            val decor = spawnDecor("lee_bud")
            frame()
            decor.swayFrame() shouldBe 0
            spawnZone(offset = GUST_START + 0.4f)
            frame()
            frame()
            decor.swayFrame() shouldBe 2
        }

        it("stays on frame 0 with no zone") {
            val decor = spawnDecor("lee_face")
            frame()
            val frames = (0 until 35).map {
                step(0.2f)
                decor.swayFrame()
            }
            frames.toSet() shouldBe setOf(0)
        }

        it("stays on frame 0 outside the zone in the gust") {
            spawnZone(offset = GUST_START + 0.4f)
            frame()
            val decor = spawnDecor("lee_end", x = 25f)
            frame()
            decor.swayFrame() shouldBe 0
        }

        it("stays on frame 0 after its zone is destroyed") {
            val zone = spawnZone(offset = GUST_START + 0.4f)
            frame()
            val decor = spawnDecor("lee_bloom")
            frame()
            decor.swayFrame() shouldBe 2
            zone.destroy()
            frame()
            decor.swayFrame() shouldBe 0
        }

        it("reads the zone that holds it when two zones are live") {
            spawnZone(offset = GUST_START + 0.4f)
            spawnZone(offset = 1f, x = 20f)
            frame()
            val decor = spawnDecor("lee_bloom")
            frame()
            decor.swayFrame() shouldBe 2
        }

        it("stays on frame 0 when its pooled zone spawns again in another place") {
            val zone = spawnZone(offset = GUST_START + 0.4f)
            frame()
            val decor = spawnDecor("lee_bloom")
            frame()
            zone.destroy()
            frame()
            spawnZone(offset = GUST_START + 0.4f, x = 30f, zone = zone)
            frame()
            frame()
            withClue("the zone is live in the gust again") { zone.phase shouldBe StormPhase.GUST }
            decor.swayFrame() shouldBe 0
        }
    }

    describe("a trickle decor") {

        it("a trickle decor draws without a storm zone") {
            val pour = spawnDecor("trickle_pour")
            val pile = spawnDecor("trickle_pile", x = 8f)
            frame()
            MegaGameEntities.getOfTag(SandstormZone.TAG).isEmpty shouldBe true
            val frames = (0 until 2 * TRICKLE_FRAMES).map {
                val frameX = pour.swayFrame()
                step(TRICKLE_FRAME_TIME)
                frameX
            }
            frames.zipWithNext().all { (a, b) -> b == (a + 1) % TRICKLE_FRAMES } shouldBe true
            frames.toSet() shouldBe (0 until TRICKLE_FRAMES).toSet()
            pour.defaultSprite.width shouldBe PPM
            pour.defaultSprite.height shouldBe PPM
            pile.swayFrame() shouldBe 0
            pile.defaultSprite.width shouldBe 2f * PPM
            pile.defaultSprite.height shouldBe PPM
        }

        it("keeps its frame clock through a storm gust") {
            spawnZone(offset = GUST_START + 0.4f)
            frame()
            val pour = spawnDecor("trickle_pour")
            frame()
            val frames = (0 until 2 * TRICKLE_FRAMES).map {
                step(TRICKLE_FRAME_TIME)
                pour.swayFrame()
            }
            frames.toSet() shouldBe (0 until TRICKLE_FRAMES).toSet()
        }
    }

    describe("a drift decor") {

        it("draws its one frame through the telegraph and the gust") {
            val decor = zoneThenDecor(offset = TELEGRAPH_START, region = "drift_2x2_c")
            val frames = (0 until 20).map {
                step(0.1f)
                decor.decorRow() to decor.swayFrame()
            }
            frames.toSet() shouldBe setOf(NAMES.indexOf("drift_2x2_c") to 0)
        }
    }
})
