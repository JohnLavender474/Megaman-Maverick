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
 * Where the feet of the phase 2 claw walk go, in game px; the sizes here are in tiles. The capsule backs off to the side
 * of the room far from Mega Man (one claw on that wall, the other on the floor near it), then a claw reaches out from
 * there and comes down on him: on the grounds of the room (the floor, its bumps), or on the wall beside him when he is
 * on it or on its step. The hull hangs level over the lowest floor. The left foot stays left of the right one, and only
 * the left claw goes to the left wall.
 */
object WilyCapsuleWalkGait {

    /** Two floor feet stand at least this far apart: Mega Man fits between a planted foot and the coming stamp. */
    const val MIN_FOOT_GAP = 3.5f

    /** As [MIN_FOOT_GAP] beside a foot on the wall, whose claw is over Mega Man's head. */
    const val MIN_WALL_FOOT_GAP = 1.5f
    const val MAX_FOOT_GAP = 9f

    /** A floor foot stays this far from each side of the room: its sole is beside the wall step (1 tile wide). */
    const val FLOOR_FOOT_SIDE_GAP = 2f

    /** The floor foot of a back-off plants this far from the wall that the other claw holds. */
    const val BACK_OFF_FOOT_SIDE_GAP = 5.5f

    /** The floor foot of a back-off, which has no tell, keeps this far from Mega Man in x. */
    const val BACK_OFF_CLEARANCE = 3f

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
    const val AT_WALL_MAX_GAP = 1.55f
    const val AT_WALL_MIN_FEET_HEIGHT = 1.5f

    /** Mega Man's half width for the ground under him: a little less than his body, so that a wall beside him is none. */
    const val MEGAMAN_HALF_WIDTH = 0.45f

    /** In an attack the hull stays at most this far from the stamping foot, on the side its claw reaches from. */
    const val ATTACK_HULL_REACH = 2f

    /** The hull center above the lowest floor: the hull is over the head of a Mega Man on a floor bump. */
    const val HULL_HEIGHT = 5.25f

    /** As [HULL_HEIGHT] with the bottom barrel of hard mode on: he stands on a bump under it. */
    const val HULL_HEIGHT_OVER_BARREL = 6.25f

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
        val footX = clampFloorX(
            x = x,
            room = room
        )
        val floorY = floorTopAt(
            x = footX,
            grounds = grounds
        )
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

    /** Where a claw plants in a back-off to the left or right wall: that wall's claw on it, the other one on the floor. */
    fun backOffSpot(
        leftFoot: Boolean,
        toLeftWall: Boolean,
        megaman: GameRectangle,
        grounds: Array<GameRectangle>,
        room: GameRectangle,
        out: WilyCapsuleWalkSpot
    ) {
        if (leftFoot == toLeftWall) {
            wallSpot(
                leftWall = leftFoot,
                y = room.getY(),
                grounds = grounds,
                room = room,
                out = out
            )
            return
        }
        val sideGap = BACK_OFF_FOOT_SIDE_GAP * ConstVals.PPM
        val clearance = BACK_OFF_CLEARANCE * ConstVals.PPM
        val megamanX = centerX(megaman)
        val restX = if (toLeftWall) room.getX() + sideGap else room.getMaxX() - sideGap
        val footX = when {
            abs(restX - megamanX) >= clearance -> restX
            toLeftWall -> megamanX + clearance
            else -> megamanX - clearance
        }
        floorSpot(
            x = footX,
            grounds = grounds,
            room = room,
            out = out
        )
    }

    /** Whether an attack starts with the left claw: the claw of Mega Man's wall, else the one that lands nearer him. */
    fun attacksWithLeftClaw(
        left: WilyCapsuleWalkSpot,
        right: WilyCapsuleWalkSpot,
        megaman: GameRectangle,
        grounds: Array<GameRectangle>,
        room: GameRectangle
    ): Boolean {
        if (atWall(
            leftWall = true,
            megaman = megaman,
            grounds = grounds,
            room = room
        )) return true
        if (atWall(
            leftWall = false,
            megaman = megaman,
            grounds = grounds,
            room = room
        )) return false
        val megamanX = centerX(megaman)
        val leftX = stampX(
            leftFoot = true,
            other = right,
            megaman = megaman,
            grounds = grounds,
            room = room
        )
        val rightX = stampX(
            leftFoot = false,
            other = left,
            megaman = megaman,
            grounds = grounds,
            room = room
        )
        return abs(leftX - megamanX) <= abs(rightX - megamanX)
    }

