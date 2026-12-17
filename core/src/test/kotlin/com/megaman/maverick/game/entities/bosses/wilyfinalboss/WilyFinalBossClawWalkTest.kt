package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase2ConstVals
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb
import com.megaman.maverick.game.events.EventType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private const val TICK_TOLERANCE = 3

/** The floor top of the rig's room: `lazor_ground_1` is the bottom tile row. */
private const val FLOOR_Y = T

private val ROOM = GameRectangle(0f, 0f, 16f * T, 14f * T)

private fun ticksOf(seconds: Float) = Math.round(seconds / STEP)

/** One step of the walk, read from the ticks: the claw that stepped, where it hung and where it planted. */
private class WalkStep(
    val leftClaw: Boolean,
    val hangTick: Int,
    val plantTick: Int,
    val hang: Vector2,
    val plant: Vector2,
    val otherFootX: Float,
    val chompTicks: Int
)

private class WalkRun(
    val steps: List<WalkStep>,
    val walkTicks: Int,
    val hullYs: List<Float>,
    val raises: Int,
    val maxRaiseDriftX: Float,
    val maxCannonClockDrift: Float,
    val orbSpawnsInWalk: Int,
    val stamps: Int,
    val shakes: Int
)

/** Brings phase 2 to 20 HP (the brawl), puts Mega Man on the floor at [megamanX] tiles and records one walk. */
private fun runWalk(hardMode: Boolean, megamanX: Float): WalkRun {
    val rig = WilyFinalBossRig(hardMode = hardMode)
    try {
        rig.toPhase2()
        rig.landPlayers()
        repeat(10) { rig.hitWithBullet() shouldBe true }
        rig.players[0].body.setCenter(megamanX * T, FLOOR_Y + 0.75f * T)
        rig.ticksUntil(240f) { rig.phase2State == "WALK" } shouldBe true
        val claws = rig.claws()
        val walkY = FLOOR_Y + WilyCapsuleWalkGait.HULL_HEIGHT * T
        val startPlanted = BooleanArray(2)
        rig.ticksUntil(5f) {
            for (i in 0..1) if (claws[i].planted) startPlanted[i] = true
            startPlanted.all { it } && abs(rig.boss.body.getCenter(Vector2()).y - walkY) < 0.01f
        } shouldBe true
        // The boss reads the plants of a tick in the next one, so the stamp of the last start plant comes one tick late.
        rig.tick()
        val shakesBefore = rig.eventsOf(EventType.SHAKE_CAM)
        val stampsBefore = rig.soundRequests().count { it == SoundAsset.CAPSULE_WALK_STAMP_SOUND }

        val steps = ArrayList<WalkStep>()
        val hullYs = ArrayList<Float>()
        val hangTicks = IntArray(2) { -1 }
        val hangs = Array(2) { Vector2() }
        val others = FloatArray(2)
        val chomps = IntArray(2)
        val wasPlanted = BooleanArray(2) { true }
        val wasHanging = BooleanArray(2)
        val tip = Vector2()
        val raising = BooleanArray(2)
        val liftFootX = FloatArray(2)
        var raises = 0
        var maxRaiseDriftX = 0f
        rig.idlePhase2OrbClock()
        val cannonClock = rig.cannonTimeRatio
        var maxCannonClockDrift = 0f
        var orbs = 0
        var ticks = 0
        while (rig.phase2State == "WALK") {
            val orbsBefore = rig.spawnLog.count { it is WilyCapsuleOrb }
            rig.tick()
            ticks++
            check(ticks < ticksOf(30f)) { "the walk did not end" }
            if (rig.phase2State != "WALK") break
            orbs += rig.spawnLog.count { it is WilyCapsuleOrb } - orbsBefore
            hullYs.add(rig.boss.body.getCenter(Vector2()).y)
            maxCannonClockDrift = maxOf(maxCannonClockDrift, abs(rig.cannonTimeRatio - cannonClock))
            for (i in 0..1) {
                val claw = claws[i]
                val hanging = claw.holdReached && !claw.planted
                if (hanging && !wasHanging[i]) {
                    hangTicks[i] = rig.tickIndex - 1
                    claw.getTarget(hangs[i])
                    others[i] = claws[1 - i].getTarget(Vector2())!!.x
                    chomps[i] = 0
                }
                if (claw.chomping) chomps[i]++
                claw.getTarget(tip)
                if (!claw.planted && wasPlanted[i]) {
                    raising[i] = true
                    raises++
                    liftFootX[i] = tip.x
                }
                if (raising[i]) {
                    if (tip.y >= FLOOR_Y + WilyCapsuleWalkGait.HANG_HEIGHT * T - 0.01f) raising[i] = false
                    else maxRaiseDriftX = maxOf(maxRaiseDriftX, abs(tip.x - liftFootX[i]))
                }
                if (claw.planted && !wasPlanted[i] && hangTicks[i] >= 0) {
                    steps.add(
                        WalkStep(
                            leftClaw = i == 0,
                            hangTick = hangTicks[i],
                            plantTick = rig.tickIndex - 1,
                            hang = Vector2(hangs[i]),
                            plant = claw.getTarget(Vector2())!!,
                            otherFootX = others[i],
                            chompTicks = chomps[i]
                        )
                    )
                    hangTicks[i] = -1
                }
                wasPlanted[i] = claw.planted
                wasHanging[i] = hanging
            }
        }
        return WalkRun(
            steps = steps,
            walkTicks = ticks,
            hullYs = hullYs,
            raises = raises,
            maxRaiseDriftX = maxRaiseDriftX,
            maxCannonClockDrift = maxCannonClockDrift,
            orbSpawnsInWalk = orbs,
            stamps = rig.soundRequests().count { it == SoundAsset.CAPSULE_WALK_STAMP_SOUND } - stampsBefore,
            shakes = rig.eventsOf(EventType.SHAKE_CAM) - shakesBefore
        )
    } finally {
        rig.dispose()
    }
}

