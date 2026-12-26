package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

private const val LAST_ART_PX = WilyShipThrusters.ART_FRAME_PX - 1
private val HEAD_CASES = listOf(WilyShipThrusterCase.HEAD_HOVER, WilyShipThrusterCase.HEAD_BOOST)

/** The expected flame of one pod: strip, tier, flip and the art anchor and pivot as drawn. */
private data class Flame(
    val strip: WilyShipFlameStrip,
    val tier: WilyShipFlameTier,
    val flipX: Boolean,
    val anchorX: Int,
    val anchorY: Int,
    val pivotCol: Int,
    val pivotRow: Int
)

private fun WilyShipThrusterFlame.read(): Flame? =
    if (visible) Flame(
        strip = strip,
        tier = tier,
        flipX = flipX,
        anchorX = anchorX,
        anchorY = anchorY,
        pivotCol = pivotCol,
        pivotRow = pivotRow
    ) else null

private fun down(tier: WilyShipFlameTier, x: Int, y: Int, flipX: Boolean = false) =
    Flame(
        strip = WilyShipFlameStrip.DOWN,
        tier = tier,
        flipX = flipX,
        anchorX = x,
        anchorY = y,
        pivotCol = if (flipX) 8 else 7,
        pivotRow = 0
    )

private fun side(tier: WilyShipFlameTier, x: Int, y: Int, flipX: Boolean) =
    Flame(
        strip = WilyShipFlameStrip.SIDE,
        tier = tier,
        flipX = flipX,
        anchorX = x,
        anchorY = y,
        pivotCol = if (flipX) 31 else 0,
        pivotRow = 7
    )

private fun WilyShipThrusters.selectFor(
    case: WilyShipThrusterCase,
    velocityX: Float = 0f,
    velocityY: Float = 0f,
    shipFlipX: Boolean = false,
    frozen: Boolean = false,
    inPhase1: Boolean = true,
    shipHidden: Boolean = false
): Pair<Flame?, Flame?> {
    select(
        case = case,
        velocityX = velocityX,
        velocityY = velocityY,
        shipFlipX = shipFlipX,
        frozen = frozen,
        inPhase1 = inPhase1,
        shipHidden = shipHidden
    )
    return leftPod.read() to rightPod.read()
}