    /**
     * Where the stamping foot goes for Mega Man's place now: its wall at his height when he is at that wall, else the
     * floor that he is over, as near as the gap from the [other] foot lets it.
     */
    fun stampSpot(
        leftFoot: Boolean,
        other: WilyCapsuleWalkSpot,
        megaman: GameRectangle,
        grounds: Array<GameRectangle>,
        room: GameRectangle,
        out: WilyCapsuleWalkSpot
    ) {
        if (atWall(
            leftWall = leftFoot,
            megaman = megaman,
            grounds = grounds,
            room = room
        )) wallSpot(
            leftWall = leftFoot,
            y = megaman.getY() + megaman.getHeight() / 2f,
            grounds = grounds,
            room = room,
            out = out
        ) else floorSpot(
            x = stampX(
                leftFoot = leftFoot,
                other = other,
                megaman = megaman,
                grounds = grounds,
                room = room
            ),
            grounds = grounds,
            room = room,
            out = out
        )
    }

    /**
     * Mega Man's x beside the bump next to him, kept within the gap rules from the [other] foot and off the wall steps.
     * A foot on a wall sets no most gap: its arm hangs over Mega Man's head.
     */
    private fun stampX(
        leftFoot: Boolean,
        other: WilyCapsuleWalkSpot,
        megaman: GameRectangle,
        grounds: Array<GameRectangle>,
        room: GameRectangle
    ): Float {
        val otherX = clampFloorX(
            x = other.plant.x,
            room = room
        )
        val nearest = (if (other.onWall) MIN_WALL_FOOT_GAP else MIN_FOOT_GAP) * ConstVals.PPM
        val farthest = if (other.onWall) room.getWidth() else MAX_FOOT_GAP * ConstVals.PPM
        val targetX = besideHigherGround(
            megaman = megaman,
            grounds = grounds,
            room = room
        )
        val x = if (leftFoot) maxOf(otherX - farthest, minOf(targetX, otherX - nearest))
        else minOf(otherX + farthest, maxOf(targetX, otherX + nearest))
        return clampFloorX(
            x = x,
            room = room
        )
    }

    /**
     * Mega Man's x, moved off each bump that is higher than the ground under him: a sole that overlaps the bump would
     * plant on its top, over the head of a Mega Man who ducks beside it.
     */
    private fun besideHigherGround(
        megaman: GameRectangle,
        grounds: Array<GameRectangle>,
        room: GameRectangle
    ): Float {
        val megamanX = centerX(megaman)
        val groundTop = floorTopAt(
            x = megamanX,
            grounds = grounds,
            halfWidth = MEGAMAN_HALF_WIDTH
        )
        val sole = SOLE_HALF_WIDTH * ConstVals.PPM
        var x = clampFloorX(
            x = megamanX,
            room = room
        )
        for (i in 0 until grounds.size) {
            val ground = grounds[i]
            if (ground.getMaxY() <= groundTop || ground.getX() >= x + sole || ground.getMaxX() <= x - sole) continue
            x = if (megamanX < ground.getX() + ground.getWidth() / 2f) ground.getX() - sole else ground.getMaxX() + sole
        }
        return x
    }

    private fun centerX(megaman: GameRectangle) = megaman.getX() + megaman.getWidth() / 2f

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
     * The hull x of an attack whose [stamping] foot comes down by Mega Man: over the middle of the feet, or nearer to
     * that foot, so that a long arm does not lie low over the floor. Before a wall stamp it is the room's center, so that
     * the claw is well out on its wall's side of the hull and points at the wall.
     */
    fun attackHullX(
        leftFoot: Boolean,
        stamping: WilyCapsuleWalkSpot,
        other: WilyCapsuleWalkSpot,
        room: GameRectangle
    ): Float {
        if (stamping.onWall) return room.getX() + room.getWidth() / 2f
        val reach = ATTACK_HULL_REACH * ConstVals.PPM
        val middle = (stamping.plant.x + other.plant.x) / 2f
        val gap = HULL_SIDE_GAP * ConstVals.PPM
        val x = if (leftFoot) minOf(middle, stamping.plant.x + reach) else maxOf(middle, stamping.plant.x - reach)
        return x.coerceIn(room.getX() + gap, room.getMaxX() - gap)
    }
}
