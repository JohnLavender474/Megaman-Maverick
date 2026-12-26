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
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.shouldBe

private const val STAGE_2_HEALTH = 20
private const val PLATE_OPEN_FRAME = 5

/** Under the height of a jump of Mega Man from the floor. */
private const val MAX_STEP_TILES = 3f

class WilyFinalBossPhase3SlamTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    fun WilyFinalBossRig.toPhase3Fight() {
        toPhase3()
        landPlayers()
        tick()
    }

    fun WilyFinalBossRig.slamFist(): WilyMechFist? = fists().firstOrNull { it.pose == WilyMechFistPose.DOWN }

    fun WilyFinalBossRig.solidBlockOf(fist: WilyMechFist) = spawned.firstOrNull {
        it is Block && it.existenceState.liveNow && it.body.physics.collisionOn &&
            it.getProperty(ConstKeys.OWNER) === fist
    } as Block?

    fun WilyFinalBossRig.shown(key: String) = bossSprite(key)?.hidden == false

    describe("the slam") {
        it("sticks in the floor under Mega Man, as a step that he can jump on, then flies home in the side pose") {
            rig = WilyFinalBossRig(stepsCannonOrbs = true)
            rig.toPhase3Fight()
            val stuck = rig.ticksUntil(240f) { rig.slamFist()?.state == WilyMechFistState.STUCK }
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
            val step = rig.solidBlockOf(fist)
            withClue("the stuck fist is a block") { (step != null) shouldBe true }
            withClue("Mega Man can jump on it from the floor") {
                (step!!.body.getMaxY() / T - 1f) shouldBeLessThan MAX_STEP_TILES
            }

            val back = rig.ticksUntil(10f) { fist.isFree() }
            withClue("the fist flies home") { back shouldBe true }
            fist.pose shouldBe WilyMechFistPose.SIDE
            rig.tick()
            withClue("the fist is still a block") { (rig.solidBlockOf(fist) != null) shouldBe true }
        }
    }

    describe("the stage") {
        it("changes the damage art at the hit that starts it, not before") {
            rig = WilyFinalBossRig()
            rig.toPhase3Fight()
            withClue("the plate opens") { rig.ticksUntil(90f) { rig.jawPlateFrame() == PLATE_OPEN_FRAME } shouldBe true }
            rig.boss.setHealth(STAGE_2_HEALTH + 1)
            rig.tick()
            rig.shown(WilyFinalBoss.MECH_BODY_DAMAGE) shouldBe false
            rig.hitWithBullet() shouldBe true
            rig.boss.getCurrentHealth() shouldBe STAGE_2_HEALTH
            rig.tick()
            rig.shown(WilyFinalBoss.MECH_BODY_DAMAGE) shouldBe true
        }
    }
})
