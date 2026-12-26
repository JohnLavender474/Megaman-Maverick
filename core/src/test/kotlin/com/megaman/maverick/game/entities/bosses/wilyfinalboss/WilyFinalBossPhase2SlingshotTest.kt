package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.random.SeededRandom
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase2ConstVals
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.decorations.WarningSign
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import io.mockk.every
import kotlin.math.abs

private const val MIN_FLIGHT = 6f
private const val START_X = 11.65f

/** The seconds from the warning signs to the first step of a Mega Man who dodges a snap and its stab. */
private const val SIGN_REACTION = 0.45f

/** The least space (tiles) of a way out: the low crossing passes this near over a duck with the bottom barrel on. */
private const val SNAP_GAP = 0.04f

/** The feet of a platform rider: the way out is checked for the places up to here, not for the wall over them. */
private const val WAY_OUT_MAX_FEET = 7f

/** The joints of an arm that reaches across the room are this far apart (tiles) at most. */
private const val ARM_JOINT_GAP_MAX = 3.25f

/** Over the room: no shot and no line touches Mega Man here, and any point fits. */
private const val AWAY_FEET = 30f

/** Draws as [base]; while [pick] is set, the slingshot takes the point of that index among all that fit. */
private class SteeredRandom(private val base: GameRandom) : GameRandom by base {

    var pick: Int? = null

    /** How many points fit at the last steered pick. */
    var fitting = 0
    private var picksPoint = false

    override fun nextInt(min: Int, maxInclusive: Int): Int {
        val index = pick ?: return base.nextInt(
            min = min,
            maxInclusive = maxInclusive
        )
        if (min == 1 && maxInclusive == WilyCapsuleSlingshot.ANY_POINT_ODDS) {
            picksPoint = true
            return 1
        }
        if (!picksPoint) return base.nextInt(
            min = min,
            maxInclusive = maxInclusive
        )
        picksPoint = false
        fitting = maxInclusive + 1
        return minOf(index, maxInclusive)
    }
}

private fun startY(hardMode: Boolean) =
    if (hardMode) WilyCapsuleSlingshotPoint.LEDGE.y else WilyCapsuleSlingshotPoint.LOW.y

private fun WilyFinalBossRig.beat() = if (phase2State == "SLINGSHOT") phase2Field("slingshotPhase").toString() else ""

private fun WilyFinalBossRig.faking() = phase2Field("slingshotFaking") as Boolean

private fun WilyFinalBossRig.shot() = phase2Field("slingshotShot") as Boolean

private fun WilyFinalBossRig.warned() = phase2Field("slingshotWarned") as Boolean

private fun warnDuration(hardMode: Boolean) =
    if (hardMode) Phase2ConstVals.SLINGSHOT_WARN_DURATION_HARD else Phase2ConstVals.SLINGSHOT_WARN_DURATION

private fun WilyFinalBossRig.liveSigns() = spawned.filter { it is WarningSign && it.existenceState.liveNow }

private fun WilyFinalBossRig.sign(name: String) = phase2Field(name) as WarningSign

private fun WilyFinalBossRig.slingshot() = phase2Field("slingshot") as WilyCapsuleSlingshot

private fun WilyFinalBossRig.toBeat(beat: String, maxSeconds: Float = 20f) {
    withClue("beat $beat") { ticksUntil(maxSeconds) { beat() == beat } shouldBe true }
}

private fun WilyFinalBossRig.toSlingshot() {
    withClue("a slingshot") { ticksUntil(240f) { phase2State == "SLINGSHOT" } shouldBe true }
}

/** Records one snap, a fake before it too, from SHOOT to the end of its settle; the claws are home until they shoot. */
private fun WilyFinalBossRig.recordSnap(): List<AttackFrame> {
    val frames = ArrayList<AttackFrame>()
    var sinceLock = -1f
    var hullSettled = false
    while (true) {
        val beat = if (beat() == "SHOOT" && !shot()) "WARN" else beat()
        if (hullSettled && beat != "SETTLE") return frames
        if (beat == "SETTLE") hullSettled = true
        if (beat == "WARN" && sinceLock < 0f && warned() && !faking()) sinceLock = 0f
        if (sinceLock >= 0f) sinceLock += STEP
        frames.add(AttackFrame(
            beat = beat,
            sinceLock = sinceLock,
            rig = this
        ))
        tick()
    }
}

