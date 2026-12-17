package com.maverick.game.engine.common.random

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class LayoutRandomTest : DescribeSpec({
    describe("LayoutRandom") {
        it("repeats its values after the same reseed") {
            val random = LayoutRandom()
            random.reseed(42L)
            val first = List(8) { random.nextInt(0, 1000) }
            random.reseed(42L)
            List(8) { random.nextInt(0, 1000) } shouldBe first
        }

        it("matches a SeededRandom of the same seed") {
            val random = LayoutRandom()
            random.reseed(7L)
            val expected = SeededRandom(7L)
            List(8) { random.nextFloat(0f, 1f) } shouldBe List(8) { expected.nextFloat(0f, 1f) }
        }
    }
})
