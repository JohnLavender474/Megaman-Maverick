package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import kotlin.math.abs

/** One foot of the claw walk, in game px: where the claw's center plants, and where it hangs before that. */
class WilyCapsuleWalkSpot {

    val plant = Vector2()

    /** The unit direction from the claw into its surface: down for the floor, level for a wall. */
    val direction = Vector2(0f, -1f)
    val hang = Vector2()

    val onWall: Boolean
        get() = direction.x != 0f

    fun set(other: WilyCapsuleWalkSpot) {
        plant.set(other.plant)
        direction.set(other.direction)
        hang.set(other.hang)
    }

    fun reset() {
        plant.setZero()
        direction.set(0f, -1f)
        hang.setZero()
    }
}

/**
 * Where the feet of the phase 2 claw walk go, in game px; the sizes here are in tiles. The walk starts with a claw on
 * each side wall; then the claws in turn come down on Mega Man, on the grounds of the room (the floor, its bumps), or
 * on the wall beside him when he is on it or on its step. The hull hangs level over the lowest floor, between the feet.
 * The left foot stays left of the right one, and only the left claw goes to the left wall.
 */
object WilyCapsuleWalkGait {

    /** Two floor feet stand at least this far apart: Mega Man fits between a planted foot and the coming stamp. */
    const val MIN_FOOT_GAP = 3.5f
    const val MAX_FOOT_GAP = 9f

    /** A floor foot stays this far from each side of the room: its sole is beside the wall step (1 tile wide). */
    const val FLOOR_FOOT_SIDE_GAP = 2f

    /** A claw that starts on the floor, as Mega Man is at its wall, plants this far from that wall, clear of him. */
    const val START_FLOOR_FOOT_SIDE_GAP = 4.5f

    /** Half the width of the claw's sole, which the plant art draws on its bottom row. */
    const val SOLE_HALF_WIDTH = 1f

    /** The claw's center above its floor when planted: the plant art puts the soles on its bottom row. */
    const val PLANT_HEIGHT = 1f

    /** The claw's center above its floor while it hangs over Mega Man before a stamp: 1 tile over his head. */
    const val HANG_HEIGHT = 3.5f

    /**
     * The claw's center from the side of the room, planted on the wall and before that stamp. The two stay under 3.25
     * tiles apart: a claw that plants from farther off comes in on a curve (`WilyCapsuleTentacle.planHeldMove`).
     */
    const val WALL_PLANT_SIDE_GAP = 1.25f
    const val WALL_HANG_SIDE_GAP = 4.4f

    /**
     * The wall foot's center above the lowest floor: over the wall step (2 tiles high), where it hits who stands on the
     * step and passes over who stands on the floor, up to where its arm still passes under the platforms.
     */
    const val WALL_MIN_HEIGHT = 3.25f
    const val WALL_MAX_HEIGHT = 4.25f

    /** Mega Man is at a wall with his center this near to it and his feet this far above the lowest floor. */
    const val AT_WALL_MAX_GAP = 1.4f
    const val AT_WALL_MIN_FEET_HEIGHT = 1.5f

    /** A floor stamp this near to Mega Man in x can still reach him. */
    const val FLOOR_REACH = 1f

    /** The hull center above the lowest floor; the hull bottom (2 tiles below it) is 1 tile over Mega Man's head. */
    const val HULL_HEIGHT = 4.5f

    /** As [HULL_HEIGHT] with the bottom barrel of hard mode on: Mega Man stands under it. */
    const val HULL_HEIGHT_OVER_BARREL = 5.25f

    /** The hull center stays this far from each side: a Mega Man on the wall step or the wall is clear of the hull. */
    const val HULL_SIDE_GAP = 5.5f

    /** The top of the lowest ground: the floor that the hull walks over. */
    fun baseFloorY(grounds: Array<GameRectangle>): Float {
        var lowest = Float.MAX_VALUE
        for (i in 0 until grounds.size) lowest = minOf(lowest, grounds[i].getMaxY())
        return lowest
    }

    /** The top of the highest ground under a sole centered on [x], [halfWidth] (tiles) to each side. */
    fun floorTopAt(x: Float, grounds: Array<GameRectangle>, halfWidth: Float = SOLE_HALF_WIDTH): Float {
        val soleLeft = x - halfWidth * ConstVals.PPM
        val soleRight = x + halfWidth * ConstVals.PPM
        var top = -Float.MAX_VALUE
        for (i in 0 until grounds.size) {
            val ground = grounds[i]
            if (ground.getX() < soleRight && ground.getMaxX() > soleLeft) top = maxOf(top, ground.getMaxY())
        }
        if (top == -Float.MAX_VALUE) throw IllegalStateException("WilyCapsuleWalkGait: no ground under x=$x")
        return top
    }

    /** Whether Mega Man stands on the wall step, or is on or beside the wall above it. */
    fun atWall(leftWall: Boolean, megaman: GameRectangle, grounds: Array<GameRectangle>, room: GameRectangle): Boolean {
        val x = megaman.getX() + megaman.getWidth() / 2f
        val gap = if (leftWall) x - room.getX() else room.getMaxX() - x
        return gap <= AT_WALL_MAX_GAP * ConstVals.PPM &&
            megaman.getY() >= baseFloorY(grounds) + AT_WALL_MIN_FEET_HEIGHT * ConstVals.PPM
    }

