package com.megaman.maverick.game.entities.bosses.reactorman

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.projectiles.ReactorShot
import com.megaman.maverick.game.utils.extensions.getCenter
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe
import kotlin.math.abs

class ReactorManChainSplitTest : DescribeSpec({

    lateinit var rig: ReactorManRig

    beforeEach { rig = ReactorManRig() }

    afterEach { rig.dispose() }

    fun thrownBall(): ReactorShot? =
        rig.liveBalls().firstOrNull { it.big && it.active && it.body.physics.velocity.len() > 0f }

    fun runToGroundThrow(): ReactorShot {
        var ball: ReactorShot? = null
        rig.ticksUntil(15f) {
            if (rig.animKey == "throw") ball = thrownBall()
            ball != null
        } shouldBe true
        return ball!!
    }

    fun smallBalls() = rig.liveBalls().filter { !it.big }

    fun angleDiff(a: Float, b: Float): Float {
        val d = abs(a - b) % 360f
        return if (d > 180f) 360f - d else d
    }

    describe("the chain reaction throw") {
        it("splits the phase 2 ground ball in mid-air into 3 shots aimed at the player") {
            rig.startFight()
            rig.toPhase2()
            val ball = runToGroundThrow()
            var ticks = 0
            rig.ticksUntil(2f, each = { ticks++ }) { smallBalls().isNotEmpty() } shouldBe true

            withClue("split after CHAIN_SPLIT_DELAY") {
                ticks.toFloat() shouldBe (ReactorManTuning.CHAIN_SPLIT_DELAY / STEP plusOrMinus 1f)
            }
            ball.existenceState.liveAfterUpdate shouldBe false
            val shots = smallBalls()
            shots.size shouldBe ReactorManTuning.NORMAL.chainSplitCount

            val toPlayer = Vector2(rig.playerBody.getCenter()).sub(shots[0].body.getCenter()).angleDeg()
            val angles = shots.map { it.body.physics.velocity.angleDeg() }
            withClue("angles=$angles, toPlayer=$toPlayer") {
                angles.minOf { angleDiff(it, toPlayer) } shouldBe (0f plusOrMinus 1f)
                angles.maxOf { angleDiff(it, toPlayer) } shouldBe
                    (ReactorManTuning.NORMAL.chainSplitSpreadDeg plusOrMinus 1f)
            }
            shots.forEach {
                it.body.physics.gravityOn shouldBe false
                it.body.physics.velocity.len() shouldBe (ReactorManTuning.CHAIN_SPLIT_SPEED * T plusOrMinus 0.01f)
            }
        }

        it("splits into 5 shots in hard mode") {
            rig.services.gameState.setDifficultyMode(DifficultyMode.HARD)
            rig.startFight()
            rig.toPhase2()
            runToGroundThrow()
            rig.ticksUntil(2f) { smallBalls().isNotEmpty() } shouldBe true
            smallBalls().size shouldBe ReactorManTuning.HARD.chainSplitCount
        }

        it("does not split when the ball hits first") {
            rig.startFight()
            rig.toPhase2()
            val ball = runToGroundThrow()
            ball.explodeAndDie()
            val updatables = ball.getComponent(UpdatablesComponent::class)!!.updatables
            repeat((1f / STEP).toInt()) { updatables.values().forEach { it.update(STEP) } }
            rig.processSpawns()
            smallBalls().size shouldBe 0
        }

        it("does not split the phase 1 throw that the hit ending phase 1 lands in; the throws after the flash split") {
            rig.startFight()
            rig.ticksUntil(3f) { rig.animKey == "charge" } shouldBe true
            rig.toPhase2()
            val ball = runToGroundThrow()
            withClue("no split before the phase flash") {
                rig.ticksUntil(15f, each = { smallBalls().size shouldBe 0 }) { rig.animKey == "phase_flash" } shouldBe true
            }
            ball.existenceState.liveAfterUpdate shouldBe true
            withClue("the first phase 2 ground throw splits") {
                rig.ticksUntil(15f) { smallBalls().isNotEmpty() } shouldBe true
            }
            smallBalls().size shouldBe ReactorManTuning.NORMAL.chainSplitCount
        }

        it("does not split in phase 1") {
            rig.startFight()
            runToGroundThrow()
            rig.ticksUntil(1f) { false }
            smallBalls().size shouldBe 0
        }
    }
})
