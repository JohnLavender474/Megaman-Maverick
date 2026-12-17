package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase2ConstVals
import com.megaman.maverick.game.entities.special.WavyTentacleOfJoints.TentacleState
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeInRange
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private const val TICK_TOLERANCE = 3

/** The low line of the low sway in the real room: the center of `low_sway_target_y` (4 tiles), capped. */
/** How far the top cap of the hull (damager 4 × 0.5 at +3) reaches above the anchor, in tiles. */
private const val HULL_TOP_CAP_REACH = 3.25f

/** The feet of Mega Man standing on a platform, in tiles. */
private const val PLATFORM_FEET_Y = 7f

private val LOW_LINE_Y = minOf(4f, Phase2ConstVals.LOW_SWAY_LINE_MAX_Y)

private const val ROOM_CENTER_X = 8f

private fun ticksOf(seconds: Float) = Math.round(seconds / STEP)

private fun dodgeRig(hardMode: Boolean = false, seed: Long = 1L) = WilyFinalBossRig(
    hardMode = hardMode,
    seed = seed,
    editSpawnProps = { it.put("low_sway_target_y", RectangleMapObject(7.5f * T, 3.5f * T, T, T)) }
)

/** Puts Mega Man's feet at [feetY] (tiles), his center at [x] (tiles), and sets whether he stands. */
private fun WilyFinalBossRig.placeMegaman(x: Float, feetY: Float, grounded: Boolean = true) {
    val body = players[0].body
    body.setX(x * T - body.getWidth() / 2f)
    body.setY(feetY * T)
    body.setBodySense(BodySense.FEET_ON_GROUND, grounded)
}

private fun WilyFinalBossRig.hull() = boss.body.getCenter(Vector2()).scl(1f / T)

/** The station (tiles) nearest [hull]: the hull center without its bob. */
private fun nearestStation(hull: Vector2): Vector2 {
    val room = GameRectangle(0f, 0f, 16f * T, 14f * T)
    return (0 until WilyCapsuleStations.COUNT)
        .map { WilyCapsuleStations.position(it, room, Vector2()).scl(1f / T) }
        .minBy { it.dst(hull) }
}

private fun WilyFinalBossRig.soundCount(sound: SoundAsset) = soundRequests().count { it == sound }

/** The attacks that started in this rig, in order. */
private fun WilyFinalBossRig.attacks() = phase2Changes.filter { it.from == "PREPARE" }.map { it.to }

