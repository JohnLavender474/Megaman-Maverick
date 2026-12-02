package com.megaman.maverick.game.audio

import com.megaman.maverick.game.ConstVals
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

class ProximityGainTest : DescribeSpec({

    val gain = ProximityGain(nearTiles = 2f, farTiles = 16f)

    fun tiles(value: Float) = value * ConstVals.PPM

    it("is 1 at or under the near distance") {
        gain.gainAt(0f) shouldBe 1f
        gain.gainAt(tiles(2f)) shouldBe 1f
    }

    it("falls linearly between the near and the far distance") {
        gain.gainAt(tiles(9f)) shouldBe (0.5f plusOrMinus 0.001f)
    }

    it("is 0 at or over the far distance") {
        gain.gainAt(tiles(16f)) shouldBe 0f
        gain.gainAt(Float.MAX_VALUE) shouldBe 0f
    }

    it("throws when the far distance is not past the near distance") {
        shouldThrow<IllegalArgumentException> { ProximityGain(nearTiles = 4f, farTiles = 4f) }
    }
})
