package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals

/** The side of the mech that a fist belongs to: the left fist rests on the left wall, knuckles to the right. */
enum class WilyMechSide { LEFT, RIGHT }

/**
 * The heights a punch flies at: the low lane is ducked, by a crouch or a slide; the high lane and the overhead lane, that
 * of the second fist of a double punch, are passed under. None is jumped over from the floor.
 */
enum class WilyMechFistLane { LOW, HIGH, OVERHEAD }

/**
 * The fist's art: knuckles inward ([SIDE], `fist/`), knuckles down for a slam and in the floor ([DOWN], `fist_down/`),
 * knuckles 45 degrees down and inward for a dive ([DIVE], `fist_dive/`), or the upright hand of the palm attack
 * ([UPRIGHT], `fist_palm/`, [WilyMechPalmPose]).
 */
enum class WilyMechFistPose { SIDE, DOWN, DIVE, UPRIGHT }

/**
 * The places of a phase 3 fist, as the center of the fist in art px of the standing mech ([WilyMechPose]: NES px from
 * the room's top left, y down). The tables are for the left fist; the right fist mirrors x ([mirrorX]). A side fist is
 * 56 x 45 art px at (4, 1) of its 64 x 48 cell, so its center is the same in the flipped cell of the right fist; a down
 * fist is 45 x 56 at (1, 4) of its 48 x 64 cell, never flipped. A dive fist has its center in the middle of its square
 * cell, which is flipped for the right fist; its knuckles are as far under the center as those of a down fist.
 */
object WilyMechFistMotion {

    const val SIDE_CELL_WIDTH = 64
    const val SIDE_CELL_HEIGHT = 48
    const val DOWN_CELL_WIDTH = 48
    const val DOWN_CELL_HEIGHT = 64

    /** The cell of each `fist_dive/` strip: the body, its flames and its aura share it. */
    const val DIVE_CELL_SIZE = 112

    /** The fist's long and short sides in art px. */
    const val FIST_LONG = 56
    const val FIST_SHORT = 45

    /** The bounds of the metal of a dive fist, as wide to each side of its center as to the farther one. */
    const val DIVE_WIDTH = 66
    const val DIVE_HEIGHT = 58

    /**
     * How much lower the center is in the down pose than in the side pose with the fist's top at the same height. The
     * dive pose has the same drop: its top is 1 art px higher then.
     */
    const val DOWN_CENTER_DROP = (FIST_LONG - FIST_SHORT) / 2f

    /** The fist's center from its cell's top left, per pose. */
    const val SIDE_CENTER_IN_CELL_X = 32f
    const val SIDE_CENTER_IN_CELL_Y = 23.5f
    const val DOWN_CENTER_IN_CELL_X = 23.5f
    const val DOWN_CENTER_IN_CELL_Y = 32f
    const val DIVE_CENTER_IN_CELL = DIVE_CELL_SIZE / 2f

    /**
     * The rest place: the cell at (14, 127), over y 128 to 173. The calm rocket flame shows between the fist and its
     * wall, and the 29 art px behind the block let Mega Man (16) fall through.
     */
    const val REST_X = 14f + SIDE_CENTER_IN_CELL_X
    const val REST_Y = 127f + SIDE_CENTER_IN_CELL_Y

    /**
     * Where a punch and a level ram start: a fist draws back to its wall in the tell. The dodge windows are set for a
     * flight from here, so a launch from [REST_X] would reach Mega Man too soon.
     */
    const val LAUNCH_X = 2f + SIDE_CENTER_IN_CELL_X

    /**
     * Where a resting fist moves to, up and out: a punch from the other side has the whole wall, and Mega Man can climb
     * the wall beside it (26 art px free) and shoot at the open head under it (its bottom is at art y 63).
     */
    const val MOVE_AWAY_X = 26f + SIDE_CENTER_IN_CELL_X
    const val MOVE_AWAY_Y = 17f + SIDE_CENTER_IN_CELL_Y

    /**
     * Where a fist moves away to for the sortie, at the height of [MOVE_AWAY_Y]: nearer to its wall, because at
     * [MOVE_AWAY_X] its knuckles lie over the edge of the docked head. Here 5 art px are free between the two, 3 as the
     * head shakes, and 25 between the block and the wall: Mega Man (16) is not wedged there.
     */
    const val SORTIE_AWAY_X = 10f + SIDE_CENTER_IN_CELL_X

    /** The highest center of a side fist, with its top at the ceiling (art y 16). */
    const val MIN_CENTER_Y = 16f + FIST_SHORT / 2f

