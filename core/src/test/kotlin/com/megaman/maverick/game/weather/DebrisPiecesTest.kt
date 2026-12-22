package com.megaman.maverick.game.weather

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class DebrisPiecesTest : DescribeSpec({

    fun DebrisPieces.addAt(x: Float, variant: Byte) = add(
        x = x,
        y = 0f,
        velocityX = 0f,
        velocityY = 0f,
        variant = variant
    )

    describe("the variant of a piece") {

        it("stays with its piece when another one is removed") {
            val pieces = DebrisPieces(capacity = 3)
            pieces.addAt(x = 10f, variant = 1)
            pieces.addAt(x = 20f, variant = 2)
            pieces.addAt(x = 30f, variant = 3)

            pieces.remove(0)

            pieces.count shouldBe 2
            (0 until pieces.count).associate { pieces.x[it] to pieces.variant[it].toInt() } shouldBe
                mapOf(30f to 3, 20f to 2)
        }

        it("is 0 for a piece added with none in the place of a removed one") {
            val pieces = DebrisPieces(capacity = 1)
            pieces.addAt(x = 10f, variant = 5)
            pieces.remove(0)

            pieces.add(
                x = 20f,
                y = 0f,
                velocityX = 0f,
                velocityY = 0f
            )

            pieces.variant[0].toInt() shouldBe 0
        }
    }
})
