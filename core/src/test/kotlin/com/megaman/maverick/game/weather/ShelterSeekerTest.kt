package com.megaman.maverick.game.weather

import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val PPM = ConstVals.PPM.toFloat()

class ShelterSeekerTest : DescribeSpec({

    val seeker = ShelterSeeker()
    val out = GameRectangle()

    fun field(
        vararg blocks: GameRectangle,
        lees: List<GameRectangle> = emptyList(),
        walls: List<GameRectangle> = emptyList()
    ): ShelterField {
        val blockObjects = blocks.map { tileRect(it.getX(), it.getY(), it.getWidth(), it.getHeight()) } +
            walls.map { tileRect(it.getX(), it.getY(), it.getWidth(), it.getHeight(), stormCover = false) }
        val leeObjects = lees.map { tileRect(it.getX(), it.getY(), it.getWidth(), it.getHeight(), name = ShelterField.LEE) }
        val map = tiledMap(
            mapLayer(ConstKeys.BLOCKS, *blockObjects.toTypedArray()),
            mapLayer(ConstKeys.STORM_SHELTER, *leeObjects.toTypedArray())
        )
        val field = ShelterField()
        field.load(map, GameRectangle(0f, 0f, 40f * PPM, 14f * PPM), Facing.LEFT)
        return field
    }

    fun tiles(x: Float, y: Float, width: Float, height: Float) = GameRectangle(x, y, width, height)

    fun body(x: Float) = GameRectangle(x * PPM, PPM, PPM, PPM)

    val floor = tiles(0f, 0f, 40f, 1f)
    val rock = tiles(10f, 1f, 2f, 3f)

    describe("findNearestLee") {

        it("picks the nearest sheltered place on the right") {
            seeker.findNearestLee(field(floor, rock), body(4f), out) shouldBe true
            out.getX() / PPM shouldBe (7f plusOrMinus 0.001f)
            out.getY() / PPM shouldBe (1f plusOrMinus 0.001f)
        }

        it("picks the nearest sheltered place on the left when it is nearer") {
            seeker.findNearestLee(field(floor, rock, lees = listOf(tiles(2f, 1f, 1f, 2f))), body(4f), out) shouldBe true
            out.getX() / PPM shouldBe (2f plusOrMinus 0.001f)
        }

        it("hides a 1-tile body behind a 1-tile-tall rock") {
            val lowRock = tiles(10f, 1f, 1f, 1f)
            seeker.findNearestLee(field(floor, lowRock), body(5f), out) shouldBe true
            out.getX() / PPM shouldBe (7f plusOrMinus 0.001f)
        }

        it("gives the body itself when it is already sheltered") {
            seeker.findNearestLee(field(floor, rock), body(8f), out) shouldBe true
            out.getX() / PPM shouldBe (8f plusOrMinus 0.001f)
        }

        it("finds no lee out of reach") {
            seeker.findNearestLee(field(floor, rock), body(1f), out) shouldBe false
        }

        it("finds no lee past a pit") {
            val leftFloor = tiles(0f, 0f, 5f, 1f)
            val rightFloor = tiles(6f, 0f, 34f, 1f)
            seeker.findNearestLee(field(leftFloor, rightFloor, rock), body(4f), out) shouldBe false
        }

        it("finds no lee past a wall") {
            seeker.findNearestLee(field(floor, rock, walls = listOf(tiles(5.5f, 1f, 0.5f, 1f))), body(4f), out) shouldBe false
        }

        it("still finds the lee when the pit or the wall is on the other side") {
            val leftFloor = tiles(0f, 0f, 2f, 1f)
            val rightFloor = tiles(3f, 0f, 37f, 1f)
            seeker.findNearestLee(field(leftFloor, rightFloor, rock, walls = listOf(tiles(1f, 1f, 0.5f, 1f))), body(4f), out) shouldBe true
            out.getX() / PPM shouldBe (7f plusOrMinus 0.001f)
        }
    }
})
