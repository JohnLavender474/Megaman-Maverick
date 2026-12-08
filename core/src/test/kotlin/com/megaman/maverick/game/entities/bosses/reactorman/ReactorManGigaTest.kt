package com.megaman.maverick.game.entities.bosses.reactorman

import com.maverick.game.engine.common.UtilMethods
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.bosses.reactorman.ReactorManRig.Companion.ticksOf
import com.megaman.maverick.game.entities.hazards.TubeBeamerV2
import com.megaman.maverick.game.entities.projectiles.Bullet
import com.megaman.maverick.game.entities.projectiles.ReactorShockwave
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.isSensing
import com.megaman.maverick.game.world.body.receiver
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe

class ReactorManGigaTest : DescribeSpec({

    lateinit var rig: ReactorManRig
    lateinit var bullet: Bullet

    beforeEach { rig = ReactorManRig() }

    afterEach { rig.dispose() }

    // GIGA_STAND and GIGA_RISE are the shielded states: the body lets no Bullet through
    fun shielded(): Boolean {
        val fixture = rig.bossBody.fixtures[FixtureType.BODY].first()
        return !fixture.receiver(Receivers.NO_PROJECTILE_COLLISION_EXCEPTION)!!.invoke(bullet, fixture)
    }

    fun busy(beamer: TubeBeamerV2) = beamer.canBeam || beamer.beaming

    fun anyBeamerBusy() = (0 until rig.beamers.size).any { busy(rig.beamers[it]) }

    fun shockwaves() = rig.spawned.filterIsInstance<ReactorShockwave>()

    fun aura(): GameSprite = rig.boss.getComponent(SpritesComponent::class)!!.sprites["giga_aura"]

    fun startFight(phase2: Boolean) {
        rig.random.roll = 0f
        rig.spawnBeamers()
        rig.startFight()
        if (phase2) rig.toPhase2()
        bullet = rig.bullet()
    }

    fun runToRise(phase2: Boolean) {
        startFight(phase2)
        rig.ticksUntil(30f) { rig.animKey == "giga_stand" } shouldBe true
        rig.ticksUntil(2f) { rig.animKey == "giga_rise" } shouldBe true
    }

    fun onGround() = rig.bossBody.isSensing(BodySense.FEET_ON_GROUND)

    describe("the giga attack hover") {
        listOf(1, 2).forEach { phase ->
            it("phase $phase: hovers still after the rise slows to a stop, and starts a beam at each delay") {
                runToRise(phase2 = phase == 2)
                rig.boss.healthPhase shouldBe phase
                val tuning = ReactorManTuning.NORMAL
                val delay = UtilMethods.interpolate(
                    tuning.gigaBeamDelayMin, tuning.gigaBeamDelayMax, rig.boss.getHealthRatio()
                )
                val canBeam = BooleanArray(rig.beamers.size)
                val starts = mutableListOf<Int>()
                var tick = 0
                var hoverTick = -1
                var hoverX = 0f
                var hoverY = 0f
                rig.ticksUntil(20f, each = {
                    tick++
                    for (i in 0 until rig.beamers.size) {
                        val now = rig.beamers[i].canBeam
                        if (now && !canBeam[i]) starts.add(tick)
                        canBeam[i] = now
                    }
                    if (shielded()) {
                        val velocity = rig.bossBody.physics.velocity
                        velocity.x shouldBe 0f
                        if (hoverTick < 0) {
                            withClue("tick $tick: he rises, he does not fall") { velocity.y shouldBeGreaterThanOrEqual 0f }
                            if (velocity.y == 0f) {
                                hoverTick = tick
                                hoverX = rig.bossBody.getX()
                                hoverY = rig.bossBody.getY()
                            }
                        } else withClue("tick $tick: he hovers still") {
                            velocity.y shouldBe 0f
                            rig.bossBody.getX() shouldBe hoverX
                            rig.bossBody.getY() shouldBe hoverY
                        }
                    }
                }) { !shielded() } shouldBe true

                hoverTick shouldNotBe -1
                rig.bossBody.getY() shouldBeGreaterThanOrEqual FLOOR + T
                withClue("starts=$starts, hoverTick=$hoverTick, delay=$delay") {
                    starts.size shouldBe ReactorManTuning.GIGA_LASER_BEAMS_ARRAYS[0].size
                    starts.first() shouldBeGreaterThanOrEqual hoverTick
                    starts.zipWithNext { a, b -> b - a }.forEach { gap ->
                        gap.toFloat() shouldBe (ticksOf(delay) plusOrMinus 1.5f)
                    }
                }
            }
        }
    }

    describe("the giga attack end") {
        it("phase 2: waits for the last beam, holds still, dives straight down and lands in the slam punch") {
            runToRise(phase2 = true)
            rig.ticksUntil(20f, each = {
                if (anyBeamerBusy()) withClue("a beam still runs") { shielded() shouldBe true }
            }) { !shielded() } shouldBe true
            withClue("no beamer is busy when the dive starts") { anyBeamerBusy() shouldBe false }

            val hoverX = rig.bossBody.getX()
            val hoverY = rig.bossBody.getY()
            var tellTicks = 0
            rig.ticksUntil(2f, each = {
                if (rig.animKey == "giga_rise") {
                    tellTicks++
                    shielded() shouldBe false
                    rig.bossBody.physics.velocity.isZero shouldBe true
                    rig.bossBody.getX() shouldBe hoverX
                    rig.bossBody.getY() shouldBe hoverY
                }
            }) { rig.animKey != "giga_rise" } shouldBe true
            withClue("the tell lasts GIGA_DIVE_TELL_DUR") {
                (tellTicks + 1).toFloat() shouldBe (ticksOf(ReactorManTuning.GIGA_DIVE_TELL_DUR) plusOrMinus 1f)
            }

            var fallTicks = 0
            var lastY = rig.bossBody.getY()
            rig.ticksUntil(2f, each = {
                if (rig.animKey == "jump") {
                    fallTicks++
                    shielded() shouldBe false
                    rig.bossBody.physics.gravityOn shouldBe false
                    rig.bossBody.physics.velocity.x shouldBe 0f
                    rig.bossBody.physics.velocity.y shouldBe -ReactorManTuning.GIGA_DIVE_SPEED * T
                    if (fallTicks > 1) (lastY - rig.bossBody.getY()) shouldBe
                        (ReactorManTuning.GIGA_DIVE_SPEED * T * STEP plusOrMinus 0.01f)
                    lastY = rig.bossBody.getY()
                }
            }) { rig.animKey != "jump" } shouldBe true
            fallTicks shouldBeGreaterThan 1
            rig.animKey shouldBe "slam_punch"
            rig.bossBody.getY() shouldBe FLOOR
            shockwaves().size shouldBe 0

            rig.ticksUntil(1f) { shockwaves().isNotEmpty() } shouldBe true
            rig.animKey shouldBe "slam_punch"
            shockwaves().size shouldBe 2
        }

        it("phase 1: stands at once when the queue is empty, while the last beam still runs, and does not dive") {
            runToRise(phase2 = false)
            rig.ticksUntil(20f) { !shielded() } shouldBe true
            withClue("the last beamer still waits to fire") { anyBeamerBusy() shouldBe true }
            rig.ticksUntil(5f, each = {
                rig.animKey shouldNotBe "slam_punch"
                rig.bossBody.physics.velocity.y shouldNotBe -ReactorManTuning.GIGA_DIVE_SPEED * T
            }) { onGround() && (rig.animKey == "stand" || rig.animKey == "stand_down") } shouldBe true
            shockwaves().size shouldBe 0
        }
    }

    describe("the giga start sound and aura") {
        it("plays the start sound once, and shows the aura only while he glows and rises") {
            startFight(phase2 = true)
            rig.ticksUntil(30f, each = {
                if (rig.animKey != "giga_stand") {
                    rig.sounds(SoundAsset.REACTOR_GIGA_START_SOUND) shouldBe 0
                    aura().hidden shouldBe true
                }
            }) { rig.animKey == "giga_stand" } shouldBe true
            rig.sounds(SoundAsset.REACTOR_GIGA_START_SOUND) shouldBe 1

            var shownTicks = 0
            var diveTicks = 0
            rig.ticksUntil(25f, each = {
                val glows = rig.animKey == "giga_stand" || (rig.animKey == "giga_rise" && shielded())
                withClue("key=${rig.animKey}, shielded=${shielded()}") { aura().hidden shouldBe !glows }
                if (glows) shownTicks++
                if (rig.animKey == "giga_rise" && !shielded()) diveTicks++
                rig.sounds(SoundAsset.REACTOR_GIGA_START_SOUND) shouldBe 1
            }) { rig.animKey == "slam_punch" } shouldBe true
            shownTicks shouldBeGreaterThan 0
            withClue("the aura is hidden in the dive tell") { diveTicks shouldBeGreaterThan 0 }
        }
    }
})
