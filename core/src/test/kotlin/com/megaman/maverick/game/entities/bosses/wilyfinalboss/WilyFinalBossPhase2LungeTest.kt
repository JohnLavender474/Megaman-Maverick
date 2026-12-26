package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase2ConstVals
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private val ROOM = GameRectangle(
    x = 0f,
    y = 0f,
    width = 16f * T,
    height = 14f * T
)

private fun station(index: Int) = WilyCapsuleStations.position(
    station = index,
    room = ROOM,
    out = Vector2()
)

/** Whether a lunge from [station] is never dealt at a Mega Man at ([x], [feet]). */
private fun tooNear(station: Int, x: Float, feet: Float) = station(station).scl(1f / T)
    .dst(x, feet + STAND_HEIGHT / 2f) < Phase2ConstVals.CHARGE_MIN_START_DISTANCE

private fun WilyFinalBossRig.hull() = boss.body.getCenter(Vector2()).scl(1f / T)

private fun WilyFinalBossRig.tips() = claws().map { it.getTarget(Vector2())!!.scl(1f / T) }

private fun WilyFinalBossRig.chargePhase() = if (phase2State == "PREPARE") "TELL" else phase2Field("chargePhase").toString()

/**
 * Deals the body lunge (the card CHARGE) from [station] at a Mega Man who stands at ([x], [feet]), in the next hover, and
 * stops at the start of its tell.
 */
private fun WilyFinalBossRig.toLunge(station: Int, x: Float, feet: Float) {
    ticksUntil(60f) { phase2State != "HOVER" }
    val motion = phase2Field("hullMotion") as WilyCapsuleHullMotion
    ticksUntil(120f) {
        putMegaman(
            x = x,
            feet = feet
        )
        phase2State == "HOVER" && motion.hopping && phase2Field("volleyPhase").toString() == "NONE"
    } shouldBe true
    setPhase2Field(
        name = "card",
        value = WilyCapsuleCard.CHARGE
    )
    setPhase2Field(
        name = "station",
        value = station
    )
    motion.startHop(
        to = station(station),
        duration = Phase2ConstVals.HOP_DURATION
    )
    restClawsAt(station(station))
    ticksUntil(10f) { phase2State == "PREPARE" } shouldBe true
}

/** Records the lunge from its tell to its end; [each] runs on every tick. */
private fun WilyFinalBossRig.recordLunge(each: () -> Unit = {}): List<AttackFrame> {
    val frames = ArrayList<AttackFrame>()
    var sinceLock = -1f
    while (phase2State == "PREPARE" || phase2State == "CHARGE") {
        if (phase2Field("aimLocked") as Boolean) sinceLock = maxOf(0f, sinceLock) + STEP
        frames.add(AttackFrame(
            beat = chargePhase(),
            sinceLock = sinceLock,
            rig = this
        ))
        each()
        tick()
    }
    return frames
}

