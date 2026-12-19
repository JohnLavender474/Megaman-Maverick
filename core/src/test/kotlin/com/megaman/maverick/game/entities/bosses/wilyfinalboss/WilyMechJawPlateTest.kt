package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val TICK = 1f / 60f

class WilyMechJawPlateTest : DescribeSpec({

    class Sample(val phase: WilyMechJawPlatePhase, val frame: Int, val openToShots: Boolean)

    fun run(seconds: Float, openDuration: Float = WilyMechJawPlate.OPEN_DUR): List<Sample> {
        val plate = WilyMechJawPlate()
        plate.open(openDuration)
        val samples = ArrayList<Sample>()
        var elapsed = 0f
        while (elapsed < seconds) {
            samples.add(Sample(plate.phase, plate.frame, plate.openToShots))
            plate.update(TICK)
            elapsed += TICK
        }
        return samples
    }

    describe("a jaw plate") {
        it("is closed at frame 0 and shut to shots before it opens") {
            val plate = WilyMechJawPlate()
            plate.update(1f)
            plate.phase shouldBe WilyMechJawPlatePhase.CLOSED
            plate.frame shouldBe WilyMechJawPlate.CLOSED_FRAME
            plate.openToShots shouldBe false
        }

        it("plays the tell, the drop frames 2 to 5, holds frame 6, closes in reverse and ends closed") {
            val frames = run(5f).map { it.frame }.distinctConsecutive()
            frames shouldBe listOf(1, 2, 3, 4, 5, 6, 5, 4, 3, 2, 1, 0)
        }

        it("is open to shots from drop frame 4 until the close starts, and never in the close") {
            val samples = run(5f)
            samples.forEach {
                val expected = it.phase == WilyMechJawPlatePhase.OPEN ||
                    (it.phase == WilyMechJawPlatePhase.DROP && it.frame >= WilyMechJawPlate.FIRST_OPEN_TO_SHOTS_FRAME)
                it.openToShots shouldBe expected
            }
            samples.first { it.openToShots }.frame shouldBe 4
            samples.none { it.phase == WilyMechJawPlatePhase.CLOSE && it.openToShots } shouldBe true
        }

        it("stays open for the open duration it was given") {
            for (duration in listOf(WilyMechJawPlate.OPEN_DUR, WilyMechJawPlate.OPEN_DUR_HARD)) {
                val openTicks = run(6f, duration).count { it.phase == WilyMechJawPlatePhase.OPEN }
                (openTicks * TICK) shouldBe (duration plusOrMinusTicks 1)
            }
        }
    }
})

private fun List<Int>.distinctConsecutive(): List<Int> = filterIndexed { i, v -> i == 0 || this[i - 1] != v }

private infix fun Float.plusOrMinusTicks(ticks: Int) = this plusOrMinus (ticks * TICK + 1e-4f)
