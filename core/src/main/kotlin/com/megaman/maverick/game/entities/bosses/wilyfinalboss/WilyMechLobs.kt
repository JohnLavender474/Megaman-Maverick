package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import kotlin.math.abs
import kotlin.math.sign
import kotlin.math.sqrt

/**
 * Where the lobbed burst orbs of the phase 3 mouth touch the floor and the walls, in art px from the room's top left, and
 * the arc that takes them there. The orbs are `WilyMechBurstOrb`.
 */
object WilyMechLobs {

    /** The first landings are between these: clear of the walls at 4 and 252. */
    const val MIN_X = 20f
    const val MAX_X = 236f

    /** The two orbs of a pair land at least this far apart. */
    private const val PAIR_MIN_DISTANCE = 96f

    /** The first landing of every orb of a walk, from the wall where it starts. */
    private const val WALK_START_X = 26f

    /**
     * The heights at which an orb meets a wall: its arc passes under a fist that has moved away (art y 63).
     */
    private const val WALL_MIN_Y = 84f
    private const val WALL_MAX_Y = 110f

    /** How far from the big orb its two orbs land. */
    private const val SPLIT_DISTANCE = 64f

    private const val MIDDLE_X = (MIN_X + MAX_X) / 2f
    private const val RIGHT_WALL_X = WilyMechFistMotion.FAR_WALL_X
    private const val LEFT_WALL_X = WilyMechFistMotion.NEAR_WALL_X

    /** The first orb of a pair lands on Mega Man, the second one on the other side of the room. */
    fun pairX(playerX: Float, isSecondOrb: Boolean): Float {
        val aimed = playerX.coerceIn(MIN_X, MAX_X)
        if (!isSecondOrb) return aimed
        val mirrored = 2f * MIDDLE_X - aimed
        return when {
            abs(mirrored - aimed) >= PAIR_MIN_DISTANCE -> mirrored
            aimed <= MIDDLE_X -> aimed + PAIR_MIN_DISTANCE
            else -> aimed - PAIR_MIN_DISTANCE
        }
    }

    /** Every orb of a walk lands and bounces in the same places, so the gaps between them stay where they are. */
    fun walkX(fromLeft: Boolean) = if (fromLeft) LEFT_WALL_X + WALK_START_X else RIGHT_WALL_X - WALK_START_X

    /** The center x of an orb of [radius] at the left or the right wall. */
    fun wallX(atLeftWall: Boolean, radius: Float) = if (atLeftWall) LEFT_WALL_X + radius else RIGHT_WALL_X - radius

    /** The height at which the orbs meet the walls: that of Mega Man at the shot, as far as the arc can go. */
    fun wallY(playerY: Float) = playerY.coerceIn(WALL_MIN_Y, WALL_MAX_Y)

    /** An orb that lands at [x] bounces on to the farther wall. */
    fun bouncesRight(x: Float) = x <= MIDDLE_X

    /** The x of an orb of [radius] that would be at [x] if there were no walls: they reflect it. */
    fun reflectedX(x: Float, radius: Float): Float {
        val min = wallX(
            atLeftWall = true,
            radius = radius
        )
        val max = wallX(
            atLeftWall = false,
            radius = radius
        )
        return when {
            x < min -> 2f * min - x
            x > max -> 2f * max - x
            else -> x
        }
    }

    /** The two orbs of a big orb at [x] land on both sides of it; near a wall, both on the open side. */
    fun splitX(x: Float, isSecondOrb: Boolean): Float {
        val left = x - SPLIT_DISTANCE
        val right = x + SPLIT_DISTANCE
        return when {
            left < MIN_X -> if (isSecondOrb) right + SPLIT_DISTANCE else right
            right > MAX_X -> if (isSecondOrb) left - SPLIT_DISTANCE else left
            else -> if (isSecondOrb) right else left
        }
    }

    /**
     * [landingX], or a place at least [clearance] from [playerX] on the same side of [fromX]: short of Mega Man where
     * there is space, else past him.
     */
    fun clearLandingX(fromX: Float, landingX: Float, playerX: Float, clearance: Float): Float {
        if (abs(landingX - playerX) >= clearance) return landingX
        val side = sign(landingX - fromX)
        val short = playerX - side * clearance
        return if ((short - fromX) * side >= 0f) short else playerX + side * clearance
    }

    /** [rise], or as much of it as fits under the ceiling for an orb of [radius] that starts at the art [y]. */
    fun riseUnderCeiling(rise: Float, y: Float, radius: Float) =
        minOf(rise, y - radius - WilyMechElectricAim.CEILING_Y).coerceAtLeast(0f)

    /** The seconds of an [arc] that rises [rise] and comes down [dy] up under [gravity]. */
    fun arcDuration(dy: Float, rise: Float, gravity: Float) =
        (sqrt(2f * rise) + sqrt(2f * (rise - dy))) / sqrt(gravity)

    /**
     * Puts into [velocity] the launch that rises [rise] and comes down [dx] to the side and [dy] up after [duration]
     * seconds; returns the downward acceleration of that arc.
     */
    fun arc(dx: Float, dy: Float, rise: Float, duration: Float, velocity: Vector2): Float {
        val root = (sqrt(2f * rise) + sqrt(2f * (rise - dy))) / duration
        val gravity = root * root
        velocity.set(dx / duration, sqrt(2f * gravity * rise))
        return gravity
    }
}
