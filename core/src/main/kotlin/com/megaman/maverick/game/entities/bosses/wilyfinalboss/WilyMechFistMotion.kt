package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals

/** The side of the mech that a fist belongs to: the left fist rests on the left wall, knuckles to the right. */
enum class WilyMechSide { LEFT, RIGHT }

/**
 * The heights a punch flies at: the low lane is ducked, or its top is jumped on ([WilyMechFistTop]); the high lane is
 * passed under, and its top is jumped on from a bump or a wall step.
 */
enum class WilyMechFistLane { LOW, HIGH }

/** The fist's art: knuckles inward ([SIDE], `fist/`) or knuckles down for a slam ([DOWN], `fist_down/`). */
enum class WilyMechFistPose { SIDE, DOWN }

/**
 * The places of a phase 3 fist, as the center of the fist in art px of the standing mech ([WilyMechPose]: NES px from
 * the room's top left, y down). The tables are for the left fist; the right fist mirrors x ([mirrorX]). A side fist is
 * 56 x 45 art px at (4, 1) of its 64 x 48 cell, so its center is the same in the flipped cell of the right fist; a down
 * fist is 45 x 56 at (1, 4) of its 48 x 64 cell, never flipped.
 */
object WilyMechFistMotion {

    const val SIDE_CELL_WIDTH = 64
    const val SIDE_CELL_HEIGHT = 48
    const val DOWN_CELL_WIDTH = 48
    const val DOWN_CELL_HEIGHT = 64

    /** The fist's long and short sides in art px. */
    const val FIST_LONG = 56
    const val FIST_SHORT = 45

    /** The fist's center from its cell's top left, per pose. */
    const val SIDE_CENTER_IN_CELL_X = 32f
    const val SIDE_CENTER_IN_CELL_Y = 23.5f
    const val DOWN_CENTER_IN_CELL_X = 23.5f
    const val DOWN_CENTER_IN_CELL_Y = 32f

    /** The rest place: the cell at (2, 127), on the wall step, covering the wall from y 128 to 173. */
    const val REST_X = 2f + SIDE_CENTER_IN_CELL_X
    const val REST_Y = 127f + SIDE_CENTER_IN_CELL_Y

    /**
     * Where a resting fist moves to, up and out: a punch from the other side has the whole wall, and Mega Man can climb
     * the wall beside it (26 art px free) and shoot at the open head under it (its bottom is at art y 63).
     */
    const val MOVE_AWAY_X = 26f + SIDE_CENTER_IN_CELL_X
    const val MOVE_AWAY_Y = 17f + SIDE_CENTER_IN_CELL_Y

    /**
     * The fist's bottom per lane: the high lane on the wall step (3 tiles up), the low lane 1 art px under the top of
     * the bumps, so that its lowest art row is flush with them and with a crouched Mega Man on the floor (art y 192).
     * The damager ends [WilyMechFistTop.DAMAGER_BOTTOM_TRIM] higher, so he ducks it with 2 art px to spare. The top
     * line of a low fist is at art y 149, 59 over the floor: 3 more than his jump, inside the catch of the top.
     */
    const val HIGH_LANE_BOTTOM_Y = 176f
    const val LOW_LANE_BOTTOM_Y = 193f

    /** The art px of the knuckles that the wall or the floor covers on a stuck fist (`stuck_wall`, `stuck_floor`). */
    const val STUCK_DEPTH = 10f

    /** The wall that a left fist's punch hits: the right wall at 15.75 tiles, or for the low lane the wall step. */
    const val FAR_WALL_X = 252f
    const val FAR_WALL_STEP_X = 240f

    /** A slamming fist tracks Mega Man with its bottom 7 tiles over the room's bottom, between the walls. */
    const val SLAM_TRACK_BOTTOM_Y = 112f
    const val SLAM_MIN_X = 4f + FIST_SHORT / 2f
    const val SLAM_MAX_X = FAR_WALL_X - FIST_SHORT / 2f

    /**
     * A slam sticks in the highest ground within this many art px of the fist's center, to each side (not under its
     * whole width, owner, 2026-12-22): Mega Man crouched beside a wall step (x 24 to 38, mirrored on the right) is under
     * the fist and hit, which is not so if the step set the floor. The center reaches [SLAM_MIN_X] at the least, so the
     * wall steps never count; a bump counts from 8 px of its edge, and the rest of the fist's width is drawn behind the
     * tiles.
     */
    const val SLAM_GROUND_PROBE = 8f

    fun mirrorX(x: Float, side: WilyMechSide) =
        if (side == WilyMechSide.LEFT) x else WilyMechPose.BODY_CELL_WIDTH - x

    /** The center y of a side fist that flies on [lane]. */
    fun laneCenterY(lane: WilyMechFistLane) = when (lane) {
        WilyMechFistLane.HIGH -> HIGH_LANE_BOTTOM_Y
        WilyMechFistLane.LOW -> LOW_LANE_BOTTOM_Y
    } - FIST_SHORT / 2f

    /** The center x of a left fist stuck in the far wall on [lane]: the wall covers [STUCK_DEPTH] px of it. */
    fun stuckCenterX(lane: WilyMechFistLane) =
        (if (lane == WilyMechFistLane.LOW) FAR_WALL_STEP_X else FAR_WALL_X) + STUCK_DEPTH - FIST_LONG / 2f

    /** The center y of a down fist that tracks Mega Man before a slam. */
    fun slamTrackCenterY() = SLAM_TRACK_BOTTOM_Y - FIST_LONG / 2f

    /** The center y of a down fist stuck in a floor whose top is at art y [floorTop]. */
    fun slamStuckCenterY(floorTop: Float) = floorTop + STUCK_DEPTH - FIST_LONG / 2f

    /** The game px of the art point ([artX], [artY]) of the standing mech, for the boss [room]. */
    fun toGame(room: GameRectangle, artX: Float, artY: Float, out: Vector2): Vector2 {
        val px = ConstVals.GAME_PX_PER_NES_PX
        return out.set(room.getX() + artX * px, room.getMaxY() - artY * px)
    }

    /** The art x (from the room's left) of the game x [gameX], for the boss [room]. */
    fun toArtX(room: GameRectangle, gameX: Float) = (gameX - room.getX()) / ConstVals.GAME_PX_PER_NES_PX

    /** The art y (from the room's top) of the game y [gameY], for the boss [room]. */
    fun toArtY(room: GameRectangle, gameY: Float) = (room.getMaxY() - gameY) / ConstVals.GAME_PX_PER_NES_PX

    /**
     * Moves [position] toward ([targetX], [targetY]) by at most [step] art px. Returns true when it is there.
     */
    fun stepToward(position: Vector2, targetX: Float, targetY: Float, step: Float): Boolean {
        val dx = targetX - position.x
        val dy = targetY - position.y
        val distance = Math.sqrt((dx * dx + dy * dy).toDouble()).toFloat()
        if (distance <= step) {
            position.set(targetX, targetY)
            return true
        }
        position.add(dx / distance * step, dy / distance * step)
        return false
    }
}
