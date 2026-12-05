package com.megaman.maverick.game.entities.bosses.reactorman

import com.megaman.maverick.game.entities.bosses.reactorman.ReactorManRig.Companion.runs
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class ReactorManRespawnTest : DescribeSpec({

    lateinit var rig: ReactorManRig

    beforeEach { rig = ReactorManRig() }

    afterEach { rig.dispose() }

    describe("a respawn of the pooled boss") {
        it("waits the same stand cycles before the first run as a new fight") {
            rig.startFight()
            val first = runs(rig.record(15f) { frames -> runs(frames).count { it.first == "charge" } >= 3 })
            withClue("runs=$first") { first.count { it.first == "run" } shouldBe 0 }

            rig.random.roll = 0f
            rig.startFight(respawn = true)
            val second = runs(rig.record(15f) { frames -> runs(frames).any { it.first == "charge" || it.first == "run" } })
            withClue("runs=$second") {
                second.first { it.first == "charge" || it.first == "run" }.first shouldBe "charge"
            }
        }
    }
})
