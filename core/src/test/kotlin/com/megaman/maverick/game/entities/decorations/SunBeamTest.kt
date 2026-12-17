package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.GameEngine
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.drawables.sprites.SpritesSystem
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.updatables.UpdatablesSystem
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.testServices
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.mockk.every
import io.mockk.mockk

private const val PPM = ConstVals.PPM.toFloat()
private const val STEP = 1f / 60f
private const val FRAME_WIDTH = 32
private const val SHORT_FRAME_HEIGHT = 64
private const val LONG_FRAME_HEIGHT = 96
private const val LONG_TOP = SunBeam.DENSITY_ROWS * SHORT_FRAME_HEIGHT
private const val BEAM_ID = 12
private const val RIFT_ID = 11

private fun stubSunBeamAtlas(services: MegaServices) {
    val texture = mockk<Texture>(relaxed = true)
    every { texture.width } returns 256
    every { texture.height } returns 512
    val atlas = mockk<TextureAtlas>()
    every { atlas.findRegion("SunBeam/short") } returns AtlasRegion(
        texture,
        0,
        0,
        SunBeam.FRAMES * FRAME_WIDTH,
        SunBeam.DENSITY_ROWS * SHORT_FRAME_HEIGHT
    )
    every { atlas.findRegion("SunBeam/long") } returns AtlasRegion(
        texture,
        0,
        LONG_TOP,
        SunBeam.FRAMES * FRAME_WIDTH,
        SunBeam.DENSITY_ROWS * LONG_FRAME_HEIGHT
    )
    every { atlas.regions } returns Array()
    every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
}

private fun riftObject(stormLevel: Any?, name: String = RiftBackdrop.TAG): RectangleMapObject {
    val rift = RectangleMapObject(0f, 0f, 3f * PPM, 2f * PPM)
    rift.name = name
    rift.properties.put(ConstKeys.ID, RIFT_ID)
    if (stormLevel != null) rift.properties.put(RiftBackdrop.STORM_LEVEL_KEY, stormLevel)
    return rift
}

private fun beamProps(region: String?, rift: Any?, flip: Boolean = false): Properties {
    val spawnProps = props(
        ConstKeys.ID pairTo BEAM_ID,
        ConstKeys.BOUNDS pairTo GameRectangle(2f * PPM, 3f * PPM, PPM, 2f * PPM),
        ConstKeys.FLIP pairTo flip
    )
    if (region != null) spawnProps.put(ConstKeys.REGION, region)
    if (rift != null) spawnProps.put(SunBeam.RIFT_KEY, rift)
    return spawnProps
}

class SunBeamTest : DescribeSpec({

    lateinit var engine: GameEngine
    lateinit var services: MegaServices

    beforeEach {
        engine = GameEngine(Array<GameSystem>().apply {
            add(UpdatablesSystem())
            add(SpritesSystem(collector = {}))
        })
        services = testServices(engine = engine)
        stubSunBeamAtlas(services)
    }

    afterEach {
        engine.reset()
    }

    fun step(seconds: Float) = repeat(Math.round(seconds / STEP)) { engine.update(STEP) }

    fun spawnBeam(spawnProps: Properties): SunBeam {
        val beam = SunBeam(services)
        beam.spawn(spawnProps) shouldBe true
        engine.update(0f)
        return beam
    }

    fun SunBeam.frameColumn() = defaultSprite.regionX / FRAME_WIDTH

    describe("a sun beam") {

        it("draws the density row of its rift's storm level: full at 0, 2/3 at 1, 1/3 at 2") {
            for (level in 0..2) withClue("level $level") {
                val beam = spawnBeam(
                    beamProps(
                        region = SunBeam.SHORT,
                        rift = riftObject(level)
                    )
                )
                engine.update(STEP)
                beam.defaultSprite.hidden shouldBe false
                beam.defaultSprite.regionY / SHORT_FRAME_HEIGHT shouldBe level
            }
        }

        it("draws nothing at storm levels 3 and 4, and at a rift with no storm level") {
            listOf(3, 4, null).forEach { level ->
                withClue("level $level") {
                    val beam = spawnBeam(
                        beamProps(
                            region = SunBeam.SHORT,
                            rift = riftObject(level)
                        )
                    )
                    engine.update(STEP)
                    beam.defaultSprite.hidden shouldBe true
                }
            }
        }

        it("loops its 4 frames, each for its frame time") {
            val beam = spawnBeam(
                beamProps(
                    region = SunBeam.SHORT,
                    rift = riftObject(0)
                )
            )
            step(SunBeam.FRAME_TIME / 2f)
            val columns = mutableListOf(beam.frameColumn())
            repeat(SunBeam.FRAMES) {
                step(SunBeam.FRAME_TIME)
                columns.add(beam.frameColumn())
            }
            columns shouldBe listOf(0, 1, 2, 3, 0)
        }

        it("cuts each region into 4 frames by 3 rows, and fills its rect with the frame") {
            val beam = spawnBeam(
                beamProps(
                    region = SunBeam.LONG,
                    rift = riftObject(1)
                )
            )
            engine.update(STEP)
            val sprite = beam.defaultSprite
            sprite.regionWidth shouldBe FRAME_WIDTH
            sprite.regionHeight shouldBe LONG_FRAME_HEIGHT
            sprite.regionY shouldBe LONG_TOP + LONG_FRAME_HEIGHT
            sprite.x shouldBe 2f * PPM
            sprite.y shouldBe 3f * PPM
            sprite.width shouldBe PPM
            sprite.height shouldBe 2f * PPM
        }

        it("mirrors its art with flip=true, on each frame") {
            listOf(false, true).forEach { flip ->
                withClue("flip=$flip") {
                    val beam = spawnBeam(
                        beamProps(
                            region = SunBeam.SHORT,
                            rift = riftObject(0),
                            flip = flip
                        )
                    )
                    repeat(3) {
                        step(SunBeam.FRAME_TIME)
                        beam.defaultSprite.isFlipX shouldBe flip
                    }
                }
            }
        }
    }

    describe("a sun beam with bad map data") {

        fun refuses(spawnProps: Properties, id: Int) {
            val beam = SunBeam(services)
            beam.spawn(spawnProps)
            shouldThrow<IllegalArgumentException> { engine.update(0f) }.message shouldContain "id=$id"
            MegaGameEntities.remove(beam)
        }

        it("refuses a beam with no rift") {
            refuses(
                spawnProps = beamProps(
                    region = SunBeam.SHORT,
                    rift = null
                ),
                id = BEAM_ID
            )
        }

        it("refuses a rift that is not a rift backdrop") {
            refuses(
                spawnProps = beamProps(
                    region = SunBeam.SHORT,
                    rift = riftObject(
                        stormLevel = 0,
                        name = "SandField"
                    )
                ),
                id = BEAM_ID
            )
        }

        listOf(null, "medium").forEach { region ->
            it("refuses the region $region") {
                refuses(
                    spawnProps = beamProps(
                        region = region,
                        rift = riftObject(0)
                    ),
                    id = BEAM_ID
                )
            }
        }

        it("refuses a rift whose storm level is outside 0 to 4, and names the rift") {
            refuses(
                spawnProps = beamProps(
                    region = SunBeam.SHORT,
                    rift = riftObject(5)
                ),
                id = RIFT_ID
            )
        }
    }
})
