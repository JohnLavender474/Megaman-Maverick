package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase2ConstVals
import com.megaman.maverick.game.entities.megaman.constants.MegamanValues
import com.megaman.maverick.game.entities.utils.hardMode
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import io.mockk.every
import kotlin.math.abs
import kotlin.math.roundToInt

private const val LINE_Y = 3.7f

/** Mega Man's reaction to a claw that has planted, his moves and the space he must get (tiles, seconds). */
private const val REACTION = 0.5f
private const val REACTION_HARD = 0.4f
private const val ESCAPE_GAP = 0.25f
private const val FALL_GRAVITY = -MegamanValues.FALL_GRAVITY
private const val FALL_SPEED_MAX = 20f
private const val DUCK_HEIGHT = 0.9f
private const val STAND_HEIGHT = 1.5f

private val BUMPS_AND_STEPS = arrayOf(
    floatArrayOf(4f, 6f, 2f),
    floatArrayOf(10f, 12f, 2f),
    floatArrayOf(0f, 1f, 3f),
    floatArrayOf(15f, 16f, 3f)
)

/** Where Mega Man is when a snap aims at him (the left half of the room), and the x he runs to; null to duck. */
private class Spot(val name: String, val x: Float, val feet: Float, val escapeX: Float?)

private val SPOTS = listOf(
    Spot("floor", 3.5f, 1f, 1.5f),
    Spot("floor near the step", 3f, 1f, 1.5f),
    Spot("floor beside the corner", 2.4f, 1f, 1.5f),
    Spot("bump", 4.2f, 2f, 1.9f),
    Spot("corner", 1.5f, 1f, null),
    Spot("wall step", 0.75f, 3f, 1.5f),
    Spot("low wall", 0.75f, 4f, 0.75f),
    Spot("wall", 0.75f, 6f, 0.75f),
    Spot("high wall", 0.75f, 8.5f, 0.75f),
    Spot("wall under the ceiling", 0.75f, 11f, 0.75f),
    Spot("platform's wall side", 1.6f, 7f, 1f),
    Spot("platform", 3f, 7f, 1f),
    Spot("platform's room side", 4.3f, 7f, 1f)
)

private fun slingshotRig(hardMode: Boolean = false, seed: Long = 1L) = WilyFinalBossRig(
    hardMode = hardMode,
    seed = seed,
    editSpawnProps = { props ->
        props.put("low_sway_target_y", RectangleMapObject(7.5f * T, 3.5f * T, T, T))
        BUMPS_AND_STEPS.forEachIndexed { i, ground ->
            props.put(
                "lazor_ground_${i + 2}",
                RectangleMapObject(ground[0] * T, 0f, (ground[1] - ground[0]) * T, ground[2] * T)
            )
        }
    }
)

/** The top (tiles) of what a body centered on [x] lands on from [feet]. */
private fun floorUnder(x: Float, feet: Float): Float {
    var top = 1f
    for (ground in BUMPS_AND_STEPS)
        if (x + 0.499f > ground[0] && x - 0.499f < ground[1] && ground[2] <= feet + 0.01f) top = maxOf(top, ground[2])
    for (left in floatArrayOf(2f, 12f)) if (x + 0.499f > left && x - 0.499f < left + 2f && feet >= 6.99f) top = 7f
    return top
}

private fun handler(rig: WilyFinalBossRig): Any {
    val field = WilyFinalBoss::class.java.getDeclaredField("phase2Handler")
    field.isAccessible = true
    return field.get(rig.boss)
}

private fun read(rig: WilyFinalBossRig, name: String): Any? {
    val handler = handler(rig)
    val field = handler.javaClass.getDeclaredField(name)
    field.isAccessible = true
    return field.get(handler)
}

private fun WilyFinalBossRig.beat() = if (phase2State == "SLINGSHOT") read(this, "slingshotPhase").toString() else ""

private fun WilyFinalBossRig.faking() = read(this, "slingshotFaking") as Boolean

private fun WilyFinalBossRig.hull() = boss.body.getCenter(Vector2()).scl(1f / T)

private fun WilyFinalBossRig.toBeat(beat: String, maxSeconds: Float = 20f) {
    withClue("beat $beat") { ticksUntil(maxSeconds) { beat() == beat } shouldBe true }
}

private fun WilyFinalBossRig.toSlingshot() {
    withClue("a slingshot") { ticksUntil(240f) { phase2State == "SLINGSHOT" } shouldBe true }
}