class WilyShipThrustersTest : DescribeSpec({

    val S = WilyShipFlameTier.S
    val M = WilyShipFlameTier.M
    val L = WilyShipFlameTier.L

    describe("the mapping table") {
        it("front pose: hover S, beams on M, transition explode S and fly-up L, both pods down") {
            val thrusters = WilyShipThrusters()
            thrusters.selectFor(WilyShipThrusterCase.HOVER) shouldBe (down(S, 64, 163) to down(S, 191, 163))
            thrusters.selectFor(WilyShipThrusterCase.LAZOR_BEAMS_ON) shouldBe (down(M, 64, 163) to down(M, 191, 163))
            thrusters.selectFor(WilyShipThrusterCase.TRANSITION_INIT) shouldBe (down(S, 64, 163) to down(S, 191, 163))
            thrusters.selectFor(
                case = WilyShipThrusterCase.TRANSITION_FLY_UP,
                velocityY = 16f
            ) shouldBe
                (down(L, 64, 163) to down(L, 191, 163))
        }

        it("the front pose tier does not follow the speed") {
            val thrusters = WilyShipThrusters()
            thrusters.selectFor(
                case = WilyShipThrusterCase.HOVER,
                velocityX = 20f
            ) shouldBe (down(S, 64, 163) to down(S, 191, 163))
            thrusters.selectFor(WilyShipThrusterCase.LAZOR_BEAMS_ON) shouldBe (down(M, 64, 163) to down(M, 191, 163))
        }

        it("fly-by pre-launch: both pods down M at the tilt nozzles") {
            WilyShipThrusters().selectFor(WilyShipThrusterCase.FLY_BY_PRE_LAUNCH) shouldBe
                (down(M, 68, 168) to down(M, 194, 154))
        }

        it("side flight: one rear flame pointing backward, the second sprite hidden") {
            WilyShipThrusters().selectFor(
                case = WilyShipThrusterCase.SIDE_FLIGHT,
                velocityX = -20f
            ) shouldBe
                (null to side(L, 190, 150, flipX = false))
        }

        it("fly-in retro moving left: the leading left pod fires a retro pointing left, the right pod down S") {
            WilyShipThrusters().selectFor(
                case = WilyShipThrusterCase.FLY_IN_RETRO,
                velocityX = -5f
            ) shouldBe
                (side(M, 54, 166, flipX = true) to down(S, 194, 154))
        }

        it("fly-in retro moving right with an unflipped ship: the right pod leads, retro pointing right") {
            WilyShipThrusters().selectFor(
                case = WilyShipThrusterCase.FLY_IN_RETRO,
                velocityX = 5f
            ) shouldBe
                (down(S, 68, 168) to side(M, 206, 153, flipX = false))
        }

        it("fly-in retro: the retro tier follows the speed, L to S") {
            val thrusters = WilyShipThrusters()
            listOf(24f to L, 18f to L, 15f to L, 6f to M, 1f to S, 0f to S).forEach { (speed, tier) ->
                withClue("speed $speed") {
                    thrusters.selectFor(
                        case = WilyShipThrusterCase.FLY_IN_RETRO,
                        velocityX = -speed
                    ).first shouldBe
                        side(tier, 54, 166, flipX = true)
                }
            }
        }
    }

    describe("tiers") {
        it("S below 3 tiles/s, M from 3, L from 12") {
            WilyShipThrusters.tierFor(0f) shouldBe S
            WilyShipThrusters.tierFor(2.99f) shouldBe S
            WilyShipThrusters.tierFor(3f) shouldBe M
            WilyShipThrusters.tierFor(11.99f) shouldBe M
            WilyShipThrusters.tierFor(12f) shouldBe L
        }

        it("side flight takes its tier from the speed of both axes") {
            val thrusters = WilyShipThrusters()
            thrusters.selectFor(
                case = WilyShipThrusterCase.SIDE_FLIGHT,
                velocityX = -2.99f
            ).second!!.tier shouldBe S
            thrusters.selectFor(
                case = WilyShipThrusterCase.SIDE_FLIGHT,
                velocityX = -3f
            ).second!!.tier shouldBe M
            thrusters.selectFor(
                case = WilyShipThrusterCase.SIDE_FLIGHT,
                velocityX = -11.99f
            ).second!!.tier shouldBe M
            thrusters.selectFor(
                case = WilyShipThrusterCase.SIDE_FLIGHT,
                velocityX = -12f
            ).second!!.tier shouldBe L
            thrusters.selectFor(
                case = WilyShipThrusterCase.SIDE_FLIGHT,
                velocityX = -8f,
                velocityY = 10f
            ).second!!.tier shouldBe L
        }
    }

    describe("flip") {
        it("mirrors the anchor x (255 - x) and the pivot col (w - 1 - c) of a down flame") {
            WilyShipThrusters().selectFor(
                case = WilyShipThrusterCase.HOVER,
                shipFlipX = true
            ) shouldBe
                (down(S, LAST_ART_PX - 64, 163, flipX = true) to down(S, LAST_ART_PX - 191, 163, flipX = true))
        }

        it("turns the rear flame to point left on a ship that moves right") {
            WilyShipThrusters().selectFor(
                case = WilyShipThrusterCase.SIDE_FLIGHT,
                velocityX = 20f,
                shipFlipX = true
            ) shouldBe
                (null to side(L, LAST_ART_PX - 190, 150, flipX = true))
        }

        it("fly-in retro on a flipped ship moving right: the mirrored left pod leads, retro pointing right") {
            WilyShipThrusters().selectFor(
                case = WilyShipThrusterCase.FLY_IN_RETRO,
                velocityX = 5f,
                shipFlipX = true
            ) shouldBe
                (side(M, LAST_ART_PX - 54, 166, flipX = false) to down(S, LAST_ART_PX - 194, 154, flipX = true))
        }
    }

    describe("hidden") {
        it("hides both pods when frozen, out of phase 1, the ship hidden, or no flames, whatever the speed") {
            val thrusters = WilyShipThrusters()
            WilyShipThrusterCase.entries.forEach { case ->
                withClue("$case frozen") {
                    thrusters.selectFor(
                        case = case,
                        velocityX = 20f,
                        frozen = true
                    ) shouldBe (null to null)
                }
                if (case !in HEAD_CASES) withClue("$case out of phase 1") {
                    thrusters.selectFor(
                        case = case,
                        velocityX = 20f,
                        inPhase1 = false
                    ) shouldBe (null to null)
                }
                withClue("$case ship hidden") {
                    thrusters.selectFor(
                        case = case,
                        velocityX = 20f,
                        shipHidden = true
                    ) shouldBe (null to null)
                }
            }
            thrusters.selectFor(
                case = WilyShipThrusterCase.NO_FLAMES,
                velocityX = 20f
            ) shouldBe (null to null)
        }

        it("shows both flames under the phase 3 head in its sortie, out of phase 1 too") {
            val thrusters = WilyShipThrusters()
            for (case in HEAD_CASES) withClue(case) {
                val (left, right) = thrusters.selectFor(
                    case = case,
                    inPhase1 = false
                )
                (left != null && right != null) shouldBe true
            }
        }

        it("hides side flight while the ship stands still (bomb run wait, fly-by done)") {
            WilyShipThrusters().selectFor(WilyShipThrusterCase.SIDE_FLIGHT) shouldBe (null to null)
        }
    }

    describe("anim keys") {
        it("name the atlas region of the strip and tier") {
            WilyShipThrusters.animKey(
                strip = WilyShipFlameStrip.DOWN,
                tier = S
            ) shouldBe "phase_1/thruster_down_s"
            WilyShipThrusters.animKey(
                strip = WilyShipFlameStrip.DOWN,
                tier = L
            ) shouldBe "phase_1/thruster_down_l"
            WilyShipThrusters.animKey(
                strip = WilyShipFlameStrip.SIDE,
                tier = M
            ) shouldBe "phase_1/thruster_side_m"
        }
    }
})