/** Snaps once at Mega Man at ([x], [feet]) from where the hull is now, as the first snap of an attack with no fake. */
private fun WilyFinalBossRig.snapAt(x: Float, feet: Float): List<AttackFrame>? {
    toBeat("SHOOT")
    setPhase2Field(
        name = "slingshotSnap",
        value = 0
    )
    setPhase2Field(
        name = "slingshotFakeSnap",
        value = Phase2ConstVals.SLINGSHOT_NO_FAKE
    )
    putMegaman(
        x = x,
        feet = feet
    )
    return if (ticksUntil(Phase2ConstVals.SLINGSHOT_WAIT_MAX_TIME / 2f) { warned() }) recordSnap() else null
}

/** Puts the hull at the start on the [right] or the left, its claws folded; no shot goes while Mega Man is at its arm. */
private fun WilyFinalBossRig.toStart(right: Boolean, hardMode: Boolean) {
    toBeat("SHOOT")
    val y = startY(hardMode)
    putHull(
        x = if (right) START_X else 16f - START_X,
        y = y
    )
    repeat(100) {
        setPhase2Field(
            name = "slingshotWaitTime",
            value = 0f
        )
        putMegaman(
            x = if (right) START_X - 2.5f else 18.5f - START_X,
            feet = y - 1.2f
        )
        tick()
    }
    warned() shouldBe false
}

/** What the boss asked of the audio service for the creak of the strain. */
private class CreakLog {
    var plays = 0
    var creakPlaying = false
}

private fun WilyFinalBossRig.logCreak(): CreakLog {
    val log = CreakLog()
    every {
        services.audio.playSound(
            key = SoundAsset.CAPSULE_SLINGSHOT_STRAIN_SOUND,
            loop = false
        )
    } answers {
        log.plays++
        log.creakPlaying = true
    }
    every { services.audio.stopSound(SoundAsset.CAPSULE_SLINGSHOT_STRAIN_SOUND) } answers { log.creakPlaying = false }
    return log
}

private fun WilyFinalBossRig.snapSounds() =
    soundRequests().count { it == SoundAsset.CAPSULE_SLINGSHOT_SNAP_SOUND }

