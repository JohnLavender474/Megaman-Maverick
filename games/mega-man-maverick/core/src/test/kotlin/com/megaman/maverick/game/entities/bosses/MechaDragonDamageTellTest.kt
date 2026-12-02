package com.megaman.maverick.game.entities.bosses

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.decorations.MechaDragonFx
import com.megaman.maverick.game.entities.decorations.MechaDragonFxKind
import com.megaman.maverick.game.entities.explosions.Explosion
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan as shouldBeGreaterThanFloat
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe

private const val FULL_HEALTH = 30
private const val HALF_HEALTH = 15
private const val PANIC_HEALTH = 7
private const val PANIC_DIP_DEPTH = 0.25f
private const val FALL_SPEED = 8f * BOSS_RIG_PPM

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

        it("spawns no effect above 50% health") {
            start(FULL_HEALTH)
            dragon.rig.ticks(6f)
            MechaDragonFxKind.entries.forEach { kind -> withClue(kind) { fxOf(kind) shouldBe 0 } }
        }

        it("spawns steam only from 50% health") {
            start(HALF_HEALTH)
            dragon.rig.ticks(6f)
            fxOf(MechaDragonFxKind.STEAM) shouldBeGreaterThan 0
            fxOf(MechaDragonFxKind.OIL) shouldBe 0
            fxOf(MechaDragonFxKind.SMOKE) shouldBe 0
        }

        it("spawns steam and oil at 25% health, and smoke only in the charge flight") {
            start(PANIC_HEALTH)
            dragon.rig.ticks(1f)
            fxOf(MechaDragonFxKind.STEAM) shouldBeGreaterThan 0
            fxOf(MechaDragonFxKind.OIL) shouldBeGreaterThan 0

            var smokeOutsideFlight = 0
            var smokeInFlight = 0
            var time = 0f
            while (time < 30f && !(dragon.key() == "turning" && smokeInFlight > 0)) {
                val key = dragon.key()
                val before = fxOf(MechaDragonFxKind.SMOKE)
                dragon.tick()
                time += dragon.rig.step
                val added = fxOf(MechaDragonFxKind.SMOKE) - before
                if (key == "charge_fire") smokeInFlight += added else smokeOutsideFlight += added
            }
            smokeInFlight shouldBeGreaterThan 0
            smokeOutsideFlight shouldBe 0
        }

        it("pops a bolt per 0.3 s in the defeat, and 2 to 4 sparks with each defeat explosion") {
            start(PANIC_HEALTH)
            dragon.rig.ticks(1f)
            val boltsBefore = fxOf(MechaDragonFxKind.BOLT)
            val sparksBefore = fxOf(MechaDragonFxKind.SPARK)
            boltsBefore shouldBe 0
            sparksBefore shouldBe 0

            dragon.boss.depleteHealth()
            dragon.rig.checkPoints(dragon.boss)
            dragon.boss.defeated shouldBe true
            val explosionsBefore = dragon.rig.spawned.count { it is Explosion }
            dragon.rig.ticks(1.5f)
            dragon.rig.processSpawns()

            fxOf(MechaDragonFxKind.BOLT) shouldBeInRange (4..5)
            val explosions = dragon.rig.spawned.count { it is Explosion } - explosionsBefore
            explosions shouldBeGreaterThan 0
            fxOf(MechaDragonFxKind.SPARK) shouldBeInRange (2 * explosions..4 * explosions)
        }

        it("bounces a bolt up in the step a block pushes it up, and not in a free fall step") {
            start(PANIC_HEALTH)
            MechaDragonFx.spawn(MechaDragonFxKind.BOLT, Vector2(0f, 10f * BOSS_RIG_PPM), Vector2(0f, -FALL_SPEED))
            dragon.rig.processSpawns()
            val bolt = dragon.rig.spawned.last { it is MechaDragonFx } as MechaDragonFx
            val body = bolt.body
            val step = dragon.rig.step

            body.preProcess()
            body.translate(0f, -FALL_SPEED * step)
            body.postProcess()
            body.physics.velocity.y shouldBe -FALL_SPEED

            body.preProcess()
            body.translate(0f, -FALL_SPEED * step * 0.5f)
            body.postProcess()
            body.physics.velocity.y shouldBeGreaterThanFloat 0f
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