private fun WilyFinalBossRig.putMegaman(x: Float, feet: Float, height: Float = STAND_HEIGHT) {
    val body = players[0].body
    body.setHeight(height * T)
    body.setX(x * T - body.getWidth() / 2f)
    body.setY(feet * T)
    body.physics.velocity.setZero()
}

/** The parts whose contact damagers overlap Mega Man, or come within [margin] tiles of him. */
private fun WilyFinalBossRig.touching(margin: Float = 0f): List<String> {
    val pad = margin * T
    val megaman = players[0].body.let {
        GameRectangle(it.getX() - pad, it.getY() - pad, it.getWidth() + 2f * pad, it.getHeight() + 2f * pad)
    }
    val out = ArrayList<String>()
    for (entity in listOf(boss) + clawHitParts() + barrels()) {
        val damagers = (entity as IBodyEntity).body.fixtures[FixtureType.DAMAGER] ?: continue
        for (damager in damagers) if (damager.getShape().overlaps(megaman))
            out.add("${entity::class.simpleName} at ${entity.body.getCenter(Vector2()).scl(1f / T)}")
    }
    return out
}

/** The space (tiles) between Mega Man and the nearest contact damager; 0 when one overlaps him. */
private fun WilyFinalBossRig.damagerGap(): Float {
    val megaman = players[0].body.getBounds()
    var gap = Float.MAX_VALUE
    for (entity in listOf(boss) + clawHitParts() + barrels()) {
        val damagers = (entity as IBodyEntity).body.fixtures[FixtureType.DAMAGER] ?: continue
        for (damager in damagers) {
            val shape = damager.getShape()
            val radius = if (shape is GameCircle) shape.getRadius() else 0f
            val box = shape.getBoundingRectangle(GameRectangle())
            val dx = maxOf(box.getX() + radius - megaman.getMaxX(), megaman.getX() - box.getMaxX() + radius, 0f)
            val dy = maxOf(box.getY() + radius - megaman.getMaxY(), megaman.getY() - box.getMaxY() + radius, 0f)
            gap = minOf(gap, (Vector2.len(dx, dy) - radius) / T)
        }
    }
    return maxOf(0f, gap)
}

/** Mega Man's run speed [time] seconds into a run: his real ramp. */
private fun runSpeed(time: Float) = minOf(
    MegamanValues.RUN_IMPULSE * time,
    MegamanValues.RUN_MAX_SPEED * when {
        time < MegamanValues.RUN_1_TIME -> MegamanValues.RUN_1_SCALAR
        time < MegamanValues.RUN_2_TIME -> MegamanValues.RUN_2_SCALAR
        else -> MegamanValues.RUN_3_SCALAR
    }
)

/** Each touch of a snap, and the least space Mega Man had from the end of his reaction to the end of its settle. */
private class SnapRun(val touches: List<String>, val gap: Float)

/**
 * Runs one snap at Mega Man at ([x], [feet]), from its aim to the end of its settle. With [escapes] he moves the
 * reaction time after the claw plants: he runs to [escapeX], or ducks when it is null, and falls. Null when that place
 * is already in the capsule, or against it, as the snap begins.
 */
private fun runSnap(rig: WilyFinalBossRig, x: Float, feet: Float, escapeX: Float?, escapes: Boolean): SnapRun? {
    val reaction = if (rig.services.gameState.hardMode) REACTION_HARD else REACTION
    rig.putMegaman(x, feet)
    rig.toBeat("SHOOT")
    // With no good start where it is, the hull first goes to one (RECENTER, DESCEND).
    withClue("the claw shoots") { rig.ticksUntil(10f) { read(rig, "slingshotShot") as Boolean } shouldBe true }
    if (rig.touching(margin = 0.1f).isNotEmpty()) return null
    val touches = ArrayList<String>()
    var gap = Float.MAX_VALUE
    var nowX = x
    var nowFeet = feet
    var fall = 0f
    var sinceLock = -1f
    var settled = false
    var ticks = 0
    while (ticks++ < 300) {
        val beat = rig.beat()
        if (settled && beat != "SETTLE") return SnapRun(touches, gap)
        if (beat == "SETTLE") settled = true
        if (beat == "STRAIN" && sinceLock < 0f && !rig.faking()) sinceLock = 0f
        if (sinceLock >= 0f) sinceLock += STEP
        if (escapes && sinceLock > reaction) {
            if (escapeX == null) rig.putMegaman(nowX, nowFeet, DUCK_HEIGHT)
            else {
                val left = escapeX - nowX
                val step = runSpeed(sinceLock - reaction) * STEP
                nowX += left.coerceIn(-step, step)
                val floor = floorUnder(nowX, nowFeet)
                fall = minOf(FALL_SPEED_MAX, fall + FALL_GRAVITY * STEP)
                nowFeet = maxOf(floor, nowFeet - fall * STEP)
                if (nowFeet == floor) fall = 0f
                rig.putMegaman(nowX, nowFeet)
            }
        }
        if (sinceLock > reaction) gap = minOf(gap, rig.damagerGap())
        val touching = rig.touching()
        for (part in touching) touches.add("$part in $beat, hull ${rig.hull()}, Mega Man $nowX, $nowFeet")
        rig.tick()
    }
    error("the snap did not end")
}

