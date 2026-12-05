package com.megaman.maverick.game.weather

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import java.util.Random

private const val PPM = ConstVals.PPM.toFloat()
private const val DELTA = 1f / 120f

class StormDebrisTest : DescribeSpec({

    val zone = GameRectangle(0f, 0f, 30f * PPM, 14f * PPM)

    fun debris(): StormDebris {
        val field = ShelterField()
        field.load(tiledMap(mapLayer(ConstKeys.BLOCKS, tileRect(0f, 0f, 30f, 1f))), zone, Facing.LEFT)
        val map = StormRoomMap().apply { build(field, zone, Facing.LEFT) }
        return StormDebris(SeededRandom(Random(3L)), Array<TextureRegion>(), Array(), Array()).apply {
            reset(map, zone, Facing.LEFT)
        }
    }

    fun StormDebris.run(seconds: Float, view: GameRectangle, groundY: Float = Float.NaN, onFrame: () -> Unit = {}) =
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
            var spawned = 0
            var last = 0
            debris.run(2.5f, view, groundY = PPM) {
                if (debris.tumbleweedCount > last) spawned += debris.tumbleweedCount - last
                last = debris.tumbleweedCount
            }
            spawned shouldBe 2
        }
    }
})
