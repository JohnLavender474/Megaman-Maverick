package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2

/**
 * A surface that a `WilyMechElectricOrb` hits, and the pillar that grows out of it: its direction in game space (y up),
 * and the turn of the strips, which are drawn for the floor.
 */
enum class WilyMechElectricSurface(val growsX: Float, val growsY: Float, val rotation: Float) {
    FLOOR(growsX = 0f, growsY = 1f, rotation = 0f),
    CEILING(growsX = 0f, growsY = -1f, rotation = 180f),
    LEFT_WALL(growsX = 1f, growsY = 0f, rotation = -90f),
    RIGHT_WALL(growsX = -1f, growsY = 0f, rotation = 90f)
}

/**
 * Where the electric orbs of the phase 3 mouth hit, in art px of the room ([WilyMechPose]). The room is flat in phase 3,
 * so a pillar runs from the floor to the ceiling or from wall to wall.
 *
 * Mega Man down low gets a pillar out of the floor at his place, then one across the room over his head. High on a wall
 * he gets the one across at his height, then one down that wall out of the ceiling.
 */
object WilyMechElectricAim {

    const val CEILING_Y = 16f
    const val FLOOR_Y = WilyMechFistMotion.FLOOR_Y
    const val HEIGHT = FLOOR_Y - CEILING_Y

    const val WIDTH = WilyMechFistMotion.FAR_WALL_X - WilyMechFistMotion.NEAR_WALL_X

    /** Half of the drawn pillar; its damager is a little narrower (`WilyMechElectricOrb`). */
    private const val HALF_THICKNESS = 23f

    /** The center of a Mega Man at the top of a jump from the floor is at 140: over this, he is on a wall. */
    private const val HIGH_PLAYER_Y = 136f

    /**
     * The lowest pillar across the room ends 5 art px over the head of a standing Mega Man (184), so standing still is
     * always safe under it. A jump from the floor cannot clear a pillar this thick, so none comes lower.
     */
    private const val LOWEST_ACROSS_Y = 156f
    private const val HIGHEST_ACROSS_Y = CEILING_Y + HALF_THICKNESS

    /** A pillar beside a wall touches it, or leaves this much room: three times Mega Man's width. */
    private const val MIN_LANE = 48f

    /** @param orb the index of the electric orb in its attack: the direction of the pillars alternates. */
    fun surface(playerX: Float, playerY: Float, orb: Int): WilyMechElectricSurface {
        val isHighUp = playerY < HIGH_PLAYER_Y
        val goesAcross = isHighUp == (orb % 2 == 0)
        return when {
            goesAcross && playerX < WilyMechPose.BODY_CELL_WIDTH / 2f -> WilyMechElectricSurface.LEFT_WALL
            goesAcross -> WilyMechElectricSurface.RIGHT_WALL
            isHighUp -> WilyMechElectricSurface.CEILING
            else -> WilyMechElectricSurface.FLOOR
        }
    }

    /** The point of [surface] that the orb hits, on whole art px. */
    fun hitPoint(surface: WilyMechElectricSurface, playerX: Float, playerY: Float, out: Vector2): Vector2 {
        val acrossY = Math.round(playerY.coerceIn(HIGHEST_ACROSS_Y, LOWEST_ACROSS_Y)).toFloat()
        return when (surface) {
            WilyMechElectricSurface.FLOOR -> out.set(pillarX(playerX), FLOOR_Y)
            WilyMechElectricSurface.CEILING -> out.set(pillarX(playerX), CEILING_Y)
            WilyMechElectricSurface.LEFT_WALL -> out.set(WilyMechFistMotion.NEAR_WALL_X, acrossY)
            WilyMechElectricSurface.RIGHT_WALL -> out.set(WilyMechFistMotion.FAR_WALL_X, acrossY)
        }
    }

    /** On Mega Man, but never with a gap to a wall that is too narrow to dodge a pellet in. */
    private fun pillarX(playerX: Float): Float {
        val first = WilyMechFistMotion.NEAR_WALL_X + HALF_THICKNESS
        val last = WilyMechFistMotion.FAR_WALL_X - HALF_THICKNESS
        return when {
            playerX < first + MIN_LANE / 2f -> first
            playerX > last - MIN_LANE / 2f -> last
            else -> Math.round(playerX.coerceIn(first + MIN_LANE, last - MIN_LANE)).toFloat()
        }
    }
}
