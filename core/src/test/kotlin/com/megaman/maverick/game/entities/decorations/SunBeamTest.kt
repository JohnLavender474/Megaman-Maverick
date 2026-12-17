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
private const val STEP = 1f / 100f
private const val BEAM_X = 2f * PPM
private const val BEAM_Y = 3f * PPM
private const val BEAM_ID = 12
private const val RIFT_ID = 11

private class BeamArt(val name: String, val frameWidth: Int, val frameHeight: Int, val top: Int)

private val BEAM_ARTS = listOf(
    BeamArt(
        name = "1356",
        frameWidth = 37,
        frameHeight = 41,
        top = 0
    ),
    BeamArt(
        name = "1357",
        frameWidth = 29,
        frameHeight = 42,
        top = 128
    ),
    BeamArt(
        name = "1358",
        frameWidth = 42,
        frameHeight = 57,
        top = 256
    ),
    BeamArt(
        name = "1359",
        frameWidth = 18,
        frameHeight = 58,
        top = 448
    ),
    BeamArt(
        name = "1360",
        frameWidth = 46,
        frameHeight = 41,
        top = 640
    )
)

private const val PLAIN_REGION = "1356"

private fun artOf(region: String) = BEAM_ARTS.first { it.name == region }

private fun stubSunBeamAtlas(services: MegaServices) {
    val texture = mockk<Texture>(relaxed = true)
    every { texture.width } returns 1024
    every { texture.height } returns 1024
    val atlas = mockk<TextureAtlas>()
    BEAM_ARTS.forEach { art ->
        every { atlas.findRegion("SunBeam/${art.name}") } returns AtlasRegion(
            texture,
            0,
            art.top,
            SunBeam.FRAMES * art.frameWidth,
            SunBeam.DENSITY_ROWS * art.frameHeight
        )
    }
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

private fun beamBounds(width: Float, height: Float) = GameRectangle(
    x = BEAM_X,
    y = BEAM_Y,
    width = width,
    height = height
)

private fun nativeBounds(region: String): GameRectangle {
    val art = artOf(region)
    return beamBounds(
        width = art.frameWidth * 2f,
        height = art.frameHeight * 2f
    )
}

private fun beamProps(
    region: String?,
    rift: Any?,
    bounds: GameRectangle = nativeBounds(PLAIN_REGION),
    flip: Boolean? = null
): Properties {
    val spawnProps = props(
        ConstKeys.ID pairTo BEAM_ID,
        ConstKeys.BOUNDS pairTo bounds
    )
    if (region != null) spawnProps.put(ConstKeys.REGION, region)
    if (rift != null) spawnProps.put(SunBeam.RIFT_KEY, rift)
    if (flip != null) spawnProps.put(ConstKeys.FLIP, flip)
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

    fun SunBeam.frameColumn() = defaultSprite.regionX / artOf(PLAIN_REGION).frameWidth

    describe("a sun beam") {

        it("draws the density row of its rift's storm level: full at 0, 2/3 at 1, 1/3 at 2") {
            for (level in 0..2) withClue("level $level") {
                val beam = spawnBeam(
                    beamProps(
                        region = PLAIN_REGION,
                        rift = riftObject(level)
                    )
                )
                engine.update(STEP)
                beam.defaultSprite.hidden shouldBe false
                beam.defaultSprite.regionY / artOf(PLAIN_REGION).frameHeight shouldBe level
            }
        }

        it("draws nothing at storm levels 3 and 4, and at a rift with no storm level") {
            listOf(3, 4, null).forEach { level ->
                withClue("level $level") {
                    val beam = spawnBeam(
                        beamProps(
                            region = PLAIN_REGION,
                            rift = riftObject(level)
                        )
                    )
                    engine.update(STEP)
                    beam.defaultSprite.hidden shouldBe true
                }
            }
        }

        it("loops its 12 frames, each for its frame time") {
            val beam = spawnBeam(
                beamProps(
                    region = PLAIN_REGION,
                    rift = riftObject(0)
                )
            )
            step(SunBeam.FRAME_TIME / 2f)
            val columns = mutableListOf(beam.frameColumn())
            repeat(SunBeam.FRAMES) {
                step(SunBeam.FRAME_TIME)
                columns.add(beam.frameColumn())
            }
            columns shouldBe (0 until SunBeam.FRAMES).toList() + 0
        }

        BEAM_ARTS.forEach { art ->
            it("cuts ${art.name} into 12 frames by 3 rows, and draws the frame at 2 px per art px in its rect") {
                val beam = spawnBeam(
                    beamProps(
                        region = art.name,
                        rift = riftObject(1),
                        bounds = nativeBounds(art.name)
                    )
                )
                engine.update(STEP)
                val sprite = beam.defaultSprite
                sprite.regionWidth shouldBe art.frameWidth
                sprite.regionHeight shouldBe art.frameHeight
                sprite.regionY shouldBe art.top + art.frameHeight
                sprite.x shouldBe BEAM_X
                sprite.y shouldBe BEAM_Y
                sprite.width shouldBe art.frameWidth * 2f
                sprite.height shouldBe art.frameHeight * 2f
                sprite.isFlipX shouldBe false
            }
        }

        it("takes flip=false") {
            val beam = spawnBeam(
                beamProps(
                    region = PLAIN_REGION,
                    rift = riftObject(0),
                    flip = false
                )
            )
            engine.update(STEP)
            beam.defaultSprite.isFlipX shouldBe false
        }
    }

    describe("a sun beam with bad map data") {

        fun refuses(spawnProps: Properties, id: Int): String {
            val beam = SunBeam(services)
            beam.spawn(spawnProps)
            val message = shouldThrow<IllegalArgumentException> { engine.update(0f) }.message!!
            message shouldContain "id=$id"
            MegaGameEntities.remove(beam)
            return message
        }

        it("refuses a beam with no rift") {
            refuses(
                spawnProps = beamProps(
                    region = PLAIN_REGION,
                    rift = null
                ),
                id = BEAM_ID
            )
        }

        it("refuses a rift that is not a rift backdrop") {
            refuses(
                spawnProps = beamProps(
                    region = PLAIN_REGION,
                    rift = riftObject(
                        stormLevel = 0,
                        name = "SandField"
                    )
                ),
                id = BEAM_ID
            )
        }

        listOf(null, "sliver", "shaft", "fan", "low", "twin", "1355", "1361").forEach { region ->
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
                    region = PLAIN_REGION,
                    rift = riftObject(5)
                ),
                id = RIFT_ID
            )
        }

        it("refuses flip=true, as the art is never mirrored") {
            refuses(
                spawnProps = beamProps(
                    region = PLAIN_REGION,
                    rift = riftObject(0),
                    flip = true
                ),
                id = BEAM_ID
            ) shouldContain ConstKeys.FLIP
        }

        listOf(
            beamBounds(
                width = 2f * PPM,
                height = 3f * PPM
            ),
            beamBounds(
                width = 3f * PPM,
                height = 2f * PPM
            ),
            beamBounds(
                width = 4f * PPM,
                height = 4f * PPM
            ),
            beamBounds(
                width = 84f,
                height = 116f
            ),
            nativeBounds(PLAIN_REGION)
        ).forEach { bounds ->
            it("refuses a 1358 rect of ${bounds.getWidth()} x ${bounds.getHeight()} px: it never stretches") {
                refuses(
                    spawnProps = beamProps(
                        region = "1358",
                        rift = riftObject(0),
                        bounds = bounds
                    ),
                    id = BEAM_ID
                ) shouldContain "84.0 x 114.0"
            }
        }
    }
})
