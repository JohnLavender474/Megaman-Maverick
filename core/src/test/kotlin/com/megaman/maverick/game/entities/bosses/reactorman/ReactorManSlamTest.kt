package com.megaman.maverick.game.entities.bosses.reactorman

import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.projectiles.ReactorShockwave
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.utils.extensions.getCenter
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainInOrder
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import io.mockk.mockk

class ReactorManSlamTest : DescribeSpec({

    lateinit var rig: ReactorManRig

    beforeEach { rig = ReactorManRig() }

    afterEach { rig.dispose() }

    fun shockwaves() = rig.spawned.filterIsInstance<ReactorShockwave>()

    fun runToLanding() {
        rig.random.moveRoll = 0.99f
        rig.startFight()
        rig.toPhase2()
        rig.ticksUntil(20f) { rig.animKey == "slam_land" } shouldBe true
        rig.processSpawns()
    }

    describe("the meltdown slam") {
        it("jumps from a stand, then rises, falls and lands") {
            rig.random.moveRoll = 0.99f
            rig.startFight()
            rig.toPhase2()
            val frames = rig.record(20f) { frames -> ReactorManRig.runs(frames).any { it.first == "slam_land" } }
            val keys = ReactorManRig.runs(frames).map { it.first }
            keys shouldContainInOrder listOf("phase_flash", "stand_down", "jump", "slam_rise", "slam_fall", "slam_land")
        }

        it("sends 2 shockwaves apart along the floor from his feet") {
            runToLanding()
            val waves = shockwaves()
            waves.size shouldBe 2
            val bossX = rig.bossBody.getCenter().x
            val speed = ReactorManTuning.NORMAL.shockwaveSpeed * T
            waves.map { it.body.physics.velocity.x }.sorted() shouldBe listOf(-speed, speed)
            waves.forEach { wave ->
                wave.body.getY() shouldBe (FLOOR plusOrMinus 0.01f)
                wave.body.physics.velocity.y shouldBe 0f
                val side = if (wave.body.physics.velocity.x > 0f) 1f else -1f
                (wave.body.getCenter().x - bossX) * side shouldBe (rig.bossBody.getWidth() / 2f plusOrMinus 0.01f)
            }
        }

        it("shakes the camera on landing") {
            var shakes = 0
            rig.services.events.addListener(object : IEventListener {
                override val eventKeyMask = objectSetOf<Any>(EventType.SHAKE_CAM)
                override fun onEvent(event: Event) {
                    shakes++
                }
            })
            runToLanding()
            rig.tick()
            shakes shouldBe 1
        }

        it("sends faster shockwaves in hard mode") {
            rig.services.gameState.setDifficultyMode(DifficultyMode.HARD)
            runToLanding()
            shockwaves().forEach {
                kotlin.math.abs(it.body.physics.velocity.x) shouldBe ReactorManTuning.HARD.shockwaveSpeed * T
            }
        }

        it("breaks a shockwave on a wall") {
            runToLanding()
            val wave = shockwaves().first()
            wave.hitBlock(mockk(relaxed = true), mockk(relaxed = true), mockk(relaxed = true))
            wave.existenceState.liveAfterUpdate shouldBe false
        }

        it("does not slam in phase 1") {
            rig.startFight()
            val frames = rig.record(20f) { frames ->
                ReactorManRig.runs(frames).any { it.first == "jump_throw_two" }
            }
            ReactorManRig.runs(frames).count { it.first == "slam_rise" } shouldBe 0
        }
    }
})
