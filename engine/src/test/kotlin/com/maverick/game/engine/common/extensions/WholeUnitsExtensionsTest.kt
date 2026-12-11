package com.maverick.game.engine.common.extensions

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.math.Vector3
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class WholeUnitsExtensionsTest : DescribeSpec({

    describe("Vector2.roundToWholeUnits") {

        it("rounds x and y to the nearest whole number") {
            Vector2(10.3f, -20.6f).roundToWholeUnits() shouldBe Vector2(10f, -21f)
        }
    }

    describe("Vector3.roundXYToWholeUnits") {

        it("rounds x and y and keeps z") {
            Vector3(10.6f, 20.4f, 0.5f).roundXYToWholeUnits() shouldBe Vector3(11f, 20f, 0.5f)
        }
    }
})
