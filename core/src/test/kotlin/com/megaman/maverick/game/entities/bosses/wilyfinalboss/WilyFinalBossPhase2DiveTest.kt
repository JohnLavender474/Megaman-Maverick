package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase2ConstVals
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacle
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacleJoint
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs
import kotlin.math.sqrt

/** The floor top of the rig's room (tiles). */
private const val FLOOR_Y = 1f

private fun WilyFinalBossRig.standMegaman(x: Float) {
    val body = players[0].body
    body.setX(x * T - body.getWidth() / 2f)
    body.setY(FLOOR_Y * T)
    body.setBodySense(
        bodySense = BodySense.FEET_ON_GROUND,
        value = true
    )
}

private fun WilyFinalBossRig.hullCenter() = boss.body.getCenter(Vector2()).scl(1f / T)

private fun tipOf(claw: WilyCapsuleTentacle) = claw.getTarget(Vector2())!!.scl(1f / T)

private fun WilyFinalBossRig.jointsOf(claw: WilyCapsuleTentacle): List<WilyCapsuleTentacleJoint> =
    clawHitParts().filter { it is WilyCapsuleTentacleJoint && it.owner === claw }.map { it as WilyCapsuleTentacleJoint }

/** How far (tiles) [point] is from the line through [from] and [to]. */
private fun lineDistance(point: Vector2, from: Vector2, to: Vector2): Float {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val length = sqrt(dx * dx + dy * dy)
    if (length < 0.0001f) return point.dst(from)
    return abs((point.x - from.x) * dy - (point.y - from.y) * dx) / length
}

/** One dive as seen from outside: per claw its first planted tip and whether it moved while planted. */
private class DiveRecord {
    val plantedTip = arrayOfNulls<Vector2>(2)
    val tipDrift = FloatArray(2)
    var lowestHullY = Float.MAX_VALUE
    var timeAtBottom = 0f
    var releasedBeforeHold = false
    var farthestSlither = 0f
    val lowestFreeTip = FloatArray(2) { Float.MAX_VALUE }
    var hullXAtPlant = 0f
    val lastHull = Vector2()
}

/**
 * Runs phase 2 with Mega Man standing at [megamanX] until [dives] dives have ended, and records each dive. A claw that
 * plants records its tip; each later planted frame adds how far the tip moved.
 */
private fun recordDives(rig: WilyFinalBossRig, megamanX: Float, dives: Int): List<DiveRecord> {
    rig.standMegaman(megamanX)
    val records = ArrayList<DiveRecord>()
    var current: DiveRecord? = null
    rig.ticksUntil(240f) {
        if (rig.phase2State == "DIVE") {
            val record = current ?: DiveRecord().also {
                current = it
                records.add(it)
            }
            val hull = rig.hullCenter()
            val hullStill = hull.dst(record.lastHull) < 0.001f
            record.lastHull.set(hull)
            if (hull.y < record.lowestHullY - 0.001f) {
                record.lowestHullY = hull.y
                record.timeAtBottom = 0f
            } else record.timeAtBottom += STEP
            for ((i, claw) in rig.claws().withIndex()) {
                if (record.plantedTip[i] == null) record.lowestFreeTip[i] = minOf(record.lowestFreeTip[i], tipOf(claw).y)
                if (claw.planted) {
                    val tip = tipOf(claw)
                    val first = record.plantedTip[i]
                    if (first == null) {
                        record.plantedTip[i] = tip
                        record.hullXAtPlant = hull.x
                    } else record.tipDrift[i] = maxOf(record.tipDrift[i], tip.dst(first))
                } else if (record.plantedTip[i] != null && record.timeAtBottom < Phase2ConstVals.DIVE_HOLD_DURATION - 0.05f)
                    record.releasedBeforeHold = true
                if (!claw.planted || hullStill) continue
                val anchor = claw.getAnchor(Vector2())!!.scl(1f / T)
                for (joint in rig.jointsOf(claw).drop(1)) record.farthestSlither = maxOf(
                    record.farthestSlither,
                    lineDistance(
                        point = joint.body.getCenter(Vector2()).scl(1f / T),
                        from = anchor,
                        to = tipOf(claw)
                    )
                )
            }
        } else current = null
        records.size > dives || (records.size == dives && current == null)
    } shouldBe true
    return records.take(dives)
}

class WilyFinalBossPhase2DiveTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    for (hardMode in listOf(false, true)) {
        it("grabs the floor with both claws clear of Mega Man, keeps the tips planted while it pulls the hull into the slam, and holds 0.75 s (hard=$hardMode)") {
            rig = WilyFinalBossRig(hardMode = hardMode)
            rig.toPhase2()
            rig.landPlayers()
            val megamanX = 7f
            val records = recordDives(
                rig = rig,
                megamanX = megamanX,
                dives = 2
            )
            for ((n, record) in records.withIndex()) withClue("dive $n") {
                for (i in 0..1) {
                    val tip = record.plantedTip[i]!!
                    withClue("claw $i, tip $tip") {
                        abs(tip.x - megamanX) shouldBeGreaterThanOrEqual WilyCapsuleDiveGrab.CLEARANCE - 0.01f
                        tip.y shouldBe ((FLOOR_Y + WilyCapsuleWalkGait.PLANT_HEIGHT) plusOrMinus 0.01f)
                        val side = if (i == 0) -1f else 1f
                        side * (tip.x - record.hullXAtPlant) shouldBeGreaterThan 1.5f
                        record.tipDrift[i] shouldBeLessThan 0.001f
                    }
                }
                record.lowestHullY shouldBe ((FLOOR_Y + Phase2ConstVals.DIVE_SLAM_HULL_HEIGHT) plusOrMinus 0.01f)
                record.releasedBeforeHold shouldBe false
            }
        }
    }

    it("folds up a claw with no clear spot, clear of the floor: Mega Man by the wall under the claw's side gets one grab, away from him") {
        rig = WilyFinalBossRig()
        rig.toPhase2()
        rig.landPlayers()
        val megamanX = 3f
        val records = recordDives(
            rig = rig,
            megamanX = megamanX,
            dives = 1
        )
        val record = records[0]
        record.plantedTip[0] shouldBe null
        withClue("lowest tip of the claw with no grab") { record.lowestFreeTip[0] shouldBeGreaterThan 1.5f }
        abs(record.plantedTip[1]!!.x - megamanX) shouldBeGreaterThanOrEqual WilyCapsuleDiveGrab.CLEARANCE - 0.01f
    }

    it("slithers the joints of a planted diving claw while the hull is pulled down") {
        rig = WilyFinalBossRig()
        rig.toPhase2()
        rig.landPlayers()
        val records = recordDives(
            rig = rig,
            megamanX = 7f,
            dives = 2
        )
        for (record in records) {
            record.farthestSlither shouldBeGreaterThan 0.06f
        }
    }
})
