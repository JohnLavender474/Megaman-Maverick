package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.shapes.GameLine
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.utils.misc.LightSourceBatch
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

private class ReadLight(val center: Vector2, val radius: Int, val radiance: Float)

private fun LightSourceBatch.read(): Array<ReadLight> {
    val out = Array<ReadLight>()
    forEachLight { _, center, radius, radiance ->
        out.add(
            ReadLight(
                center = Vector2(center),
                radius = radius,
                radiance = radiance
            )
        )
    }
    return out
}

class LaserBeamLightsTest : DescribeSpec({

    describe("Laser.sendBeamLights") {

        it("sends one light at the start of a beam shorter than one light offset") {
            val batch = LightSourceBatch()

            Laser.sendBeamLights(
                line = GameLine(
                    x1 = 10f,
                    y1 = 20f,
                    x2 = 18f,
                    y2 = 20f
                ),
                lights = batch,
                keys = objectSetOf(1)
            )

            val lights = batch.read()
            lights.size shouldBe 1
            lights[0].center.x.isFinite() shouldBe true
            lights[0].center.y.isFinite() shouldBe true
            lights[0].center shouldBe Vector2(10f, 20f)
            lights[0].radius shouldBe ConstVals.PPM
            lights[0].radiance shouldBe 1.5f
        }

        it("sends one light per offset from start to end of a longer beam") {
            val batch = LightSourceBatch()

            Laser.sendBeamLights(
                line = GameLine(
                    x1 = 0f,
                    y1 = 0f,
                    x2 = 2f * ConstVals.PPM,
                    y2 = 0f
                ),
                lights = batch,
                keys = objectSetOf(1)
            )

            val lights = batch.read()
            lights.size shouldBe 5
            for (i in 0 until 5) lights[i].center shouldBe Vector2(i * 0.5f * ConstVals.PPM, 0f)
        }
    }
})
