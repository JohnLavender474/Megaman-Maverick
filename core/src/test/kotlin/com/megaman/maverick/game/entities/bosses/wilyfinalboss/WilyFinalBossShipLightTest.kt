package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.lights.LightConsumer
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class WilyFinalBossShipLightTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    beforeEach { rig = WilyFinalBossRig(editSpawnProps = {
        it.put(
            key = ConstKeys.KEYS,
            value = "1"
        )
    }) }

    afterEach { rig.dispose() }

    /** The radius in world units and the brightest level of each light of the next tick. */
    fun tickLights(): List<Pair<Int, Int>> {
        rig.services.lights.clear()
        rig.tick()
        val lights = Array<Pair<Int, Int>>()
        val read = LightConsumer { _, _: Vector2, radius, radiance -> lights.add(radius to radiance.toInt()) }
        rig.services.lights.forEachLight(read)
        return lights.toList()
    }

    fun ticksUntilLights(maxTicks: Int, done: (List<Pair<Int, Int>>) -> Boolean): Boolean {
        repeat(maxTicks) { if (done(tickLights())) return true }
        return false
    }

    describe("light of the ship") {
        it("grows from small and dim during a swoop, then shines from both nozzles while he hovers") {
            rig.landPlayers()
            rig.spawnBoss()

            ticksUntilLights(600) { it == listOf(40 to 1, 40 to 1) } shouldBe true
            ticksUntilLights(600) { it == listOf(224 to 3, 224 to 3) } shouldBe true
            rig.ticksUntil(240f) { rig.phase1State == "HOVER" } shouldBe true
            rig.ticks(0.5f)
            tickLights() shouldBe listOf(160 to 3, 160 to 3)
        }

        it("flickers as several dim circles around the capsule in phase 2") {
            rig.spawnBoss()
            rig.killPhase()
            rig.untilPhaseStarts() shouldBe true
            rig.ticks(1f)

            val frames = List(60) { tickLights() }
            frames.forEach { lights ->
                lights.size shouldBe WilyCapsuleLight.CIRCLES
                lights.all { it.second == WilyCapsuleLight.CAP } shouldBe true
            }
            (frames.distinct().size >= 10) shouldBe true
        }

        it("gives no light in phase 3") {
            rig.toPhase3()
            rig.ticks(1f)
            tickLights() shouldBe emptyList()
        }
    }
})
