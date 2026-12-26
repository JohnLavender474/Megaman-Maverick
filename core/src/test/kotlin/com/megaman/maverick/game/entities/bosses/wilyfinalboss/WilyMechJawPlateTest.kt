package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val TICK = 1f / 60f
private const val HEAD_WINDOW = 2f

class WilyMechJawPlateTest : DescribeSpec({

    class Sample(val phase: WilyMechJawPlatePhase, val frame: Int, val openToShots: Boolean)

    fun run(seconds: Float, open: (WilyMechJawPlate) -> Unit = { it.open(HEAD_WINDOW) }): List<Sample> {
        val plate = WilyMechJawPlate()
        open(plate)
        val samples = ArrayList<Sample>()
        var elapsed = 0f
        while (elapsed < seconds) {
            samples.add(Sample(
                phase = plate.phase,
                frame = plate.frame,
                openToShots = plate.openToShots
            ))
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

        it("is open to shots exactly while its drawn frame is 5 or 6, in the drop, the hold and the close") {
            val samples = run(5f)
            samples.forEach { it.openToShots shouldBe (it.frame >= 5) }
            samples.filter { it.openToShots }.map { it.phase }.distinct() shouldBe listOf(
                WilyMechJawPlatePhase.DROP,
                WilyMechJawPlatePhase.OPEN,
                WilyMechJawPlatePhase.CLOSE
            )
        }

        it("stays open as long as it was told to") {
            val openTicks = run(6f).count { it.phase == WilyMechJawPlatePhase.OPEN }
            (openTicks * TICK) shouldBe (HEAD_WINDOW plusOrMinusTicks 1)
        }

        it("opens to a taunt with the same clock and no white flash") {
            val attack = run(5f)
            val taunt = run(5f) { it.openToTaunt(HEAD_WINDOW) }
            taunt.map { it.phase } shouldBe attack.map { it.phase }
            attack.any { it.phase == WilyMechJawPlatePhase.TELL && it.frame == WilyMechJawPlate.TELL_FRAME } shouldBe true
            taunt.none { it.phase == WilyMechJawPlatePhase.TELL && it.frame == WilyMechJawPlate.TELL_FRAME } shouldBe true
        }

        it("is open to shots while the cube print parts it far enough to show Wily, and shut above that") {
            val plate = WilyMechJawPlate()
            for (frame in WilyMechJawPlate.CLOSED_FRAME..WilyMechJawPlate.OPEN_FRAME) {
                plate.partedFrame = frame
                plate.openToShots shouldBe (frame >= WilyMechJawPlate.PRINT_FRAME)
            }
        }

        it("drops from where it hangs at the defeat and never closes again") {
            val plate = WilyMechJawPlate()
            plate.partedFrame = WilyMechJawPlate.PRINT_FRAME
            plate.hangOpen()
            plate.frame shouldBe WilyMechJawPlate.PRINT_FRAME
            repeat(60 * 60) { plate.update(TICK) }
            plate.phase shouldBe WilyMechJawPlatePhase.OPEN
        }
    }

    describe("the seam spark") {
        val times = (0..400).map { it * 0.01f }

        it("never shows on a clean plate") {
            times.all {
                WilyMechJawPlate.sparkFrame(
                    time = it,
                    damageLevel = 0
                ) < 0
            } shouldBe true
        }

        it("plays its frames now and then at level 1, and more often at level 2") {
            fun starts(level: Int) = times.indices.count { i ->
                WilyMechJawPlate.sparkFrame(
                    time = times[i],
                    damageLevel = level
                ) == 0 &&
                    (i == 0 || WilyMechJawPlate.sparkFrame(
                        time = times[i - 1],
                        damageLevel = level
                    ) != 0)
            }
            (starts(1) in 1..3) shouldBe true
            (starts(2) > starts(1)) shouldBe true
            val frames = times.map {
                WilyMechJawPlate.sparkFrame(
                    time = it,
                    damageLevel = 1
                )
            }.filter { it >= 0 }
            frames.distinct().sorted() shouldBe (0 until WilyMechJawPlate.SPARK_FRAMES).toList()
        }

        it("rides on the plate's crack: no drop on the closed and tell frames, the open drop on frame 6") {
            WilyMechJawPlate.dropOf(WilyMechJawPlate.CLOSED_FRAME) shouldBe 0
            WilyMechJawPlate.dropOf(1) shouldBe 0
            WilyMechJawPlate.dropOf(WilyMechJawPlate.OPEN_FRAME) shouldBe 44
        }
    }
})

private fun List<Int>.distinctConsecutive(): List<Int> = filterIndexed { i, v -> i == 0 || this[i - 1] != v }

private infix fun Float.plusOrMinusTicks(ticks: Int) = this plusOrMinus (ticks * TICK + 1e-4f)
