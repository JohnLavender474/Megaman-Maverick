package com.megaman.maverick.game.entities.bosses

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class MechaDragonDamageStageTest : DescribeSpec({

    describe("the damage stage of a health ratio") {
        it("is NONE above 50%, HURT at 50% and below, PANIC at 25% and below") {
            listOf(
                1f to MechaDragonDamageStage.NONE,
                0.51f to MechaDragonDamageStage.NONE,
                0.5f to MechaDragonDamageStage.HURT,
                0.26f to MechaDragonDamageStage.HURT,
                0.25f to MechaDragonDamageStage.PANIC,
                0f to MechaDragonDamageStage.PANIC
            ).forEach { (ratio, stage) -> withClue(ratio) { MechaDragonDamageStage.of(ratio) shouldBe stage } }
        }
    }

    describe("the key suffix of each stage") {
        it("matches the frame file names") {
            MechaDragonDamageStage.entries.map { it.keySuffix } shouldBe listOf("", "_hurt", "_panic")
        }
    }
})
