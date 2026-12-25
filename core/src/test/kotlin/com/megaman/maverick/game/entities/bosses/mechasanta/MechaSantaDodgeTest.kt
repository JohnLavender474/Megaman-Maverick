package com.megaman.maverick.game.entities.bosses.mechasanta

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.entities.IGameEntity
import com.megaman.maverick.game.entities.bosses.MechaSanta.SantaState
import com.megaman.maverick.game.entities.decorations.WarningSign
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.hazards.MechaReindeer
import com.megaman.maverick.game.entities.hazards.MechaReindeer.ReindeerPose
import com.megaman.maverick.game.entities.projectiles.ChristmasPresent
import com.megaman.maverick.game.entities.projectiles.ReindeerNoseShot
import com.megaman.maverick.game.entities.utils.hardMode
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.mockk.unmockkAll
import kotlin.math.abs
import kotlin.math.sqrt

private const val REACTION = 0.2f

/** Measured from the player movement of the game, rounded to the slow side. */
private const val RUN_ACCEL = 20f
private const val RUN_SPEED = 5.6f
private const val JUMP_SPEED = 18.9f
private const val JUMP_GRAVITY = 51f

private const val BLAST_DUR = 0.3f
private const val PLAN_TIME = 2f

/** The low charge passes over a player who stands this far from the center of the arena. */
private const val SAFE_FROM_CENTER = 5f
private const val EDGE = 0.55f

/** The highest and the lowest shot of a player who jumps in front of the boss, over the floor. */
private const val SHOT_MIN = 0.75f
private const val SHOT_MAX = 4.2f

/**
 * Plays each move against a player who only runs and jumps, sees a danger 0.2 s after it appears, and does the one
 * plain answer of that move. The arena has the smallest and the largest width that the boss room allows.
 */
