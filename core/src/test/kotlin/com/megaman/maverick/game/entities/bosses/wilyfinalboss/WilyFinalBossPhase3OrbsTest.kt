package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase2ConstVals
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb.WilyCapsuleOrbState
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

class WilyFinalBossPhase3OrbsTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    fun WilyFinalBossRig.volley(): List<WilyCapsuleOrb> =
        spawnLog.filterIsInstance<WilyCapsuleOrb>().filter { it.existenceState.liveNow }.distinct()

    describe("the phase 3 cannon orbs") {
        it("fly out of the three holes, with the launch sound") {
            rig = WilyFinalBossRig(stepsCannonOrbs = true)
            rig.toPhase3()
            rig.landPlayers()
            rig.ticksUntil(30f) { rig.volley().size == 3 } shouldBe true
            val center = rig.boss.body.getCenter(Vector2())
            val spawns = rig.volley().map { it.body.getCenter(Vector2()).sub(center) }
            // The orbs have flown one tick; the holes are within a tick of fly-out from them
            val tick = Phase2ConstVals.ORB_FLYOUT_SPEED * T * STEP + 0.01f
            val holes = listOf(
                Vector2(-WilyCapsuleCannons.SIDE_HOLE_X, WilyCapsuleCannons.SIDE_HOLE_Y),
                Vector2(WilyCapsuleCannons.SIDE_HOLE_X, WilyCapsuleCannons.SIDE_HOLE_Y),
                Vector2(0f, WilyCapsuleCannons.BOTTOM_HOLE_Y)
            )
            for (hole in holes) withClue("hole $hole, spawns $spawns") {
                spawns.minOf { it.dst(hole) } shouldBe (0f plusOrMinus tick)
            }
            rig.soundRequests() shouldContain SoundAsset.CAPSULE_ORB_LAUNCH_SOUND
            rig.soundRequests() shouldContain SoundAsset.CAPSULE_ORB_CHARGE_UP_SOUND
        }

        it("launch while the capsule is frozen") {
            rig = WilyFinalBossRig(stepsCannonOrbs = true)
            rig.toPhase3()
            rig.landPlayers()
            rig.ticksUntil(30f) {
                val volley = rig.volley()
                volley.size == 3 && volley.all { it.orbState == WilyCapsuleOrbState.PAUSING }
            } shouldBe true
            val volley = rig.volley()
            volley shouldHaveSize 3
            rig.boss.frozen = true
            rig.boss.frozen shouldBe true
            // The freeze lasts about the pause, so a pause on the capsule's clock would not end in this window
            val launched = HashSet<WilyCapsuleOrb>()
            rig.ticksUntil(Phase2ConstVals.ORB_PAUSE_DURATION + 0.1f) {
                for (orb in volley) if (orb.orbState == WilyCapsuleOrbState.FLYING) launched.add(orb)
                launched.size == volley.size
            } shouldBe true
        }
    }
})
