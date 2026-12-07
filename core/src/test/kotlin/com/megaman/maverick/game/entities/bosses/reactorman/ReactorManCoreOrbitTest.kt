package com.megaman.maverick.game.entities.bosses.reactorman

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.projectiles.ReactorManProjectile
import com.megaman.maverick.game.utils.extensions.getCenter
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import kotlin.math.abs

class ReactorManCoreOrbitTest : DescribeSpec({

    lateinit var rig: ReactorManRig

    beforeEach { rig = ReactorManRig() }

    afterEach { rig.dispose() }

    fun orbitBalls() = rig.liveBalls().filter { !it.big && !it.active }

    fun startOrbit(): List<ReactorManProjectile> {
        rig.startFight()
        rig.toPhase2()
        rig.ticksUntil(20f) { rig.animKey == "orbit_charge" } shouldBe true
        return orbitBalls()
    }

    fun angleDiff(a: Float, b: Float): Float {
        val d = abs(a - b) % 360f
        return if (d > 180f) 360f - d else d
    }

    describe("the core orbit") {
        it("replaces the 2-ball throw in phase 2 and circles 3 balls around him") {
            val balls = startOrbit()
            balls.size shouldBe ReactorManTuning.NORMAL.orbitBallCount
            rig.ticksUntil(0.5f) { false }
            val center = rig.bossBody.getCenter()
            balls.forEach { ball ->
                ball.active shouldBe false
                ball.body.getCenter().dst(center) shouldBe (ReactorManTuning.ORBIT_RADIUS * T plusOrMinus 1f)
            }
        }

        it("fires the balls one by one at the player, then jumps") {
            val balls = startOrbit()
            val fireTicks = mutableListOf<Int>()
            val fired = mutableSetOf<ReactorManProjectile>()
            var tick = 0
            rig.ticksUntil(4f, each = {
                tick++
                balls.filter { it.active && it !in fired }.forEach { ball ->
                    fired.add(ball)
                    fireTicks.add(tick)
                    val toPlayer = Vector2(rig.playerBody.getCenter()).sub(ball.body.getCenter()).angleDeg()
                    withClue("aim") {
                        angleDiff(ball.body.physics.velocity.angleDeg(), toPlayer) shouldBe (0f plusOrMinus 5f)
                    }
                }
            }) { rig.animKey == "jump" || rig.animKey == "jump_charge" } shouldBe true

            fireTicks.size shouldBe balls.size
            withClue("fireTicks=$fireTicks") {
                fireTicks[0].toFloat() shouldBe
                    ((ReactorManTuning.ORBIT_DUR + ReactorManTuning.NORMAL.orbitFireInterval) / STEP plusOrMinus 2f)
                for (i in 1 until fireTicks.size) (fireTicks[i] - fireTicks[i - 1]).toFloat() shouldBe
                    (ReactorManTuning.NORMAL.orbitFireInterval / STEP plusOrMinus 1f)
            }
            balls.forEach {
                it.body.physics.velocity.len() shouldBe (ReactorManTuning.ORBIT_FIRE_SPEED * T plusOrMinus 0.01f)
            }
        }

        it("keeps each ball on its ring slot when another ball fires") {
            val balls = startOrbit()
            // A few ticks of arc: the first tick can move 2 ticks' worth; a slot jump moves a third of the ring.
            val maxStep = 3f * ReactorManTuning.ORBIT_RADIUS * T *
                Math.toRadians((ReactorManTuning.ORBIT_SPEED_DEG * STEP).toDouble()).toFloat()
            val last = balls.associateWith { Vector2(it.body.getCenter()) }
            rig.ticksUntil(4f, each = {
                balls.filter { !it.active }.forEach { ball ->
                    val now = ball.body.getCenter()
                    withClue("orbit step") { now.dst(last[ball]!!) shouldBe (0f plusOrMinus maxStep) }
                    last[ball]!!.set(now)
                }
            }) { balls.all { it.active } } shouldBe true
        }

        it("uses 4 balls in hard mode") {
            rig.services.gameState.setDifficultyMode(DifficultyMode.HARD)
            startOrbit().size shouldBe ReactorManTuning.HARD.orbitBallCount
        }

        it("removes the orbiting balls when the boss is destroyed") {
            val balls = startOrbit()
            rig.boss.destroy()
            rig.boss.onDestroy()
            balls.forEach { it.existenceState.liveAfterUpdate shouldBe false }
        }

        it("keeps the 2-ball throw in phase 1") {
            rig.startFight()
            val frames = rig.record(15f) { frames -> ReactorManRig.runs(frames).any { it.first == "stand_throw_two" } }
            ReactorManRig.runs(frames).count { it.first == "orbit_charge" } shouldBe 0
        }
    }
})
