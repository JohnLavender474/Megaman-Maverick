package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2

/** [LEVEL]: straight across at Mega Man's height. [DIVE]: a diagonal from the upper corner to the ground under him. */
enum class WilyMechRamKind { LEVEL, DIVE }

/**
 * The course of one ram of a phase 3 fist, in art px ([WilyMechFistMotion]): where the fist lines up, and the place
 * that it flies to in a straight line. A level course ([lockLevel]) is never higher than [MIN_CENTER_Y], well under a
 * fist that moved away, and never lower than the low punch lane, whose fist clears the floor bumps. A dive ([lockDive])
 * crosses the room downward, and is under the moved-away fist of the other side before it reaches it.
 */
class WilyMechFistRam {

    companion object {
        /** The tell: the fist follows Mega Man, then holds with its aim locked. The same in both modes. */
        const val LINE_UP_DUR = 0.8f
        const val HOLD_DUR = 0.4f

        /** Tiles per second. */
        const val LINE_UP_SPEED = 11f
        const val SPEED = 14f
        const val SPEED_HARD = 17f

        /** How long a ram sticks in the wall or the ground when another ram follows, and after the last one. */
        const val STUCK_DUR_BETWEEN_RAMS = 0.4f
        const val STUCK_DUR = 0.7f

        private const val MIN_CENTER_Y = 112.5f

        /**
         * The least art px that a dive goes sideways, so that it never falls straight down as a slam does. It still
         * hits the nearest place where Mega Man can be when a ram starts (44 art px from the fist's rest place).
         */
        private const val MIN_DIVE_X = 48f
    }

    var kind = WilyMechRamKind.LEVEL
        private set

    private val end = Vector2()

    fun start(kind: WilyMechRamKind) {
        this.kind = kind
    }

    /** Where the fist of [side] waits with Mega Man's center at art y [playerY]. */
    fun lineUpPlace(side: WilyMechSide, playerY: Float, out: Vector2): Vector2 = when (kind) {
        WilyMechRamKind.LEVEL -> out.set(
            WilyMechFistMotion.mirrorX(
                x = WilyMechFistMotion.REST_X,
                side = side
            ),
            courseY(playerY)
        )

        WilyMechRamKind.DIVE -> out.set(
            WilyMechFistMotion.mirrorX(
                x = WilyMechFistMotion.MOVE_AWAY_X,
                side = side
            ),
            WilyMechFistMotion.MOVE_AWAY_Y
        )
    }

    /** Fixes a level course for the fist of [side] at [from]: straight into the far wall. */
    fun lockLevel(side: WilyMechSide, from: Vector2) {
        val lane = if (from.y + WilyMechFistMotion.FIST_SHORT / 2f > WilyMechFistMotion.HIGH_LANE_BOTTOM_Y)
            WilyMechFistLane.LOW else WilyMechFistLane.HIGH
        end.set(
            WilyMechFistMotion.mirrorX(
                x = WilyMechFistMotion.stuckCenterX(lane),
                side = side
            ),
            from.y
        )
    }

    /**
     * The art x where a dive of the fist of [side] from [fromX] lands: Mega Man's [playerX], at least [MIN_DIVE_X] away
     * from the fist's own wall and with the fist inside the far wall.
     */
    fun diveLandingX(side: WilyMechSide, fromX: Float, playerX: Float) =
        if (side == WilyMechSide.LEFT) MathUtils.clamp(playerX, fromX + MIN_DIVE_X, WilyMechFistMotion.SLAM_MAX_X)
        else MathUtils.clamp(playerX, WilyMechFistMotion.SLAM_MIN_X, fromX - MIN_DIVE_X)

    /** Fixes a dive to [landingX] ([diveLandingX]), into the ground whose top is at art y [groundTop]. */
    fun lockDive(landingX: Float, groundTop: Float) {
        end.set(landingX, WilyMechFistMotion.slamStuckCenterY(groundTop))
    }

    /** Moves [position] along the course by [step] art px; true when it is in the wall or the ground. */
    fun advance(position: Vector2, step: Float) = WilyMechFistMotion.stepToward(
        position = position,
        targetX = end.x,
        targetY = end.y,
        step = step
    )

    private fun courseY(playerY: Float) = MathUtils.clamp(
        MathUtils.round(playerY).toFloat(),
        MIN_CENTER_Y,
        WilyMechFistMotion.LOW_LANE_BOTTOM_Y - WilyMechFistMotion.FIST_SHORT / 2f
    )
}
