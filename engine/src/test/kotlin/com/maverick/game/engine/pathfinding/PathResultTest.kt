package com.maverick.game.engine.pathfinding

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs

class PathResultTest : DescribeSpec({

    describe("PathResult") {
        it("gives the steps in the order they were added") {
            val result = PathResult()
            result.addStep(column = 1, row = 2, move = PathMove.WALK)
            result.addStep(column = 2, row = 2, move = PathMove.FALL)
            result.addStep(column = 3, row = 0, move = PathMove.NONE)

            result.size shouldBe 3
            result[0].column shouldBe 1
            result[0].row shouldBe 2
            result[0].move shouldBe PathMove.WALK
            result[1].move shouldBe PathMove.FALL
            result[2].column shouldBe 3
            result[2].row shouldBe 0
            result[2].move shouldBe PathMove.NONE
        }

        it("throws for an index outside 0 until size") {
            val result = PathResult()
            shouldThrow<IndexOutOfBoundsException> { result[0] }
            result.addStep(column = 0, row = 0, move = PathMove.NONE)
            shouldThrow<IndexOutOfBoundsException> { result[1] }
            shouldThrow<IndexOutOfBoundsException> { result[-1] }
        }

        it("has no steps after a clear") {
            val result = PathResult()
            result.addStep(column = 0, row = 0, move = PathMove.NONE)
            result.clear()

            result.size shouldBe 0
            shouldThrow<IndexOutOfBoundsException> { result[0] }
        }

        it("reuses its step objects after a clear") {
            val result = PathResult()
            result.addStep(column = 0, row = 0, move = PathMove.FLY)
            result.addStep(column = 1, row = 0, move = PathMove.NONE)
            val first = result[0]
            val second = result[1]
            result.clear()
            result.addStep(column = 5, row = 6, move = PathMove.WALK)
            result.addStep(column = 7, row = 8, move = PathMove.NONE)

            result[0] shouldBeSameInstanceAs first
            result[1] shouldBeSameInstanceAs second
            result[0].column shouldBe 5
            result[1].row shouldBe 8
        }

        it("keeps the search count through a clear") {
            val result = PathResult()
            result.searchCount = 4
            result.clear()
            result.searchCount shouldBe 4
        }
    }
})
