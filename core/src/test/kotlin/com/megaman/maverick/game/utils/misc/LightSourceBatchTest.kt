package com.megaman.maverick.game.utils.misc

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.extensions.objectSetOf
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs

private class ReadLight(val keys: ObjectSet<Int>, val center: Vector2, val radius: Int, val radiance: Float)

private fun LightSourceBatch.read(): Array<ReadLight> {
    val out = Array<ReadLight>()
    forEachLight { keys, center, radius, radiance ->
        out.add(
            ReadLight(
                keys = keys,
                center = Vector2(center),
                radius = radius,
                radiance = radiance
            )
        )
    }
    return out
}

class LightSourceBatchTest : DescribeSpec({

    describe("a light-source batch") {

        it("copies the center at add, so a later change to the caller's vector does not move the light") {
            val batch = LightSourceBatch()
            val scratch = Vector2(1f, 2f)

            batch.add(
                keys = objectSetOf(1),
                center = scratch,
                radius = 32,
                radiance = 1f
            )
            scratch.set(-9f, -9f)

            batch.read()[0].center shouldBe Vector2(1f, 2f)
        }

        it("visits the lights in add order with their keys, radius and radiance") {
            val batch = LightSourceBatch()
            val keys1: ObjectSet<Int> = objectSetOf(1)
            val keys2: ObjectSet<Int> = objectSetOf(2)

            batch.add(
                keys = keys1,
                center = Vector2(1f, 2f),
                radius = 32,
                radiance = 1f
            )
            batch.add(
                keys = keys2,
                center = Vector2(3f, 4f),
                radius = 64,
                radiance = 2f
            )

            val lights = batch.read()
            lights.size shouldBe 2
            lights[0].keys shouldBeSameInstanceAs keys1
            lights[0].center shouldBe Vector2(1f, 2f)
            lights[0].radius shouldBe 32
            lights[0].radiance shouldBe 1f
            lights[1].keys shouldBeSameInstanceAs keys2
            lights[1].center shouldBe Vector2(3f, 4f)
            lights[1].radius shouldBe 64
            lights[1].radiance shouldBe 2f
        }

        it("visits nothing after clear, and reuses its lights for the next adds") {
            val batch = LightSourceBatch()
            batch.add(
                keys = objectSetOf(1),
                center = Vector2(1f, 2f),
                radius = 32,
                radiance = 1f
            )

            batch.clear()
            batch.read().size shouldBe 0

            batch.add(
                keys = objectSetOf(1),
                center = Vector2(5f, 6f),
                radius = 96,
                radiance = 3f
            )
            val lights = batch.read()
            lights.size shouldBe 1
            lights[0].center shouldBe Vector2(5f, 6f)
            lights[0].radius shouldBe 96
            lights[0].radiance shouldBe 3f
        }
    }
})
