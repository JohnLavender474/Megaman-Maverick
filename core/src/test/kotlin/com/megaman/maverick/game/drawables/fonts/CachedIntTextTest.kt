package com.megaman.maverick.game.drawables.fonts

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs

class CachedIntTextTest : DescribeSpec({

    describe("CachedIntText.get") {

        it("builds the text once while the value stays the same") {
            var builds = 0
            val cache = CachedIntText { value -> builds++; "COINS: $value" }
            val first = cache.get(0)
            cache.get(0) shouldBeSameInstanceAs first
            first shouldBe "COINS: 0"
            builds shouldBe 1
        }

        it("builds the text again when the value changes") {
            var builds = 0
            val cache = CachedIntText { value -> builds++; "COINS: $value" }
            cache.get(3)
            cache.get(4) shouldBe "COINS: 4"
            cache.get(3) shouldBe "COINS: 3"
            builds shouldBe 3
        }
    }
})
