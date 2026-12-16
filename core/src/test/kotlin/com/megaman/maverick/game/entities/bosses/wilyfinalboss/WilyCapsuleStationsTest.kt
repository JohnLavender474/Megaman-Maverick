package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.util.Random
import kotlin.math.abs

class WilyCapsuleStationsTest : DescribeSpec({

    val room = GameRectangle(100f * T, 50f * T, 16f * T, 14f * T)

    describe("stations") {
        it("has 4 to 5 stations inside the upper half of the room, the hull clear of the walls and the ceiling") {
            WilyCapsuleStations.COUNT shouldBeInRange 4..5
            for (station in 0 until WilyCapsuleStations.COUNT) {
                val position = WilyCapsuleStations.position(station, room, Vector2())
                withClue("station $station at $position") {
                    (position.x - room.getX() >= 3f * T && room.getMaxX() - position.x >= 3f * T) shouldBe true
                    (position.y - room.getY() >= 7f * T && room.getMaxY() - position.y >= 2f * T) shouldBe true
                }
            }
        }
    }

    describe("next") {
        it("moves to another station for every card but a dive, and visits every station") {
            val random = SeededRandom(Random(7L))
            val visited = HashSet<Int>()
            var current = 0
            for (card in WilyCapsuleCard.entries) {
                if (card == WilyCapsuleCard.DIVE) continue
                repeat(40) {
                    val next = WilyCapsuleStations.next(
                        current = current,
                        card = card,
                        megamanX = room.getX() + 3f * T,
                        room = room,
                        random = random
                    )
                    next shouldNotBe current
                    visited.add(next)
                    current = next
                }
            }
            visited shouldContainAll (0 until WilyCapsuleStations.COUNT).toList()
        }

        it("dives from the high station nearest Mega Man") {
            val random = SeededRandom(Random(7L))
            for (megamanTile in 0..16) {
                val megamanX = room.getX() + megamanTile * T
                val station = WilyCapsuleStations.next(
                    current = 0,
                    card = WilyCapsuleCard.DIVE,
                    megamanX = megamanX,
                    room = room,
                    random = random
                )
                WilyCapsuleStations.isHigh(station) shouldBe true
                val chosen = abs(WilyCapsuleStations.position(station, room, Vector2()).x - megamanX)
                for (other in 0 until WilyCapsuleStations.COUNT) {
                    if (!WilyCapsuleStations.isHigh(other)) continue
                    val distance = abs(WilyCapsuleStations.position(other, room, Vector2()).x - megamanX)
                    withClue("Mega Man at tile $megamanTile, station $station vs $other") {
                        (chosen <= distance) shouldBe true
                    }
                }
            }
        }
    }
})
