package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase1ConstVals
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.core.spec.style.scopes.DescribeSpecContainerScope
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlin.math.abs
import kotlin.math.roundToInt

private const val NES_PX = ConstVals.GAME_PX_PER_NES_PX
private const val BOB_MAX = WilyShipMotion.BOB_AMPLITUDE_NES_PX * NES_PX
private const val PX_TOLERANCE = 0.01f
private const val TICK_TOLERANCE = 3
private const val RELEASE_EVERY = 60

private const val FIRST_BAR_SECONDS = 120f
private const val SECOND_BAR_SECONDS = 240f

private const val HOVER = "HOVER"
private const val ROAR = "ROAR"
private const val SWOOP = "SWOOP"
private const val FLY_IN = "FLY_IN"
private const val FLY_OUT = "FLY_OUT"
private const val DROP_BOMB = "DROP_BOMB"
private const val FIRE_LAZORS = "FIRE_LAZORS"
private const val SHOOT_MISSILES = "SHOOT_MISSILES"
private const val PELLET_BARRAGE = "PELLET_BARRAGE"
private const val VOLLEY_MOUTH = "phase_1/volley_mouth"

/** One tick of the ship animation, read after the tick; [glowFrame] is the mouth glow frame, -1 while hidden. */
private class ShipAnimSample(val tick: Int, val key: String?, val time: Float, val glowFrame: Int)

/** What one long run of phase 1 left: copies of the rig's logs, read after the rig is gone. */
private class Phase1Run(
    val hardMode: Boolean,
    val changes: List<Phase1Change>,
    val pellets: List<PelletSpawn>,
    val missiles: List<MissileSpawn>,
    val missileAnim: List<ShipAnimSample>,
    val swoopAnim: List<ShipAnimSample>,
    val barrageAnim: List<ShipAnimSample>,
    val sounds: List<Any>,
    val freezableInHover: Boolean,
    val freezableInRoar: Boolean
) {
    val tunedIndex: Int
        get() = (if (changes.any { it.secondBar }) 2 else 0) + (if (hardMode) 1 else 0)

    /** The changes into [state], each with the change that ends it (null when the run ends first). */
    fun windows(state: String): List<Pair<Phase1Change, Phase1Change?>> = changes.indices
        .filter { changes[it].to == state }
        .map { changes[it] to changes.getOrNull(it + 1) }
}

/** With [readsGlow], also runs the sprite pre-process to read the mouth glow frame. */
private fun animTime(rig: WilyFinalBossRig, readsGlow: Boolean = false): ShipAnimSample {
    val animator = rig.boss.getComponent(AnimationsComponent::class)!!.getAnimator(WilyFinalBoss.TAG) as Animator
    // Before its first animated tick (a swoop waits out its delays) the animator has no key.
    return ShipAnimSample(
        tick = rig.tickIndex - 1,
        key = animator.currentKey,
        time = animator.currentAnimation?.getCurrentTime() ?: 0f,
        glowFrame = if (readsGlow) rig.mouthGlowFrame() else -1
    )
}

/**
 * Spawns Wily in [hardMode] and runs phase 1 for [seconds]. With [secondBar], 15 bullets first roll the boss over
 * into the second health bar, before the first swoop.
 */
