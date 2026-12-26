package com.megaman.maverick.game.entities.hazards

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.T
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.WilyFinalBossRig
import com.megaman.maverick.game.entities.bosses.wilyfinalboss.fixturesOf
import com.megaman.maverick.game.world.body.FixtureType
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

private const val BEAM_X = 8f * T
private const val BEAM_TOP = 13f * T
private const val MAX_LENGTH = 12f * T

/** Inside the beam (16 game px to each side of its center), away from its middle and its edges. */
private const val PROBE_OFFSET = 8f

class WilyDeathPlaneLazorTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    beforeEach {
        rig = WilyFinalBossRig()
        rig.spawnBoss()
    }

    afterEach { rig.dispose() }

    fun ground(x: Float, topY: Float) = GameRectangle(
        x = x,
        y = topY - T,
        width = BEAM_X,
        height = T
    )

    fun beam(vararg grounds: GameRectangle): WilyDeathPlaneLazor {
        val lazor = MegaEntityFactory.fetch(WilyDeathPlaneLazor::class)!!
        lazor.spawn(
            props(
                ConstKeys.OWNER pairTo rig.boss,
                ConstKeys.GROUND pairTo Array(grounds)
            )
        ) shouldBe true
        rig.processSpawns()
        lazor.aim(
            x = BEAM_X,
            topY = BEAM_TOP
        )
        lazor.on = true
        return lazor
    }

    fun damageAt(lazor: WilyDeathPlaneLazor, x: Float): List<GameRectangle> {
        lazor.body.preProcess()
        return fixturesOf(
            entity = lazor,
            type = FixtureType.DAMAGER
        ).map { it.getShape().getBoundingRectangle(GameRectangle()) }.filter { x >= it.getX() && x <= it.getMaxX() }
    }

    it("hurts from the nozzle down to the ground under each half of the beam, on both levels of a step") {
        val lazor = beam(
            ground(
                x = 0f,
                topY = T
            ),
            ground(
                x = BEAM_X,
                topY = 4f * T
            ),
            ground(
                x = 0f,
                topY = BEAM_TOP + 2f * T
            )
        )
        for ((x, footY) in listOf(BEAM_X - PROBE_OFFSET to T, BEAM_X + PROBE_OFFSET to 4f * T)) {
            val strip = damageAt(
                lazor = lazor,
                x = x
            ).single()
            strip.getY() shouldBe footY
            strip.getMaxY() shouldBe BEAM_TOP
        }
        damageAt(
            lazor = lazor,
            x = BEAM_X + T
        ).shouldBeEmpty()
    }

    it("reaches 12 tiles down over a pit, and hurts nobody while it is off") {
        val lazor = beam()
        damageAt(
            lazor = lazor,
            x = BEAM_X
        ).single().getHeight() shouldBe (MAX_LENGTH plusOrMinus 0.01f)
        lazor.on = false
        damageAt(
            lazor = lazor,
            x = BEAM_X
        ).shouldBeEmpty()
    }
})
