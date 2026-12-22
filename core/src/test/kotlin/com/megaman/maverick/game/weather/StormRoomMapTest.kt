package com.megaman.maverick.game.weather

import com.badlogic.gdx.maps.MapObject
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe

private const val PPM = ConstVals.PPM.toFloat()
private const val TILE = StormRoomMap.NES_PX_PER_TILE

class StormRoomMapTest : DescribeSpec({

    val zone = GameRectangle(0f, 0f, 30f * PPM, 14f * PPM)
    val floor = tileRect(0f, 0f, 30f, 1f)

    fun roomMap(vararg blocks: MapObject): StormRoomMap {
        val field = ShelterField()
        field.load(tiledMap(mapLayer(ConstKeys.BLOCKS, floor, *blocks)), zone, Facing.LEFT)
        return StormRoomMap().apply { build(field, zone, Facing.LEFT) }
    }

    describe("the room map") {

        it("gives a 1-tile-tall rock a pocket 1 tile tall and 3 tiles wide") {
            val map = roomMap(tileRect(14f, 1f, 2f, 1f))
            var pocket = 0
            for (y in 0 until map.height) for (x in 0 until map.width) {
                if (map.left + x < 0 || map.kinds[y * map.width + x] != StormRoomMap.POCKET) continue
                pocket++
                withClue("pocket px $x,$y") {
                    (map.top - y - 1) / TILE shouldBe 1
                    (map.left + x) / TILE shouldBeInRange 11..13
                }
            }
            pocket shouldBe 3 * TILE * TILE
        }

        it("ends the strips 0, 4 or 8 px past the far end of a pocket, the same in each band of 8 rows, never inside") {
            val map = roomMap(tileRect(14f, 1f, 2f, 3f))
            val farEnd = 11 * TILE - map.left
            val extrasOfBands = HashMap<Int, MutableSet<Int>>()
            for (y in 0 until map.height) {
                val row = y * map.width
                if (map.kinds[row + farEnd] != StormRoomMap.POCKET) continue
                withClue("pocket px $farEnd,$y") { map.stripClip[row + farEnd] shouldBe StormRoomMap.STRIPS_OFF }
                var extra = 0
                while (map.stripClip[row + farEnd - 1 - extra] == StormRoomMap.STRIPS_OFF) extra++
                withClue("row $y") { (extra in setOf(0, 4, 8)) shouldBe true }
                extrasOfBands.getOrPut(Math.floorDiv(map.top - y, StormRoomMap.BAND_ROWS)) { HashSet() }.add(extra)
            }
            extrasOfBands.values.forEach { it.size shouldBe 1 }
            extrasOfBands.values.flatten().toSet().size shouldBeGreaterThan 1
        }
    }
})
