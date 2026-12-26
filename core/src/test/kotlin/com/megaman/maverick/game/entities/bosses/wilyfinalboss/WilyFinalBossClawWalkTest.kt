package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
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

private val AIMED_STAMPS = Phase2ConstVals.WALK_ATTACK_STAMPS.sum()

/** The places under the platforms where a stamp comes down on Mega Man: his center x and his feet, in tiles. */
private val STAMP_PLACES = SPOTS.filter { it.feet <= 4f }

/** Below the 0.8 at which the clock waits for the next volley hover: a walk that starts here could still run it. */
private const val RUNNING_CLOCK_RATIO = 0.7f

/** One step of the walk, read from the ticks: the claw that stepped, where it hung and where it planted. */
private class WalkStep(
    val leftClaw: Boolean,
    val hangTick: Int,
    val plantTick: Int,
    val hang: Vector2,
    val plant: Vector2,
    val chompTicks: Int,
    val hitsStanding: Boolean,
    val hitsDucking: Boolean
) {
    /** An aimed stamp chops before it falls; a step of a back-off does not. */
    val aimsAtMegaman: Boolean
        get() = chompTicks > 0
}

private class WalkRun(
    val steps: List<WalkStep>,
    val walkTicks: Int,
    val hullYs: List<Float>,
    val mostLiftedClaws: Int,
    val maxRaiseDriftX: Float,
    val orbSpawnsInWalk: Int,
    val stamps: Int,
    val shakes: Int
) {
    val aimedSteps = steps.filter { it.aimsAtMegaman }
}

private fun walkHullY(hardMode: Boolean): Float {
    val height = if (hardMode) WilyCapsuleWalkGait.HULL_HEIGHT_OVER_BARREL else WilyCapsuleWalkGait.HULL_HEIGHT
    return FLOOR_Y + height * T
}

