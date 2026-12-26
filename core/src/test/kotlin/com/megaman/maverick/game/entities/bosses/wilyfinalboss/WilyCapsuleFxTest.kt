package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

private const val FX_PX = ConstVals.GAME_PX_PER_NES_PX.toFloat()
private const val FX_STEP = 1f / 60f

private fun WilyCapsuleFx.run(
    seconds: Float,
    damage: Float,
    backfires: Boolean = true,
    topLeft: Vector2 = Vector2()
) {
    var t = 0f
    while (t < seconds) {
        update(
            delta = FX_STEP,
            damage = damage,
            frameTopLeft = topLeft,
            backfires = backfires
        )
        t += FX_STEP
    }
}

class WilyCapsuleFxTest : DescribeSpec({

    describe("the capsule effects") {
        it("make no smoke or backfire below their damage starts") {
            val fx = WilyCapsuleFx()
            fx.run(
                seconds = 5f,
                damage = WilyCapsuleFx.SMOKE_DAMAGE_START - 0.01f
            )
            fx.smokeAges.all { it < 0f } shouldBe true
            fx.backfireAges.all { it < 0f } shouldBe true
        }

        it("puff smoke more often as the damage grows, alternating the vents, released where it spawned") {
            val fx = WilyCapsuleFx()
            val topLeft = Vector2(100f, 500f)
            fx.run(
                seconds = WilyCapsuleFx.SMOKE_GAP_START + FX_STEP,
                damage = WilyCapsuleFx.SMOKE_DAMAGE_START,
                topLeft = topLeft
            )
            val first = fx.smokeAges.indexOfFirst { it >= 0f }
            withClue("one puff at the start gap") { first shouldBeGreaterThan -1 }
            fx.smokePivots[first] shouldBe Vector2(
                topLeft.x + WilyCapsuleFx.SMOKE_VENTS[0] * FX_PX,
                topLeft.y - WilyCapsuleFx.SMOKE_VENTS[1] * FX_PX
            )
            topLeft.add(50f, 0f)
            fx.run(
                seconds = 0.3f,
                damage = WilyCapsuleFx.SMOKE_DAMAGE_START,
                topLeft = topLeft
            )
            withClue("the first puff stays where it spawned") {
                fx.smokePivots[first].x shouldBe (100f + WilyCapsuleFx.SMOKE_VENTS[0] * FX_PX)
            }
            fx.run(
                seconds = WilyCapsuleFx.SMOKE_GAP_START - 0.3f,
                damage = WilyCapsuleFx.SMOKE_DAMAGE_START,
                topLeft = topLeft
            )
            val second = fx.smokeAges.indices.first { fx.smokeAges[it] >= 0f && fx.smokeAges[it] < 0.1f }
            withClue("the next puff on the other vent") {
                fx.smokePivots[second].x shouldBe (topLeft.x + WilyCapsuleFx.SMOKE_VENTS[2] * FX_PX)
            }
            val fullGap = WilyCapsuleFx.gap(
                damage = 1f,
                start = WilyCapsuleFx.SMOKE_DAMAGE_START,
                gapStart = WilyCapsuleFx.SMOKE_GAP_START,
                gapEnd = WilyCapsuleFx.SMOKE_GAP_END
            )
            fullGap shouldBe (WilyCapsuleFx.SMOKE_GAP_END plusOrMinus 0.0001f)
        }

        it("backfire only with the jets on, past its damage start") {
            val fx = WilyCapsuleFx()
            fx.run(
                seconds = 3f,
                damage = 1f,
                backfires = false
            )
            fx.backfireAges.all { it < 0f } shouldBe true
            fx.run(
                seconds = WilyCapsuleFx.BACKFIRE_GAP_END + FX_STEP,
                damage = 1f
            )
            fx.backfireAges.any { it >= 0f } shouldBe true
        }

        it("spark once at a hit, for its 4 frames") {
            val fx = WilyCapsuleFx()
            fx.hit(
                x = 10f,
                y = 20f
            )
            fx.frame(
                strip = WilyCapsuleFxStrip.HIT_SPARK,
                age = fx.sparkAge
            ) shouldBe 0
            fx.run(
                seconds = 0.12f,
                damage = 0f
            )
            fx.frame(
                strip = WilyCapsuleFxStrip.HIT_SPARK,
                age = fx.sparkAge
            ) shouldBe 2
            fx.run(
                seconds = 0.1f,
                damage = 0f
            )
            fx.sparkAge shouldBe -1f
        }
    }

    describe("the capsule's jets, glass and effects on the boss") {
        lateinit var rig: WilyFinalBossRig

        afterEach { rig.dispose() }

        fun shown(key: String) = rig.bossSprite(key)!!.hidden.not()

        it("burn the jets under the flying phase 2 capsule; none when frozen or docked in phase 3") {
            rig = WilyFinalBossRig()
            rig.toPhase2()
            rig.landPlayers()
            rig.ticks(0.5f)
            withClue("phase 2") {
                shown(WilyFinalBoss.CAPSULE_JET_LEFT) shouldBe true
                shown(WilyFinalBoss.CAPSULE_JET_RIGHT) shouldBe true
            }
            rig.boss.frozen = true
            withClue("frozen") { shown(WilyFinalBoss.CAPSULE_JET_LEFT) shouldBe false }
            rig.boss.frozen = false
            rig.killPhase()
            rig.tick()
            withClue("docked") { shown(WilyFinalBoss.CAPSULE_JET_LEFT) shouldBe false }
        }

        it("spark where a hit lands") {
            rig = WilyFinalBossRig()
            rig.toPhase2()
            rig.landPlayers()
            rig.ticks(0.5f)
            shown(WilyFinalBoss.CAPSULE_HIT_SPARK) shouldBe false
            rig.ticksUntil(2f) { rig.hitWithBullet() } shouldBe true
            shown(WilyFinalBoss.CAPSULE_HIT_SPARK) shouldBe true
        }

        it("smoke at high damage, not at full health") {
            rig = WilyFinalBossRig()
            rig.toPhase2()
            rig.landPlayers()
            rig.ticks(3f)
            WilyFinalBoss.CAPSULE_SMOKE_KEYS.none { shown(it) } shouldBe true
            rig.boss.setHealth(rig.boss.getMaxHealth() / 5)
            rig.ticksUntil(2f) { WilyFinalBoss.CAPSULE_SMOKE_KEYS.any { shown(it) } } shouldBe true
        }
    }
})
