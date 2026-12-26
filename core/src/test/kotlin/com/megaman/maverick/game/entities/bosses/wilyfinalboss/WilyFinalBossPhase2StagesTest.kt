package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase2ConstVals
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb
import com.megaman.maverick.game.events.EventType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeIn
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe

private const val TICK_TOLERANCE = 3
private const val RUN_SECONDS = 120f
private const val RELEASE_EVERY = 60
private const val FLOOR_Y = T
private const val ROOM_CENTER_X = 8f * T

private val ATTACK_STATES = listOf("LUNGE", "PIN", "DIVE", "CHARGE", "SLINGSHOT", "WALK")
private val CLAW_ATTACKS = listOf("LUNGE", "PIN")

private fun ticksOf(seconds: Float) = Math.round(seconds / STEP)

private fun cardNames(stage: WilyCapsuleHealthStage) =
    CLAW_ATTACKS + List(stage.bodyCards.size) { stage.bodyCards[it].name } + stage.closingCard.name

private class StageRun(val changes: List<Phase2Change>, val sounds: List<Any>) {
    /** Each card dealt after the first hover, whose card the start stage dealt: the attack after a PREPARE, or a
     * REST or a COLLAPSE. */
    val cards: List<String>
        get() = changes.filter { it.from == "PREPARE" || it.to == "REST" || it.to == "COLLAPSE" }.map { it.to }.drop(1)

    /** Each chain: the attack that ended, then the attack that its PREPARE led to; a run can end inside the tell. */
    val chains: List<Pair<String, String>>
        get() = changes.withIndex().filter { (_, it) -> it.to == "PREPARE" && it.from in ATTACK_STATES }.mapNotNull { (i, it) ->
            changes.drop(i + 1).firstOrNull { next -> next.from == "PREPARE" }?.let { next -> it.from to next.to }
        }
}

/** Runs phase 2 after [hits] bullet hits (1 HP each), with Mega Man on the floor. */
private fun runStage(hardMode: Boolean, hits: Int): StageRun {
    val rig = WilyFinalBossRig(hardMode = hardMode)
    try {
        rig.toPhase2()
        rig.landPlayers()
        repeat(hits) { rig.hitWithBullet() shouldBe true }
        var elapsed = 0f
        var count = 0
        while (elapsed < RUN_SECONDS) {
            rig.tick()
            if (++count % RELEASE_EVERY == 0) rig.releaseShots()
            elapsed += STEP
        }
        return StageRun(
            changes = rig.phase2Changes.toList(),
            sounds = rig.soundRequests()
        )
    } finally {
        rig.dispose()
    }
}

