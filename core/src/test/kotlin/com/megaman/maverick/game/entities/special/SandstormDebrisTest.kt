package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.maps.MapObject
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.decorations.Tumbleweed
import com.megaman.maverick.game.weather.ShelterField
import com.megaman.maverick.game.weather.StormRoomMap
import com.megaman.maverick.game.weather.mapLayer
import com.megaman.maverick.game.weather.tileRect
import com.megaman.maverick.game.weather.tiledMap
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import java.util.Random

private const val PPM = ConstVals.PPM.toFloat()
private const val DELTA = 1f / 120f

class SandstormDebrisTest : DescribeSpec({

    val zone = GameRectangle(0f, 0f, 30f * PPM, 14f * PPM)

    val weedSpawns = mutableListOf<Pair<Float, Float>>()
    var liveWeeds = 0

    beforeEach {
        weedSpawns.clear()
        liveWeeds = 0
    }

    fun debris(vararg rocks: MapObject): SandstormDebris {
        val field = ShelterField()
        field.load(tiledMap(mapLayer(ConstKeys.BLOCKS, tileRect(0f, 0f, 30f, 1f), *rocks)), zone, Facing.LEFT)
        val map = StormRoomMap().apply { build(field, zone, Facing.LEFT) }
        val frames = Array<TextureRegion>().apply { repeat(4) { add(mockk(relaxed = true)) } }
        return SandstormDebris(
            random = SeededRandom(Random(3L)),
            chipFrames = frames,
            tumbleweedCount = { liveWeeds },
            spawnTumbleweed = { x, floorY ->
                weedSpawns.add(x to floorY)
                liveWeeds++
            }
        ).apply { reset(map, zone, Facing.LEFT) }
    }

    fun SandstormDebris.run(
        seconds: Float,
        view: GameRectangle,
        groundY: Float = Float.NaN,
        onFrame: () -> Unit = {}
    ) =
        repeat(Math.round(seconds / DELTA)) {
            update(DELTA, view, groundY)
            onFrame()
        }

    describe("the chips") {

        it("spawn 0.07 to 0.16 s apart through the gust, and none after it") {
            val debris = debris()
            val wide = GameRectangle(-70f * PPM, 0f, 100f * PPM, 14f * PPM)
            debris.startGust(2.5f)
            var spawned = 0
            var last = 0
            debris.run(1f, wide) {
                if (debris.chipCount > last) spawned += debris.chipCount - last
                last = debris.chipCount
            }
            spawned shouldBeInRange 7..15

            debris.endGust()
            debris.run(0.5f, wide) {
                (debris.chipCount <= last) shouldBe true
                last = debris.chipCount
            }
        }

        it("are removed at the downwind view edge") {
            val debris = debris()
            val narrow = GameRectangle(4f * PPM, 0f, 4f * PPM, 14f * PPM)
            debris.startGust(2.5f)
            debris.run(DELTA, narrow)
            debris.chipCount shouldBe 1
            debris.endGust()
            debris.run(0.5f, narrow)
            debris.chipCount shouldBe 0
        }
    }

    describe("the tumbleweeds") {

        it("roll 2 per gust") {
            val debris = debris()
            val view = GameRectangle(4f * PPM, 0f, 16f * PPM, 14f * PPM)
            debris.startGust(2.5f)
            debris.run(2.5f, view, groundY = PPM)
            weedSpawns.size shouldBe 2
        }

        it("roll one per 1.25 s of gust, at least one, each at 20 to 85% of its own equal slot") {
            for ((gust, count) in listOf(1f to 1, 2.5f to 2, 6f to 4)) {
                weedSpawns.clear()
                liveWeeds = 0
                val debris = debris()
                val view = GameRectangle(4f * PPM, 0f, 16f * PPM, 14f * PPM)
                debris.startGust(gust)
                val starts = mutableListOf<Float>()
                var last = 0
                var time = 0f
                debris.run(gust, view, groundY = PPM) {
                    time += DELTA
                    if (weedSpawns.size > last) repeat(weedSpawns.size - last) { starts.add(time) }
                    last = weedSpawns.size
                }
                withClue("a gust of $gust s") {
                    starts.size shouldBe count
                    starts.forEachIndexed { slot, start ->
                        val inSlot = start / gust * count - slot
                        withClue("weed ${slot + 1} at $start s") {
                            inSlot shouldBeGreaterThanOrEqual 0.2f - DELTA * count / gust
                            inSlot shouldBeLessThanOrEqual 0.85f + DELTA * count / gust
                        }
                    }
                }
            }
        }

        it("spawn fully outside the view on the upwind side, on the floor") {
            val debris = debris()
            val view = GameRectangle(4f * PPM, 0f, 16f * PPM, 14f * PPM)
            debris.startGust(2.5f)
            debris.run(2.5f, view, groundY = PPM)
            weedSpawns.size shouldBe 2
            weedSpawns.forEach { (x, floorY) ->
                x - Tumbleweed.DEF.size / 2f shouldBeGreaterThanOrEqual view.getMaxX()
                floorY shouldBe PPM
            }
        }

        it("do not spawn past the cap of live tumbleweeds") {
            val debris = debris()
            val view = GameRectangle(4f * PPM, 0f, 16f * PPM, 14f * PPM)
            liveWeeds = Tumbleweed.DEF.capacity
            debris.startGust(2.5f)
            debris.run(2.5f, view, groundY = PPM)
            weedSpawns.size shouldBe 0
        }

        it("do not spawn with a block less than 6 tiles downwind") {
            val debris = debris(tileRect(16f, 1f, 1f, 2f))
            val view = GameRectangle(4f * PPM, 0f, 16f * PPM, 14f * PPM)
            debris.startGust(2.5f)
            debris.run(2.5f, view, groundY = PPM)
            weedSpawns.size shouldBe 0
        }
    }
})