/** What the boss asked of the audio service for the creak of the strain. */
private class CreakLog {
    var plays = 0
    var playing = false
}

private fun WilyFinalBossRig.logCreak(): CreakLog {
    val log = CreakLog()
    every { services.audio.playSound(SoundAsset.CAPSULE_SLINGSHOT_STRAIN_SOUND, false) } answers {
        log.plays++
        log.playing = true
    }
    every { services.audio.stopSound(SoundAsset.CAPSULE_SLINGSHOT_STRAIN_SOUND) } answers { log.playing = false }
    return log
}

private fun WilyFinalBossRig.snapSounds() =
    soundRequests().count { it == SoundAsset.CAPSULE_SLINGSHOT_SNAP_SOUND }

class WilyFinalBossPhase2SlingshotTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    fun start(hardMode: Boolean = false, seed: Long = 1L) {
        rig = slingshotRig(hardMode, seed)
        rig.toPhase2()
        rig.landPlayers()
        rig.putMegaman(3.5f, 1f)
        rig.toSlingshot()
    }

    it("shows the strained face while it pulls back on the claw, the fake's pull too, and in no other beat") {
        start(hardMode = true)
        val faces = HashMap<String, MutableSet<String?>>()
        var fakeStrained = false
        while (rig.phase2State == "SLINGSHOT") {
            val beat = rig.beat()
            rig.tick()
            if (rig.beat() != beat) continue
            faces.getOrPut(beat) { HashSet() }.add(rig.animKey)
            if (beat == "STRAIN" && rig.faking()) fakeStrained = true
        }
        fakeStrained shouldBe true
        for (beat in listOf("STRAIN", "COIL")) withClue(beat) { faces[beat] shouldBe setOf("phase_2/strained") }
        for (beat in faces.keys - setOf("STRAIN", "COIL")) withClue(beat) {
            faces[beat] shouldBe setOf("phase_2/hover")
        }
    }

    for (hardMode in listOf(false, true)) {
        it("tucks its claws, drops to the low line at the center, snaps, and rises at the center with the claws free again (hard=$hardMode)") {
            start(hardMode)
            val entry = rig.hull()
            entry.x shouldBe (8f plusOrMinus 0.01f)
            val beats = ArrayList<String>()
            var snaps = 0
            var strains = 0
            var fakes = 0
            var fakeSnap = -1
            var last = ""
            while (rig.phase2State == "SLINGSHOT") {
                val beat = rig.beat()
                if (beat != last) {
                    beats.add(beat)
                    if (beat == "STRAIN") {
                        strains++
                        if (rig.faking()) {
                            fakes++
                            fakeSnap = snaps
                        }
                    }
                    if (beat == "SNAP") {
                        snaps++
                        withClue("one claw holds in a snap") { rig.claws().count { it.planted } shouldBe 1 }
                    }
                    if (beat == "SHOOT" && snaps == 0) {
                        rig.hull().x shouldBe (8f plusOrMinus 0.01f)
                        rig.hull().y shouldBe (LINE_Y plusOrMinus 0.01f)
                    }
                }
                last = beat
                withClue("the claws hold still") { rig.claws().none { it.driftOn } shouldBe true }
                rig.tick()
            }
            beats.take(3) shouldBe listOf("GATHER", "DESCEND", "SHOOT")
            beats.takeLast(3) shouldBe listOf("SETTLE", "RECENTER", "ASCEND")
            snaps shouldBe if (hardMode) 4 else 3
            fakes shouldBe if (hardMode) 1 else 0
            strains shouldBe snaps + fakes
            if (hardMode) fakeSnap shouldBeInRange 1..3
            rig.hull().x shouldBe (8f plusOrMinus 0.05f)
            rig.hull().y shouldBe (entry.y plusOrMinus 0.3f)
            for (claw in rig.claws())
                withClue("keep-out ${claw.keepsOut}, planted ${claw.planted}, state ${rig.phase2State}") {
                    (claw.keepsOut && !claw.planted) shouldBe true
                }
        }

        it("keeps its beats: the claw flies 0.2 s, the hull strains and holds 0.55 s or more, then flies 0.5 s or more (hard=$hardMode)") {
            start(hardMode)
            rig.toBeat("SHOOT")
            val ticks = HashMap<String, Int>()
            while (rig.beat() != "SETTLE") {
                ticks.merge(rig.beat(), 1, Int::plus)
                rig.tick()
            }
            fun ticksOf(seconds: Float) = (seconds / STEP).roundToInt()
            ticks["SHOOT"]!! shouldBeInRange ticksOf(0.2f)..ticksOf(0.2f) + 3
            ticks["STRAIN"]!! + ticks["COIL"]!! shouldBeInRange ticksOf(0.55f)..ticksOf(0.6f) + 3
            ticks["SNAP"]!! shouldBeInRange ticksOf(0.5f)..ticksOf(0.6f)
        }

        for (stays in listOf(true, false)) it(
            (if (stays) "reaches a Mega Man who stays put at every spot of each zone, on both sides"
            else "leaves 0.25 tiles or more to a Mega Man who takes the open way 0.5 s (hard 0.4 s) after the claw plants, at any spot, on both sides") +
                " (hard=$hardMode)"
        ) {
            val runs = ArrayList<Pair<Spot, Boolean>>()
            for (spot in SPOTS) for (right in listOf(false, true)) runs.add(spot to right)
            start(hardMode)
            val faults = ArrayList<String>()
            var checked = 0
            // Each spot is aimed at from the center (the first snap) and from where the snap at another spot ended.
            for (first in listOf(true, false)) for ((spot, right) in runs) {
                fun mirror(x: Float) = if (right) 16f - x else x
                if (rig.phase2State == "SLINGSHOT") rig.ticksUntil(20f) { rig.phase2State != "SLINGSHOT" }
                rig.putMegaman(3.5f, 1f)
                rig.toSlingshot()
                rig.toBeat("DESCEND")
                if (!first) {
                    val opposite = SPOTS[(SPOTS.indexOf(spot) + 5) % SPOTS.size]
                    val x = if (right) opposite.x else 16f - opposite.x
                    runSnap(rig, x = x, feet = opposite.feet, escapeX = null, escapes = false)
                }
                val run = runSnap(
                    rig = rig,
                    x = mirror(spot.x),
                    feet = spot.feet,
                    escapeX = spot.escapeX?.let { mirror(it) },
                    escapes = !stays
                )!!
                checked++
                val touches = run.touches
                val where = "${spot.name}, right=$right, first=$first"
                if (stays && touches.none { "SNAP" in it || "SETTLE" in it }) faults.add("$where: not reached")
                val early = touches.filter { "SHOOT" in it || "STRAIN" in it || "COIL" in it }
                if (stays && early.isNotEmpty()) faults.add("$where: hit before the snap: ${early.first()}")
                if (!stays && run.gap < ESCAPE_GAP) faults.add("$where: ${run.gap} tiles, touches ${touches.firstOrNull()}")
            }
            checked shouldBe SPOTS.size * 4
            faults.joinToString("\n") shouldBe ""
        }
    }

    for (hardMode in listOf(false, true)) {
        it("strains and flies on one straight line, and stops at the claw, at every spot, on both sides (hard=$hardMode)") {
            start(hardMode)
            val faults = ArrayList<String>()
            var checked = 0
            for (from in listOf(null, SPOTS[0], SPOTS[7], SPOTS[11])) for (spot in SPOTS) for (right in listOf(false, true)) {
                if (rig.phase2State == "SLINGSHOT") rig.ticksUntil(20f) { rig.phase2State != "SLINGSHOT" }
                rig.putMegaman(3.5f, 1f)
                rig.toSlingshot()
                rig.toBeat("DESCEND")
                from?.let { runSnap(rig, x = 16f - it.x, feet = it.feet, escapeX = null, escapes = false) }
                rig.putMegaman(if (right) 16f - spot.x else spot.x, spot.feet)
                rig.toBeat("SHOOT")
                rig.ticksUntil(10f) { rig.beat() == "STRAIN" && !rig.faking() } shouldBe true
                val path = ArrayList<Vector2>()
                var claw = Vector2()
                while (rig.beat() != "SETTLE") {
                    rig.claws().firstOrNull { it.planted }?.let { claw = it.getTarget(Vector2())!!.scl(1f / T) }
                    path.add(rig.hull())
                    rig.tick()
                }
                val stop = rig.hull()
                path.add(stop)
                checked++
                val where = "${spot.name} from ${from?.name}, right=$right, claw $claw, stop $stop"
                val start = path.maxBy { it.dst(stop) }
                val way = Vector2(stop).sub(start).nor()
                fun offLine(point: Vector2) = abs(way.crs(Vector2(point).sub(start)))
                val bend = path.maxOf { offLine(it) }
                if (bend > 0.02f) faults.add("$where: bends $bend")
                // On the ground and at a platform the hull stops over the claw; at the wall the line goes on to the claw.
                if ("wall" in spot.name && "step" !in spot.name && "platform" !in spot.name) {
                    if (offLine(claw) > 0.05f) faults.add("$where: the claw is ${offLine(claw)} off the line")
                    if (Vector2(claw).sub(stop).dot(way) < 0f) faults.add("$where: flies past the claw")
                } else if (abs(claw.x - stop.x) > 0.05f || claw.y > stop.y) faults.add("$where: stops off the claw")
                val along = path.map { Vector2(it).sub(start).dot(way) }
                if (along.max() > along.last() + 0.001f) faults.add("$where: overshoots")
            }
            checked shouldBe SPOTS.size * 8
            faults.joinToString("\n") shouldBe ""
        }

        it("flies no faster than its top speed, and short and long flights alike (hard=$hardMode)") {
            start(hardMode)
            val limit = if (hardMode) 13f else 11f
            for ((x, feet) in listOf(3.5f to 1f, 14.5f to 1f, 0.75f to 11f, 3f to 7f, 13f to 7f)) {
                rig.ticksUntil(20f) { rig.beat() == "SHOOT" || rig.phase2State != "SLINGSHOT" }
                if (rig.phase2State != "SLINGSHOT") rig.toSlingshot()
                rig.putMegaman(x, feet)
                rig.toBeat("SNAP")
                var before = rig.hull()
                var top = 0f
                var ticks = 0
                while (rig.beat() == "SNAP") {
                    rig.tick()
                    ticks++
                    top = maxOf(top, rig.hull().dst(before) / STEP)
                    before = rig.hull()
                }
                withClue("Mega Man at $x, $feet, $ticks ticks") {
                    top shouldBeLessThanOrEqual limit + 0.05f
                    top shouldBeGreaterThan 6f
                    ticks * STEP shouldBeGreaterThan 0.49f
                }
                rig.toBeat("SETTLE")
            }
        }
    }

    it("goes back to its start before a snap at the wall or a platform, and snaps from where it is at the floor") {
        for ((place, start) in listOf((0.75f to 6f) to Vector2(8f, 4.4f), (3f to 7f) to Vector2(9f, 6.5f), (4.2f to 2f) to null)) {
            start()
            rig.putMegaman(12.5f, 1f)
            rig.toBeat("SETTLE")
            val from = rig.hull()
            rig.putMegaman(place.first, place.second)
            rig.ticksUntil(10f) { rig.beat() == "STRAIN" } shouldBe true
            withClue("Mega Man at $place, hull ${rig.hull()}") {
                rig.hull().dst(start ?: from) shouldBeLessThan 0.15f
            }
            rig.dispose()
        }
        start()
    }

    it("does not come down on a Mega Man who drops to the floor while the hull goes back to its start") {
        start()
        rig.putMegaman(0.75f, 11f)
        rig.toBeat("SETTLE")
        rig.putMegaman(3f, 7f)
        rig.toBeat("RECENTER")
        rig.putMegaman(7f, 1f)
        val from = rig.hull().y
        rig.ticksUntil(1f) { rig.beat() == "STRAIN" } shouldBe true
        rig.hull().y shouldBe (from plusOrMinus 0.1f)
    }

    it("leaves a way out at every place on the ground, from the center and from the end of a floor and a platform snap") {
        start(hardMode = true)
        var checked = 0
        val faults = ArrayList<String>()
        for (from in listOf(null, SPOTS[0], SPOTS[9])) for (half in 2..30 step 2) {
            val x = maxOf(0.75f, minOf(15.25f, half / 2f))
            val feet = floorUnder(x, 3f)
            val ways = listOf(x - 5f, x + 5f, if (x < 8f) 1.5f else 14.5f, null)
            val ends = ways.map { way ->
                if (rig.phase2State == "SLINGSHOT") rig.ticksUntil(20f) { rig.phase2State != "SLINGSHOT" }
                rig.putMegaman(3.5f, 1f)
                rig.toSlingshot()
                rig.toBeat("DESCEND")
                from?.let { runSnap(rig, x = it.x, feet = it.feet, escapeX = null, escapes = false) }
                runSnap(rig, x = x, feet = feet, escapeX = way?.coerceIn(0.75f, 15.25f), escapes = true)
            }
            if (ends.any { it == null }) continue
            checked++
            if (ends.none { it!!.touches.isEmpty() })
                faults.add("$x, $feet from ${from?.name}: ${ends.map { it!!.touches.first() }}")
        }
        checked shouldBeGreaterThan 20
        faults.joinToString("\n") shouldBe ""
    }

    it("does not touch a Mega Man who waits at the open spot while the hull goes home after the last snap") {
        start()
        val faults = ArrayList<String>()
        for (spot in SPOTS) {
            if (rig.phase2State == "SLINGSHOT") rig.ticksUntil(20f) { rig.phase2State != "SLINGSHOT" }
            rig.putMegaman(3.5f, 1f)
            rig.toSlingshot()
            rig.toBeat("DESCEND")
            runSnap(rig, x = 13f, feet = 7f, escapeX = null, escapes = false)!!
            runSnap(rig, x = 9f, feet = 1f, escapeX = null, escapes = false)!!
            runSnap(rig, x = spot.x, feet = spot.feet, escapeX = spot.escapeX, escapes = true)!!.touches.shouldBeEmpty()
            rig.beat() shouldBe "RECENTER"
            while (rig.beat() == "RECENTER" || rig.beat() == "ASCEND") {
                val touching = rig.touching()
                if (touching.isNotEmpty()) faults.add("${spot.name}: ${touching.first()} in ${rig.beat()}, hull ${rig.hull()}")
                rig.tick()
            }
        }
        faults.joinToString("\n") shouldBe ""
    }

    it("does not change its aim after the claw plants") {
        fun landing(moves: Boolean): Vector2 {
            start()
            rig.toBeat("STRAIN")
            if (moves) rig.putMegaman(13f, 7f)
            rig.toBeat("SETTLE")
            return rig.hull().also { rig.dispose() }
        }
        val stayed = landing(moves = false)
        val moved = landing(moves = true)
        moved shouldBe stayed
        start()
    }

    it("aims each snap at where Mega Man is then, not at where the attack began") {
        start()
        rig.toBeat("SETTLE")
        rig.hull().x shouldBe (5.5f plusOrMinus 0.05f)
        rig.putMegaman(13f, 7f)
        rig.toBeat("SHOOT")
        rig.toBeat("SETTLE")
        rig.hull().x shouldBe (11f plusOrMinus 0.05f)
        rig.hull().y shouldBe (6.5f plusOrMinus 0.05f)
    }

    it("keeps the whole hull under the platforms while it aims at Mega Man on the floor") {
        start()
        val spaces = (0 until WilyCapsuleStations.PLATFORM_COUNT).map {
            WilyCapsuleStations.platformSpace(index = it, margin = 0f, out = GameRectangle())
        }
        var checked = 0
        for (x in floatArrayOf(3.5f, 12.5f, 5f)) {
            rig.putMegaman(x, floorUnder(x, 3f))
            rig.toBeat("SHOOT")
            while (rig.beat() != "SETTLE") {
                for (entity in listOf(rig.boss) + rig.barrels())
                    for (damager in entity.body.fixtures[FixtureType.DAMAGER]!!) for (space in spaces) {
                        checked++
                        val bounds = GameRectangle(space.getX() * T, space.getY() * T, space.getWidth() * T, space.getHeight() * T)
                        withClue("${rig.hull()}") { damager.getShape().overlaps(bounds) shouldBe false }
                    }
                rig.tick()
            }
        }
        checked shouldBeGreaterThan 1000
    }

    it("turns the planted claw to its surface: down on the ground, sideways on a wall and a platform's side, up on the ceiling") {
        for ((place, rotation) in listOf((3.5f to 1f) to 0f, (15.25f to 5f) to 90f, (3f to 7f) to 90f, (0.75f to 11f) to 180f)) {
            start()
            rig.putMegaman(place.first, place.second)
            rig.toBeat("COIL")
            val claw = rig.claws().first { it.planted }
            val scissor = rig.scissors().first { it.owner === claw }
            val sprite = scissor.getComponent(com.maverick.game.engine.drawables.sprites.SpritesComponent::class)!!
            sprite.preProcess(0f)
            withClue("Mega Man at $place") {
                abs(sprite.sprites.values().first().rotation) shouldBe (rotation plusOrMinus 0.01f)
            }
            rig.dispose()
        }
        start()
    }

    for (hardMode in listOf(false, true)) {
        it("keeps the arms a snake in every beat: evenly spaced joints along the body, no jump (hard=$hardMode)") {
            start(hardMode)
            val places = listOf(3.5f to 1f, 0.75f to 6f, 3f to 7f, 9f to 1f)
            var snap = 0
            var last = ""
            var before: List<List<Vector2>>? = null
            var hullBefore = rig.hull()
            while (rig.phase2State == "SLINGSHOT") {
                val beat = rig.beat()
                if (beat == "SHOOT" && last != "SHOOT" && !rig.faking()) {
                    val place = places[snap++ % places.size]
                    rig.putMegaman(place.first, place.second)
                }
                last = beat
                val arms = rig.claws().map { claw ->
                    rig.clawHitParts().filter { (it as? com.megaman.maverick.game.entities.contracts.IOwnable<*>)?.owner === claw }
                        .map { (it as IBodyEntity).body.getCenter(Vector2()).scl(1f / T) }
                }
                val hull = rig.hull()
                for ((i, arm) in arms.withIndex()) withClue("claw $i in $beat at ${rig.tickIndex}") {
                    arm.size shouldBe 5
                    val gaps = (1 until arm.size).map { arm[it].dst(arm[it - 1]) }
                    gaps.max() shouldBeLessThanOrEqual 2.75f
                    val chord = arm.first().dst(arm.last())
                    if (chord > 3f) gaps.max() - gaps.min() shouldBeLessThanOrEqual 0.6f
                    before?.let { previous ->
                        val hullStep = hull.dst(hullBefore)
                        for (k in arm.indices) arm[k].dst(previous[i][k]) shouldBeLessThanOrEqual hullStep + 1.2f
                    }
                }
                before = arms
                hullBefore = hull
                rig.tick()
            }
            snap shouldBeGreaterThan 2
        }
    }

    for (hardMode in listOf(false, true)) {
        it("creaks in each strain and its hold, a fake's too, and cracks at each snap (hard=$hardMode)") {
            start(hardMode)
            val creak = rig.logCreak()
            var strains = 0
            var snaps = 0
            var last = ""
            var strained = false
            while (rig.phase2State == "SLINGSHOT") {
                val beat = rig.beat()
                val straining = beat == "STRAIN" || beat == "COIL"
                if (beat == "STRAIN" && last != "STRAIN") strains++
                if (beat == "SNAP" && last != "SNAP") snaps++
                withClue("$beat at ${rig.tickIndex}, faking=${rig.faking()}") {
                    // The creak follows the beat one tick later.
                    creak.playing shouldBe strained
                    rig.snapSounds() shouldBe snaps
                }
                strained = straining
                last = beat
                rig.tick()
            }
            snaps shouldBe if (hardMode) 4 else 3
            strains shouldBe if (hardMode) 5 else 3
            creak.plays shouldBe strains
            creak.playing shouldBe false
        }
    }

    it("has a creak that lasts longer than the longest strain and its hold") {
        SoundAsset.CAPSULE_SLINGSHOT_STRAIN_SOUND.seconds shouldBeGreaterThan
            Phase2ConstVals.SLINGSHOT_STRAIN_DURATION + Phase2ConstVals.SLINGSHOT_COIL_DURATION
    }

    it("trails ghosts of the hull in a snap only") {
        start()
        val shown = HashSet<String>()
        while (rig.phase2State == "SLINGSHOT") {
            if (WilyFinalBoss.CAPSULE_GHOST_KEYS.any { rig.bossSprite(it)?.hidden == false }) shown.add(rig.beat())
            rig.tick()
        }
        shown shouldContain "SNAP"
        (shown - setOf("SNAP", "SETTLE")).shouldBeEmpty()
    }

    describe("interrupts") {
        val beats = listOf("GATHER", "DESCEND", "SHOOT", "STRAIN", "COIL", "SNAP", "SETTLE", "RECENTER", "ASCEND")

        fun checkEnds() {
            rig.ticksUntil(30f) { rig.phase2State != "SLINGSHOT" } shouldBe true
            rig.hull().x shouldBe (8f plusOrMinus 0.05f)
            rig.hull().y shouldBe (11.25f plusOrMinus 0.3f)
            rig.claws().none { it.planted || it.holding } shouldBe true
        }

        it("holds through a gloat in each beat, then goes on, and ends at its station with no claw planted") {
            for (beat in beats) withClue(beat) {
                start()
                rig.toBeat(beat)
                rig.tick()
                val hull = rig.hull()
                rig.players[0].startDamage()
                rig.ticks(Phase2ConstVals.GLOAT_DURATION / 2f)
                rig.hull().dst(hull) shouldBeLessThan 0.8f
                checkEnds()
                rig.dispose()
            }
            start()
        }

        it("holds through a freeze in each beat, then goes on, and ends at its station") {
            for (beat in beats) withClue(beat) {
                start()
                rig.toBeat(beat)
                rig.boss.frozen = true
                rig.tick()
                val hull = rig.hull()
                rig.ticks(0.3f)
                rig.boss.frozen shouldBe true
                rig.hull().dst(hull) shouldBeLessThan 0.1f
                rig.beat() shouldBe beat
                rig.boss.frozen = false
                checkEnds()
                rig.dispose()
            }
            start()
        }

        it("holds through a barrel's break reaction in each beat, then goes on, and ends at its station") {
            for (beat in beats) withClue(beat) {
                start()
                rig.toBeat(beat)
                rig.breakBarrel(rig.barrel(WilyCapsuleBarrelMount.LEFT))
                val hull = rig.hull()
                rig.ticks(Phase2ConstVals.BREAK_REACTION_DURATION / 2f)
                rig.hull().dst(hull) shouldBeLessThan 0.8f
                checkEnds()
                rig.dispose()
            }
            start()
        }

        for (beat in listOf("STRAIN", "COIL")) {
            val pauses = listOf<Pair<String, (WilyFinalBossRig) -> Unit>>(
                "gloat" to { it.players[0].startDamage() },
                "freeze" to { it.boss.frozen = true },
                "break reaction" to { it.breakBarrel(it.barrel(WilyCapsuleBarrelMount.LEFT)) }
            )
            for ((name, pause) in pauses) it("cuts the creak in a $name in $beat, and creaks again when the strain goes on") {
                start()
                val creak = rig.logCreak()
                rig.toBeat(beat)
                rig.ticks(2 * STEP)
                creak.playing shouldBe true
                pause(rig)
                rig.ticks(2 * STEP)
                creak.playing shouldBe false
                rig.ticks(0.3f)
                creak.playing shouldBe false
                rig.beat() shouldBe beat
                rig.boss.frozen = false
                rig.ticksUntil(2f) { creak.playing } shouldBe true
                rig.beat() shouldBe beat
                rig.toBeat("SNAP")
                rig.tick()
                creak.playing shouldBe false
                creak.plays shouldBe 2
            }

            for (reset in listOf(false, true))
                it("cuts the creak when the ${if (reset) "level resets" else "phase ends"} in $beat") {
                    start()
                    val creak = rig.logCreak()
                    rig.toBeat(beat)
                    rig.ticks(2 * STEP)
                    creak.playing shouldBe true
                    if (reset) rig.levelReset() else rig.killPhase()
                    rig.tick()
                    creak.playing shouldBe false
                    rig.ticks(1f)
                    creak.plays shouldBe 1
                }
        }

        it("leaves no claw behind when the phase ends or the level resets in any beat") {
            for (beat in beats) for (reset in listOf(false, true)) withClue("$beat, reset=$reset") {
                start(hardMode = true)
                rig.toBeat(beat)
                if (reset) rig.levelReset() else rig.killPhase()
                rig.ticks(0.5f)
                rig.clawHitParts().shouldBeEmpty()
                rig.dispose()
            }
            start()
        }
    }
})