private fun runPhase1(hardMode: Boolean, secondBar: Boolean, seconds: Float): Phase1Run {
    val rig = WilyFinalBossRig(hardMode = hardMode)
    try {
        rig.landPlayers()
        rig.spawnBoss()
        if (secondBar) repeat(15) { check(rig.hitWithBullet()) { "the bullet did not hit" } }

        val missileAnim = mutableListOf<ShipAnimSample>()
        val swoopAnim = mutableListOf<ShipAnimSample>()
        val barrageAnim = mutableListOf<ShipAnimSample>()
        var freezableInHover = true
        var freezableInRoar = true
        var elapsed = 0f
        while (elapsed < seconds) {
            rig.tick()
            elapsed += STEP
            if (rig.tickIndex % RELEASE_EVERY == 0) rig.releaseShots()
            when (rig.phase1State) {
                SHOOT_MISSILES -> missileAnim.add(animTime(rig))
                SWOOP -> swoopAnim.add(animTime(rig))
                PELLET_BARRAGE -> barrageAnim.add(animTime(
                    rig = rig,
                    readsGlow = true
                ))
                HOVER -> freezableInHover = freezableInHover && rig.bossCanBeFrozen()
                ROAR -> freezableInRoar = freezableInRoar && rig.bossCanBeFrozen()
            }
        }

        return Phase1Run(
            hardMode = hardMode,
            changes = List(rig.phase1Changes.size) { rig.phase1Changes[it] },
            pellets = List(rig.pelletSpawns.size) { rig.pelletSpawns[it] },
            missiles = List(rig.missileSpawns.size) { rig.missileSpawns[it] },
            missileAnim = missileAnim,
            swoopAnim = swoopAnim,
            barrageAnim = barrageAnim,
            sounds = rig.soundRequests(),
            freezableInHover = freezableInHover,
            freezableInRoar = freezableInRoar
        )
    } finally {
        rig.dispose()
    }
}

/** Runs [step] once per tick of [STEP] for [seconds], with no rig tick. */
private fun repeatEachTick(seconds: Float, step: () -> Unit) {
    var elapsed = 0f
    while (elapsed < seconds - STEP / 2f) {
        step()
        elapsed += STEP
    }
}

private fun extraDelay(tunedIndex: Int) = Phase1ConstVals.EXTRA_ATTACK_DELAYS[tunedIndex]

private fun barrageDelay(hardMode: Boolean) =
    if (hardMode) Phase1ConstVals.BARRAGE_VOLLEY_DELAY_HARD else Phase1ConstVals.BARRAGE_VOLLEY_DELAY

private fun mode(hardMode: Boolean) = if (hardMode) "hard" else "normal"

