package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.shapes.GameLine
import com.maverick.game.engine.events.EventsManager
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.utils.misc.LightSourceBatch
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.mockk

class LaserBeamLightsTest : DescribeSpec({

    fun batch() = LightSourceBatch(
        owner = mockk(relaxed = true),
        events = EventsManager()
    )

    describe("Laser.sendBeamLights") {

        it("sends one light at the start of a beam shorter than one light offset") {
            val batch = batch()

            Laser.sendBeamLights(
                line = GameLine(
                    x1 = 10f,
                    y1 = 20f,
                    x2 = 18f,
                    y2 = 20f
                ),
                batch = batch,
                keys = objectSetOf(1)
            )

            batch.size shouldBe 1
            batch[0].center.x.isFinite() shouldBe true
            batch[0].center.y.isFinite() shouldBe true
            batch[0].center shouldBe Vector2(10f, 20f)
            batch[0].radius shouldBe ConstVals.PPM
            batch[0].radiance shouldBe 1.5f
        }

        it("sends one light per offset from start to end of a longer beam") {
            val batch = batch()

            Laser.sendBeamLights(
                line = GameLine(
                    x1 = 0f,
                    y1 = 0f,
                    x2 = 2f * ConstVals.PPM,
                    y2 = 0f
                ),
                batch = batch,
                keys = objectSetOf(1)
            )

            batch.size shouldBe 5
            for (i in 0 until 5) batch[i].center shouldBe Vector2(i * 0.5f * ConstVals.PPM, 0f)
        }
    }
})