/** Brings phase 2 to 20 HP (the brawl), stands Mega Man at [megamanX] and [feet] tiles and records one walk. */
private fun runWalk(hardMode: Boolean, megamanX: Float, feet: Float = 1f): WalkRun {
    val rig = WilyFinalBossRig(
        hardMode = hardMode,
        stepsCannonOrbs = true,
        editSpawnProps = ::putBumpsAndSteps
    )
    try {
        rig.toPhase2()
        rig.landPlayers()
        repeat(10) { rig.hitWithBullet() shouldBe true }
        rig.putMegaman(
            x = megamanX,
            feet = feet
        )
        rig.ticksUntil(240f) { rig.phase2State == "WALK" } shouldBe true
        val claws = rig.claws()
        val startPlanted = BooleanArray(2)
        rig.ticksUntil(5f) {
            for (i in 0..1) if (claws[i].planted) startPlanted[i] = true
            startPlanted.all { it } && abs(rig.boss.body.getCenter(Vector2()).y - walkHullY(hardMode)) < 0.01f
        } shouldBe true
        rig.tick()
        val shakesBefore = rig.eventsOf(EventType.SHAKE_CAM)
        val stampsBefore = rig.soundRequests().count { it == SoundAsset.CAPSULE_WALK_STAMP_SOUND }

        val steps = ArrayList<WalkStep>()
        val hullYs = ArrayList<Float>()
        val hangTicks = IntArray(2) { -1 }
        val hangs = Array(2) { Vector2() }
        val chomps = IntArray(2)
        val wasPlanted = BooleanArray(2) { true }
        val wasHanging = BooleanArray(2)
        val tip = Vector2()
        val raising = BooleanArray(2)
        val liftFoot = Array(2) { Vector2() }
        var mostLiftedClaws = 0
        var maxRaiseDriftX = 0f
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
            mostLiftedClaws = maxOf(mostLiftedClaws, claws.count { !it.planted })
            for (i in 0..1) {
                val claw = claws[i]
                val hanging = claw.holdReached && !claw.planted
                if (hanging) {
                    if (!wasHanging[i]) chomps[i] = 0
                    if (!wasHanging[i] || claw.getTarget(tip)!!.dst(hangs[i]) > 0.01f) {
                        hangTicks[i] = rig.tickIndex - 1
                        claw.getTarget(hangs[i])
                    }
                }
                if (claw.chomping) chomps[i]++
                claw.getTarget(tip)
                if (!claw.planted && wasPlanted[i]) {
                    raising[i] = claw.plantDirection.x == 0f
                    liftFoot[i].set(tip)
                }
                if (raising[i]) {
                    if (tip.y >= FLOOR_Y + WilyCapsuleWalkGait.HANG_HEIGHT * T - 0.01f) raising[i] = false
                    else maxRaiseDriftX = maxOf(maxRaiseDriftX, abs(tip.x - liftFoot[i].x))
                }
                if (claw.planted && !wasPlanted[i] && hangTicks[i] >= 0) {
                    val frame = AttackFrame(
                        beat = "stamp",
                        sinceLock = 0f,
                        rig = rig
                    )
                    steps.add(
                        WalkStep(
                            leftClaw = i == 0,
                            hangTick = hangTicks[i],
                            plantTick = rig.tickIndex - 1,
                            hang = Vector2(hangs[i]),
                            plant = claw.getTarget(Vector2())!!,
                            chompTicks = chomps[i],
                            hitsStanding = frame.hits(
                                x = megamanX,
                                feet = feet,
                                height = STAND_HEIGHT
                            ),
                            hitsDucking = frame.hits(
                                x = megamanX,
                                feet = feet,
                                height = DUCK_HEIGHT
                            )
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
            mostLiftedClaws = mostLiftedClaws,
            maxRaiseDriftX = maxRaiseDriftX,
            orbSpawnsInWalk = orbs,
            stamps = rig.soundRequests().count { it == SoundAsset.CAPSULE_WALK_STAMP_SOUND } - stampsBefore,
            shakes = rig.eventsOf(EventType.SHAKE_CAM) - shakesBefore
        )
    } finally {
        rig.dispose()
    }
}

private fun AttackFrame.hits(x: Float, feet: Float, height: Float) = gap(
    x = x,
    feet = feet,
    height = height
).first <= 0f

class WilyFinalBossClawWalkTest : DescribeSpec({

    val normal by lazy {
        runWalk(
            hardMode = false,
            megamanX = 3f
        )
    }
    val hard by lazy {
        runWalk(
            hardMode = true,
            megamanX = 3f
        )
    }

    describe("claw walk") {
        it("aims ${Phase2ConstVals.WALK_ATTACK_STAMPS[0]} stamps, claws in turn, then backs off and aims the rest") {
            for (run in listOf(normal, hard)) {
                run.aimedSteps.size shouldBe AIMED_STAMPS
                val firstAttack = run.steps.take(Phase2ConstVals.WALK_ATTACK_STAMPS[0])
                firstAttack.all { it.aimsAtMegaman } shouldBe true
                firstAttack.zipWithNext { before, after -> after.leftClaw shouldBe !before.leftClaw }
                withClue("back-off steps between the attacks") {
                    run.steps.drop(firstAttack.size).takeWhile { !it.aimsAtMegaman }.size shouldBeGreaterThanOrEqual 1
                }
                run.steps.last().aimsAtMegaman shouldBe true
            }
        }

        it("keeps one claw planted at all times") {
            for (run in listOf(normal, hard)) run.mostLiftedClaws shouldBe 1
        }

        it("holds the hull level at the walk height, higher in hard mode for the bottom barrel") {
            for ((run, hardMode) in listOf(normal to false, hard to true)) for (y in run.hullYs)
                y shouldBe (walkHullY(hardMode) plusOrMinus 0.01f)
        }

        it("plants a floor stamp straight below its hang") {
            for (run in listOf(normal, hard)) for ((i, step) in run.aimedSteps.withIndex()) withClue("stamp $i") {
                step.plant.x shouldBe (step.hang.x plusOrMinus 0.01f)
                step.hang.y - step.plant.y shouldBe
                    ((WilyCapsuleWalkGait.HANG_HEIGHT - WilyCapsuleWalkGait.PLANT_HEIGHT) * T plusOrMinus 0.01f)
            }
        }

        it("lifts each floor foot straight up before it moves sideways, so a lifted claw never sweeps low") {
            for (run in listOf(normal, hard)) run.maxRaiseDriftX shouldBe (0f plusOrMinus 0.01f)
        }

        it("gives the same tell before each aimed stamp in both modes: a still hang, then two chops") {
            val tellTicks = ticksOf(Phase2ConstVals.WALK_HANG_DURATION + Phase2ConstVals.WALK_CHOP_DURATION)
            val chopTicks = ticksOf(Phase2ConstVals.WALK_CHOP_DURATION)
            for (run in listOf(normal, hard)) for ((i, step) in run.aimedSteps.withIndex()) withClue("stamp $i") {
                step.plantTick - step.hangTick shouldBeGreaterThanOrEqual tellTicks
                step.chompTicks shouldBeInRange (chopTicks - TICK_TOLERANCE)..(chopTicks + TICK_TOLERANCE)
            }
        }

        it("stamps and shakes the room at each plant") {
            for (run in listOf(normal, hard)) {
                run.stamps shouldBe run.steps.size
                run.shakes shouldBe run.steps.size
            }
        }

        it("fires no cannon orbs during the walk") {
            for (run in listOf(normal, hard)) run.orbSpawnsInWalk shouldBe 0
        }

        for (hardMode in listOf(false, true)) {
            it("holds the cannon clock still, also one that a hover would run on (hard=$hardMode)") {
                val rig = WilyFinalBossRig(
                    hardMode = hardMode,
                    stepsCannonOrbs = true
                )
                try {
                    rig.toPhase2()
                    rig.landPlayers()
                    repeat(10) { rig.hitWithBullet() shouldBe true }
                    rig.putMegaman(
                        x = 3f,
                        feet = 1f
                    )
                    withClue("a walk starts before the clock is at its hold") {
                        rig.ticksUntil(600f) {
                            rig.releaseShots()
                            rig.phase2State == "WALK" && rig.cannonTimeRatio < RUNNING_CLOCK_RATIO
                        } shouldBe true
                    }
                    val clock = rig.cannonTimeRatio
                    while (rig.phase2State == "WALK") {
                        rig.cannonTimeRatio shouldBe clock
                        rig.tick()
                    }
                } finally {
                    rig.dispose()
                }
            }
        }

        it("walks faster in hard mode") {
            hard.walkTicks shouldBeLessThan normal.walkTicks
        }
    }

    describe("a still Mega Man") {
        for (spot in STAMP_PLACES) for (right in listOf(false, true)) {
            val x = spot.x(right)
            it("is hit by a stamp, standing or ducking, on the ${spot.name} at x $x") {
                val run = runWalk(
                    hardMode = false,
                    megamanX = x,
                    feet = spot.feet
                )
                withClue("standing") { run.aimedSteps.any { it.hitsStanding } shouldBe true }
                withClue("ducking") { run.aimedSteps.any { it.hitsDucking } shouldBe true }
            }
        }
    }

    describe("a hit on Mega Man during the walk") {
        it("keeps both feet planted") {
            val rig = WilyFinalBossRig()
            try {
                rig.toPhase2()
                rig.landPlayers()
                repeat(10) { rig.hitWithBullet() shouldBe true }
                rig.players[0].body.setCenter(
                    x = 4f * T,
                    y = FLOOR_Y + 0.75f * T
                )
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
