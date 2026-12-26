package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.entities.special.WavyTentacleOfJoints.TentacleState
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

/** The offset (tiles) of a claw's anchor from the hull center. */
private const val ANCHOR_X = 1.5f
private const val ANCHOR_Y = -1.5f

/**
 * Keeps Mega Man in the air [below] tiles under the anchor of the claw on [side] until a claw stabs, and returns
 * whether that claw lashes before it is idle again.
 */
private fun lashesAfterStab(rig: WilyFinalBossRig, side: Float, below: Float): Boolean {
    rig.toPhase2()
    val player = rig.players[0].body
    player.setBodySense(
        bodySense = BodySense.FEET_ON_GROUND,
        value = false
    )
    val claw = { rig.claws()[if (side < 0f) 0 else 1] }
    rig.ticksUntil(120f) {
        val hull = rig.boss.body.getCenter(Vector2())
        player.setCenter(
            x = hull.x + side * ANCHOR_X * T,
            y = hull.y + (ANCHOR_Y - below) * T
        )
        rig.phase2State == "LUNGE" && claw().getTentacleState() == TentacleState.LUNGING
    } shouldBe true
    var lashed = false
    rig.ticksUntil(8f) {
        if (claw().lashing) lashed = true
        claw().isIdle()
    } shouldBe true
    return lashed
}

class WilyFinalBossPhase2ShortStabTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    for (hardMode in listOf(false, true)) for (side in floatArrayOf(-1f, 1f)) {
        val name = if (side < 0f) "left" else "right"

        it("brings the $name claw home with no lash after a stab that ends 1.2 tiles under its anchor (hard=$hardMode)") {
            rig = WilyFinalBossRig(hardMode = hardMode)
            lashesAfterStab(
                rig = rig,
                side = side,
                below = 1.2f
            ) shouldBe false
        }

        it("lashes the $name claw after a stab that ends 4 tiles under its anchor (hard=$hardMode)") {
            rig = WilyFinalBossRig(hardMode = hardMode)
            lashesAfterStab(
                rig = rig,
                side = side,
                below = 4f
            ) shouldBe true
        }

        it("brings the $name claw out of a platform rider's space with no jump after its stab there (hard=$hardMode)") {
            rig = WilyFinalBossRig(hardMode = hardMode)
            rig.toPhase2()
            rig.landPlayers()
            rig.players[0].body.setCenter(
                x = (if (side < 0f) 3f else 13f) * T,
                y = 7.75f * T
            )
            val claw = rig.claws()[if (side < 0f) 0 else 1]
            var stabs = 0
            var wasLunging = false
            var last = claw.getTarget(Vector2())!!
            rig.ticksUntil(90f) {
                // The slingshot's claw shots are not stabs, and faster (WilyFinalBossPhase2SlingshotTest).
                val otherMove = rig.phase2State == "SLINGSHOT"
                val lunging = !otherMove && claw.getTentacleState() == TentacleState.LUNGING
                if (wasLunging && !lunging) stabs++
                wasLunging = lunging
                val tip = claw.getTarget(Vector2())!!
                if (!lunging && !otherMove) withClue("tip ${tip.x / T}, ${tip.y / T} at ${rig.tickIndex} in ${rig.phase2State}") {
                    tip.dst(last) / T / STEP shouldBeLessThanOrEqual 24f
                }
                last = tip
                false
            }
            stabs shouldBeGreaterThan 3
        }
    }
})