class WilyFinalBossPhase2SlingshotTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig
    lateinit var random: SteeredRandom

    afterEach { rig.dispose() }

    fun start(hardMode: Boolean = false, wearsLeftBarrel: Boolean = false) {
        random = SteeredRandom(SeededRandom(1L))
        rig = WilyFinalBossRig(
            hardMode = hardMode,
            random = random,
            editSpawnProps = { putBumpsAndSteps(it) }
        )
        rig.toPhase2()
        rig.landPlayers()
        rig.putMegaman(
            x = 3.5f,
            feet = 1f
        )
        if (wearsLeftBarrel) rig.wearBarrels(rig.barrel(WilyCapsuleBarrelMount.LEFT))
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
        it("folds its claws, drops beside the wall away from Mega Man, snaps from side to side, and rises to its station (hard=$hardMode)") {
            start(hardMode)
            val entry = rig.hull()
            entry.x shouldBe (8f plusOrMinus 0.01f)
            val beats = ArrayList<String>()
            var snaps = 0
            var strains = 0
            var fakes = 0
            var fakeSnap = -1
            var fakePoint: WilyCapsuleSlingshotPoint? = null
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
                            fakePoint = rig.slingshot().point
                        } else if (fakeSnap == snaps) withClue("the snap after the fake") {
                            (rig.slingshot().point == fakePoint) shouldBe false
                        }
                    }
                    if (beat == "SNAP") {
                        withClue("one claw holds in a snap") { rig.claws().count { it.planted } shouldBe 1 }
                        withClue("snap $snaps starts from the other side") {
                            (rig.hull().x > 8f) shouldBe (snaps % 2 == 0)
                        }
                        (rig.slingshot().strain.dst(rig.slingshot().stop) / T) shouldBeGreaterThanOrEqual MIN_FLIGHT
                        snaps++
                    }
                    if (beat == "SHOOT" && snaps == 0 && fakes == 0) {
                        rig.hull().x shouldBe (START_X plusOrMinus 0.01f)
                        rig.hull().y shouldBe (startY(hardMode) plusOrMinus 0.01f)
                    }
                }
                last = beat
                withClue("the claws hold still") { rig.claws().none { it.driftOn } shouldBe true }
                rig.tick()
            }
            beats.take(3) shouldBe listOf("GATHER", "DESCEND", "SHOOT")
            beats.takeLast(3) shouldBe listOf("SETTLE", "RECENTER", "ASCEND")
            withClue("no way back to the center between the snaps") { beats.count { it == "RECENTER" } shouldBe 1 }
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

        it("keeps its beats: a sign warns, then the claw flies 0.2 s, the hull strains and holds 0.55 s or more, then flies 0.6 s or more (hard=$hardMode)") {
            start(hardMode)
            rig.toBeat("SHOOT")
            val ticks = HashMap<String, Int>()
            while (rig.beat() != "SETTLE") {
                ticks.merge(rig.beat(), 1, Int::plus)
                rig.tick()
            }
            val shoot = ticksOf(warnDuration(hardMode) + 0.2f)
            ticks["SHOOT"]!! shouldBeInRange shoot..shoot + 3
            ticks["STRAIN"]!! + ticks["COIL"]!! shouldBeInRange ticksOf(0.55f)..ticksOf(0.6f) + 3
            ticks["SNAP"]!! shouldBeInRange ticksOf(0.6f)..ticksOf(1.2f)
        }

        it("takes only far, straight lines at a fair speed that leave each place up to the platforms a way out, the stab too, and hits who stays there (hard=$hardMode)") {
            start(hardMode)
            val limit = if (hardMode) 13f else 11f
            val faults = ArrayList<String>()
            var checked = 0

            /** From the start, with Mega Man away, each point fits: the pick is its place in the list. */
            fun snapTo(point: WilyCapsuleSlingshotPoint) {
                random.pick = point.ordinal
                rig.snapAt(
                    x = 8f,
                    feet = AWAY_FEET
                )
                random.pick = null
                rig.slingshot().point shouldBe point
            }

            for (spot in SPOTS) for (right in listOf(false, true)) {
                val x = spot.x(right)
                var hits = 0
                for (from in listOf(null) + WilyCapsuleSlingshotPoint.entries) {
                    var pick = 0
                    do {
                        rig.toStart(
                            right = (from == null) != right,
                            hardMode = hardMode
                        )
                        from?.let { snapTo(it) }
                        random.pick = pick
                        val frames = rig.snapAt(
                            x = x,
                            feet = spot.feet
                        )
                        random.pick = null
                        val where = "${spot.name}, right=$right, from $from"
                        if (frames == null) {
                            faults.add("$where: no point")
                            break
                        }
                        checked++
                        val line = rig.slingshot()
                        val name = "$where to ${line.point}"
                        val flight = line.strain.dst(line.stop) / T
                        if (flight < MIN_FLIGHT) faults.add("$name: flies $flight")
                        val touches = frames.touches(
                            x = x,
                            feet = spot.feet
                        )
                        touches.firstOrNull { it.beat == "WARN" }
                            ?.let { faults.add("$name: hit in ${it.beat} by ${it.gap(x, spot.feet, STAND_HEIGHT).second}") }
                        if (touches.isNotEmpty()) hits++
                        if (spot.feet <= WAY_OUT_MAX_FEET) {
                            val (way, gap) = frames.bestWay(
                                x = x,
                                feet = spot.feet,
                                reaction = SIGN_REACTION
                            )
                            if (gap < SNAP_GAP) faults.add("$name: $gap on the way $way")
                        }

                        val snap = frames.filter { it.beat == "SNAP" }
                        val top = snap.zipWithNext { a, b -> a.hull.dst(b.hull) / STEP }.max()
                        if (top > limit + 0.05f) faults.add("$name: $top tiles per second")
                        val along = Vector2(line.stop).sub(line.strain).nor()
                        val pulled = frames.filter { it.beat in listOf("STRAIN", "COIL", "SNAP") }
                        val bend = pulled.maxOf {
                            abs(along.crs(Vector2(it.hull).scl(T.toFloat()).sub(line.strain))) / T
                        }
                        if (bend > 0.1f) faults.add("$name: bends $bend")
                        pick++
                    } while (pick < random.fitting)
                }
                if (hits == 0) faults.add("${spot.name}, right=$right: no line hits")
            }
            checked shouldBeGreaterThan SPOTS.size * 2 * 8 * 2
            faults.joinToString("\n") shouldBe ""
        }

        it("reaches a Mega Man who stays at any place within some attacks, and does not repeat one row of points (hard=$hardMode)") {
            start(hardMode)
            val faults = ArrayList<String>()
            for (spot in SPOTS) {
                var hits = 0
                val rows = HashSet<List<WilyCapsuleSlingshotPoint>>()
                repeat(12) { attack ->
                    rig.toStart(
                        right = true,
                        hardMode = hardMode
                    )
                    rig.setPhase2Field(
                        name = "slingshotSnap",
                        value = 0
                    )
                    rig.setPhase2Field(
                        name = "slingshotFakeSnap",
                        value = if (hardMode) 1 + attack % 3 else Phase2ConstVals.SLINGSHOT_NO_FAKE
                    )
                    rig.putMegaman(
                        x = spot.x,
                        feet = spot.feet
                    )
                    val row = ArrayList<WilyCapsuleSlingshotPoint>()
                    repeat(if (hardMode) 3 else 2) {
                        val frames = rig.recordSnap()
                        row.add(rig.slingshot().point)
                        if (frames.touches(
                            x = spot.x,
                            feet = spot.feet
                        ).isNotEmpty()) hits++
                    }
                    rows.add(row)
                }
                if (hits == 0) faults.add("${spot.name}: never hit by $rows")
                if (rows.size < 3) faults.add("${spot.name}: only $rows")
            }
            faults.joinToString("\n") shouldBe ""
        }
    }

    it("flies the low crossing over a Mega Man who ducks anywhere on the floor, and stabs him if he stays there") {
        start()
        val faults = ArrayList<String>()
        for (half in listOf(3, 4, 5, 6, 7, 13, 14, 15, 16)) {
            val x = half / 2f
            rig.toStart(
                right = true,
                hardMode = false
            )
            random.pick = 0
            val frames = rig.snapAt(
                x = x,
                feet = 1f
            )!!
            random.pick = null
            rig.slingshot().point shouldBe WilyCapsuleSlingshotPoint.LOW
            val stab = frames.filter { it.beat != "SNAP" && it.beat != "SETTLE" }
            if (stab.none {
                it.gap(
                    x = x,
                    feet = 1f,
                    height = DUCK_HEIGHT
                ).first <= 0f
            }) faults.add("$x: no stab hits him")
            val gap = (frames - stab.toSet()).minOf {
                it.gap(
                    x = x,
                    feet = 1f,
                    height = DUCK_HEIGHT
                ).first
            }
            if (gap < SNAP_GAP) faults.add("$x: $gap over a ducking Mega Man")
        }
        faults.joinToString("\n") shouldBe ""
    }

    it("warns with a sign on the grab point and one on Mega Man's place, and stabs that place after he has left it") {
        start()
        rig.toStart(
            right = true,
            hardMode = false
        )
        rig.putMegaman(
            x = 3.5f,
            feet = 1f
        )
        rig.ticksUntil(1f) { rig.warned() } shouldBe true
        rig.tick()
        rig.putMegaman(
            x = 13f,
            feet = 7f
        )
        var warnings = 0
        while (rig.beat() == "SHOOT" && !rig.shot()) {
            warnings++
            rig.sign("slingshotSign").on shouldBe true
            rig.sign("slingshotSign").center shouldBe rig.slingshot().plant
            rig.sign("slingshotStabSign").on shouldBe true
            rig.sign("slingshotStabSign").center.x shouldBe (3.5f * T plusOrMinus 0.01f)
            rig.tick()
        }
        warnings * STEP shouldBe (Phase2ConstVals.SLINGSHOT_WARN_DURATION plusOrMinus 3 * STEP)
        val stab = rig.claws()[if (rig.slingshot().leftClaw) 1 else 0]
        rig.ticksUntil(1f) { stab.planted } shouldBe true
        stab.getTarget(Vector2())!!.x shouldBe (3.5f * T plusOrMinus 1f)
        rig.toBeat("SNAP")
        rig.sign("slingshotSign").on shouldBe false
        rig.sign("slingshotStabSign").on shouldBe false
    }

    it("shoots after a short wait when Mega Man stays where no shot is fair") {
        start()
        rig.toStart(
            right = true,
            hardMode = false
        )
        rig.putMegaman(
            x = 9.5f,
            feet = 1f
        )
        rig.ticks(Phase2ConstVals.SLINGSHOT_WAIT_MAX_TIME * 0.8f)
        rig.warned() shouldBe false
        rig.ticksUntil(0.5f) { rig.warned() } shouldBe true
        rig.ticksUntil(Phase2ConstVals.SLINGSHOT_WARN_DURATION + 0.1f) { rig.shot() } shouldBe true
    }

    it("goes home after the last snap clear of a Mega Man on the wall or in the corner, and rises clear of a platform rider") {
        start()
        val faults = ArrayList<String>()
        for ((spot, end) in listOf(
            Spot("wall step", 0.75f, 3f) to WilyCapsuleSlingshotPoint.HIGH,
            Spot("corner", 1.5f, 1f) to WilyCapsuleSlingshotPoint.LOW,
            Spot("platform", 3f, 7f) to WilyCapsuleSlingshotPoint.LOW
        )) for (right in listOf(false, true)) {
            val x = spot.x(right)
            if (rig.phase2State == "SLINGSHOT") rig.ticksUntil(20f) { rig.phase2State != "SLINGSHOT" }
            rig.putMegaman(
                x = if (right) 12.5f else 3.5f,
                feet = 1f
            )
            rig.toSlingshot()
            rig.toBeat("SHOOT")
            rig.putMegaman(
                x = 8f,
                feet = AWAY_FEET
            )
            random.pick = end.ordinal
            rig.toBeat("RECENTER")
            random.pick = null
            withClue("the last snap ends on his side") { (rig.hull().x > 8f) shouldBe right }
            while (rig.beat() == "RECENTER" || rig.beat() == "ASCEND") {
                val gap = AttackFrame(
                    beat = rig.beat(),
                    sinceLock = 0f,
                    rig = rig
                ).gap(
                    x = x,
                    feet = spot.feet,
                    height = DUCK_HEIGHT
                )
                if (gap.first <= 0f && (spot.feet < 7f || rig.beat() == "ASCEND")) faults.add("$x: ${gap.second} in ${rig.beat()}, hull ${rig.hull()}")
                rig.tick()
            }
        }
        faults.joinToString("\n") shouldBe ""
    }

    it("does not change its aim after the claw plants") {
        fun landing(moves: Boolean): Vector2 {
            start()
            rig.toBeat("STRAIN")
            if (moves) rig.putMegaman(
                x = 13f,
                feet = 7f
            )
            rig.toBeat("SETTLE")
            return rig.hull().also { rig.dispose() }
        }
        val stayed = landing(moves = false)
        val moved = landing(moves = true)
        moved shouldBe stayed
        start()
    }

    it("turns the planted claw to its surface: sideways on a wall and a platform's side, up on the ceiling") {
        start()
        val rotations = HashMap<WilyCapsuleSlingshotPoint, Float>()
        for (pick in WilyCapsuleSlingshotPoint.entries.indices) {
            rig.toStart(
                right = true,
                hardMode = false
            )
            rig.setPhase2Field(
                name = "slingshotSnap",
                value = 0
            )
            random.pick = pick
            rig.putMegaman(
                x = 8f,
                feet = AWAY_FEET
            )
            rig.toBeat("COIL")
            random.pick = null
            val claw = rig.claws().first { it.planted }
            val scissor = rig.scissors().first { it.owner === claw }
            val sprite = scissor.getComponent(SpritesComponent::class)!!
            sprite.preProcess(0f)
            rotations[rig.slingshot().point] = abs(sprite.sprites.values().first().rotation)
        }
        rotations.keys shouldBe WilyCapsuleSlingshotPoint.entries.toSet()
        for ((point, rotation) in rotations) withClue(point) {
            rotation shouldBe ((if (point == WilyCapsuleSlingshotPoint.CEILING) 180f else 90f) plusOrMinus 0.01f)
        }
    }

    for (hardMode in listOf(false, true)) {
        it("keeps the arms a snake in every beat: evenly spaced joints along the arm to the grab point, no jump (hard=$hardMode)") {
            start(hardMode)
            val places = listOf(3.5f to 1f, 0.75f to 6f, 3f to 7f, 9f to 1f)
            var snap = 0
            var last = ""
            var before: List<List<Vector2>>? = null
            var hullBefore = rig.hull()
            var longest = 0f
            while (rig.phase2State == "SLINGSHOT") {
                val beat = rig.beat()
                if (beat == "SHOOT" && last != "SHOOT" && !rig.faking()) {
                    val place = places[snap++ % places.size]
                    rig.putMegaman(
                        x = place.first,
                        feet = place.second
                    )
                }
                last = beat
                val arms = rig.claws().map { claw ->
                    rig.clawHitParts().filter { (it as? IOwnable<*>)?.owner === claw }
                        .map { (it as IBodyEntity).body.getCenter(Vector2()).scl(1f / T) }
                }
                val hull = rig.hull()
                for ((i, arm) in arms.withIndex()) withClue("claw $i in $beat at ${rig.tickIndex}") {
                    arm.size shouldBe 5
                    val gaps = (1 until arm.size).map { arm[it].dst(arm[it - 1]) }
                    val chord = arm.first().dst(arm.last())
                    if (rig.slingshot().leftClaw == (i == 0)) {
                        longest = maxOf(longest, gaps.max())
                        if (chord > 3f) gaps.max() - gaps.min() shouldBeLessThanOrEqual 0.6f
                    }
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
            longest shouldBeLessThanOrEqual ARM_JOINT_GAP_MAX
        }
    }

    for (hardMode in listOf(false, true)) {
        it("creaks in each strain and its hold, a fake's too, and cracks at each snap (hard=$hardMode)") {
            start(hardMode)
            val creak = rig.logCreak()
            var strains = 0
            var snaps = 0
            var last = ""
            var hullStrained = false
            while (rig.phase2State == "SLINGSHOT") {
                val beat = rig.beat()
                val straining = beat == "STRAIN" || beat == "COIL"
                if (beat == "STRAIN" && last != "STRAIN") strains++
                if (beat == "SNAP" && last != "SNAP") snaps++
                withClue("$beat at ${rig.tickIndex}, faking=${rig.faking()}, the creak one tick after the beat") {
                    creak.creakPlaying shouldBe hullStrained
                    rig.snapSounds() shouldBe snaps
                }
                hullStrained = straining
                last = beat
                rig.tick()
            }
            snaps shouldBe if (hardMode) 4 else 3
            strains shouldBe if (hardMode) 5 else 3
            creak.plays shouldBe strains
            creak.creakPlaying shouldBe false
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
                start(wearsLeftBarrel = true)
                rig.toBeat(beat)
                rig.breakBarrels(rig.barrel(WilyCapsuleBarrelMount.LEFT))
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
                "break reaction" to { it.breakBarrels(it.barrel(WilyCapsuleBarrelMount.LEFT)) }
            )
            for ((name, pause) in pauses) it("cuts the creak in a $name in $beat, and creaks again when the strain goes on") {
                start(wearsLeftBarrel = true)
                val creak = rig.logCreak()
                rig.toBeat(beat)
                rig.ticks(2 * STEP)
                creak.creakPlaying shouldBe true
                pause(rig)
                rig.ticks(2 * STEP)
                creak.creakPlaying shouldBe false
                rig.ticks(0.3f)
                creak.creakPlaying shouldBe false
                rig.beat() shouldBe beat
                rig.boss.frozen = false
                rig.ticksUntil(2f) { creak.creakPlaying } shouldBe true
                rig.beat() shouldBe beat
                rig.toBeat("SNAP")
                rig.tick()
                creak.creakPlaying shouldBe false
                creak.plays shouldBe 2
            }

            for (reset in listOf(false, true))
                it("cuts the creak when the ${if (reset) "level resets" else "phase ends"} in $beat") {
                    start()
                    val creak = rig.logCreak()
                    rig.toBeat(beat)
                    rig.ticks(2 * STEP)
                    creak.creakPlaying shouldBe true
                    if (reset) rig.levelReset() else rig.killPhase()
                    rig.tick()
                    creak.creakPlaying shouldBe false
                    rig.ticks(1f)
                    creak.plays shouldBe 1
                }
        }

        it("leaves no claw and no warning sign behind when the phase ends or the level resets in any beat") {
            for (beat in beats) for (reset in listOf(false, true)) withClue("$beat, reset=$reset") {
                start(hardMode = true)
                rig.toBeat(beat)
                if (reset) rig.levelReset() else rig.killPhase()
                rig.ticks(0.5f)
                rig.clawHitParts().shouldBeEmpty()
                rig.liveSigns().shouldBeEmpty()
                rig.dispose()
            }
            start()
        }
    }
})
