package com.megaman.maverick.game.entities.bosses

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.enums.Facing
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.projectiles.SpitFireball
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.shouldBe
import kotlin.math.abs

private const val FULL_HEALTH = 30
private const val HALF_HEALTH = 15
private const val PANIC_HEALTH = 7
private const val PLAYER_X = DRAGON_ROOM_CENTER_X
private const val PLAYER_Y = 3f
private const val TELL_DRIFT = 0.5f
private const val MOUTH_X = 2.75f
private const val MOUTH_Y = -0.125f
private const val FIRE_GAP = 0.35f
private const val FIRE_GAP_HARD = 0.25f
private const val TELL_FULL_HEALTH = 1f
private const val TELL_PANIC = (1f + (1f - PANIC_HEALTH / 30f)) * 0.8f
private const val FROZEN_SECONDS = 1f
private const val CHARGE_SPEED = 8f

class MechaDragonChargeTest : DescribeSpec({

    lateinit var dragon: MechaDragonRig

    beforeEach { dragon = MechaDragonRig() }

    afterEach { dragon.dispose() }

    fun start(health: Int, hard: Boolean = false, lowChargeLane: Boolean = false) {
        dragon.rig.services.gameState.setDifficultyMode(if (hard) DifficultyMode.HARD else DifficultyMode.NORMAL)
        dragon.rig.playerBody.setCenter(PLAYER_X * BOSS_RIG_PPM, PLAYER_Y * BOSS_RIG_PPM)
        dragon.spawn(DRAGON_LEFT_X, lowChargeLane = lowChargeLane)
        dragon.boss.setHealth(health)
    }

    fun sounds() = dragon.boss.getComponent(AudioComponent::class)!!.playSoundRequests.size

    fun fireballs() = dragon.rig.spawned.filterIsInstance<SpitFireball>()

    fun tellSeconds(): Float {
        var time = 0f
        while (dragon.key() == "charge_roar") {
            dragon.tick()
            time += dragon.rig.step
        }
        return time
    }

    fun flightFireballs(): List<SpitFireball> {
        val before = fireballs().size
        while (dragon.key() == "charge_roar") dragon.tick()
        val flightKey = dragon.key()
        while (dragon.key() == flightKey) dragon.tick()
        dragon.rig.processSpawns()
        return fireballs().drop(before)
    }

    describe("MechaDragon charge") {
        it("charges in the high lane when the other side has a lower lane too") {
            start(FULL_HEALTH, lowChargeLane = true)
            dragon.tickUntilKey("charge_roar") shouldBe true
            dragon.bodyCenter().y shouldBe (DRAGON_HIGH_LANE_Y * BOSS_RIG_PPM plusOrMinus 0.2f * BOSS_RIG_PPM)
        }

        it("flies to the lane with fly, then tells with charge_roar, a roar and a drift back, then flies charging") {
            start(FULL_HEALTH)
            dragon.tickUntilKey("charge_roar") shouldBe true
            dragon.boss.facing shouldBe Facing.RIGHT

            var key = dragon.key()
            var soundsBefore = sounds()
            while (key == "charge_roar") {
                dragon.tick()
                key = dragon.key()
                if (key != "charge_roar") break
                dragon.body().physics.velocity.x shouldBe (-TELL_DRIFT * BOSS_RIG_PPM plusOrMinus 0.01f)
            }
            key shouldBe "charging"

            dragon.dispose()
            dragon = MechaDragonRig()
            start(FULL_HEALTH)
            var previous = dragon.key()
            while (dragon.key() != "charge_roar") {
                previous = dragon.key()
                soundsBefore = sounds()
                dragon.tick()
            }
            previous shouldBe "fly"
            sounds() shouldBe soundsBefore + 1
        }

        it("tells for the normal wait above panic, and for 0.8 of the wait in panic") {
            start(FULL_HEALTH)
            dragon.tickUntilKey("charge_roar") shouldBe true
            tellSeconds() shouldBe (TELL_FULL_HEALTH plusOrMinus 2f * dragon.rig.step)

            dragon.dispose()
            dragon = MechaDragonRig()
            start(PANIC_HEALTH)
            dragon.tickUntilKey("charge_roar") shouldBe true
            tellSeconds() shouldBe (TELL_PANIC plusOrMinus 2f * dragon.rig.step)
        }

        listOf(FULL_HEALTH, HALF_HEALTH).forEach { health ->
            it("spits no fireball during the charge flight at health $health (no panic)") {
                start(health)
                dragon.tickUntilKey("charge_roar") shouldBe true
                flightFireballs().size shouldBe 0
            }
        }

        listOf(false to FIRE_GAP, true to FIRE_GAP_HARD).forEach { (hard, gap) ->
            it("in panic (hard=$hard), spits one fireball per $gap s from the mouth during the charge flight") {
                start(PANIC_HEALTH, hard = hard)
                dragon.tickUntilKey("charge_roar") shouldBe true
                while (dragon.key() == "charge_roar") dragon.tick()
                dragon.key() shouldBe "charge_fire"

                val before = fireballs().size
                val mouths = ArrayList<Vector2>()
                val positions = ArrayList<Vector2>()
                while (dragon.key() == "charge_fire") {
                    val count = fireballs().size
                    val center = dragon.bodyCenter()
                    dragon.tick()
                    dragon.rig.processSpawns()
                    if (fireballs().size > count) {
                        mouths.add(center)
                        val props = dragon.rig.spawnProps[fireballs().last()]!!
                        positions.add(Vector2(props.get(ConstKeys.POSITION, Vector2::class)!!))
                    }
                }
                val spat = fireballs().drop(before)
                spat.size shouldBeGreaterThanOrEqual 3
                spat.size shouldBe mouths.size

                val times = spat.map { dragon.rig.spawnTimes[it]!! }
                for (i in 1 until times.size) withClue("gap $i") {
                    (times[i] - times[i - 1]) shouldBe (gap plusOrMinus 1.5f * dragon.rig.step)
                }

                positions.forEachIndexed { i, position ->
                    withClue("fireball $i at $position") {
                        position.x shouldBe (mouths[i].x + MOUTH_X * BOSS_RIG_PPM plusOrMinus 0.5f * BOSS_RIG_PPM)
                        position.y shouldBe (mouths[i].y + MOUTH_Y * BOSS_RIG_PPM plusOrMinus 0.1f * BOSS_RIG_PPM)
                    }
                }
            }
        }

        listOf(false to FIRE_GAP, true to FIRE_GAP_HARD).forEach { (hard, gap) ->
            it("in panic (hard=$hard), spits no fireball in the last $gap s of flight before the charge end") {
                start(PANIC_HEALTH, hard = hard)
                dragon.tickUntilKey("charge_fire") shouldBe true

                var lastMouthX = Float.NaN
                while (dragon.key() == "charge_fire") {
                    val count = fireballs().size
                    val centerX = dragon.bodyCenter().x
                    dragon.tick()
                    dragon.rig.processSpawns()
                    if (fireballs().size > count) lastMouthX = centerX
                }
                lastMouthX.isNaN() shouldBe false

                val endX = dragon.bodyCenter().x
                val minDistance = CHARGE_SPEED * BOSS_RIG_PPM * (gap - dragon.rig.step)
                withClue("last fireball at $lastMouthX, charge end at $endX") {
                    (abs(endX - lastMouthX) >= minDistance) shouldBe true
                }
            }
        }

        it("in panic, pauses the fire gap while frozen and spits again after the thaw") {
            start(PANIC_HEALTH)
            dragon.tickUntilKey("charge_fire") shouldBe true
            dragon.rig.ticks(0.1f)
            dragon.boss.frozen = true
            dragon.rig.processSpawns()
            val frozenCount = fireballs().size

            dragon.rig.ticks(FROZEN_SECONDS - 2f * dragon.rig.step)
            dragon.rig.processSpawns()
            dragon.boss.frozen shouldBe true
            fireballs().size shouldBe frozenCount

            dragon.rig.ticksUntil(FIRE_GAP + 4f * dragon.rig.step) {
                dragon.rig.processSpawns()
                fireballs().size > frozenCount
            } shouldBe true
        }
    }

    describe("MechaDragon panic") {
        it("roars once when health drops to a quarter after INIT, and not again on more damage") {
            start(FULL_HEALTH)
            dragon.rig.ticks(1f)
            val before = sounds()
            dragon.boss.setHealth(PANIC_HEALTH)
            dragon.tick()
            sounds() shouldBe before + 1
            dragon.boss.setHealth(PANIC_HEALTH - 2)
            dragon.tick()
            sounds() shouldBe before + 1
        }

        it("does not start in INIT; it starts on the first update after INIT") {
            start(PANIC_HEALTH)
            dragon.key() shouldBe "init"
            val before = sounds()
            while (dragon.key() == "init") dragon.tick()
            sounds() shouldBe before + 1
            val afterInit = sounds()
            dragon.tick()
            sounds() shouldBe afterInit + 1
        }

        it("is off again after a respawn") {
            start(PANIC_HEALTH)
            dragon.tickUntilKey("charge_fire") shouldBe true
            val props = dragon.rig.spawnProps[dragon.boss]!!
            dragon.boss.onDestroy()
            dragon.boss.onSpawn(props)
            dragon.boss.setHealth(FULL_HEALTH)
            dragon.tickUntilKey("charge_roar") shouldBe true
            while (dragon.key() == "charge_roar") dragon.tick()
            dragon.key() shouldBe "charging"
        }
    }
})
