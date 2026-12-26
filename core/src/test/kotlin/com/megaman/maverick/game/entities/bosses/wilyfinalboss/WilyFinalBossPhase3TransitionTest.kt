package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.locks.isLocked
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.WilyArenaPlatform
import com.megaman.maverick.game.entities.decorations.WilyCapsuleArmBreakup
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleJoint
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleScissor
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.locks.MegaLockGroup
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe
import io.mockk.every

private const val TRANSITION_MAX_SECONDS = 15f
private const val FLASH_MIN_SECONDS = 0.2f
private const val FLASH_MAX_SECONDS = 0.32f
private const val FLASH_CLEAR_BEFORE = 0.3f
private const val FLASH_CLEAR_AFTER = 0.5f
private const val FLASH_ORB_CLEARANCE = 3f

class WilyFinalBossPhase3TransitionTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    class TransitionTick(
        val tick: Int,
        val playerLocked: Boolean,
        val activeFixtures: List<String>,
        val flashShown: Boolean,
        val nearestOrb: Float,
        val healthPhaseGroup: Int
    )

    fun IGameEntity.activeFixtureNames(): List<String> {
        val names = ArrayList<String>()
        (this as IBodyEntity).body.forEachFixture {
            if (it.isActive()) names.add("${this::class.simpleName}:${it.getType()}")
        }
        return names
    }

    fun WilyFinalBossRig.bossParts(): List<IGameEntity> = listOf<IGameEntity>(boss) + fists() + spawned.filter {
        (it is WilyCapsuleTentacleJoint || it is WilyCapsuleTentacleScissor) && it.existenceState.liveNow
    }

    fun WilyFinalBossRig.nearestOrbToAPlayer(): Float {
        var nearest = Float.MAX_VALUE
        spawned.filter { it is WilyCapsuleOrb && it.existenceState.liveNow }.forEach { orb ->
            val center = (orb as WilyCapsuleOrb).body.getCenter(Vector2())
            players.forEach { nearest = minOf(nearest, center.dst(it.body.getCenter(Vector2())) / T) }
        }
        return nearest
    }

    /** Counts with answers, not a `verify` per tick: each `verify` of a `Unit` call leaks a MockK temporary mock. */
    fun WilyFinalBossRig.countMusicCalls(): () -> Int {
        var calls = 0
        every {
            services.audio.playMusic(
                key = any(),
                loop = any()
            )
        } answers { calls++ }
        every { services.audio.stopMusic(any()) } answers { calls++ }
        every { services.audio.pauseMusic(any()) } answers { calls++ }
        every {
            services.audio.fadeOutMusic(
                time = any(),
                onFinished = any()
            )
        } answers { calls++ }
        return { calls }
    }

    fun WilyFinalBossRig.runTransition(secondsInPhase2: Float = 3f): List<TransitionTick> {
        toPhase2()
        landPlayers()
        ticks(secondsInPhase2)
        killPhase()
        val musicCalls = countMusicCalls()
        val log = ArrayList<TransitionTick>()
        var elapsed = 0f
        while (boss.healthPhaseGroup < 2 && elapsed < TRANSITION_MAX_SECONDS) {
            tick()
            elapsed += STEP
            withClue("music calls by tick ${tickIndex - 1}") { musicCalls() shouldBe 0 }
            log.add(
                TransitionTick(
                    tick = tickIndex - 1,
                    playerLocked = players.any { player -> MegaLockGroup.entries.any { player.isLocked(it) } },
                    activeFixtures = if (boss.healthPhaseGroup < 2) bossParts().flatMap { it.activeFixtureNames() }
                    else emptyList(),
                    flashShown = screenFlashShown(),
                    nearestOrb = nearestOrbToAPlayer(),
                    healthPhaseGroup = boss.healthPhaseGroup
                )
            )
        }
        return log
    }

    fun flashRuns(log: List<TransitionTick>): List<IntRange> {
        val runs = ArrayList<IntRange>()
        var start = -1
        log.forEachIndexed { i, entry ->
            if (entry.flashShown && start < 0) start = i
            if (!entry.flashShown && start >= 0) {
                runs.add(start until i)
                start = -1
            }
        }
        if (start >= 0) runs.add(start until log.size)
        return runs
    }

    describe("the transition from phase 2 to phase 3") {
        it("never locks a player, turns no controller off and calls no music") {
            rig = WilyFinalBossRig(stepsCannonOrbs = true)
            val log = rig.runTransition()
            rig.boss.healthPhaseGroup shouldBe 2
            log.filter { it.playerLocked }.map { it.tick }.shouldBeEmpty()
            rig.eventsOf(EventType.TURN_CONTROLLER_OFF) shouldBe 0
        }

        it("keeps the fists harmless and the capsule out of reach of damage until the phase 3 bar starts") {
            rig = WilyFinalBossRig(stepsCannonOrbs = true)
            val log = rig.runTransition()
            rig.boss.healthPhaseGroup shouldBe 2
            for (type in listOf("WilyMechFist:DAMAGER", "WilyMechFist:DAMAGEABLE", "WilyFinalBoss:DAMAGEABLE")) {
                withClue(type) { log.filter { type in it.activeFixtures }.map { it.tick }.shouldBeEmpty() }
            }
        }

        it("hands both arms of the capsule to one break-up as phase 2 ends, and a level reset takes that away") {
            rig = WilyFinalBossRig()
            rig.toPhase2()
            rig.claws().size shouldBe 2
            rig.killPhase()
            rig.tick()
            rig.claws().shouldBeEmpty()
            rig.clawHitParts().shouldBeEmpty()
            fun breakups() = rig.spawned.filter { it is WilyCapsuleArmBreakup && it.existenceState.liveNow }
            breakups().size shouldBe 1
            rig.levelReset()
            breakups().shouldBeEmpty()
        }

        it("keeps the capsule hurting on touch and bouncing shots on every tick of the stand-up") {
            rig = WilyFinalBossRig(stepsCannonOrbs = true)
            val standUp = rig.runTransition().dropLast(1)
            rig.boss.healthPhaseGroup shouldBe 2
            for (type in listOf("WilyFinalBoss:DAMAGER", "WilyFinalBoss:SHIELD")) withClue(type) {
                standUp.drop(1).filter { type !in it.activeFixtures }.map { it.tick }.shouldBeEmpty()
            }
        }

        it("shows the white screen flash once, for its duration, before the phase 3 bar starts") {
            rig = WilyFinalBossRig(stepsCannonOrbs = true)
            val log = rig.runTransition()
            rig.boss.healthPhaseGroup shouldBe 2
            val runs = flashRuns(log)
            withClue("flash runs $runs") { runs.size shouldBe 1 }
            val seconds = runs[0].count() * STEP
            seconds shouldBeGreaterThan FLASH_MIN_SECONDS
            seconds shouldBeLessThan FLASH_MAX_SECONDS
            withClue("the flash ends before the phase 3 bar starts") { (runs[0].last < log.size - 1) shouldBe true }
        }

        it("has no orb near a player around the flash") {
            rig = WilyFinalBossRig(stepsCannonOrbs = true)
            val log = rig.runTransition()
            rig.boss.healthPhaseGroup shouldBe 2
            val runs = flashRuns(log)
            withClue("flash runs $runs") { runs.size shouldBe 1 }
            val from = maxOf(0, runs[0].first - (FLASH_CLEAR_BEFORE / STEP).toInt())
            val to = minOf(log.size - 1, runs[0].first + (FLASH_CLEAR_AFTER / STEP).toInt())
            for (i in from..to) withClue("tick ${log[i].tick}") {
                log[i].nearestOrb shouldBeGreaterThan FLASH_ORB_CLEARANCE
            }
        }

        it("takes both arena platforms out of the room before the phase 3 bar starts") {
            rig = WilyFinalBossRig(stepsCannonOrbs = true)
            val platforms = listOf(2f, 12f).map { x ->
                val platform = MegaEntityFactory.fetch(WilyArenaPlatform::class)!!
                platform.spawn(props(ConstKeys.BOUNDS pairTo GameRectangle(
                    x = x * T,
                    y = 6f * T,
                    width = 2f * T,
                    height = T
                )))
                platform
            }
            rig.runTransition()
            rig.boss.healthPhaseGroup shouldBe 2
            platforms.map { it.existenceState } shouldBe List(2) { EntityExistenceState.UNSPAWNED }
        }

        it("starts the phase 3 bar at its end, at full health, with two fists") {
            rig = WilyFinalBossRig(stepsCannonOrbs = true)
            val log = rig.runTransition()
            rig.boss.healthPhaseGroup shouldBe 2
            log.dropLast(1).all { it.healthPhaseGroup == 1 } shouldBe true
            rig.boss.getCurrentHealth() shouldBe rig.boss.getMaxHealth()
            rig.fists().size shouldBe 2
        }
    }
})
