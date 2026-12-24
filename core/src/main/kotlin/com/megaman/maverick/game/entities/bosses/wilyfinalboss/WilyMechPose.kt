package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals

/**
 * The places of the phase 3 mech's parts in the art of `phase_3/mech/`. Art px are NES px (2 game px), counted from the
 * top left of the boss room (256 x 224 art px); the standing body cell has its top left there.
 */
object WilyMechPose {

    const val BODY_LIGHT_REGION = "phase_3/mech/body/light"
    const val BODY_CELL_WIDTH = 256
    const val BODY_CELL_HEIGHT = 160

    /** Frames of `body/light` and `spike/light`: 0 lying silhouette, 1 standing in shadow, 2 rim, 3 half, 4 lit. */
    const val LIGHT_FRAMES = 5
    const val LYING_SILHOUETTE_FRAME = 0
    const val LIT_FRAME = 4

    /** Overlays on the body cell: the reactor glow of the stand-up (mid, lit), the damage (level 1, 2). */
    const val REACTOR_GLOW_REGION = "phase_3/mech/body/reactor_glow"
    const val BODY_DAMAGE_REGION = "phase_3/mech/body/damage"
    const val REACTOR_MID_FRAME = 0
    const val REACTOR_LIT_FRAME = 1

    /** The body cell in the defeat, in place of `body/light`: burning, then burnt out. */
    const val BODY_WRECK_REGION = "phase_3/mech/body/wreck"
    const val WRECK_FRAMES = 2

    /** The overlay on the capsule's frame ([HEAD_CELL_SIZE]): the damage (level 1, 2). */
    const val HEAD_DAMAGE_REGION = "phase_3/mech/head/damage"

    const val SPIKE_LIGHT_REGION = "phase_3/mech/spike/light"
    const val SPIKE_CELL_WIDTH = 32
    const val SPIKE_CELL_HEIGHT = 56

    /** The left spike's cell; the right spike is the left one flipped, its cell at [SPIKE_RIGHT_X]. */
    const val SPIKE_LEFT_X = 11
    const val SPIKE_RIGHT_X = 213
    const val SPIKE_Y = 3

    /** The capsule's frame when it is docked on the neck as the head: its top left and its size, in art px. */
    const val HEAD_CELL_X = 64
    const val HEAD_CELL_Y = -2
    const val HEAD_CELL_SIZE = 128

    /** The lying mech is this many art px lower than the standing one. */
    const val LYING_OFFSET_Y = 96

    /**
     * The draw values of the mech's parts, all in `DrawingSection.BACKGROUND`, so that the tiles (drawn between the
     * background and the playground) cover every part, floor and walls included (owner, 2026-12-20). Lower draws first.
     * The cannons, the impact dust, the orbs and the screen flash stay in front: they never overlap a tile, or they
     * must show over the orbs or the room.
     */
    const val BODY_DRAW_VALUE = 0
    const val REACTOR_GLOW_DRAW_VALUE = 1
    const val BODY_DAMAGE_DRAW_VALUE = 2
    const val SPIKE_DRAW_VALUE = 3

    /**
     * The jaw plate and its sparks while the head is away from its dock: under all of the head, so that the plate does
     * not hide Dr. Wily while he can be hit. The plate never touches a spike.
     */
    const val JAW_PLATE_UNDER_HEAD_DRAW_VALUE = 3
    const val JAW_SPARK_UNDER_HEAD_DRAW_VALUE = 4

    /** The thruster flames of the head in its sortie and its taunt: under the head. */
    const val HEAD_FLAME_DRAW_VALUE = 5
    const val HEAD_DRAW_VALUE = 6
    const val HEAD_DAMAGE_DRAW_VALUE = 7

    /**
     * The barrels carried over from phase 2 (`WilyCapsuleBarrel`): over the head damage, on the docked head under the
     * jaw plate in every plate state (owner, 2026-12-21), the bottom barrel included.
     */
    const val BARREL_DRAW_VALUE = 8

    /** The fires on the head that fell to the floor at the defeat ([WilyMechHeadFall]). */
    const val FALLEN_HEAD_FLAME_DRAW_VALUE = 9

    /** The light of the cube printer in the mouth: just under the jaw plate, so that it shows between its teeth. */
    const val PRINTER_GLOW_DRAW_VALUE = 9

    /** The pellet barrel ([WilyMechMouthBarrel]): behind the plate's teeth. It never shows with the printer's light. */
    const val MOUTH_BARREL_DRAW_VALUE = 9
    const val JAW_PLATE_DRAW_VALUE = 10
    const val JAW_SPARK_DRAW_VALUE = 11

    /** The ghost at the place where a fist goes next: over the head and the jaw plate, under both fists. */
    const val FIST_GHOST_DRAW_VALUE = 11

    /** A fist's glow and flame: over the head and the jaw plate, under the fist (owner, 2026-12-20). */
    const val FIST_PARTS_DRAW_VALUE = 12

    /**
     * The fist entities, also in the stand-up: over the head and the jaw plate in every state, so that a punch,
     * a slam's track or a move-away that crosses the head passes in front of it (owner, 2026-12-20).
     */
    const val FIST_DRAW_VALUE = 13

    /**
     * The skull cube of a replacement fist ([WilyMechFistPiece]): over the lower cube, whose closed top row it covers
     * with the fist's own row. The other pieces draw as the fist.
     */
    const val FIST_SKULL_CUBE_DRAW_VALUE = 14

    /** The layers of the eye in an open palm, over the hand: ball, cracks, shutter or spark, a shot's flash. */
    const val PALM_EYE_DRAW_VALUE = 14
    const val PALM_EYE_DAMAGE_DRAW_VALUE = 15
    const val PALM_EYE_TOP_DRAW_VALUE = 16
    const val PALM_MUZZLE_DRAW_VALUE = 17

    /**
     * The open hatch of the socket that a replacement fist comes out of; then the part of a piece that is in its hole;
     * then its lamp, sparks and steam, and the seam flash of the fist.
     */
    const val SOCKET_HATCH_DRAW_VALUE = 15
    const val SOCKET_PIECE_DRAW_VALUE = 16
    const val SOCKET_FX_DRAW_VALUE = 17

    /**
     * The bottom left in game px of a part's cell whose top left is at art px ([x], [y]) of the standing mech and whose
     * height is [height] art px, for the boss [room], with the mech [dropY] art px under its standing place
     * ([LYING_OFFSET_Y] when lying).
     */
    fun cellBottomLeft(room: GameRectangle, x: Int, y: Int, height: Int, dropY: Int, out: Vector2): Vector2 {
        val top = y + dropY
        val px = ConstVals.GAME_PX_PER_NES_PX
        return out.set(room.getX() + x * px, room.getMaxY() - (top + height) * px)
    }

    /** The center in game px of the docked head's frame (the capsule sprite), for the boss [room]. */
    fun dockedHeadCenter(room: GameRectangle, out: Vector2): Vector2 {
        val px = ConstVals.GAME_PX_PER_NES_PX
        return out.set(
            room.getX() + (HEAD_CELL_X + HEAD_CELL_SIZE / 2) * px,
            room.getMaxY() - (HEAD_CELL_Y + HEAD_CELL_SIZE / 2) * px
        )
    }
}
