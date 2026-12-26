package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase2ConstVals
import com.megaman.maverick.game.entities.hazards.WilyCapsuleBarrel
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

    describe("the phase 3 cannon orbs") {
        for (hardMode in listOf(false, true)) {
            val count = if (hardMode) 3 else 2
            it("fly out of the side holes, and the bottom one in hard mode, with the launch sound (hard=$hardMode)") {
                rig = WilyFinalBossRig(
                    stepsCannonOrbs = true,
                    hardMode = hardMode
                )
                rig.toPhase3()
                rig.landPlayers()
                rig.ticksUntil(30f) { rig.liveOrbs().isNotEmpty() } shouldBe true
                val volley = rig.liveOrbs()
                volley shouldHaveSize count
                val center = rig.boss.body.getCenter(Vector2())
                val spawns = volley.map { it.body.getCenter(Vector2()).sub(center) }
                val oneTickOfFlyOut = Phase2ConstVals.ORB_FLYOUT_SPEED * T * STEP + 0.01f
                val holes = mutableListOf(
                    Vector2(-WilyCapsuleCannons.SIDE_HOLE_X, WilyCapsuleCannons.SIDE_HOLE_Y),
                    Vector2(WilyCapsuleCannons.SIDE_HOLE_X, WilyCapsuleCannons.SIDE_HOLE_Y)
                )
                if (hardMode) holes.add(Vector2(0f, WilyCapsuleCannons.BOTTOM_HOLE_Y))
                for (hole in holes) withClue("hole $hole, spawns $spawns") {
                    spawns.minOf { it.dst(hole) } shouldBe (0f plusOrMinus oneTickOfFlyOut)
                }
                rig.soundRequests() shouldContain SoundAsset.CAPSULE_ORB_LAUNCH_SOUND
                rig.soundRequests() shouldContain SoundAsset.CAPSULE_ORB_CHARGE_UP_SOUND
                rig.ticks(0.2f)
                rig.liveOrbs() shouldHaveSize count
            }
        }

        it("fly from the barrels that phase 2 broke too: the stand-up mends them (hard)") {
            rig = WilyFinalBossRig(
                stepsCannonOrbs = true,
                hardMode = true
            )
            rig.toPhase2()
            rig.landPlayers()
            rig.tick()
            rig.breakBarrels(
                rig.barrel(WilyCapsuleBarrelMount.LEFT),
                rig.barrel(WilyCapsuleBarrelMount.BOTTOM)
            )
            rig.killPhase()
            check(rig.untilPhaseStarts()) { "phase 3 did not start" }
            rig.landPlayers()
            for (barrel in rig.barrels()) withClue(barrel.mount) { barrel.health shouldBe WilyCapsuleBarrel.MAX_HEALTH }
            rig.ticksUntil(60f) { rig.liveOrbs().isNotEmpty() } shouldBe true
            rig.liveOrbs() shouldHaveSize 3
        }

        it("launch while the capsule is frozen") {
            rig = WilyFinalBossRig(stepsCannonOrbs = true)
            rig.toPhase3()
            rig.landPlayers()
            rig.ticksUntil(30f) {
                val volley = rig.liveOrbs()
                volley.size == 2 && volley.all { it.orbState == WilyCapsuleOrbState.PAUSING }
            } shouldBe true
            val volley = rig.liveOrbs()
            volley shouldHaveSize 2
            rig.boss.frozen = true
            rig.boss.frozen shouldBe true
            val launched = HashSet<WilyCapsuleOrb>()
            withClue("a pause on the frozen capsule's clock would not end in this window") {
                rig.ticksUntil(Phase2ConstVals.ORB_PAUSE_DURATION + 0.1f) {
                    for (orb in volley) if (orb.orbState == WilyCapsuleOrbState.FLYING) launched.add(orb)
                    launched.size == volley.size
                } shouldBe true
            }
        }
    }
})
