package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase2ConstVals
import com.megaman.maverick.game.entities.hazards.WilyCapsuleTentacle
import com.megaman.maverick.game.entities.special.WavyTentacleOfJoints.TentacleState
import com.megaman.maverick.game.world.body.BodySense
import com.megaman.maverick.game.world.body.setBodySense
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.floats.shouldBeGreaterThanOrEqual
import io.kotest.matchers.floats.shouldBeLessThan
import io.kotest.matchers.floats.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import kotlin.math.abs

/** The grounds of the real room over its floor (tiles: left, right, top): the two bumps and the wall steps. */
private val BUMPS_AND_STEPS = arrayOf(
    floatArrayOf(4f, 6f, 2f),
    floatArrayOf(10f, 12f, 2f),
    floatArrayOf(0f, 1f, 3f),
    floatArrayOf(15f, 16f, 3f)
)

private val STAB_STATES = setOf("LUNGE", "PIN")
/** The tip flows out of its bite at the speed of the stab, so it runs on past it by up to this much (tiles). */
private const val BITE_OVERRUN = 0.15f
private const val FLOOR_CENTER_Y = 1.75f

/** The height of Mega Man's center at the aim lock of a stab in the air: a jump off the floor. */
private const val AIR_CENTER_Y = 5.5f

private fun groundTopAt(x: Float) =
    maxOf(1f, BUMPS_AND_STEPS.filter { x >= it[0] && x <= it[1] }.maxOfOrNull { it[2] } ?: 1f)

private fun lashRig(hardMode: Boolean) = WilyFinalBossRig(
    hardMode = hardMode,
    editSpawnProps = { props ->
        BUMPS_AND_STEPS.forEachIndexed { i, ground ->
            props.put(
                key = "lazor_ground_${i + 2}",
                value = RectangleMapObject(ground[0] * T, 0f, (ground[1] - ground[0]) * T, ground[2] * T)
            )
        }
    }
)

/** Puts Mega Man's center at ([x], [centerY]) (tiles) and sets whether he stands. */
private fun WilyFinalBossRig.putMegaman(x: Float, centerY: Float, grounded: Boolean) {
    val body = players[0].body
    body.setCenter(
        x = x * T,
        y = centerY * T
    )
    body.setBodySense(
        bodySense = BodySense.FEET_ON_GROUND,
        value = grounded
    )
}

private fun tipOf(claw: WilyCapsuleTentacle) = claw.getTarget(Vector2())!!.scl(1f / T)

private class CurlRecord(val stab: Vector2, val leftClaw: Boolean, val lash: List<Vector2>, val after: List<Vector2>)

/**
 * Runs phase 2 with Mega Man at ([x], [aimCenterY]) until a claw stabs, puts him at ([x], [lashCenterY]) from the
 * stab on, and follows the claw through its lash and for 1 s after it.
 */
private fun recordCurl(
    rig: WilyFinalBossRig,
    x: Float,
    aimCenterY: Float,
    aimGrounded: Boolean,
    lashCenterY: Float
): CurlRecord {
    rig.toPhase2()
    rig.landPlayers()
    rig.putMegaman(
        x = x,
        centerY = aimCenterY,
        grounded = aimGrounded
    )
    rig.ticksUntil(120f) { rig.phase2State in STAB_STATES } shouldBe true
    rig.putMegaman(
        x = x,
        centerY = lashCenterY,
        grounded = lashCenterY == FLOOR_CENTER_Y
    )
    rig.ticksUntil(10f) { rig.claws().any { it.lashing } } shouldBe true
    val claw = rig.claws().first { it.lashing }
    val stab = tipOf(claw)
    val lash = ArrayList<Vector2>()
    rig.ticksUntil(4f) {
        if (claw.lashing) lash.add(tipOf(claw))
        !claw.lashing
    } shouldBe true
    claw.getTentacleState() shouldBe TentacleState.RETURNING
    val after = ArrayList<Vector2>()
    after.add(lash.last())
    rig.ticksUntil(1f) {
        after.add(tipOf(claw))
        false
    }
    val leftClaw = claw.getAnchor(Vector2())!!.x < rig.boss.body.getCenter(Vector2()).x
    return CurlRecord(
        stab = stab,
        leftClaw = leftClaw,
        lash = lash,
        after = after
    )
}

private fun checkOverGround(record: CurlRecord) {
    for (tip in record.lash + record.after) withClue("tip $tip") {
        tip.y shouldBeGreaterThanOrEqual groundTopAt(tip.x) + 0.75f - 0.01f
    }
}

class WilyFinalBossPhase2LashCurlTest : DescribeSpec({

    lateinit var rig: WilyFinalBossRig

    afterEach { rig.dispose() }

    for (hardMode in listOf(false, true)) for (x in listOf(5f, 11f)) {
        val lashSpeed = if (hardMode) Phase2ConstVals.CLAW_LASH_SPEED_HARD else Phase2ConstVals.CLAW_LASH_SPEED
        val side = if (x < 8f) "left" else "right"

        it("curls the $side claw up when Mega Man is above its stab in the air (hard=$hardMode)") {
            rig = lashRig(hardMode)
            val record = recordCurl(
                rig = rig,
                x = x,
                aimCenterY = AIR_CENTER_Y,
                aimGrounded = false,
                lashCenterY = AIR_CENTER_Y + 2f
            )
            record.leftClaw shouldBe (x < 8f)
            record.stab.y shouldBe (AIR_CENTER_Y plusOrMinus 0.2f)
            record.lash.minOf { it.y } shouldBeGreaterThanOrEqual record.stab.y - BITE_OVERRUN
            record.lash.last().y shouldBeGreaterThan record.stab.y + 0.9f
            checkOverGround(record)
        }

        it("curls the $side claw down when Mega Man is below its stab in the air, over the ground and 2 tiles off him, and brings it home smoothly (hard=$hardMode)") {
            rig = lashRig(hardMode)
            val record = recordCurl(
                rig = rig,
                x = x,
                aimCenterY = AIR_CENTER_Y,
                aimGrounded = false,
                lashCenterY = FLOOR_CENTER_Y
            )
            record.leftClaw shouldBe (x < 8f)
            record.stab.y shouldBe (AIR_CENTER_Y plusOrMinus 0.2f)
            record.lash.minOf { it.y } shouldBeLessThan record.stab.y - 1.4f
            checkOverGround(record)
            for (tip in record.lash) withClue("tip $tip") {
                if (tip.y < record.stab.y - BITE_OVERRUN) abs(tip.x - x) shouldBeGreaterThanOrEqual 2f - 0.01f
            }
            for (i in 1 until record.after.size) withClue("return frame $i") {
                record.after[i].dst(record.after[i - 1]) / STEP shouldBeLessThanOrEqual 2f * lashSpeed + 0.1f
            }
        }

        it("curls the $side claw up from a floor stab (hard=$hardMode)") {
            rig = lashRig(hardMode)
            val record = recordCurl(
                rig = rig,
                x = x,
                aimCenterY = FLOOR_CENTER_Y,
                aimGrounded = true,
                lashCenterY = FLOOR_CENTER_Y
            )
            record.stab.y shouldBeLessThan 2f
            record.lash.last().y shouldBeGreaterThan record.stab.y + 1.5f
        }
    }
})
