package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals

/** The side of the mech that a fist belongs to: the left fist rests on the left wall, knuckles to the right. */
enum class WilyMechSide { LEFT, RIGHT }

/**
 * The heights a punch flies at: the low lane is jumped, the high lane is passed under (or stood on, stuck). The lane
 * [OVER_RESTING_FIST] skims the top of the far wall's resting fist: it sweeps a rider off that fist.
 */
enum class WilyMechFistLane { LOW, HIGH, OVER_RESTING_FIST }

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
     * Where a resting fist moves to, up and out, so that a punch from the other side has the whole wall. Its top (art y
     * 45) stays 29 art px under the ceiling (y 16), more than Mega Man is tall, so a rider is not pressed into it.
     */
    const val MOVE_AWAY_X = 20f + SIDE_CENTER_IN_CELL_X
    const val MOVE_AWAY_Y = 44f + SIDE_CENTER_IN_CELL_Y

    /** The fist's bottom per lane: the high lane on the wall step (3 tiles up), the low lane on the bumps (2 tiles). */
    const val HIGH_LANE_BOTTOM_Y = 176f
    const val LOW_LANE_BOTTOM_Y = 192f

    /** The art px of the knuckles that the wall or the floor covers on a stuck fist (`stuck_wall`, `stuck_floor`). */
    const val STUCK_DEPTH = 10f

    /** The wall that a left fist's punch hits: the right wall at 15.75 tiles, or for the low lane the wall step. */
    const val FAR_WALL_X = 252f
    const val FAR_WALL_STEP_X = 240f

    /** A replacement fist enters from above the top corner of its side. */
    const val ENTRY_Y = -40f

    /** A slamming fist tracks Mega Man with its bottom 7 tiles over the room's bottom, between the walls. */
    const val SLAM_TRACK_BOTTOM_Y = 112f
    const val SLAM_MIN_X = 4f + FIST_SHORT / 2f
    const val SLAM_MAX_X = FAR_WALL_X - FIST_SHORT / 2f

    /** The wrist joint, where the tether starts: over the body, under the resting fist. */
    const val WRIST_X = 32f
    const val WRIST_Y = 124f

    fun mirrorX(x: Float, side: WilyMechSide) =
        if (side == WilyMechSide.LEFT) x else WilyMechPose.BODY_CELL_WIDTH - x

    /** The top of a resting fist, the bottom of the lane [WilyMechFistLane.OVER_RESTING_FIST]. */
    fun restTopY() = REST_Y - FIST_SHORT / 2f

    /** The center y of a side fist that flies on [lane]. */
    fun laneCenterY(lane: WilyMechFistLane) = when (lane) {
        WilyMechFistLane.HIGH -> HIGH_LANE_BOTTOM_Y
        WilyMechFistLane.LOW -> LOW_LANE_BOTTOM_Y
        WilyMechFistLane.OVER_RESTING_FIST -> restTopY()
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
