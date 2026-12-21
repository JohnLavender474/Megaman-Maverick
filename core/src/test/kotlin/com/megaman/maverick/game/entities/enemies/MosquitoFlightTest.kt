package com.megaman.maverick.game.entities.enemies

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.random.SeededRandom
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import kotlin.math.abs

private const val DELTA = 1f / 60f
private const val TOLERANCE = 0.001f

class MosquitoFlightTest : DescribeSpec({

    val reach = Vector2(3f, 2f)

    describe("the flight of a mosquito") {

        it("stays within its reach") {
            val random = SeededRandom(1L)
            val offset = Vector2()
            repeat(20) { index ->
                val flight = MosquitoFlight()
                flight.reset(
                    reach = reach,
                    random = random
                )
                repeat(600) {
                    flight.update(DELTA)
                    flight.getOffset(offset)
                    withClue("flight $index at $offset") {
                        abs(offset.x) shouldBeLessThanOrEqual reach.x + TOLERANCE
                        abs(offset.y) shouldBeLessThanOrEqual reach.y + TOLERANCE
                    }
                }
            }
        }

        it("differs between two mosquitoes") {
            val random = SeededRandom(1L)
            val first = MosquitoFlight()
            val second = MosquitoFlight()
            first.reset(
                reach = reach,
                random = random
            )
            second.reset(
                reach = reach,
                random = random
            )
            var greatestGap = 0f
            repeat(120) {
                first.update(DELTA)
                second.update(DELTA)
                val gap = first.getOffset(Vector2()).dst(second.getOffset(Vector2()))
                greatestGap = maxOf(greatestGap, gap)
            }
            greatestGap shouldBeGreaterThan 1f
        }
    }
})
