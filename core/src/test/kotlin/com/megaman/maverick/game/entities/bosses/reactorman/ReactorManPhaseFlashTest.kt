package com.megaman.maverick.game.entities.bosses.reactorman

import com.badlogic.gdx.utils.Array
import com.megaman.maverick.game.entities.bosses.reactorman.ReactorManRig.Companion.runs
import com.megaman.maverick.game.entities.bosses.reactorman.ReactorManRig.Companion.ticksOf
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class ReactorManPhaseFlashTest : DescribeSpec({

    lateinit var rig: ReactorManRig

    beforeEach { rig = ReactorManRig() }

    afterEach { rig.dispose() }

    fun chargeRuns(frames: Array<Frame>) = runs(frames).count { it.first == "charge" }

    describe("the phase flash") {
        it("plays at the next STAND after phase 2 starts, and the STAND timer waits for it") {
            rig.startFight()
            rig.ticksUntil(3f) { rig.animKey == "charge" } shouldBe true

            rig.toPhase2()
            val standDuration = rig.standDuration()

            val frames = rig.record(15f) { chargeRuns(it) >= 3 }
            val runs = runs(frames)
            withClue("runs=$runs") {
                val flashes = runs.withIndex().filter { it.value.first == "phase_flash" }
                flashes.size shouldBe 1
                val index = flashes.first().index

                runs[index - 1].first shouldBe "jump"
                runs[index].second.toFloat() shouldBe
                    (ticksOf(ReactorManTuning.PHASE_FLASH_DUR) plusOrMinus 1f)

                runs[index + 1].first shouldBe "stand_down"
                runs[index + 1].second.toFloat() shouldBe
                    (ticksOf(standDuration + ReactorManTuning.STAND_THROW_DELAY) plusOrMinus 2f)
                runs[index + 2].first shouldBe "charge"
            }
        }

        it("plays only once: the stands after the flash do not flash") {
            rig.startFight()
            rig.ticksUntil(3f) { rig.animKey == "charge" } shouldBe true
            rig.toPhase2()

            val frames = rig.record(20f) { chargeRuns(it) >= 3 }
            val runs = runs(frames)
            withClue("runs=$runs") {
                runs.count { it.first == "phase_flash" } shouldBe 1
                runs.count { it.first == "stand_throw_two" } shouldBe 1
                val flash = runs.indexOfFirst { it.first == "phase_flash" }
                runs.drop(flash + 1).count { it.first == "jump_throw_short" } shouldNotBe 0
            }
        }

        it("does not play in phase 1") {
            rig.startFight()
            val frames = rig.record(20f) { chargeRuns(it) >= 3 }
            val runs = runs(frames)
            withClue("runs=$runs") {
                rig.boss.healthPhase shouldBe 1
                runs.count { it.first == "phase_flash" } shouldBe 0
                runs.count { it.first == "stand_throw_two" } shouldBe 1
            }
        }
    }
})