class WilyFinalBossPhase2DodgeTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    describe("hover") {
        it("hops with the claws still, holding the hover pose, then lets them drift at the settle") {
            rig = dodgeRig()
            rig.toPhase2()
            rig.landPlayers()
            val hopTicks = ticksOf(Phase2ConstVals.HOP_LEAN_DURATION + Phase2ConstVals.HOP_DURATION)
            var hovers = 0
            rig.ticksUntil(60f) {
                if (rig.phase2Changes.isEmpty || rig.phase2Changes.peek().to != "HOVER" ||
                    rig.phase2Changes.peek().tick != rig.tickIndex - 1
                ) return@ticksUntil hovers >= 4
                hovers++
                repeat(hopTicks - 2) {
                    rig.tick()
                    withClue("hover $hovers, hop tick $it") {
                        rig.claws().all { !it.driftOn } shouldBe true
                    }
                }
                val claws = rig.claws()
                for (i in 0..1) withClue("hover $hovers, claw $i at the hop end") {
                    val offset = claws[i].getTarget(Vector2())!!.sub(claws[i].getAnchor(Vector2())!!).scl(1f / T)
                    val hover = WilyCapsuleTells.hoverPose(leftClaw = i == 0, out = Vector2())
                    offset.x shouldBe (hover.x plusOrMinus 0.05f)
                    offset.y shouldBe (hover.y plusOrMinus 0.05f)
                }
                rig.ticks(4 * STEP)
                withClue("hover $hovers, settle") { rig.claws().all { it.driftOn } shouldBe true }
                hovers >= 4
            } shouldBe true
        }
    }

    describe("dive") {
        it("never dives at a Mega Man on a platform") {
            rig = dodgeRig()
            rig.toPhase2()
            rig.landPlayers()
            rig.placeMegaman(x = 3f, feetY = 7f)
            rig.ticks(120f)
            rig.attacks().size shouldBeGreaterThan 15
            rig.attacks() shouldNotContain "DIVE"
        }

        it("never moves the hull up in a dive, also when Mega Man jumps above it during the tell") {
            rig = dodgeRig()
            rig.toPhase2()
            rig.landPlayers()
            rig.placeMegaman(x = ROOM_CENTER_X, feetY = 1f)
            var tells = rig.soundCount(SoundAsset.SHAKE_SOUND)
            var dives = 0
            var startY = 0f
            var inDive = false
            rig.ticksUntil(150f) {
                val now = rig.soundCount(SoundAsset.SHAKE_SOUND)
                if (now > tells) rig.placeMegaman(x = ROOM_CENTER_X, feetY = 11f, grounded = false)
                tells = now
                if (rig.phase2State == "DIVE") {
                    val y = rig.hull().y
                    if (!inDive) {
                        inDive = true
                        dives++
                        startY = y
                    }
                    withClue("dive $dives") { y shouldBeLessThanOrEqual startY + 0.001f }
                } else if (inDive) {
                    inDive = false
                    rig.placeMegaman(x = ROOM_CENTER_X, feetY = 1f)
                }
                dives >= 2 && !inDive
            } shouldBe true
        }
    }

    describe("charge") {
        it("aims at Mega Man from the tell start, leans toward him, and locks the aim just before the attack") {
            rig = dodgeRig()
            rig.toPhase2()
            rig.landPlayers()
            rig.placeMegaman(x = 3f, feetY = 1f)
            var tells = rig.soundCount(SoundAsset.MM3_ELECTRIC_SAW_SOUND)
            rig.ticksUntil(120f) { rig.soundCount(SoundAsset.MM3_ELECTRIC_SAW_SOUND) > tells } shouldBe true
            tells = rig.soundCount(SoundAsset.MM3_ELECTRIC_SAW_SOUND)
            rig.phase2State shouldBe "PREPARE"
            val start = nearestStation(rig.hull())

            rig.ticks(0.5f)
            rig.placeMegaman(x = 13f, feetY = 1f)
            rig.ticks(Phase2ConstVals.PREPARE_DURATION - Phase2ConstVals.CHARGE_AIM_LOCK_TIME - 0.5f - 4 * STEP)
            val leaned = rig.hull()
            val aim = Vector2(13f, Phase2ConstVals.CHARGE_TARGET_ROOM_BUFFER).sub(start)
            val lean = leaned.cpy().sub(start)
            lean.len() shouldBe (Phase2ConstVals.CHARGE_LEAN_DISTANCE plusOrMinus 0.05f)
            lean.dot(aim.nor()) shouldBeGreaterThan Phase2ConstVals.CHARGE_LEAN_DISTANCE * 0.95f

            rig.ticks(8 * STEP)
            rig.placeMegaman(x = 3f, feetY = 1f)
            rig.ticksUntil(3f) { rig.phase2State == "CHARGE" } shouldBe true
            var nearest = Float.MAX_VALUE
            var nearestToLast = Float.MAX_VALUE
            rig.ticksUntil(6f) {
                val hull = rig.hull()
                nearest = minOf(nearest, hull.dst(13f, Phase2ConstVals.CHARGE_TARGET_ROOM_BUFFER))
                nearestToLast = minOf(nearestToLast, hull.dst(3f, Phase2ConstVals.CHARGE_TARGET_ROOM_BUFFER))
                rig.phase2State != "CHARGE"
            } shouldBe true
            nearest shouldBeLessThan 0.05f
            nearestToLast shouldBeGreaterThan 5f
        }

        it("never starts a charge closer than its minimum distance to Mega Man") {
            rig = dodgeRig()
            rig.toPhase2()
            rig.landPlayers()
            rig.placeMegaman(x = 3f, feetY = 7f)
            val megaman = rig.players[0].body.getCenter(Vector2()).scl(1f / T)
            rig.ticks(150f)
            val changes = rig.phase2Changes.toList()
            var charges = 0
            for (i in 1 until changes.size) {
                if (changes[i].from != "PREPARE" || changes[i].to != "CHARGE") continue
                charges++
                val tellStart = changes[i - 1].bossCenter.cpy().scl(1f / T)
                withClue("charge at ${changes[i].tick} from $tellStart") {
                    tellStart.dst(megaman) shouldBeGreaterThanOrEqual Phase2ConstVals.CHARGE_MIN_START_DISTANCE
                }
            }
            charges shouldBeGreaterThan 0
        }
    }

    describe("low sway") {
        for (hardMode in listOf(false, true)) {
            it("descends at the room center, sweeps one sine period of its amplitude, and rises at the center (hard=$hardMode)") {
                rig = dodgeRig(hardMode = hardMode)
                rig.toPhase2()
                rig.landPlayers()
                rig.placeMegaman(x = 3f, feetY = 1f)
                val period = if (hardMode) Phase2ConstVals.LOW_SWAY_PERIOD_HARD else Phase2ConstVals.LOW_SWAY_PERIOD
                var sways = 0
                rig.ticksUntil(150f) {
                    if (rig.phase2State != "LOW_SWAY") return@ticksUntil sways >= 2
                    sways++
                    val entry = rig.hull()
                    withClue("sway $sways entry") { entry.x shouldBe (ROOM_CENTER_X plusOrMinus 0.01f) }
                    repeat(ticksOf(Phase2ConstVals.LOW_SWAY_GATHER_DURATION) - 2) {
                        rig.tick()
                        withClue("sway $sways gathers the claws before the drop") {
                            rig.hull().x shouldBe (entry.x plusOrMinus 0.01f)
                            rig.hull().y shouldBeGreaterThan entry.y - WilyCapsuleHullMotion.BOB_AMPLITUDE / T - 0.01f
                        }
                    }
                    var lowTicks = 0
                    var lowest = Float.MAX_VALUE
                    var highest = -Float.MAX_VALUE
                    var last = rig.hull()
                    while (rig.phase2State == "LOW_SWAY") {
                        val hull = rig.hull()
                        withClue("sway $sways: the claws hold still") { rig.claws().all { !it.driftOn } shouldBe true }
                        hull.y shouldBeGreaterThan LOW_LINE_Y - 0.01f
                        if (abs(hull.x - ROOM_CENTER_X) > 3f) {
                            withClue("sway $sways: the top cap stays below the platforms") {
                                hull.y + HULL_TOP_CAP_REACH shouldBeLessThan PLATFORM_FEET_Y
                            }
                        }
                        if (hull.y < LOW_LINE_Y + 0.01f) {
                            lowTicks++
                            lowest = minOf(lowest, hull.x)
                            highest = maxOf(highest, hull.x)
                            if (lowTicks == 2) {
                                val claws = rig.claws()
                                for (claw in claws) withClue("sway $sways: claws hang on the low line") {
                                    val offset = claw.getTarget(Vector2())!!.sub(claw.getAnchor(Vector2())!!)
                                    abs(offset.x) shouldBeLessThan 2f * T
                                    offset.y shouldBeLessThan 0f
                                }
                            }
                        } else withClue("sway $sways off the low line at $hull") {
                            hull.x shouldBe (ROOM_CENTER_X plusOrMinus 0.01f)
                        }
                        last = hull
                        rig.tick()
                    }
                    withClue("sway $sways exit at $last") { last.x shouldBe (ROOM_CENTER_X plusOrMinus 0.01f) }
                    lowest shouldBe (ROOM_CENTER_X - Phase2ConstVals.LOW_SWAY_AMPLITUDE plusOrMinus 0.05f)
                    highest shouldBe (ROOM_CENTER_X + Phase2ConstVals.LOW_SWAY_AMPLITUDE plusOrMinus 0.05f)
                    lowTicks shouldBeInRange ticksOf(period) - TICK_TOLERANCE..ticksOf(period) + TICK_TOLERANCE
                    sways >= 2
                } shouldBe true
            }
        }
    }

    describe("cannon orbs") {
        it("stops the orb clock in a low sway, a dive and a charge") {
            rig = dodgeRig()
            rig.toPhase2()
            rig.landPlayers()
            rig.placeMegaman(x = ROOM_CENTER_X, feetY = 1f)
            val stopped = listOf("LOW_SWAY", "DIVE", "CHARGE")
            val seen = HashSet<String>()
            var state = rig.phase2State
            var clock = 0f
            rig.ticksUntil(150f) {
                val now = rig.phase2State
                if (now in stopped) {
                    if (now != state) {
                        seen.add(now)
                        rig.idlePhase2OrbClock()
                        clock = rig.cannonTimeRatio
                    } else withClue("$now at ${rig.tickIndex}") {
                        rig.cannonTimeRatio shouldBe (clock plusOrMinus 0.0001f)
                    }
                }
                state = now
                seen.size == stopped.size
            } shouldBe true
        }
    }

    describe("walk") {
        it("never walks while Mega Man stands on a platform") {
            rig = dodgeRig()
            rig.toPhase2()
            rig.landPlayers()
            repeat(10) { rig.hitWithBullet() shouldBe true }
            rig.placeMegaman(x = 13f, feetY = 7f)
            rig.ticks(150f)
            rig.attacks().size shouldBeGreaterThan 15
            rig.attacks() shouldNotContain "WALK"
        }
    }

    describe("claw attacks") {
        for (hardMode in listOf(false, true)) {
            it("tells a lunge and a pin for their own time, the other attacks for the tell time (hard=$hardMode)") {
                rig = dodgeRig(hardMode = hardMode)
                rig.toPhase2()
                rig.landPlayers()
                rig.ticks(90f)
                val changes = rig.phase2Changes.toList()
                val clawTicks = ticksOf(
                    if (hardMode) Phase2ConstVals.PREPARE_DURATION_HARD else Phase2ConstVals.CLAW_PREPARE_DURATION
                )
                val otherTicks = ticksOf(
                    if (hardMode) Phase2ConstVals.PREPARE_DURATION_HARD else Phase2ConstVals.PREPARE_DURATION
                )
                val attacks = ArrayList<String>()
                for (i in 1 until changes.size) {
                    if (changes[i].from != "PREPARE") continue
                    attacks.add(changes[i].to)
                    val ticks = changes[i].tick - changes[i - 1].tick
                    val expected = if (changes[i].to == "LUNGE" || changes[i].to == "PIN") clawTicks else otherTicks
                    withClue("${changes[i].to} at ${changes[i].tick}") {
                        ticks shouldBeInRange expected - TICK_TOLERANCE..expected + TICK_TOLERANCE
                    }
                }
                attacks shouldContain "LUNGE"
                attacks shouldContain "PIN"
                attacks shouldContain "DIVE"
            }
        }

        it("lunges the claws of a lunge and a pin at the claw lunge speed in normal mode") {
            rig = dodgeRig()
            rig.toPhase2()
            rig.landPlayers()
            val speed = Phase2ConstVals.CLAW_LUNGE_SPEED
            val claws = rig.claws()
            val last = Array(2) { Vector2() }
            val wasLunging = BooleanArray(2)
            var fastest = 0f
            rig.ticksUntil(90f) {
                val clawAttack = rig.phase2State == "LUNGE" || rig.phase2State == "PIN"
                for (i in 0..1) {
                    val tip = claws[i].getTarget(Vector2())!!
                    val lunging = clawAttack && claws[i].getTentacleState() == TentacleState.LUNGING
                    if (lunging && wasLunging[i]) {
                        val moved = tip.dst(last[i]) / T / STEP
                        withClue("claw $i at ${rig.tickIndex}") { moved shouldBeLessThanOrEqual speed + 0.01f }
                        fastest = maxOf(fastest, moved)
                    }
                    wasLunging[i] = lunging
                    last[i].set(tip)
                }
                false
            }
            fastest shouldBe (speed plusOrMinus 0.05f)
        }
    }
})
