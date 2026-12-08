package com.maverick.game.engine.drawables.pixels

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class BayerThresholdsTest : DescribeSpec({

    fun ranksOf(thresholds: FloatArray) = thresholds.map { Math.round(it * thresholds.size - 0.5f) }

    describe("the Bayer thresholds") {

        it("are (m + 0.5) / 4 for the 2x2 matrix") {
            BayerThresholds.TWO.toList() shouldBe listOf(0.125f, 0.625f, 0.875f, 0.375f)
        }

        it("are the classic 4x4 matrix, row by row") {
            ranksOf(BayerThresholds.FOUR) shouldBe listOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
        }

        it("start the 8x8 matrix with the classic first row and first column") {
            val ranks = ranksOf(BayerThresholds.EIGHT)
            ranks.subList(0, 8) shouldBe listOf(0, 32, 8, 40, 2, 34, 10, 42)
            (0 until 8).map { ranks[it * 8] } shouldBe listOf(0, 48, 12, 60, 3, 51, 15, 63)
        }

        it("hold each threshold once") {
            for (table in listOf(BayerThresholds.TWO, BayerThresholds.FOUR, BayerThresholds.EIGHT)) {
                val n = table.size
                ranksOf(table).sorted() shouldBe (0 until n).toList()
                table.forEach { (it * n - 0.5f) shouldBe (Math.round(it * n - 0.5f).toFloat()) }
            }
        }

        it("turn on a share of the pixels equal to the density, in a stable order") {
            for (k in 0..64) {
                val density = k / 64f
                BayerThresholds.EIGHT.count { density > it } shouldBe k
            }
        }
    }
})
