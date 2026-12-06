package com.megaman.maverick.game.entities.bosses.reactorman

import com.maverick.game.engine.audio.AudioComponent
import com.megaman.maverick.game.assets.SoundAsset
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every

class ReactorManSoundTest : DescribeSpec({

    lateinit var rig: ReactorManRig

    beforeEach { rig = ReactorManRig() }

    afterEach { rig.dispose() }

    describe("the Reactor Man sounds") {
        it("plays the charge sound when the ball appears, then the throw sound at the release") {
            rig.startFight()
            rig.ticksUntil(3f) { rig.animKey == "charge" } shouldBe true
            rig.sounds(SoundAsset.REACTOR_CHARGE_SOUND) shouldBe 1
            rig.sounds(SoundAsset.REACTOR_THROW_SOUND) shouldBe 0
            rig.ticksUntil(2f) { rig.animKey == "throw" } shouldBe true
            rig.sounds(SoundAsset.REACTOR_CHARGE_SOUND) shouldBe 1
            rig.sounds(SoundAsset.REACTOR_THROW_SOUND) shouldBe 1
        }

        it("plays the quake sound once at the phase 2 start, not the phase flash") {
            rig.startFight()
            rig.toPhase2()
            rig.sounds(SoundAsset.QUAKE_SOUND) shouldBe 1
            rig.ticksUntil(10f) { rig.animKey == "phase_flash" } shouldBe true
            rig.ticksUntil(10f) { false }
            rig.sounds(SoundAsset.QUAKE_SOUND) shouldBe 1
        }

        it("plays the split sound when the chain ball splits") {
            var splits = 0
            every { rig.audio.playSound(SoundAsset.REACTOR_SPLIT_SOUND, false) } answers { splits++ }
            rig.startFight()
            rig.toPhase2()
            rig.ticksUntil(15f) { rig.liveBalls().any { !it.big && it.active } } shouldBe true
            splits shouldBe 1
        }

        it("hums once at the core orbit, and plays the fire sound for each ball") {
            rig.startFight()
            rig.toPhase2()
            rig.ticksUntil(20f) { rig.animKey == "orbit_charge" } shouldBe true
            rig.sounds(SoundAsset.REACTOR_ORBIT_HUM_SOUND) shouldBe 1
            rig.sounds(SoundAsset.REACTOR_ORBIT_FIRE_SOUND) shouldBe 0
            rig.ticksUntil(5f) { rig.animKey == "jump" } shouldBe true
            rig.sounds(SoundAsset.REACTOR_ORBIT_HUM_SOUND) shouldBe 1
            rig.sounds(SoundAsset.REACTOR_ORBIT_FIRE_SOUND) shouldBe ReactorManTuning.NORMAL.orbitBallCount
        }

        it("plays the charge sound once at the slam charge, then the slam and shockwave sounds at the impact") {
            rig.random.moveRoll = 0.99f
            rig.startFight()
            rig.toPhase2()
            rig.ticksUntil(20f) { rig.animKey == "slam_crouch" } shouldBe true
            val chargesBefore = rig.sounds(SoundAsset.REACTOR_CHARGE_SOUND)
            rig.ticksUntil(1f) { rig.animKey == "slam_charge" } shouldBe true
            rig.sounds(SoundAsset.REACTOR_CHARGE_SOUND) shouldBe chargesBefore + 1
            rig.boss.getComponent(AudioComponent::class)!!.playSoundRequests
                .last { it.source == SoundAsset.REACTOR_CHARGE_SOUND }.allowOverlap shouldBe false
            rig.ticksUntil(2f) { rig.animKey == "slam_punch" } shouldBe true
            rig.sounds(SoundAsset.REACTOR_CHARGE_SOUND) shouldBe chargesBefore + 1
            rig.sounds(SoundAsset.REACTOR_SLAM_SOUND) shouldBe 0
            rig.sounds(SoundAsset.REACTOR_SHOCKWAVE_SOUND) shouldBe 0
            rig.ticksUntil(1f) { rig.sounds(SoundAsset.REACTOR_SLAM_SOUND) > 0 } shouldBe true
            rig.animKey shouldBe "slam_punch"
            rig.sounds(SoundAsset.REACTOR_SLAM_SOUND) shouldBe 1
            rig.sounds(SoundAsset.REACTOR_SHOCKWAVE_SOUND) shouldBe 1
        }
    }
})