class WilyFinalBossPhase2StagesTest : DescribeSpec({

    val brawl by lazy {
        runStage(
            hardMode = false,
            hits = 10
        )
    }
    val brawlHard by lazy {
        runStage(
            hardMode = true,
            hits = 10
        )
    }
    val frenzy by lazy {
        runStage(
            hardMode = false,
            hits = 20
        )
    }
    val frenzyHard by lazy {
        runStage(
            hardMode = true,
            hits = 20
        )
    }

    describe("the brawl, from 20 HP") {
        it("deals only the brawl's cards, the walk and the rest among them") {
            for (run in listOf(brawl, brawlHard)) {
                for (card in run.cards) card shouldBeIn cardNames(WilyCapsuleHealthStage.BRAWL)
                run.cards shouldContain "WALK"
                run.cards shouldContain "REST"
            }
        }

        it("chains no attacks in either mode") {
            brawl.chains shouldBe emptyList()
            brawlHard.chains shouldBe emptyList()
        }
    }

    describe("the frenzy, from 10 HP") {
        it("roars once before its first card: angry, with the roar sound and a shake") {
            for (run in listOf(frenzy, frenzyHard)) {
                val roars = run.changes.filter { it.to == "FRENZY_ROAR" }
                roars.size shouldBe 1
                roars[0].from shouldBe "HOVER"
                run.sounds shouldContain SoundAsset.CAPSULE_FRENZY_ROAR_SOUND
                val end = run.changes.first { it.from == "FRENZY_ROAR" }
                end.tick - roars[0].tick shouldBeInRange ticksOf(Phase2ConstVals.FRENZY_ROAR_DURATION) - TICK_TOLERANCE..
                    ticksOf(Phase2ConstVals.FRENZY_ROAR_DURATION) + TICK_TOLERANCE
            }
        }

        it("deals only the frenzy's cards: a collapse, no rest") {
            for (run in listOf(frenzy, frenzyHard)) {
                for (card in run.cards) card shouldBeIn cardNames(WilyCapsuleHealthStage.FRENZY)
                run.cards shouldContain "COLLAPSE"
                run.cards shouldNotContain "REST"
            }
        }

        it("chains only a claw attack into a body attack, with a tell before each, and never three") {
            for (run in listOf(frenzy, frenzyHard)) {
                run.chains.size shouldBeGreaterThan 0
                for ((first, next) in run.chains) withClue("$first then $next") {
                    first shouldBeIn CLAW_ATTACKS
                    next shouldBeIn listOf("DIVE", "CHARGE", "SLINGSHOT", "WALK")
                }
                for (i in 2 until run.changes.size) {
                    val change = run.changes[i]
                    if (change.to != "PREPARE" || change.from !in ATTACK_STATES) continue
                    withClue("chain at ${change.tick}") {
                        val previousPrepare = run.changes.subList(0, i).last { it.to == "PREPARE" }
                        previousPrepare.from shouldBe "HOVER"
                    }
                }
            }
        }
    }

    describe("the stage change") {
        it("waits for the next hover, so an attack that a hit interrupts goes on") {
            val rig = WilyFinalBossRig()
            try {
                rig.toPhase2()
                rig.landPlayers()
                rig.ticksUntil(30f) { rig.phase2State == "PREPARE" } shouldBe true
                repeat(20) { rig.hitWithBullet() shouldBe true }
                val attack = rig.phase2Changes.size
                rig.ticksUntil(30f) { rig.phase2State == "HOVER" } shouldBe true
                rig.phase2Changes.drop(attack).map { it.to } shouldNotContain "FRENZY_ROAR"
                rig.ticksUntil(10f) { rig.phase2State != "HOVER" } shouldBe true
                rig.phase2State shouldBe "FRENZY_ROAR"
            } finally {
                rig.dispose()
            }
        }
    }

    describe("the collapse") {
        lateinit var rig: WilyFinalBossRig

        afterEach { rig.dispose() }

        fun steamShown(key: String): Boolean {
            val sprites = rig.boss.getComponent(SpritesComponent::class)!!
            sprites.preProcess(0f)
            return !sprites.sprites[key].hidden
        }

        fun untilCollapse(hardMode: Boolean) {
            rig = WilyFinalBossRig(hardMode = hardMode)
            rig.toPhase2()
            rig.landPlayers()
            repeat(20) { rig.hitWithBullet() shouldBe true }
            rig.ticksUntil(240f) { rig.phase2State == "COLLAPSE" } shouldBe true
        }

        for (hardMode in listOf(false, true)) {
            it("sags the hull low over the room center, limp and weeping with steam, for the same time in both modes (hard=$hardMode)") {
                untilCollapse(hardMode)
                val orbsBefore = rig.spawnLog.count { it is WilyCapsuleOrb }
                rig.idlePhase2OrbClock()
                val cannonClock = rig.cannonTimeRatio
                rig.ticks(Phase2ConstVals.COLLAPSE_SAG_DURATION)
                val holdTicks = ticksOf(Phase2ConstVals.COLLAPSE_HOLD_DURATION)
                repeat(holdTicks - TICK_TOLERANCE) {
                    rig.tick()
                    withClue("hold tick $it") {
                        val center = rig.boss.body.getCenter(Vector2())
                        center.x shouldBe (ROOM_CENTER_X plusOrMinus 0.01f)
                        center.y shouldBe (FLOOR_Y + Phase2ConstVals.COLLAPSE_HULL_HEIGHT * T plusOrMinus 0.01f)
                        rig.animKey shouldBe "phase_2/collapse"
                        rig.claws().all { it.isIdle() } shouldBe true
                        steamShown(WilyFinalBoss.STEAM_RIGHT_VENT) shouldBe true
                        steamShown(WilyFinalBoss.STEAM_LEFT_VENT) shouldBe true
                        rig.cannonTimeRatio shouldBe (cannonClock plusOrMinus 0.0001f)
                    }
                }
                rig.ticksUntil(5f) { rig.phase2State != "COLLAPSE" } shouldBe true
                rig.phase2State shouldBe "HOVER"
                steamShown(WilyFinalBoss.STEAM_RIGHT_VENT) shouldBe false
                rig.spawnLog.count { it is WilyCapsuleOrb } shouldBe orbsBefore
                val start = rig.phase2Changes.last { it.to == "COLLAPSE" }.tick
                val end = rig.phase2Changes.last { it.from == "COLLAPSE" }.tick
                val total = ticksOf(
                    Phase2ConstVals.COLLAPSE_SAG_DURATION + Phase2ConstVals.COLLAPSE_HOLD_DURATION +
                        Phase2ConstVals.COLLAPSE_RECOVER_DURATION
                )
                end - start shouldBeInRange total - TICK_TOLERANCE..total + TICK_TOLERANCE
            }
        }

        it("does not laugh when Mega Man is hit in the collapse") {
            untilCollapse(hardMode = false)
            rig.ticks(Phase2ConstVals.COLLAPSE_SAG_DURATION)
            rig.players[0].startDamage()
            rig.tick()
            rig.animKey shouldBe "phase_2/collapse"
        }

        it("hangs the steam frames on the vents, the left vent two frames behind the right") {
            untilCollapse(hardMode = false)
            rig.ticks(Phase2ConstVals.COLLAPSE_SAG_DURATION)
            val sprites = rig.boss.getComponent(SpritesComponent::class)!!
            sprites.preProcess(0f)
            val right = sprites.sprites[WilyFinalBoss.STEAM_RIGHT_VENT]
            val left = sprites.sprites[WilyFinalBoss.STEAM_LEFT_VENT]
            right.width shouldBe 2f * T
            right.height shouldBe 3f * T
            right.rotation shouldBe 0f
            val hull = rig.shipSprite
            val hullX = hull.x + hull.width / 2f
            val hullY = hull.y + hull.height / 2f
            right.x + right.width / 2f - hullX shouldBe (76f plusOrMinus 0.01f)
            right.y - hullY shouldBe (54f plusOrMinus 0.01f)
            left.x + left.width / 2f - hullX shouldBe (-88f plusOrMinus 0.01f)
            left.y - hullY shouldBe (64f plusOrMinus 0.01f)
            WilyFinalBoss.steamFrame(
                time = 0.35f,
                framesLate = 2
            ) shouldBe
                WilyFinalBoss.steamFrame(
                    time = 0.15f,
                    framesLate = 0
                )
            WilyFinalBoss.steamFrame(
                time = 0.25f,
                framesLate = 0
            ) shouldBe 2
            WilyFinalBoss.steamFrame(
                time = 0.25f,
                framesLate = 2
            ) shouldBe 0
        }
    }

    describe("the frenzy roar") {
        it("shows the angry face and shakes the room") {
            val rig = WilyFinalBossRig()
            try {
                rig.toPhase2()
                rig.landPlayers()
                repeat(20) { rig.hitWithBullet() shouldBe true }
                rig.ticksUntil(30f) { rig.phase2State == "FRENZY_ROAR" } shouldBe true
                rig.ticks(0.5f)
                rig.animKey shouldBe "phase_2/angry"
                rig.eventsOf(EventType.SHAKE_CAM) shouldBeGreaterThan 0
            } finally {
                rig.dispose()
            }
        }
    }
})