class WilyFinalBossPhase2LungeTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    fun start(hardMode: Boolean = false) {
        rig = WilyFinalBossRig(
            hardMode = hardMode,
            editSpawnProps = { putBumpsAndSteps(it) }
        )
        rig.toPhase2()
        rig.landPlayers()
    }

    for (hardMode in listOf(false, true)) {
        it("hits who stays at any place, from every station and on both sides, and not with its tell (hard=$hardMode)") {
            start(hardMode)
            val faults = ArrayList<String>()
            var checked = 0
            for (station in 0 until WilyCapsuleStations.COUNT) for (spot in SPOTS) for (right in listOf(false, true)) {
                val x = spot.x(right)
                if (tooNear(
                    station = station,
                    x = x,
                    feet = spot.feet
                )) continue
                rig.toLunge(
                    station = station,
                    x = x,
                    feet = spot.feet
                )
                val frames = rig.recordLunge()
                checked++
                val where = "${spot.name}, right=$right, from station $station"
                val touches = frames.touches(
                    x = x,
                    feet = spot.feet
                )
                if (touches.none { it.beat != "TELL" }) faults.add("$where: does not hit")
                touches.firstOrNull { it.beat == "TELL" }
                    ?.let { faults.add("$where: the tell hits with ${it.gap(x, spot.feet, STAND_HEIGHT).second}") }
            }
            checked shouldBeGreaterThan 100
            faults.joinToString("\n") shouldBe ""
        }
    }

    it("lifts both claws wide in the tell, shoots them out ahead of the still hull on both sides of the aim, and closes them on the aimed place") {
        for ((x, feet) in listOf(3.5f to 1f, 12.5f to 1f, 13f to 7f)) withClue("Mega Man at $x, $feet") {
            start()
            rig.toLunge(
                station = 1,
                x = x,
                feet = feet
            )
            rig.ticksUntil(3f) { rig.phase2State == "CHARGE" } shouldBe true
            for (claw in rig.claws()) claw.getTarget(Vector2())!!.y shouldBeGreaterThan claw.getAnchor(Vector2())!!.y
            abs(rig.tips()[0].x - rig.tips()[1].x) shouldBeGreaterThan 4.5f

            val aim = (rig.phase2Field("aim") as Vector2).cpy().scl(1f / T)
            val from = rig.hull()
            val way = aim.cpy().sub(from).nor()
            while (rig.chargePhase() == "REACH") {
                rig.hull().dst(from) shouldBeLessThan 0.05f
                rig.tick()
            }
            val reaches = rig.tips().map { it.sub(rig.hull()) }
            way.crs(reaches[0]) * way.crs(reaches[1]) shouldBeLessThan 0f
            reaches.minOf { way.dot(it) } shouldBeGreaterThan 2.5f
            while (rig.chargePhase() == "APPROACH") rig.tick()
            var closest = Float.MAX_VALUE
            var apart = Float.MAX_VALUE
            while (rig.chargePhase() == "HOLD") {
                closest = minOf(closest, rig.tips().minOf { it.dst(aim) })
                apart = minOf(apart, rig.tips()[0].dst(rig.tips()[1]))
                rig.tick()
            }
            closest shouldBeLessThan 0.9f
            apart shouldBeLessThan 2f
            rig.dispose()
        }
        start()
    }

    it("reaches under the hull's lowest place, down to a Mega Man who stands on the floor") {
        start()
        rig.toLunge(
            station = 1,
            x = 3.5f,
            feet = 1f
        )
        var lowest = Float.MAX_VALUE
        var hullLowest = Float.MAX_VALUE
        rig.recordLunge {
            lowest = minOf(lowest, rig.tips().minOf { it.y })
            hullLowest = minOf(hullLowest, rig.hull().y)
        }
        hullLowest shouldBeGreaterThan Phase2ConstVals.CHARGE_MIN_TARGET_Y - 0.01f
        lowest shouldBeLessThan 2f
    }

    it("never touches a Mega Man on a platform with the claws of its tell, wherever the claws come from") {
        start()
        var tells = 0
        for (station in 0 until WilyCapsuleStations.COUNT) for (x in listOf(1.6f, 3f, 4.3f, 11.7f, 13f, 14.4f)) {
            if (tooNear(
                station = station,
                x = x,
                feet = 7f
            )) continue
            rig.toLunge(
                station = station,
                x = x,
                feet = 7f
            )
            val touches = rig.recordLunge().filter { it.beat == "TELL" }.touches(
                x = x,
                feet = 7f
            )
            withClue("Mega Man at $x, from station $station") { touches.size shouldBe 0 }
            tells++
        }
        tells shouldBeGreaterThan WilyCapsuleStations.COUNT * 2
    }

    for (hardMode in listOf(false, true)) {
        it("moves its claws with no jump and evenly spaced along the arm (hard=$hardMode)") {
            start(hardMode)
            for ((x, feet) in listOf(3.5f to 1f, 1.5f to 1f, 14.5f to 1f, 0.75f to 6f, 3f to 7f)) {
                rig.toLunge(
                    station = 1,
                    x = x,
                    feet = feet
                )
                var before: List<List<Vector2>>? = null
                rig.recordLunge {
                    val arms = rig.claws().map { claw ->
                        rig.clawHitParts().filter { (it as? IOwnable<*>)?.owner === claw }
                            .map { (it as IBodyEntity).body.getCenter(Vector2()).scl(1f / T) }
                    }
                    for ((i, arm) in arms.withIndex()) withClue("claw $i in ${rig.chargePhase()} at ${rig.tickIndex}") {
                        val gaps = arm.zipWithNext { a, b -> a.dst(b) }
                        if (arm.first().dst(arm.last()) > 3f) gaps.max() - gaps.min() shouldBeLessThanOrEqual 0.6f
                        before?.let { for (k in arm.indices) arm[k].dst(it[i][k]) shouldBeLessThanOrEqual 0.7f }
                    }
                    before = arms
                }
            }
        }
    }

    it("lets its claws drift and keep out of the platform riders' space again after it") {
        start()
        rig.toLunge(
            station = 1,
            x = 3.5f,
            feet = 1f
        )
        rig.recordLunge()
        for (claw in rig.claws()) (claw.keepsOut && !claw.chomping) shouldBe true
        rig.ticksUntil(5f) { rig.claws().all { it.driftOn } } shouldBe true
    }
})
