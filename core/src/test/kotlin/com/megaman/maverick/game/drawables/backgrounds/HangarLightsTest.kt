package com.megaman.maverick.game.drawables.backgrounds

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe

class HangarLightsTest : DescribeSpec({

    val step = 1f / 60f

    fun HangarLights.frame(shine: Boolean) {
        begin()
        if (shine) add(
            x = 10f,
            y = 20f,
            radius = 80f,
            cap = 3
        )
        end(step)
    }

    describe("hangar lights") {
        it("holds a light through a short blink, then shrinks it and drops its brightest levels") {
            val lights = HangarLights()
            lights.frame(shine = true)

            repeat(8) { lights.frame(shine = false) }
            lights.size shouldBe 1
            lights.radius(0) shouldBe 80f

            repeat(10) { lights.frame(shine = false) }
            lights.radius(0) shouldBeLessThan 80f
            (lights.cap(0) < 3) shouldBe true

            repeat(20) { lights.frame(shine = false) }
            lights.size shouldBe 0
        }

        it("makes each brighter band narrower, with every second row ending earlier") {
            val lights = HangarLights()
            lights.halfWidth(
                radius = 80f,
                level = 1,
                dy = 0,
                row = 0
            ) shouldBe 80
            lights.halfWidth(
                radius = 80f,
                level = 1,
                dy = 0,
                row = 1
            ) shouldBe 74
            lights.halfWidth(
                radius = 80f,
                level = 3,
                dy = 0,
                row = 0
            ) shouldBe 29
            lights.halfWidth(
                radius = 80f,
                level = 3,
                dy = 40,
                row = 0
            ) shouldBe 0
        }
    }
})
