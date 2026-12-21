package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleJoint
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleScissor
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

private fun prioritiesOf(entity: MegaGameEntity): Map<String, DrawingPriority> {
    val component = entity.getComponent(SpritesComponent::class)!!
    component.preProcess(0f)
    val out = HashMap<String, DrawingPriority>()
    for (entry in component.sprites) out[entry.key.toString()] = entry.value.priority.copy()
    return out
}

class WilyFinalBossPhase2DrawOrderTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    it("draws, back to front, the capsule, the barrels and their debris (owner, 2026-12-21), the cannon glow, the claw joints, then the claw tips; no capsule part over a joint (owner, 2026-12-20); an orb out of its hole over the claw (owner, 2026-12-21)") {
        rig = WilyFinalBossRig()
        rig.toPhase2()
        rig.landPlayers()
        rig.ticks(1f)
        val faults = ArrayList<String>()
        val boss = prioritiesOf(rig.boss)
        val capsule = boss[WilyFinalBoss.TAG]!!
        val cannons = listOf(WilyFinalBoss.CANNON_LEFT, WilyFinalBoss.CANNON_RIGHT).map { boss[it]!! }
        val joints = rig.clawHitParts().filterIsInstance<WilyCapsuleTentacleJoint>()
            .map { prioritiesOf(it)[WilyCapsuleTentacleJoint.TAG]!! }
        val tips = rig.scissors().flatMap { prioritiesOf(it).values }
        withClue("claw parts") { joints.size shouldBeGreaterThan 0 }
        val lowestJoint = joints.min()
        for (cannon in cannons) {
            if (cannon <= capsule) faults.add("cannon $cannon not over the capsule $capsule")
            if (cannon >= lowestJoint) faults.add("cannon $cannon not under the joints $lowestJoint")
        }
        for (tip in tips) if (tip <= joints.max()) faults.add("tip part $tip not over the joints")
        for ((key, priority) in boss) {
            if (key == WilyFinalBoss.SCREEN_FLASH) continue
            if (priority >= lowestJoint) faults.add("boss sprite $key $priority not under the joints")
        }
        val orb = WilyCapsuleOrb(rig.services).also { it.init() }
        val inHole = prioritiesOf(orb)[WilyCapsuleOrb.TAG]!!
        for (cannon in cannons) if (inHole >= cannon) faults.add("orb in its hole $inHole not under the cannon $cannon")
        val barrels = rig.barrels()
        withClue("barrels") { barrels.size shouldBe 2 }
        for (barrel in barrels) for ((key, priority) in prioritiesOf(barrel)) {
            if (priority <= capsule) faults.add("barrel sprite $key $priority not over the capsule $capsule")
            if (priority >= inHole) faults.add("barrel sprite $key $priority not under an orb in its hole $inHole")
        }
        orb.pop()
        val topClawPart = (joints + tips).max()
        for ((key, priority) in prioritiesOf(orb)) {
            if (priority <= topClawPart) faults.add("orb out of its hole: $key $priority not over the claw $topClawPart")
        }
        faults.shouldBeEmpty()
    }
})