class WilyFinalBossSecondBarTest : DescribeSpec({

    describe("the tuned values") {
        lateinit var rig: WilyFinalBossRig

        beforeEach { rig = WilyFinalBossRig() }

        afterEach { rig.dispose() }

        it("picks the entry for the bar and the mode: first normal, first hard, second normal, second hard") {
            rig.spawnBoss()
            val values = floatArrayOf(10f, 11f, 12f, 13f)
            listOf(
                Triple(false, DifficultyMode.NORMAL, 10f),
                Triple(false, DifficultyMode.HARD, 11f),
                Triple(true, DifficultyMode.NORMAL, 12f),
                Triple(true, DifficultyMode.HARD, 13f)
            ).forEach { (secondBar, difficulty, expected) ->
                rig.setPhase1Field(
                    name = "inSecondBar",
                    value = secondBar
                )
                rig.services.gameState.setDifficultyMode(difficulty)
                withClue("second bar $secondBar, $difficulty") { rig.phase1Tuned(values) shouldBe expected }
            }
        }

        it("gives each missile a block grace: a block touched in the grace is passed, one touched after it is hit") {
            rig.landPlayers()
            rig.spawnBoss()
            var elapsed = 0f
            while (rig.missileSpawns.isEmpty && elapsed < 240f) {
                rig.tick()
                elapsed += STEP
            }
            withClue("a salvo spawns") { rig.missileSpawns.isEmpty shouldBe false }
            val missile = rig.missileSpawns.first().missile
            val block = mockk<IFixture>(relaxed = true)
            val shape = mockk<IGameShape2D>(relaxed = true)
            val updatables = missile.getComponent(UpdatablesComponent::class)!!.updatables.values().toList()

            missile.hitBlock(
                blockFixture = block,
                thisShape = shape,
                otherShape = shape
            )
            withClue("a block at the spawn") { missile.existenceState shouldBe EntityExistenceState.LIVE }
            repeatEachTick(Phase1ConstVals.MISSILE_BLOCK_GRACE - 2f * STEP) { updatables.forEach { it.update(STEP) } }
            missile.hitBlock(
                blockFixture = block,
                thisShape = shape,
                otherShape = shape
            )
            withClue("a block just before the grace ends") {
                missile.existenceState shouldBe EntityExistenceState.LIVE
            }
            repeatEachTick(3f * STEP) { updatables.forEach { it.update(STEP) } }
            missile.hitBlock(
                blockFixture = block,
                thisShape = shape,
                otherShape = shape
            )
            withClue("a block after the grace") {
                missile.existenceState shouldBe EntityExistenceState.DESTROY_QUEUED
            }
        }

        it("starts the second bar, with the roar pending, when health phase 2 starts") {
            rig.spawnBoss()
            rig.phase1Field("inSecondBar") shouldBe false
            repeat(14) { rig.hitWithBullet() }
            rig.phase1Field("inSecondBar") shouldBe false
            rig.hitWithBullet()
            rig.boss.healthPhase shouldBe 2
            rig.phase1Field("inSecondBar") shouldBe true
            rig.phase1Field("roarPending") shouldBe true
        }
    }

    for (hardMode in listOf(false, true)) {
        describe("the first bar in ${mode(hardMode)} mode") {
            val run by lazy {
                runPhase1(
                    hardMode = hardMode,
                    secondBar = false,
                    seconds = FIRST_BAR_SECONDS
                )
            }

            it("has no roar, no combo, no barrage and no mega attack") {
                run.changes.size shouldBeGreaterThan 10
                run.changes.count { it.to == ROAR } shouldBe 0
                run.changes.count { it.to == PELLET_BARRAGE } shouldBe 0
                run.changes.count { it.comboAttack != null } shouldBe 0
                run.changes.count { it.megaSwoopsLeft > 0 || it.megaBombRunsLeft > 0 } shouldBe 0
                run.sounds.count { it == SoundAsset.WILY_ROAR_SOUND } shouldBe 0
            }

            swoopPickTests { run }
            missileTests { run }
        }

        describe("the second bar in ${mode(hardMode)} mode") {
            val run by lazy {
                runPhase1(
                    hardMode = hardMode,
                    secondBar = true,
                    seconds = SECOND_BAR_SECONDS
                )
            }

            it("ends its first hover in the roar, once, which lasts the roar time and goes back to hover") {
                val firstHoverEnd = run.changes.first { it.from == HOVER }
                firstHoverEnd.to shouldBe ROAR
                run.changes.count { it.to == ROAR } shouldBe 1
                val (start, end) = run.windows(ROAR).single()
                end!!.to shouldBe HOVER
                val roarTicks = (Phase1ConstVals.ROAR_DUR / STEP).toInt()
                (end.tick - start.tick) shouldBeInRange (roarTicks - TICK_TOLERANCE)..(roarTicks + TICK_TOLERANCE)
                run.sounds.count { it == SoundAsset.WILY_ROAR_SOUND } shouldBe 1
            }

            it("can be frozen in a hover but not in the roar") {
                run.freezableInHover shouldBe true
                run.freezableInRoar shouldBe false
            }

            it("queues missiles after a swoop and lasers after a bomb run as combos, at the next hover") {
                var combos = 0
                var lastCombo: String? = null
                var comboAtHover: String? = null
                run.changes.forEach { change ->
                    if (change.comboAttack != null && change.comboAttack != lastCombo) {
                        combos++
                        withClue("combo ${change.comboAttack} set at tick ${change.tick} by ${change.to}") {
                            when (change.comboAttack) {
                                SHOOT_MISSILES -> change.to shouldBe SWOOP
                                FIRE_LAZORS -> change.to shouldBe DROP_BOMB
                                else -> error("unknown combo ${change.comboAttack}")
                            }
                        }
                    }
                    if (change.to == FLY_IN && change.comboAttack == FIRE_LAZORS)
                        withClue("the lasers' fly-in at tick ${change.tick} takes the low row") {
                            change.currentFlyInRow shouldBe 1
                        }
                    if (change.from == HOVER && change.to != ROAR && comboAtHover != null)
                        withClue("the hover that ends at tick ${change.tick} leads to its combo") {
                            change.to shouldBe comboAtHover
                            change.comboAttack shouldBe null
                        }
                    if (change.to == HOVER) comboAtHover = change.comboAttack
                    lastCombo = change.comboAttack
                }
                withClue("the run has combos") { combos shouldBeGreaterThan 0 }
            }

            it("fires a barrage of aimed volleys from a hover in the low row, then flies out") {
                val volleys = Phase1ConstVals.BARRAGE_VOLLEYS
                val delay = barrageDelay(hardMode)
                val gapTicks = (delay / STEP).toInt()
                val barrages = run.windows(PELLET_BARRAGE).filter { it.second != null }
                // A hover may roll the barrage in the second bar, with no combo pending, on an odd low-row hover.
                var comboAtHover: String? = null
                var eligibleHovers = 0
                run.changes.forEach { change ->
                    val index = change.hoverPatternIndex - 1
                    if (change.from == HOVER && change.secondBar && comboAtHover == null && index % 2 == 1 &&
                        change.currentFlyInRow == 1
                    ) eligibleHovers++
                    if (change.to == HOVER) comboAtHover = change.comboAttack
                }
                withClue("the run has barrages; hovers that may roll one: $eligibleHovers") {
                    barrages.size shouldBeGreaterThan 0
                }
                barrages.forEach { (start, end) ->
                    withClue("barrage at tick ${start.tick}") {
                        start.from shouldBe HOVER
                        start.currentFlyInRow shouldBe 1
                        end!!.to shouldBe FLY_OUT
                        val volleyTicks = run.pellets
                            .filter { it.tick > start.tick && it.tick <= end.tick }
                            .groupBy { it.tick }
                        volleyTicks.size shouldBe volleys
                        // the extra delay of the hard second bar, the glide to the top middle, then one gap
                        val firstVolley = start.tick + ((extraDelay(run.tunedIndex) +
                            Phase1ConstVals.BARRAGE_MOVE_TIME + delay) / STEP).toInt()
                        volleyTicks.keys.min() shouldBeInRange
                            (firstVolley - TICK_TOLERANCE)..(firstVolley + TICK_TOLERANCE)
                        volleyTicks.values.forEach {
                            it.size shouldBe Phase1ConstVals.PELLET_AIMED_AT_PLAYER.angleOffsetsDeg.size
                        }
                        volleyTicks.keys.sorted().zipWithNext { a, b ->
                            (b - a) shouldBeInRange (gapTicks - TICK_TOLERANCE)..(gapTicks + TICK_TOLERANCE)
                        }
                    }
                }
            }

            it("glows in the mouth and opens the jaw ${WilyVolleyWarmUp.SHIP_LEAD} s before each barrage volley, with " +
                "the shot frame and the open jaw as it fires") {
                val barrages = run.windows(PELLET_BARRAGE).filter { it.second != null }
                withClue("the run has barrages") { barrages.size shouldBeGreaterThan 0 }
                val leadTicks = (WilyVolleyWarmUp.SHIP_LEAD / STEP).roundToInt()
                barrages.forEach { (start, end) ->
                    val volleyTicks = run.pellets.map { it.tick }.distinct()
                        .filter { it > start.tick && it <= end!!.tick }
                    volleyTicks.forEachIndexed { i, tick ->
                        withClue("volley ${i + 1} of the barrage at tick ${start.tick}") {
                            val sample = run.barrageAnim.single { it.tick == tick }
                            sample.glowFrame shouldBe WilyVolleyWarmUp.SHOT_FRAME
                            sample.key shouldBe VOLLEY_MOUTH
                            sample.time shouldBe (WilyVolleyWarmUp.SHIP_LEAD plusOrMinus 3 * STEP)
                            fun at(t: Int) = run.barrageAnim.single { it.tick == t }
                            var warmUpStart = tick
                            while (at(warmUpStart - 1).glowFrame >= 0) warmUpStart--
                            (tick - warmUpStart) shouldBeInRange (leadTicks - 1)..(leadTicks + 1)
                            at(warmUpStart).glowFrame shouldBe 0
                            at(warmUpStart).key shouldBe VOLLEY_MOUTH
                            at(warmUpStart - 1).glowFrame shouldBe -1
                        }
                    }
                }
            }

            it("waits at least the jaw of a volley between barrage volleys") {
                barrageDelay(hardMode) shouldBeGreaterThanOrEqual WilyVolleyWarmUp.SHIP_JAW_DUR
            }

            it("chains the mega attack from a fly-out: 3 swoops, then 2 bomb runs from alternating sides") {
                val starts = run.changes.indices.filter {
                    val change = run.changes[it]
                    change.from == FLY_OUT && change.to == SWOOP &&
                        change.megaSwoopsLeft == Phase1ConstVals.MEGA_SWOOPS - 1 &&
                        change.megaBombRunsLeft == Phase1ConstVals.MEGA_BOMB_RUNS
                }.filter { it + 5 < run.changes.size }
                withClue("the run has mega attacks") { starts.size shouldBeGreaterThan 0 }
                starts.forEach { i ->
                    withClue("mega attack at tick ${run.changes[i].tick}") {
                        val next = run.changes.subList(i + 1, i + 6)
                        next.map { it.from to it.to } shouldBe listOf(
                            SWOOP to SWOOP,
                            SWOOP to SWOOP,
                            SWOOP to DROP_BOMB,
                            DROP_BOMB to DROP_BOMB,
                            DROP_BOMB to FLY_IN
                        )
                        next.map { it.megaSwoopsLeft to it.megaBombRunsLeft } shouldBe
                            listOf(1 to 2, 0 to 2, 0 to 1, 0 to 0, 0 to 0)
                        next[3].currentFlyByStartCol shouldBe 1 - next[2].currentFlyByStartCol
                    }
                }
            }

            it("restarts the swoop animation on each swoop that follows a swoop") {
                val repeats = run.changes.filter { it.from == SWOOP && it.to == SWOOP }
                withClue("the run has back-to-back swoops") { repeats.size shouldBeGreaterThan 0 }
                repeats.forEach { change ->
                    withClue("swoop after a swoop at tick ${change.tick}") {
                        val first = run.swoopAnim.first { it.tick > change.tick }
                        first.key shouldBe "phase_1/swoop"
                        first.time shouldBeLessThanOrEqual STEP
                    }
                }
            }

            it("keeps a safe gap of 2 neighbouring signs dark in each swoop") {
                val swoops = run.changes.filter { it.to == SWOOP }
                withClue("the run has swoops") { swoops.size shouldBeGreaterThan 0 }
                swoops.forEach { swoop ->
                    // The rig puts the ground signs 1 tile apart in index order, so index order is x order.
                    val dark = (Phase1ConstVals.GROUND_WARNING_SIGN_START_INDEX..
                        Phase1ConstVals.GROUND_WARNING_SIGN_END_INDEX).filter { it !in swoop.swoopExplosionIndices }
                    withClue("swoop at tick ${swoop.tick}: picks ${swoop.swoopExplosionIndices}") {
                        dark.zipWithNext().any { (a, b) -> b == a + 1 } shouldBe true
                    }
                }
            }

            swoopPickTests { run }
            missileTests { run }
        }
    }
})

