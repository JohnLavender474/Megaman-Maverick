package com.megaman.maverick.game.entities.decorations

import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import java.util.Random

private const val PPM = ConstVals.PPM.toFloat()
private const val STEP = 1f / 60f

class RiftSandGrainsTest : DescribeSpec({

    val band = GameRectangle(10f * PPM, 5f * PPM, 3f * PPM, 38f)
    val reach = RiftSandGrains.MAX_SPEED_X * RiftSandGrains.LIFE

    fun grainsIn(wind: Facing): RiftSandGrains {
        val grains = RiftSandGrains(SeededRandom(Random(11L)))
        grains.reset(wind)
        return grains
    }

    it("blows grains out of the opening downwind, a short way, and keeps each one shorter than its life") {
        listOf(Facing.LEFT, Facing.RIGHT).forEach { wind ->
            val grains = grainsIn(wind)
            var seen = 0
            repeat(Math.round(5f / STEP)) {
                grains.update(
                    delta = STEP,
                    band = band
                )
                val pieces = grains.grains
                seen = maxOf(seen, pieces.count)
                for (i in 0 until pieces.count) withClue("$wind grain $i") {
                    (pieces.velocityX[i] * wind.value) shouldBeGreaterThan 0f
                    pieces.time[i] shouldBeLessThan RiftSandGrains.LIFE
                    if (wind == Facing.LEFT) {
                        pieces.x[i] shouldBeGreaterThan band.getX() - reach
                        pieces.x[i] shouldBeLessThan band.getMaxX()
                    } else {
                        pieces.x[i] shouldBeGreaterThan band.getX()
                        pieces.x[i] shouldBeLessThan band.getMaxX() + reach
                    }
                    pieces.y[i] shouldBeGreaterThan band.getY() - PPM
                    pieces.y[i] shouldBeLessThan band.getMaxY() + PPM
                }
            }
            seen shouldBeGreaterThan 0
            seen shouldBeLessThanOrEqual RiftSandGrains.CAPACITY
        }
    }

    it("fades each grain out in steps, and builds nothing: the count stays within its buffer over a long run") {
        val grains = grainsIn(Facing.LEFT)
        val counts = ArrayList<Int>()
        repeat(Math.round(20f / STEP)) {
            grains.update(
                delta = STEP,
                band = band
            )
            counts.add(grains.grains.count)
            for (i in 0 until grains.grains.count) {
                val alpha = grains.alphaOf(i)
                (alpha * RiftSandGrains.FADE_STEPS) shouldBe Math.round(alpha * RiftSandGrains.FADE_STEPS).toFloat()
                alpha shouldBeGreaterThan 0f
            }
        }
        counts.max() shouldBeLessThanOrEqual RiftSandGrains.CAPACITY
        counts.subList(counts.size / 2, counts.size).min() shouldBeGreaterThan 0
    }

    it("draws its grains only in the lightest shades") {
        val grains = grainsIn(Facing.LEFT)
        var seen = 0
        repeat(Math.round(5f / STEP)) {
            grains.update(
                delta = STEP,
                band = band
            )
            val pieces = grains.grains
            for (i in 0 until pieces.count) {
                pieces.variant[i].toInt() shouldBeGreaterThanOrEqual SandGrainArt.COLORS - RiftSandGrains.LIGHT_SHADES
                pieces.variant[i].toInt() shouldBeLessThanOrEqual SandGrainArt.COLORS - 1
                seen++
            }
        }
        seen shouldBeGreaterThan 0
    }
})