class MechaSantaDodgeTest : DescribeSpec({

    var rig: MechaSantaRig? = null

    afterEach {
        rig?.dispose()
        rig = null
        unmockkAll()
    }

    fun centerX(rig: MechaSantaRig, entity: IGameEntity) = rig.tilesX(rig.bodyOf(entity).getCenter(Vector2()).x)

    class Danger(val x: Float, val half: Float, val bottom: Float) {
        fun touches(playerX: Float) = bottom < 1.6f && abs(playerX - x) < half + 0.6f
    }

    fun nextSpeed(x: Float, speed: Float, target: Float): Float {
        val braking = speed * speed / (2f * RUN_ACCEL)
        val wanted = if (abs(target - x) < maxOf(0.05f, braking)) 0f else RUN_SPEED * if (target > x) 1f else -1f
        return speed + (wanted - speed).coerceIn(-RUN_ACCEL * FRAME, RUN_ACCEL * FRAME)
    }

    class Runner(val room: MechaSantaRig, var x: Float) {
        var feet = 0f
        private var speedX = 0f
        private var speedY = 0f
        private val seen = HashMap<IGameEntity, Float>()
        private val drops = HashSet<Float>()
        private val hops = HashMap<ChristmasPresent, Float>()
        private var sledX = 0f
        private var flight = 0
        private var choice = -1f
        private var stampedeSeen = false

        fun step(target: Float, jump: Boolean) {
            val aim = target.coerceIn(EDGE, room.width - EDGE)
            speedX = nextSpeed(x, speedX, aim)
            x = (x + speedX * FRAME).coerceIn(0.5f, room.width - 0.5f)
            if (jump && feet == 0f) speedY = JUMP_SPEED
            if (feet > 0f || speedY > 0f) {
                speedY -= JUMP_GRAVITY * FRAME
                feet = maxOf(0f, feet + speedY * FRAME)
                if (feet == 0f) speedY = 0f
            }
            room.place(x, feet)
        }

        fun <T : IGameEntity> noticed(entities: List<T>): List<T> {
            entities.forEach { seen.getOrPut(it) { room.base.time } }
            seen.keys.retainAll { it.existenceState.liveNow }
            hops.keys.retainAll { it.existenceState.liveNow }
            return entities.filter { room.base.time - seen[it]!! >= REACTION }
        }

        fun seesStampede(): Boolean {
            val rearing = room.live<MechaReindeer>().filter { it.pose == ReindeerPose.REAR }
            if (noticed(rearing).isNotEmpty()) stampedeSeen = true
            return stampedeSeen
        }

        /** The first slot that the sled passed without a drop. */
        fun seenLane(presents: List<ChristmasPresent>): Float? {
            if (presents.isEmpty() && room.boss.state != SantaState.RUN) return null
            presents.forEach { drops.add(centerX(room, it)) }
            if (room.boss.state == SantaState.RUN) {
                sledX = centerX(room, room.boss)
                flight = room.boss.facing.value
            }
            val slots = PresentDrops.BARRAGE_SLOTS
            val passed = REACTION * RocketTuning.of(room.base.services.gameState.hardMode).barrageSpeed
            for (slot in 0 until slots) {
                val x = PresentDrops.slotCenter(slot, slots, 0f, room.width)
                if ((sledX - x) * flight >= passed && drops.none { abs(it - x) < 0.5f }) return x
            }
            return null
        }

        /**
         * The nearest place to run to with no hit on the way, from where the noticed attacks are and how they move. It
         * keeps the last place while that one stays free.
         */
        fun plan(): Float {
            val dangers = noticed(room.live<ChristmasPresent>()).map { presentPath(it) } +
                noticed(room.live<ReindeerNoseShot>()).map { shotPath(it) } +
                room.live<Explosion>().filter { it.canDamage(room.base.player) }.map { explosionPath(it) }
            if (dangers.isEmpty()) return x
            val places = listOf(choice, x) + (0..(room.width * 2).toInt()).map { it / 2f }.sortedBy { abs(it - x) }
            choice = places.firstOrNull { it in EDGE..room.width - EDGE && isFree(it, dangers) } ?: choice
            return choice
        }

        private fun isFree(target: Float, dangers: List<(Float) -> Danger?>): Boolean {
            var planX = x
            var planSpeed = speedX
            var time = 0f
            while (time < PLAN_TIME) {
                for (danger in dangers) if (danger(time)?.touches(planX) == true) return false
                planSpeed = nextSpeed(planX, planSpeed, target)
                planX = (planX + planSpeed * FRAME).coerceIn(0.5f, room.width - 0.5f)
                time += FRAME
            }
            return true
        }

        private fun shotPath(shot: ReindeerNoseShot): (Float) -> Danger? {
            val velocity = room.bodyOf(shot).physics.velocity
            val speedX = velocity.x / TILE
            val speedY = velocity.y / TILE
            val shotX = centerX(room, shot)
            val bottom = room.tilesY(room.bodyOf(shot).getY())
            return { time -> Danger(shotX + speedX * time, 0.2f, bottom + speedY * time) }
        }

        private fun explosionPath(explosion: Explosion): (Float) -> Danger? {
            val blastX = centerX(room, explosion)
            return { time -> if (time < BLAST_DUR) Danger(blastX, 1f, 0f) else null }
        }

        private fun presentPath(present: ChristmasPresent): (Float) -> Danger? {
            val velocity = room.bodyOf(present).physics.velocity
            val speedX = velocity.x / TILE
            val speedY = velocity.y / TILE
            val presentX = centerX(room, present)
            val bottom = room.tilesY(room.bodyOf(present).getY()).coerceAtLeast(0f)
            val hopDur = 2f * ChristmasPresent.HOP_SPEED / -ChristmasPresent.GRAVITY
            val green = room.boss.move == MechaSantaMove.LOBBED_PRESENTS || present in hops
            if (green && speedX == 0f) {
                val hop = hops.getOrPut(present) { room.base.time }
                val blast = hop + hopDur + ChristmasPresent.FUSE_DUR - room.base.time
                return { time -> if (time in blast - 0.05f..blast + BLAST_DUR) Danger(presentX, 1f, 0f) else null }
            }
            val land = (speedY + sqrt(speedY * speedY - 2f * ChristmasPresent.GRAVITY * bottom)) / -ChristmasPresent.GRAVITY
            val blast = if (green) land + hopDur + ChristmasPresent.FUSE_DUR else land
            return { time ->
                val landX = presentX + speedX * minOf(time, land)
                when {
                    time < land ->
                        Danger(landX, 0.45f, bottom + speedY * time + ChristmasPresent.GRAVITY * time * time / 2f)

                    time in blast..blast + BLAST_DUR -> Danger(landX, 1f, 0f)
                    else -> null
                }
            }
        }
    }

    fun answer(rig: MechaSantaRig, runner: Runner, move: MechaSantaMove) {
        val center = rig.width / 2f
        when (move) {
            MechaSantaMove.PRESENT_RUN,
            MechaSantaMove.LOBBED_PRESENTS,
            MechaSantaMove.NOSE_SHOTS -> runner.step(runner.plan(), false)

            MechaSantaMove.PRESENT_BARRAGE ->
                runner.step(runner.seenLane(rig.live<ChristmasPresent>()) ?: runner.plan(), false)

            MechaSantaMove.LOW_CHARGE -> {
                val warned = runner.noticed(rig.live<WarningSign>()).isNotEmpty() ||
                    rig.boss.state == SantaState.CHARGE_SWOOP
                runner.step(
                    if (!warned || abs(runner.x - center) >= SAFE_FROM_CENTER) runner.x
                    else if (runner.x < center) center - SAFE_FROM_CENTER - 0.1f else center + SAFE_FROM_CENTER + 0.1f,
                    false
                )
            }

            MechaSantaMove.STAMPEDE -> {
                val runners = rig.live<MechaReindeer>().filter { it.pose == ReindeerPose.RUN }
                val jump = runners.any {
                    val gap = (runner.x - centerX(rig, it)) *
                        it.facing.value
                    gap in 0f..(0.5f + MechaReindeer.BODY_WIDTH / 2f + 0.16f * 12f)
                }
                runner.step(if (runner.seesStampede()) center else runner.x, jump)
            }

            MechaSantaMove.SLED_DIVE -> {
                val sign = runner.noticed(rig.live<WarningSign>()).isNotEmpty() || rig.boss.state == SantaState.DIVE
                val sled = centerX(rig, rig.boss)
                runner.step(if (sign) (if (sled < center) sled + 3f else sled - 3f) else runner.x, false)
            }
        }
    }

    fun shootable(rig: MechaSantaRig): Boolean {
        val body = rig.bodyOf(rig.boss)
        val inView = rig.tilesX(body.getMaxX()) > 0f && rig.tilesX(body.getX()) < rig.width
        return inView && rig.tilesY(body.getY()) < SHOT_MAX && rig.tilesY(body.getMaxY()) > SHOT_MIN
    }

    val harness = listOf(
        MechaSantaMove.PRESENT_RUN, MechaSantaMove.LOBBED_PRESENTS, MechaSantaMove.NOSE_SHOTS, MechaSantaMove.LOW_CHARGE
    )
    val rocket = listOf(
        MechaSantaMove.PRESENT_BARRAGE, MechaSantaMove.LOBBED_PRESENTS, MechaSantaMove.STAMPEDE, MechaSantaMove.SLED_DIVE
    )

    describe("a player with plain answers") {
        for (hard in listOf(false, true)) for (phase2 in listOf(false, true)) for (move in if (phase2) rocket else harness) {
            val name = "${move.name.lowercase()} in phase ${if (phase2) 2 else 1}${if (hard) " on hard" else ""}"
            it("$name hits no player who answers it") {
                val hits = ArrayList<String>()
                var cycles = 0
                var openTime = 0f
                var cycleTime = 0f
                for (width in listOf(14f, 16f)) for (start in listOf(0.55f, 2f, 3.5f, 5.3f, 7f, 9f, 11f, width - 0.55f)) {
                    for (seed in 0L until 4L) {
                        val made = MechaSantaRig(width = width, hard = hard, seed = seed).also { rig = it }
                        made.startFight(phase2 = phase2, first = move)
                        val runner = Runner(made, start)
                        runner.step(start, false)
                        var hit: String? = null
                        var left = false
                        var back = false
                        var played: MechaSantaMove? = null
                        made.until(
                            seconds = 14f,
                            each = {
                                answer(made, runner, move)
                                if (made.boss.state != SantaState.HOVER) left = true else if (left) back = true
                                if (!back) cycleTime += FRAME
                                if (!back && shootable(made)) openTime += FRAME
                                if (!back) made.boss.move?.let { played = it }
                                if (hit == null) made.hitter()?.let {
                                    hit = "width=$width start=$start seed=$seed x=${runner.x} feet=${runner.feet} " +
                                        "state=${made.boss.state} by=${it::class.simpleName}"
                                }
                            },
                            done = { back && made.live<ChristmasPresent>().isEmpty() }
                        ) shouldBe true
                        played shouldBe move
                        hit?.let { hits.add(it) }
                        cycles++
                        made.dispose()
                    }
                }
                val open = openTime / cycles
                withClue(hits.joinToString("\n")) { hits.size shouldBe 0 }
                withClue("the seconds of one cycle in which a jump shot reaches the sled") { open shouldBeGreaterThan 1.5f }
            }
        }
    }
})
