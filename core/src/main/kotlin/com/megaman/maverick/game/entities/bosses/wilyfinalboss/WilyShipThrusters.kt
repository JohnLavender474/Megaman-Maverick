package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.utils.Array
import kotlin.math.sqrt

/** What the Wily ship (phase 1) does, as far as its thruster flames care. The boss maps its states to these. */
enum class WilyShipThrusterCase {
    /** Front pose, no beams: hover, missiles, the pauses of the lazor attack. */
    HOVER,

    /** Front pose while the lazor beams are on. */
    LAZOR_BEAMS_ON,

    /** Tilt pose, standing still before a fly-by starts. */
    FLY_BY_PRE_LAUNCH,

    /** Tilt pose, braking at the end of a fly-in: from the boss's retro lead before the slow-down to the target. */
    FLY_IN_RETRO,

    /** Side pose (fly_by, open_hatch): fly-by, fly-in cruise, bomb run. */
    SIDE_FLIGHT,

    /** Phase transition, exploding in place (front pose). */
    TRANSITION_INIT,

    /** Phase transition, flying up out of the room (front pose). */
    TRANSITION_FLY_UP,

    /** Swoop, fly-out, the transition pause: no flames. */
    NO_FLAMES
}

/** A flame strip of 2 frames. The pivot is the nozzle pixel (col, row) of the unflipped frame. */
enum class WilyShipFlameStrip(
    val key: String,
    val frameWidth: Int,
    val frameHeight: Int,
    val pivotCol: Int,
    val pivotRow: Int
) {
    /** Points down. */
    DOWN("down", 16, 32, 7, 0),

    /** Points +x (right); flipped, it points -x. */
    SIDE("side", 32, 16, 0, 7)
}

enum class WilyShipFlameTier(val key: String) { S("s"), M("m"), L("l") }

/**
 * The flame of one pod, in the 256 px ship frame as drawn (after the ship's flip): [anchorX] / [anchorY] is the art
 * pixel (y down) where the strip's nozzle pixel ([pivotCol], [pivotRow], also after [flipX]) goes.
 */
class WilyShipThrusterFlame {

    var visible = false
        private set
    var strip = WilyShipFlameStrip.DOWN
        private set
    var tier = WilyShipFlameTier.S
        private set
    var flipX = false
        private set
    var anchorX = 0
        private set
    var anchorY = 0
        private set
    var pivotCol = 0
        private set
    var pivotRow = 0
        private set

    val animKey: String
        get() = WilyShipThrusters.animKey(strip, tier)

    internal fun hide() {
        visible = false
    }

    /** [artFlipX] flips the strip in the unflipped ship frame; [shipFlipX] then mirrors the whole frame. */
    internal fun show(
        strip: WilyShipFlameStrip,
        tier: WilyShipFlameTier,
        artAnchorX: Int,
        artAnchorY: Int,
        artFlipX: Boolean,
        shipFlipX: Boolean
    ) {
        visible = true
        this.strip = strip
        this.tier = tier
        flipX = artFlipX != shipFlipX
        anchorX = if (shipFlipX) WilyShipThrusters.ART_FRAME_PX - 1 - artAnchorX else artAnchorX
        anchorY = artAnchorY
        pivotCol = if (flipX) strip.frameWidth - 1 - strip.pivotCol else strip.pivotCol
        pivotRow = strip.pivotRow
    }
}

/**
 * Chooses the thruster flames of the Wily ship (phase 1, item 077j step 5): for each pod, hidden or a strip, a tier, a
 * flip and an anchor. Pure: it reads only its inputs. The unflipped ship art faces left (moves left); a flipped ship
 * moves right, and its anchors mirror. [leftPod] and [rightPod] are the pods of the unflipped art.
 */
class WilyShipThrusters {

