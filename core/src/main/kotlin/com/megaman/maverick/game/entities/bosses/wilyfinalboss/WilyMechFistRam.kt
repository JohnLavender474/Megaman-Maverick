package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import kotlin.math.abs

/** [LEVEL]: straight across at Mega Man's height. [DIVE]: from the upper corner down to him, then level to the wall. */
enum class WilyMechRamKind { LEVEL, DIVE }

/**
 * The course of one ram of a phase 3 fist, in art px ([WilyMechFistMotion]): where the fist lines up, and after [lock]
 * the points that it flies through. No course flies higher than the bottom of a fist that moved away, so the far fist
 * is always out of the way; no course flies lower than the low punch lane, whose fist clears the floor bumps.
 */
class WilyMechFistRam {

    companion object {
        /** The tell: the fist follows Mega Man, then holds with its aim locked. The same in both modes. */
        const val LINE_UP_DUR = 0.8f
        const val HOLD_DUR = 0.4f

        /** Tiles per second. */
        const val LINE_UP_SPEED = 8f
        const val SPEED = 14f
        const val SPEED_HARD = 17f

        /** How long a ram sticks in the wall when another ram follows, and after the last one. */
        const val STUCK_DUR_BETWEEN_RAMS = 0.4f
        const val STUCK_DUR = 1f

        private const val MIN_CENTER_Y = WilyMechFistMotion.MOVE_AWAY_Y + WilyMechFistMotion.FIST_SHORT

        /** The least art px that a dive goes sideways, so that it never falls straight down as a slam does. */
        private const val MIN_DIVE_X = 64f
    }

    var kind = WilyMechRamKind.LEVEL
        private set

    private val aim = Vector2()
    private val end = Vector2()
    private var aimReached = false

    fun start(kind: WilyMechRamKind) {
        this.kind = kind
        aimReached = false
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

    /** Fixes the course of the fist of [side] at [from], with Mega Man's center at ([playerX], [playerY]). */
    fun lock(side: WilyMechSide, from: Vector2, playerX: Float, playerY: Float) {
        val y = if (kind == WilyMechRamKind.LEVEL) from.y else courseY(playerY)
        val lane = if (y + WilyMechFistMotion.FIST_SHORT / 2f > WilyMechFistMotion.HIGH_LANE_BOTTOM_Y)
            WilyMechFistLane.LOW else WilyMechFistLane.HIGH
        end.set(
            WilyMechFistMotion.mirrorX(
                x = WilyMechFistMotion.stuckCenterX(lane),
                side = side
            ),
            y
        )
        if (kind == WilyMechRamKind.LEVEL) {
            aim.set(end)
            return
        }
        val toWall = abs(end.x - from.x)
        val across = MathUtils.clamp(abs(playerX - from.x), MIN_DIVE_X, toWall)
        aim.set(from.x + if (side == WilyMechSide.LEFT) across else -across, y)
    }

    /** Moves [position] along the course by [step] art px; true when it is in the far wall. */
    fun advance(position: Vector2, step: Float): Boolean {
        val target = if (aimReached) end else aim
        val arrived = WilyMechFistMotion.stepToward(
            position = position,
            targetX = target.x,
            targetY = target.y,
            step = step
        )
        if (!arrived) return false
        aimReached = true
        return position.epsilonEquals(end)
    }

    private fun courseY(playerY: Float) = MathUtils.clamp(
        MathUtils.round(playerY).toFloat(),
        MIN_CENTER_Y,
        WilyMechFistMotion.LOW_LANE_BOTTOM_Y - WilyMechFistMotion.FIST_SHORT / 2f
    )
}
