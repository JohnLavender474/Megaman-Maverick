package com.megaman.maverick.game.entities.bosses.reactormonkey

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.entities.EntityExistenceState
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.projectiles.ReactorMonkeyBall
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

class ReactorMonkeyBallTest : DescribeSpec({

    lateinit var rig: ReactorMonkeyRig
    lateinit var ball: ReactorMonkeyBall

    beforeEach {
        rig = ReactorMonkeyRig()
        rig.startFight()
        ball = MegaEntityFactory.fetch(ReactorMonkeyBall::class)!!
        ball.spawn(props(ConstKeys.OWNER pairTo rig.boss, ConstKeys.POSITION pairTo Vector2(4f * T, 10f * T)))
        rig.processSpawns()
    }

    afterEach { rig.dispose() }

    fun damager(): Fixture {
        ball.body.preProcess()
        return ball.body.fixtures[FixtureType.DAMAGER].first() as Fixture
    }

    fun radius() = (damager().rawShape as GameCircle).getRadius()

    it("hurts with its 1.75-tile circle before it explodes") {
        damager().isActive() shouldBe true
        radius() shouldBe (1.75f * T plusOrMinus 0.01f)
    }

    it("sets the explosion damager radius from the explode cell, and turns it off at cell 7") {
        ball.explodeAndDie()
        val radii = listOf(1.9f, 2.1f, 2.3f, 2.65f, 2.9f, 2.95f, 3f)
        var ticks = 0
        for (cell in 0 until 8) {
            val target = ((cell + 0.5f) * 0.05f / STEP).toInt()
            while (ticks < target) {
                rig.tick()
                ticks++
            }
            withClue("cell $cell at tick $ticks") {
                if (cell < 7) {
                    damager().isActive() shouldBe true
                    radius() shouldBe (radii[cell] * T plusOrMinus 0.01f)
                } else damager().isActive() shouldBe false
            }
        }
        rig.ticks(0.05f)
        ball.existenceState shouldBe EntityExistenceState.UNSPAWNED
    }

    it("explodes with no damage when it explodes harmless") {
        ball.explodeHarmless()
        damager().isActive() shouldBe false
        rig.ticks(0.1f)
        damager().isActive() shouldBe false
        ball.hidden shouldBe false
    }

    it("shows a held ball when it explodes") {
        ball.hidden = true
        ball.explodeAndDie()
        ball.hidden shouldBe false
    }
})
