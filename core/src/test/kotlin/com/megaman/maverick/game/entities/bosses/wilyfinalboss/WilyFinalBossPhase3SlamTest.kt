package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.hazards.WilyMechFist
import com.megaman.maverick.game.entities.hazards.WilyMechFistState
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val STAGE_2_HEALTH = 20

class WilyFinalBossPhase3SlamTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    fun WilyFinalBossRig.toPhase3Fight() {
        toPhase3()
        landPlayers()
        tick()
    }

    fun WilyFinalBossRig.slamFist(): WilyMechFist? = fists().firstOrNull { it.pose == WilyMechFistPose.DOWN }

    fun WilyFinalBossRig.blockOf(fist: WilyMechFist) = spawned.firstOrNull {
        it is Block && it.existenceState.liveNow && it.getProperty(ConstKeys.OWNER) === fist
    } as Block?

    fun WilyFinalBossRig.shown(key: String) = bossSprite(key)?.hidden == false

    describe("the slam") {
        it("sticks in the floor under Mega Man, its top a platform, then returns to rest in the side pose") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            val stuck = rig.ticksUntil(30f) { rig.slamFist()?.state == WilyMechFistState.STUCK }
            withClue("a fist slams and sticks") { stuck shouldBe true }
            val fist = rig.slamFist()!!
            val bounds = GameRectangle(fist.body.getBounds())
            val playerX = rig.players[0].body.getCenter().x
            val px = ConstVals.GAME_PX_PER_NES_PX
            val minX = WilyMechFistMotion.SLAM_MIN_X * px
            val maxX = WilyMechFistMotion.SLAM_MAX_X * px
            withClue("the fist is over Mega Man") {
                (bounds.getX() + bounds.getWidth() / 2f) shouldBe (playerX.coerceIn(minX, maxX) plusOrMinus px)
            }
            withClue("the floor covers the fist's knuckles") {
                bounds.getY() shouldBe (ConstVals.PPM - WilyMechFistMotion.STUCK_DEPTH * px plusOrMinus 0.01f)
            }
            rig.tick()
            val block = rig.blockOf(fist)
            withClue("the stuck fist's top is a platform") { (block != null) shouldBe true }
            block!!.body.getMaxY() shouldBe (bounds.getMaxY() plusOrMinus 0.01f)

            val back = rig.ticksUntil(10f) { fist.state == WilyMechFistState.REST }
            withClue("the fist returns to rest") { back shouldBe true }
            fist.pose shouldBe WilyMechFistPose.SIDE
            withClue("the platform stays on the fist's top after the return (owner, 2026-12-20)") {
                rig.tick()
                rig.blockOf(fist)!!.body.getMaxY() shouldBe (fist.body.getMaxY() plusOrMinus 0.01f)
            }
        }
    }

    describe("the stage") {
        it("changes the damage art only at the next idle, never in the card that the vein tell started") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            val told = rig.ticksUntil(30f) { rig.shown(WilyFinalBoss.MECH_REACTOR_GLOW) }
            withClue("a vein tell shows the reactor glow") { told shouldBe true }
            rig.boss.setHealth(STAGE_2_HEALTH)
            var inFirstTell = true
            var damageInFirstTell = false
            val damaged = rig.ticksUntil(30f) {
                val glow = rig.shown(WilyFinalBoss.MECH_REACTOR_GLOW)
                if (!glow) inFirstTell = false
                val damage = rig.shown(WilyFinalBoss.MECH_BODY_DAMAGE)
                if (damage && inFirstTell) damageInFirstTell = true
                damage
            }
            withClue("the damage art shows") { damaged shouldBe true }
            withClue("no damage art in the tell that started before the hit") { damageInFirstTell shouldBe false }
            withClue("the damage art shows before the next tell") {
                rig.shown(WilyFinalBoss.MECH_REACTOR_GLOW) shouldBe false
            }
            withClue("the head shows level 1 damage too") { rig.shown(WilyFinalBoss.HEAD_DAMAGE) shouldBe true }
        }
    }
})