/** The swoop picks: the tuned count of distinct ground signs, for every swoop of the run. */
private suspend fun DescribeSpecContainerScope.swoopPickTests(run: () -> Phase1Run) {
    it("picks the tuned count of distinct ground signs for each swoop") {
        val count = Phase1ConstVals.GROUND_WARNING_SIGNS_TO_BLOW[run().tunedIndex]
        val swoops = run().changes.filter { it.to == SWOOP }
        withClue("the run has swoops") { swoops.size shouldBeGreaterThan 0 }
        swoops.forEach { swoop ->
            withClue("swoop at tick ${swoop.tick}: picks ${swoop.swoopExplosionIndices}") {
                swoop.swoopExplosionIndices.size shouldBe count
                swoop.swoopExplosionIndices.toSet().size shouldBe count
            }
        }
    }
}

/**
 * The missile salvos: one salvo per missile state in both bars, at the tuned time; each salvo
 * spawns at the hole centers, aimed up from the high row and down from the low row; the missile art starts with the
 * spawn timer.
 */
private suspend fun DescribeSpecContainerScope.missileTests(run: () -> Phase1Run) {
    it("fires the salvos of each missile state at their times, from the hole centers, aimed by the fly-in row") {
        val windows = run().windows(SHOOT_MISSILES).filter { it.second != null }
        withClue("the run has missile states") { windows.size shouldBeGreaterThan 0 }
        val delay = Phase1ConstVals.SHOOT_MISSILES_STATE_DELAYS[run().tunedIndex] + extraDelay(run().tunedIndex)
        val salvoTimes = listOf(Phase1ConstVals.MISSILE_SPAWN_TIME)
        windows.forEach { (start, end) ->
            withClue("missile state at tick ${start.tick}, row ${start.currentFlyInRow}") {
                val salvos = run().missiles.filter { it.tick > start.tick && it.tick <= end!!.tick }.groupBy { it.tick }
                salvos.size shouldBe salvoTimes.size
                salvos.keys.sorted().forEachIndexed { s, tick ->
                    val expectedTick = start.tick + ((delay + salvoTimes[s]) / STEP).toInt()
                    tick shouldBeInRange (expectedTick - TICK_TOLERANCE)..(expectedTick + TICK_TOLERANCE)
                    val salvo = salvos[tick]!!
                    salvo.size shouldBe Phase1ConstVals.MISSILE_ANGLES.size
                    salvo.forEachIndexed { i, missile ->
                        val up = start.currentFlyInRow == 0
                        var angle = Phase1ConstVals.MISSILE_ANGLES[if (up) 3 - i else i].toInt()
                        if (up) angle = (angle + 180) % 360
                        missile.angle shouldBe angle
                        missile.blockGrace shouldBe Phase1ConstVals.MISSILE_BLOCK_GRACE
                        missile.position.x shouldBe (missile.bossCenter.x +
                            Phase1ConstVals.MISSILE_SPAWN_OFFSETS_X[i] * ConstVals.PPM plusOrMinus PX_TOLERANCE)
                        val bob = missile.position.y - missile.bossCenter.y -
                            Phase1ConstVals.MISSILE_SPAWN_OFFSET_Y * ConstVals.PPM
                        abs(bob) shouldBeLessThanOrEqual BOB_MAX + PX_TOLERANCE
                        abs(bob / NES_PX - Math.round(bob / NES_PX)) shouldBeLessThanOrEqual 0.001f
                    }
                }
            }
        }
    }

    it("draws the hover during the missile delay, then the missile art by the fly-in row, in time with the spawn") {
        val windows = run().windows(SHOOT_MISSILES).filter { it.second != null }
        withClue("the run has missile states") { windows.size shouldBeGreaterThan 0 }
        val delay = Phase1ConstVals.SHOOT_MISSILES_STATE_DELAYS[run().tunedIndex] + extraDelay(run().tunedIndex)
        val delayTicks = (delay / STEP).toInt()
        windows.forEach { (start, end) ->
            withClue("missile state at tick ${start.tick}, row ${start.currentFlyInRow}") {
                val samples = run().missileAnim.filter { it.tick > start.tick && it.tick < end!!.tick }
                val missileKey =
                    if (start.currentFlyInRow == 0) "phase_1/shoot_missiles_up" else "phase_1/shoot_missiles"
                samples.filter { it.tick <= start.tick + delayTicks - TICK_TOLERANCE }
                    .forEach { withClue("tick ${it.tick}") { it.key shouldBe "phase_1/hover" } }
                samples.filter { it.tick >= start.tick + delayTicks + TICK_TOLERANCE }
                    .forEach { withClue("tick ${it.tick}") { it.key shouldBe missileKey } }
                val firstSalvoTick = run().missiles.first { it.tick > start.tick }.tick
                val atSpawn = samples.single { it.tick == firstSalvoTick }
                atSpawn.time shouldBe (Phase1ConstVals.MISSILE_SPAWN_TIME plusOrMinus 2f * STEP)
            }
        }
    }
}