class WilyFinalBossClawWalkTest : DescribeSpec({

    val normal by lazy { runWalk(hardMode = false, megamanX = 4f) }
    val hard by lazy { runWalk(hardMode = true, megamanX = 4f) }

    describe("claw walk") {
        it("takes the walk's steps, one claw at a time, the claws in turn") {
            for (run in listOf(normal, hard)) {
                run.steps.size shouldBe Phase2ConstVals.WALK_STEPS
                for (i in 1 until run.steps.size) withClue("step $i") {
                    run.steps[i].leftClaw shouldBe !run.steps[i - 1].leftClaw
                }
            }
        }

        it("holds the hull level at the walk height over the floor, in reach of floor jump shots") {
            for (run in listOf(normal, hard)) for (y in run.hullYs) {
                y shouldBe (FLOOR_Y + WilyCapsuleWalkGait.HULL_HEIGHT * T plusOrMinus 0.01f)
            }
        }

        it("hangs the lifted claw over Mega Man, then plants it on the floor below, where he stands") {
            for (run in listOf(normal, hard)) for ((i, step) in run.steps.withIndex()) withClue("step $i") {
                val targetX = WilyCapsuleWalkGait.stepTargetX(
                    otherFootX = step.otherFootX,
                    stepsLeftFoot = step.leftClaw,
                    megamanX = 4f * T,
                    room = ROOM
                )
                step.hang.x shouldBe (targetX plusOrMinus 0.01f)
                step.hang.y shouldBe (FLOOR_Y + WilyCapsuleWalkGait.HANG_HEIGHT * T plusOrMinus 0.01f)
                step.plant.x shouldBe (step.hang.x plusOrMinus 0.01f)
                step.plant.y shouldBe (FLOOR_Y + WilyCapsuleWalkGait.PLANT_HEIGHT * T plusOrMinus 0.01f)
            }
            normal.steps.count { it.plant.x == 4f * T } shouldBeGreaterThanOrEqual 1
        }

        it("lifts each claw straight up before it moves sideways, so a lifted claw never sweeps low") {
            for (run in listOf(normal, hard)) {
                run.raises shouldBe Phase2ConstVals.WALK_STEPS
                run.maxRaiseDriftX shouldBe (0f plusOrMinus 0.01f)
            }
        }

        it("gives the same tell before each stamp in both modes: a still hang, then two chops") {
            val tellTicks = ticksOf(Phase2ConstVals.WALK_HANG_DURATION + Phase2ConstVals.WALK_CHOP_DURATION)
            for (run in listOf(normal, hard)) for ((i, step) in run.steps.withIndex()) withClue("step $i") {
                step.plantTick - step.hangTick shouldBeGreaterThanOrEqual tellTicks
                step.chompTicks shouldBeInRange ticksOf(Phase2ConstVals.WALK_CHOP_DURATION) - TICK_TOLERANCE..
                    ticksOf(Phase2ConstVals.WALK_CHOP_DURATION) + TICK_TOLERANCE
            }
        }

        it("stamps and shakes the room at each plant") {
            for (run in listOf(normal, hard)) {
                run.stamps shouldBe run.steps.size
                run.shakes shouldBe run.steps.size
            }
        }

        it("fires no cannon orbs during the walk") {
            for (run in listOf(normal, hard)) {
                run.orbSpawnsInWalk shouldBe 0
                run.maxCannonClockDrift shouldBe (0f plusOrMinus 0.0001f)
            }
        }

        it("walks faster in hard mode") {
            hard.walkTicks shouldBeLessThan normal.walkTicks
        }
    }

    describe("a hit on Mega Man during the walk") {
        it("keeps both feet planted") {
            val rig = WilyFinalBossRig()
            try {
                rig.toPhase2()
                rig.landPlayers()
                repeat(10) { rig.hitWithBullet() shouldBe true }
                rig.players[0].body.setCenter(4f * T, FLOOR_Y + 0.75f * T)
                rig.ticksUntil(240f) { rig.phase2State == "WALK" } shouldBe true
                val claws = rig.claws()
                rig.ticksUntil(5f) { claws.all { it.planted } } shouldBe true
                rig.players[0].startDamage()
                rig.tick()
                rig.tick()
                claws.all { it.planted } shouldBe true
                rig.phase2State shouldBe "WALK"
            } finally {
                rig.dispose()
            }
        }
    }
})
