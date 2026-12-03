package com.megaman.maverick.game.entities.bosses

import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.decorations.MechaDragonDebris
import com.megaman.maverick.game.entities.decorations.MechaDragonDebrisSpec
import com.megaman.maverick.game.entities.decorations.MechaDragonFx
import com.megaman.maverick.game.entities.decorations.MechaDragonFxKind
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe

private const val FULL_HEALTH = 30
private const val HALF_HEALTH = 15
private const val PANIC_HEALTH = 7
private const val PANIC_DIP_DEPTH = 0.25f

private const val SNORT_WATCH_SECONDS = 6f
private const val DYING_SECONDS = 1.2f

private val MAX_SNORTS_IN_WATCH = mapOf(FULL_HEALTH to 2, HALF_HEALTH to 3, PANIC_HEALTH to 5)

class MechaDragonDamageTellTest : DescribeSpec({

    lateinit var dragon: MechaDragonRig

    beforeEach { dragon = MechaDragonRig() }

    afterEach { dragon.dispose() }

    fun start(health: Int) {
        dragon.dispose()
        dragon = MechaDragonRig()
        dragon.spawn(DRAGON_LEFT_X)
        dragon.boss.setHealth(health)
        dragon.animate()
    }

    fun fxOf(kind: MechaDragonFxKind): Int {
        dragon.rig.processSpawns()
        return dragon.rig.spawned.count {
            it is MechaDragonFx && dragon.rig.spawnProps[it]!!.get(ConstKeys.TYPE) == kind
        }
    }

    fun bodyYRangeOverOneSecondOfHover(): Float {
        dragon.tickUntilKey("pant") shouldBe true
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        dragon.rig.ticks(1f) {
            val y = dragon.bodyCenter().y
            if (y < minY) minY = y
            if (y > maxY) maxY = y
        }
        return maxY - minY
    }

    describe("MechaDragon damage tell") {
        listOf(FULL_HEALTH to "", HALF_HEALTH to "_hurt", PANIC_HEALTH to "_panic").forEach { (health, suffix) ->
            it("draws the strips with the suffix '$suffix' at health $health") {
                start(health)
                dragon.stagedKey() shouldBe "init$suffix"
                dragon.tickUntilKey("charge_roar") shouldBe true
                dragon.stagedKey() shouldBe "charge_roar$suffix"
            }
        }

        it("draws frozen with no stage suffix") {
            start(PANIC_HEALTH)
            dragon.rig.ticks(1f)
            dragon.boss.frozen = true
            dragon.animate()
            dragon.stagedKey() shouldBe "frozen"
        }

        it("flies in the hover above 50% health, and pants in it from 50%") {
            start(FULL_HEALTH)
            dragon.tickUntilKey("pant", maxSeconds = 10f) shouldBe false

            start(HALF_HEALTH)
            dragon.tickUntilKey("pant", maxSeconds = 10f) shouldBe true
        }

        MAX_SNORTS_IN_WATCH.forEach { (health, maxSnorts) ->
            it("snorts 1 near and 1 far cloud at health $health, at most $maxSnorts times in $SNORT_WATCH_SECONDS s") {
                start(health)
                var time = 0f
                while (time < SNORT_WATCH_SECONDS) {
                    dragon.tick()
                    time += dragon.rig.step
                }
                val near = fxOf(MechaDragonFxKind.SMOKE)
                near shouldBeGreaterThan 0
                near shouldBeLessThanOrEqual maxSnorts
                fxOf(MechaDragonFxKind.SMOKE_BACK) shouldBe near
            }
        }

        it("spawns no snort smoke while it turns") {
            start(PANIC_HEALTH)

            var smokeInTurn = 0
            var turned = false
            var time = 0f
            while (time < 30f && !(turned && dragon.key() != "turning")) {
                val turning = dragon.key() == "turning"
                val before = fxOf(MechaDragonFxKind.SMOKE) + fxOf(MechaDragonFxKind.SMOKE_BACK)
                dragon.tick()
                time += dragon.rig.step
                if (turning) {
                    turned = true
                    smokeInTurn += fxOf(MechaDragonFxKind.SMOKE) + fxOf(MechaDragonFxKind.SMOKE_BACK) - before
                }
            }
            turned shouldBe true
            smokeInTurn shouldBe 0
        }

        it("bursts fire in the dying phase, then blows apart into every debris piece with 1 core blast") {
            start(PANIC_HEALTH)
            dragon.rig.ticks(1f)

            dragon.boss.depleteHealth()
            dragon.rig.checkPoints(dragon.boss)
            dragon.boss.defeated shouldBe true
            dragon.rig.ticks(DYING_SECONDS - 0.2f)
            fxOf(MechaDragonFxKind.FIRE_BURST) shouldBeGreaterThan 0
            fxOf(MechaDragonFxKind.CORE_BLAST) shouldBe 0
            dragon.rig.spawned.count { it is MechaDragonDebris } shouldBe 0

            dragon.rig.ticks(0.4f)
            fxOf(MechaDragonFxKind.CORE_BLAST) shouldBe 1
            dragon.rig.spawned.count { it is MechaDragonDebris } shouldBe MechaDragonDebrisSpec.ALL.size
        }

        it("dips in the hover only at 25% health") {
            start(HALF_HEALTH)
            bodyYRangeOverOneSecondOfHover() shouldBe (0f plusOrMinus 0.01f * BOSS_RIG_PPM)

            start(PANIC_HEALTH)
            bodyYRangeOverOneSecondOfHover() shouldBe
                (PANIC_DIP_DEPTH * BOSS_RIG_PPM plusOrMinus 0.05f * BOSS_RIG_PPM)
        }
    }
})