    companion object {
        const val ART_FRAME_PX = 256
        const val FRAME_COUNT = 2
        const val FRAME_DUR = 0.05f
        const val TIER_M_MIN_SPEED = 3f
        const val TIER_L_MIN_SPEED = 12f

        private const val FRONT_LEFT_X = 64
        private const val FRONT_LEFT_Y = 163
        private const val FRONT_RIGHT_X = 191
        private const val FRONT_RIGHT_Y = 163
        private const val TILT_LEFT_X = 68
        private const val TILT_LEFT_Y = 168
        private const val TILT_RIGHT_X = 194
        private const val TILT_RIGHT_Y = 154
        private const val RETRO_LEFT_X = 54
        private const val RETRO_LEFT_Y = 166
        private const val RETRO_RIGHT_X = 206
        private const val RETRO_RIGHT_Y = 153
        private const val REAR_X = 190
        private const val REAR_Y = 150

        private val ANIM_KEYS = Array<String>().also { keys ->
            for (strip in WilyShipFlameStrip.entries) for (tier in WilyShipFlameTier.entries)
                keys.add("phase_1/thruster_${strip.key}_${tier.key}")
        }

        /** The atlas region and animation key of a strip and tier, for example `phase_1/thruster_down_s`. */
        fun animKey(strip: WilyShipFlameStrip, tier: WilyShipFlameTier): String =
            ANIM_KEYS[strip.ordinal * WilyShipFlameTier.entries.size + tier.ordinal]

        fun tierFor(speed: Float) = when {
            speed < TIER_M_MIN_SPEED -> WilyShipFlameTier.S
            speed < TIER_L_MIN_SPEED -> WilyShipFlameTier.M
            else -> WilyShipFlameTier.L
        }
    }

    val leftPod = WilyShipThrusterFlame()
    val rightPod = WilyShipThrusterFlame()

    /**
     * @param velocityX the ship velocity in tiles/s; frozen and several states set it to 0, so the gates come first.
     * @param shipHidden the hull is hidden this frame (damage blink, a delay before a state, off-room); the boss
     *  computes it with the same function as the hull sprite.
     */
    fun select(
        case: WilyShipThrusterCase,
        velocityX: Float,
        velocityY: Float,
        shipFlipX: Boolean,
        frozen: Boolean,
        inPhase1: Boolean,
        shipHidden: Boolean
    ) {
        leftPod.hide()
        rightPod.hide()
        if (!inPhase1 || frozen || shipHidden) return

        val speed = sqrt(velocityX * velocityX + velocityY * velocityY)
        when (case) {
            WilyShipThrusterCase.HOVER, WilyShipThrusterCase.TRANSITION_INIT ->
                frontDown(WilyShipFlameTier.S, shipFlipX)

            WilyShipThrusterCase.LAZOR_BEAMS_ON -> frontDown(WilyShipFlameTier.M, shipFlipX)
            WilyShipThrusterCase.TRANSITION_FLY_UP -> frontDown(WilyShipFlameTier.L, shipFlipX)
            WilyShipThrusterCase.FLY_BY_PRE_LAUNCH -> {
                leftPod.down(WilyShipFlameTier.M, TILT_LEFT_X, TILT_LEFT_Y, shipFlipX)
                rightPod.down(WilyShipFlameTier.M, TILT_RIGHT_X, TILT_RIGHT_Y, shipFlipX)
            }

            WilyShipThrusterCase.FLY_IN_RETRO -> {
                val tier = tierFor(speed)
                val artVelocityX = if (shipFlipX) -velocityX else velocityX
                if (artVelocityX > 0f) {
                    rightPod.side(tier, RETRO_RIGHT_X, RETRO_RIGHT_Y, pointsLeftInArt = false, shipFlipX = shipFlipX)
                    leftPod.down(WilyShipFlameTier.S, TILT_LEFT_X, TILT_LEFT_Y, shipFlipX)
                } else {
                    leftPod.side(tier, RETRO_LEFT_X, RETRO_LEFT_Y, pointsLeftInArt = true, shipFlipX = shipFlipX)
                    rightPod.down(WilyShipFlameTier.S, TILT_RIGHT_X, TILT_RIGHT_Y, shipFlipX)
                }
            }

            WilyShipThrusterCase.SIDE_FLIGHT -> if (speed > 0f)
                rightPod.side(tierFor(speed), REAR_X, REAR_Y, pointsLeftInArt = false, shipFlipX = shipFlipX)

            WilyShipThrusterCase.NO_FLAMES -> {}
        }
    }

    private fun frontDown(tier: WilyShipFlameTier, shipFlipX: Boolean) {
        leftPod.down(tier, FRONT_LEFT_X, FRONT_LEFT_Y, shipFlipX)
        rightPod.down(tier, FRONT_RIGHT_X, FRONT_RIGHT_Y, shipFlipX)
    }

    private fun WilyShipThrusterFlame.down(tier: WilyShipFlameTier, x: Int, y: Int, shipFlipX: Boolean) =
        show(WilyShipFlameStrip.DOWN, tier, x, y, artFlipX = false, shipFlipX = shipFlipX)

    private fun WilyShipThrusterFlame.side(
        tier: WilyShipFlameTier,
        x: Int,
        y: Int,
        pointsLeftInArt: Boolean,
        shipFlipX: Boolean
    ) = show(WilyShipFlameStrip.SIDE, tier, x, y, artFlipX = pointsLeftInArt, shipFlipX = shipFlipX)
}
