package com.megaman.maverick.game.entities.decorations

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
import com.megaman.maverick.game.TestAtlas
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.special.SandstormZone
import com.megaman.maverick.game.entities.special.asStormZone
import com.megaman.maverick.game.entities.special.wakeStormZones
import com.megaman.maverick.game.state.Performance
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.testTexture
import com.megaman.maverick.game.weather.StormPhase
import com.megaman.maverick.game.weather.tiledMap
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.mockk.every

private const val PPM = ConstVals.PPM.toFloat()
private val STEP = Performance.MEDIUM.fixedStep
private const val TILE_PX = 32
private const val TELEGRAPH_START = 3f
private const val GUST_START = 4.5f
private const val GUST_END = 7f

private val SWAYING = listOf("lee_end", "lee_bloom", "lee_face", "lee_bud")
private val STILL = listOf("drift_1x1", "drift_2x1_a", "drift_2x1_b", "drift_2x2_a", "drift_2x2_c", "drift_2x2_d")
private val NAMES = SWAYING + STILL

private fun stubDecorAtlas(services: MegaServices) {
    val texture = testTexture()
    val other = AtlasRegion(texture, 0, 512, 96, 96)
    val windbreak = "Decor/windbreak_3x3" to AtlasRegion(texture, 0, 0, 768, 288)
    val regions = NAMES.withIndex().associate { (row, name) ->
        val width = if (name in SWAYING) 3 * TILE_PX else TILE_PX
        "Decor/$name" to AtlasRegion(texture, 0, row * TILE_PX, width, TILE_PX)
    }
    val atlas = TestAtlas { (regions + windbreak)[it] ?: other }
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

    fun spawnZone(
        offset: Float,
        x: Float = 0f,
        zone: SandstormZone = SandstormZone(services),
        direction: String? = null
    ): SandstormZone {
        val zoneProps = props(
            ConstKeys.ID pairTo 70,
            ConstKeys.BOUNDS pairTo GameRectangle(x * PPM, 0f, 20f * PPM, 14f * PPM),
            ConstKeys.PHASE pairTo offset
        )
        if (direction != null) zoneProps.put(ConstKeys.DIRECTION, direction)
        zone.spawn(zoneProps.asStormZone()) shouldBe true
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

    fun SandstormDecor.swayFrame(): Int {
        val sprite = defaultSprite
        val left = if (sprite.isFlipX) sprite.regionX - sprite.regionWidth else sprite.regionX
        return left / TILE_PX
    }

    fun SandstormDecor.decorRow() = defaultSprite.regionY / TILE_PX

    fun zoneThenDecor(offset: Float, region: String = "lee_bloom", direction: String? = null): SandstormDecor {
        spawnZone(offset, direction = direction)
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

    describe("the mirror of a lee or drift decor") {

        it("draws each lee and drift decor mirrored in a zone whose wind blows right, on the same frame") {
            spawnZone(offset = 0f, direction = ConstKeys.RIGHT)
            frame()
            NAMES.forEachIndexed { row, name ->
                val decor = spawnDecor(name, x = 1f + row)
                frame()
                withClue(name) {
                    decor.defaultSprite.isFlipX shouldBe true
                    decor.defaultSprite.isFlipY shouldBe false
                    decor.decorRow() shouldBe row
                    decor.swayFrame() shouldBe 0
                    decor.defaultSprite.x shouldBe (1f + row) * PPM
                }
            }
        }

        it("draws each lee and drift decor as drawn in a zone whose wind blows left") {
            spawnZone(offset = 0f, direction = ConstKeys.LEFT)
            frame()
            NAMES.forEachIndexed { row, name ->
                val decor = spawnDecor(name, x = 1f + row)
                frame()
                withClue(name) { decor.defaultSprite.isFlipX shouldBe false }
            }
        }

        it("draws a decor as drawn in a zone with no direction") {
            zoneThenDecor(offset = 0f, region = "drift_2x1_a").defaultSprite.isFlipX shouldBe false
        }

        it("draws a decor as drawn with no zone") {
            val decor = spawnDecor("lee_face")
            frame()
            decor.defaultSprite.isFlipX shouldBe false
        }

        it("draws a decor as drawn outside a zone whose wind blows right") {
            spawnZone(offset = 0f, direction = ConstKeys.RIGHT)
            frame()
            val decor = spawnDecor("drift_1x1", x = 25f)
            frame()
            decor.defaultSprite.isFlipX shouldBe false
        }

        it("draws a decor as drawn after its zone whose wind blows right is destroyed") {
            val zone = spawnZone(offset = 0f, direction = ConstKeys.RIGHT)
            frame()
            val decor = spawnDecor("lee_end")
            frame()
            decor.defaultSprite.isFlipX shouldBe true
            zone.destroy()
            frame()
            decor.defaultSprite.isFlipX shouldBe false
        }

        it("draws a decor as drawn when its pooled zone spawns again in another place, with wind right") {
            val zone = spawnZone(offset = 0f, direction = ConstKeys.RIGHT)
            frame()
            val decor = spawnDecor("drift_2x2_a")
            frame()
            zone.destroy()
            frame()
            spawnZone(offset = 0f, x = 30f, zone = zone, direction = ConstKeys.RIGHT)
            frame()
            frame()
            decor.defaultSprite.isFlipX shouldBe false
        }

        it("plays the gust sway mirrored, with frames 0, 1, 2, 1 at 0.2 s") {
            val decor = zoneThenDecor(offset = GUST_START, direction = ConstKeys.RIGHT)
            decor.framesAt(listOf(0.1f, 0.3f, 0.5f, 0.7f, 0.9f), startTime = 2f * STEP) shouldBe listOf(0, 1, 2, 1, 0)
            decor.defaultSprite.isFlipX shouldBe true
        }

        it("mirrors a decor once a zone whose wind blows right spawns after it") {
            val decor = spawnDecor("lee_bud")
            frame()
            decor.defaultSprite.isFlipX shouldBe false
            spawnZone(offset = 0f, direction = ConstKeys.RIGHT)
            frame()
            frame()
            decor.defaultSprite.isFlipX shouldBe true
        }

        it("does not mirror a windbreak in a zone whose wind blows right") {
            val decor = zoneThenDecor(offset = 0f, region = "windbreak_3x3", direction = ConstKeys.RIGHT)
            decor.defaultSprite.isFlipX shouldBe false
        }
    }

    describe("a windbreak") {
        it("ruffles in calm, gathers speed in warning, flaps in gust and settles through the tail") {
            val decor = zoneThenDecor(offset = 0f, region = "windbreak_3x3")
            val sprite = decor.defaultSprite
            sprite.width shouldBe 96f
            sprite.height shouldBe 96f
            sprite.regionY shouldBe 0
            step(0.22f)
            sprite.regionX shouldBe 96
            step(TELEGRAPH_START)
            sprite.regionY shouldBe 96
            step(GUST_START - TELEGRAPH_START)
            sprite.regionY shouldBe 192
            val column = sprite.regionX / 96
            step(0.24f)
            sprite.regionX / 96 shouldBe (column + 4) % 8
            step(GUST_END - GUST_START)
            sprite.regionY shouldBe 96
            step(1f)
            sprite.regionY shouldBe 0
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