    /** Sets [out] to a floor foot at [x], kept off the wall steps. */
    fun floorSpot(x: Float, grounds: Array<GameRectangle>, room: GameRectangle, out: WilyCapsuleWalkSpot) {
        val footX = clampFloorX(x = x, room = room)
        val floorY = floorTopAt(footX, grounds)
        out.plant.set(footX, floorY + PLANT_HEIGHT * ConstVals.PPM)
        out.direction.set(0f, -1f)
        out.hang.set(footX, floorY + HANG_HEIGHT * ConstVals.PPM)
    }

    /** Sets [out] to a foot on a side wall at [y], kept between the wall step and the platforms. */
    fun wallSpot(
        leftWall: Boolean,
        y: Float,
        grounds: Array<GameRectangle>,
        room: GameRectangle,
        out: WilyCapsuleWalkSpot
    ) {
        val floorY = baseFloorY(grounds)
        val footY = y.coerceIn(floorY + WALL_MIN_HEIGHT * ConstVals.PPM, floorY + WALL_MAX_HEIGHT * ConstVals.PPM)
        val wallX = if (leftWall) room.getX() else room.getMaxX()
        val inward = if (leftWall) 1f else -1f
        out.plant.set(wallX + inward * WALL_PLANT_SIDE_GAP * ConstVals.PPM, footY)
        out.direction.set(-inward, 0f)
        out.hang.set(wallX + inward * WALL_HANG_SIDE_GAP * ConstVals.PPM, footY)
    }

    /** Where a claw plants as the walk starts: low on its wall, or on the floor when Mega Man is at that wall. */
    fun startSpot(
        leftFoot: Boolean,
        megaman: GameRectangle,
        grounds: Array<GameRectangle>,
        room: GameRectangle,
        out: WilyCapsuleWalkSpot
    ) {
        val sideGap = START_FLOOR_FOOT_SIDE_GAP * ConstVals.PPM
        if (atWall(leftWall = leftFoot, megaman = megaman, grounds = grounds, room = room)) floorSpot(
            x = if (leftFoot) room.getX() + sideGap else room.getMaxX() - sideGap,
            grounds = grounds,
            room = room,
            out = out
        ) else wallSpot(
            leftWall = leftFoot,
            y = room.getY(),
            grounds = grounds,
            room = room,
            out = out
        )
    }

    /**
     * Where the stepping foot goes for Mega Man's place now: its wall at his height when he is at that wall, else the
     * floor under him, as near as the gap from the [other] foot lets it. The [last] step goes to its wall when no floor
     * stamp of it can reach him.
     */
    fun stepSpot(
        leftFoot: Boolean,
        other: WilyCapsuleWalkSpot,
        last: Boolean,
        megaman: GameRectangle,
        grounds: Array<GameRectangle>,
        room: GameRectangle,
        out: WilyCapsuleWalkSpot
    ) {
        val megamanX = megaman.getX() + megaman.getWidth() / 2f
        val footX = stepTargetX(
            leftFoot = leftFoot,
            other = other,
            megamanX = megamanX,
            room = room
        )
        val outOfReach = abs(footX - megamanX) > FLOOR_REACH * ConstVals.PPM
        val toWall = (last && outOfReach) ||
            atWall(leftWall = leftFoot, megaman = megaman, grounds = grounds, room = room)
        if (toWall) wallSpot(
            leftWall = leftFoot,
            y = megaman.getY() + megaman.getHeight() / 2f,
            grounds = grounds,
            room = room,
            out = out
        ) else floorSpot(
            x = footX,
            grounds = grounds,
            room = room,
            out = out
        )
    }

    /**
     * Mega Man's x, kept within the gap rules from the [other] foot and off the wall steps. A foot on a wall counts as
     * one on the floor beside it for the least gap, and sets no most gap: its arm hangs over Mega Man's head.
     */
    private fun stepTargetX(
        leftFoot: Boolean,
        other: WilyCapsuleWalkSpot,
        megamanX: Float,
        room: GameRectangle
    ): Float {
        val otherX = clampFloorX(x = other.plant.x, room = room)
        val nearest = MIN_FOOT_GAP * ConstVals.PPM
        val farthest = if (other.onWall) room.getWidth() else MAX_FOOT_GAP * ConstVals.PPM
        val x = if (leftFoot) maxOf(otherX - farthest, minOf(megamanX, otherX - nearest))
        else minOf(otherX + farthest, maxOf(megamanX, otherX + nearest))
        return clampFloorX(x = x, room = room)
    }

    private fun clampFloorX(x: Float, room: GameRectangle): Float {
        val gap = FLOOR_FOOT_SIDE_GAP * ConstVals.PPM
        return x.coerceIn(room.getX() + gap, room.getMaxX() - gap)
    }

    /** The hull x over the middle of the feet, kept off the sides of the room. */
    fun hullX(left: WilyCapsuleWalkSpot, right: WilyCapsuleWalkSpot, room: GameRectangle): Float {
        val gap = HULL_SIDE_GAP * ConstVals.PPM
        return ((left.plant.x + right.plant.x) / 2f).coerceIn(room.getX() + gap, room.getMaxX() - gap)
    }

    /**
     * The hull x while a claw hangs before a wall stamp: at the room's center or past it, so that the claw is well out
     * on its wall's side of the hull and points at the wall.
     */
    fun leanBackX(leftWall: Boolean, hullX: Float, room: GameRectangle): Float {
        val centerX = room.getX() + room.getWidth() / 2f
        return if (leftWall) maxOf(centerX, hullX) else minOf(centerX, hullX)
    }
}