    /**
     * The height at which a fist flies home from a wall or the ground, over the players on the floor: its bottom is at
     * art y 118.5, and the top of a jump from the floor is at 128.
     */
    const val CROSSING_CENTER_Y = 96f

    /**
     * The bottom of the fist's body per lane; the drawn metal and the block end 1 art px over it. The high lane is 2
     * tiles over the floor, the low lane 4 art px over the top of a crouched or sliding Mega Man on the floor (art y
     * 192) and 4 under the top of a standing one (184). The damager of a red fist reaches 1 art px lower, so it leaves
     * 3 over the crouch. The top line of a low fist is 64 art px over the floor, out of reach of his jump (56).
     */
    const val HIGH_LANE_BOTTOM_Y = 176f
    const val LOW_LANE_BOTTOM_Y = 188f

    /**
     * Clear of a fist on the low lane, whose metal starts at art y 144: 7 art px of air, so two solid fists pass over
     * each other. The stuck fist's top is at art y 94, so a shot of who stands on it meets the open head.
     */
    const val OVERHEAD_LANE_BOTTOM_Y = 138f

    /** The art px of the knuckles that the wall or the floor covers on a stuck fist (`stuck_wall`, `stuck_floor`). */
    const val STUCK_DEPTH = 10f

    /**
     * The wall that a left fist's punch hits: the right wall at 15.75 tiles, straight down to the floor, because the
     * stand-up has smashed the wall steps.
     */
    const val FAR_WALL_X = 252f

    /** The wall of the left fist's own side: [FAR_WALL_X] mirrored. */
    const val NEAR_WALL_X = WilyMechPose.BODY_CELL_WIDTH - FAR_WALL_X

    /** The top of the room's floor. */
    const val FLOOR_Y = 208f

    /** The center x of a left fist stuck in the far wall: the wall covers [STUCK_DEPTH] px of it. */
    const val STUCK_CENTER_X = FAR_WALL_X + STUCK_DEPTH - FIST_LONG / 2f

    /** A slamming fist tracks Mega Man with its bottom 7 tiles over the room's bottom, between the walls. */
    const val SLAM_TRACK_BOTTOM_Y = 112f

    /**
     * The center y at which a side fist that rises for a slam turns knuckles down: the bottom of the longer pose is then
     * at art y 183.5, over a standing Mega Man (184).
     */
    const val SLAM_TURN_CENTER_Y = 150f

    /** The center y from which a rising down fist tracks Mega Man: its bottom is at the top of a jump from the floor. */
    const val SLAM_FREE_CENTER_Y = 128f - FIST_LONG / 2f
    const val SLAM_MIN_X = 4f + FIST_SHORT / 2f
    const val SLAM_MAX_X = FAR_WALL_X - FIST_SHORT / 2f

    /**
     * The left fist's slam beside a punch lands between these. Farther out it would go into the punch fist: stuck in
     * the wall over the slam fist's own side, or at rest on the other side.
     */
    const val SLAM_BESIDE_PUNCH_MIN_X = 82f
    const val SLAM_BESIDE_PUNCH_MAX_X = 150f

    /**
     * The docked head as a rider of a fist meets it, in art px of the room, 2 px outside its damagers and up to the
     * ceiling: the skull with the side barrels, then the hull with the bottom barrel of hard mode.
     */
    val DOCKED_HEAD = gdxArrayOf(
        WilyMechFistBox(76f, 16f, 180f, 81f),
        WilyMechFistBox(102f, 16f, 154f, 127f)
    )

    /** A slam sticks in the highest ground within this many art px of the fist's center, to each side. */
    const val SLAM_GROUND_PROBE = 8f

    fun mirrorX(x: Float, side: WilyMechSide) =
        if (side == WilyMechSide.LEFT) x else WilyMechPose.BODY_CELL_WIDTH - x

    /** True for a thing of [radius] at the art [x] that goes into the left or the right wall. */
    fun isInSideWall(x: Float, radius: Float) = x > FAR_WALL_X - radius || x < NEAR_WALL_X + radius

    /** The center y of a side fist that flies on [lane]. */
    fun laneCenterY(lane: WilyMechFistLane) = when (lane) {
        WilyMechFistLane.HIGH -> HIGH_LANE_BOTTOM_Y
        WilyMechFistLane.LOW -> LOW_LANE_BOTTOM_Y
        WilyMechFistLane.OVERHEAD -> OVERHEAD_LANE_BOTTOM_Y
    } - FIST_SHORT / 2f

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
}
