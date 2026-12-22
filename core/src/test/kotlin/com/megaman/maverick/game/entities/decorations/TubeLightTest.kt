package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.screens.levels.spawns.SpawnType
import com.megaman.maverick.game.testServices
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every
import io.mockk.mockk

private const val PPM = ConstVals.PPM.toFloat()
private const val STEP = 0.02f
private const val LIGHT_ID = 1459
private const val FRAME_WIDTH = 64
private const val FRAME_HEIGHT = 32

/** The top row of each strip in the stub atlas, which tells the strips apart. */
private val STRIP_TOPS = mapOf(
    "hum" to 0,
    "flicker" to 64
)

private fun stubAtlas(services: MegaServices) {
    val texture = mockk<Texture>(relaxed = true)
    every { texture.width } returns 512
    every { texture.height } returns 256
    val atlas = mockk<TextureAtlas>()
    every { atlas.regions } returns Array()
    STRIP_TOPS.forEach { (name, top) ->
        val frames = if (name == "flicker") TubeLight.FLICKER_FRAMES else TubeLight.HUM_FRAMES
        every { atlas.findRegion("TubeLight/$name") } returns
            AtlasRegion(texture, 0, top, frames * FRAME_WIDTH, FRAME_HEIGHT)
    }
    every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
}

class TubeLightTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices

    beforeEach {
        engine = GameEngine(Array<GameSystem>().apply { add(UpdatablesSystem()) })
        services = testServices(engine = engine)
        stubAtlas(services)
    }

    afterEach { engine.reset() }

    fun spawnLight(id: Int = LIGHT_ID, width: Float = 2f, height: Float = 1f, rooms: String? = "room"): TubeLight {
        val light = TubeLight(services)
        val spawnProps = props(
            ConstKeys.ID pairTo id,
            ConstKeys.BOUNDS pairTo GameRectangle(PPM, PPM, width * PPM, height * PPM)
        )
        if (rooms != null) spawnProps.put(SpawnType.SPAWN_ROOM, rooms)
        light.spawn(spawnProps) shouldBe true
        engine.update(0f)
        return light
    }

    fun TubeLight.strip() = STRIP_TOPS.entries.first { it.value == defaultSprite.regionY }.key

    fun TubeLight.frame() = defaultSprite.regionX / defaultSprite.regionWidth

    /** Each new picture (strip and frame) over [seconds], in order. */
    fun TubeLight.pictures(seconds: Float): List<Pair<String, Int>> {
        val pictures = mutableListOf(strip() to frame())
        repeat(Math.round(seconds / STEP)) {
            engine.update(STEP)
            val picture = strip() to frame()
            if (picture != pictures.last()) pictures.add(picture)
        }
        return pictures
    }

    fun TubeLight.secondsUntil(strip: String): Float {
        var seconds = 0f
        while (strip() != strip && seconds < 2f * TubeLight.MAX_FLICKER_GAP) {
            engine.update(STEP)
            seconds += STEP
        }
        strip() shouldBe strip
        return seconds
    }

    describe("a tube light") {

        it("runs the frames of its hum in order, without end") {
            val light = spawnLight()

            val pictures = light.pictures(2f)

            pictures.map { it.first }.distinct() shouldContainExactly listOf("hum")
            pictures.zipWithNext().forEach { (before, after) ->
                after.second shouldBe (before.second + 1) % TubeLight.HUM_FRAMES
            }
            (pictures.size > 2 * TubeLight.HUM_FRAMES) shouldBe true
        }

        it("flickers once through each frame after a gap, then hums again") {
            val light = spawnLight()

            val gap = light.secondsUntil("flicker")
            val flicker = light.pictures(1f)

            gap shouldBeGreaterThanOrEqual TubeLight.MIN_FLICKER_GAP - STEP
            gap shouldBeLessThanOrEqual TubeLight.MAX_FLICKER_GAP + STEP
            flicker.filter { it.first == "flicker" }.map { it.second } shouldContainExactly
                (0 until TubeLight.FLICKER_FRAMES).toList()
            flicker.last().first shouldBe "hum"
        }

        it("flickers at another time than its neighbour") {
            val gap = spawnLight(LIGHT_ID).secondsUntil("flicker")
            engine.reset()
            val neighbourGap = spawnLight(LIGHT_ID + 1).secondsUntil("flicker")

            neighbourGap shouldNotBe gap
        }

        it("draws in the rect of its map object, behind every other entity") {
            val sprite = spawnLight().defaultSprite

            listOf(sprite.x, sprite.y, sprite.width, sprite.height) shouldBe listOf(PPM, PPM, 2f * PPM, PPM)
            sprite.priority.value shouldBe PUMPWORKS_WHEEL_PRIORITY
        }
    }

    describe("a bad map object") {

        it("fails at its spawn for a rect of another size") {
            shouldThrow<IllegalArgumentException> {
                spawnLight(
                    width = 1f,
                    height = 2f
                )
            }
        }

        it("fails at its spawn without a room list") {
            shouldThrow<IllegalArgumentException> { spawnLight(rooms = null) }
        }
    }
})
