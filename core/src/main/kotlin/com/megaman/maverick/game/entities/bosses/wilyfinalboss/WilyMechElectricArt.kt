package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset

/**
 * The strips of the electric orb and its pillar (`WilyMechElectricOrb`), in art px. Those of the pillar are drawn for a
 * pillar that stands on the floor; the game turns them in steps of 90 degrees.
 *
 * [frames] are the cells that play, in order, counted from the left and then row by row, for [frameDuration] seconds
 * each. The parts of the pillar's length ([CRACKLE], [SWELL], [BURN], [FADE]) are tiled in segments of
 * [WilyMechElectricArt.SEGMENT_LENGTH]: the top rows of a cell, which must join with themselves. [columnOffsets] puts
 * several strips abreast, each over the one before, with its frames ahead by [columnFrameShifts]; a cell of an odd width
 * needs half an art px, or it is off the pixel grid. With [flipsEveryFrame] each second frame is mirrored.
 */
// TODO: stand-in art of the D-1000, the elec ball and the old zap; the final art of 077j replaces the values here
enum class WilyMechElectricStrip(
    val asset: TextureAsset,
    val region: String,
    val cellWidth: Int,
    val cellHeight: Int,
    val frames: IntArray,
    val frameDuration: Float,
    val loops: Boolean,
    val columnOffsets: FloatArray = floatArrayOf(0f),
    val columnFrameShifts: IntArray = intArrayOf(0),
    val flipsEveryFrame: Boolean = false
) {
    /** The first cell of the ball is no bigger than a pellet, so the pulse leaves it out. */
    BALL(
        asset = TextureAsset.PROJECTILES_1,
        region = "ElecBall/orb",
        cellWidth = 64,
        cellHeight = 64,
        frames = intArrayOf(1, 2),
        frameDuration = 0.05f,
        loops = true
    ),

    /** The arcs around the ball. */
    ARCS(
        asset = TextureAsset.PROJECTILES_1,
        region = "Electric/Zap",
        cellWidth = 32,
        cellHeight = 32,
        frames = intArrayOf(0, 1),
        frameDuration = 0.05f,
        loops = true
    ),

    /** The ball at the mech's defeat. */
    POP(
        asset = TextureAsset.PROJECTILES_1,
        region = "ElecBall/hit",
        cellWidth = 64,
        cellHeight = 64,
        frames = intArrayOf(0, 1, 2, 3),
        frameDuration = 0.05f,
        loops = false
    ),

    /** On the surface that the orb hit, from the hit to the end of the burning. */
    BASE(
        asset = TextureAsset.BOSSES_3,
        region = "D1000Pillar/pillar_base",
        cellWidth = 36,
        cellHeight = 15,
        frames = intArrayOf(0, 1, 2, 3),
        frameDuration = 0.05f,
        loops = true
    ),

    /** On the opposite surface while the pillar burns; drawn as [BASE] is, and turned upside down. */
    FAR_END(
        asset = TextureAsset.BOSSES_3,
        region = "D1000Pillar/pillar_base",
        cellWidth = 36,
        cellHeight = 15,
        frames = intArrayOf(2, 3, 0, 1),
        frameDuration = 0.05f,
        loops = true
    ),

    /** The thin harmless line: a jagged one that jumps from side to side, with flashes of a straight one. */
    CRACKLE(
        asset = TextureAsset.BOSSES_3,
        region = "D1000Pillar/pillar_start",
        cellWidth = 13,
        cellHeight = 112,
        frames = intArrayOf(1, 1, 1, 0),
        frameDuration = 0.05f,
        loops = true,
        columnOffsets = floatArrayOf(0.5f),
        flipsEveryFrame = true
    ),

    /** The last part of the crackle, just before the pillar burns; still harmless. */
    SWELL(
        asset = TextureAsset.BOSSES_3,
        region = "D1000Pillar/pillar_start",
        cellWidth = 13,
        cellHeight = 112,
        frames = intArrayOf(2),
        frameDuration = 0.08f,
        loops = false,
        columnOffsets = floatArrayOf(0.5f)
    ),

    /** Three strips abreast, 46 art px in all; the middle one covers the seam of the outer two. */
    BURN(
        asset = TextureAsset.BOSSES_3,
        region = "D1000Pillar/pillar",
        cellWidth = 24,
        cellHeight = 112,
        frames = intArrayOf(0, 1, 2, 3),
        frameDuration = 0.05f,
        loops = true,
        columnOffsets = floatArrayOf(-11f, 11f, 0f),
        columnFrameShifts = intArrayOf(0, 0, 1)
    ),
    FADE(
        asset = TextureAsset.BOSSES_3,
        region = "D1000Pillar/pillar_end",
        cellWidth = 13,
        cellHeight = 112,
        frames = intArrayOf(0, 1, 2),
        frameDuration = 0.05f,
        loops = false,
        columnOffsets = floatArrayOf(0.5f)
    );

    /** Seconds of one pass. */
    val duration = frames.size * frameDuration

    /** The place in [frames] at [time] seconds, [shift] frames ahead. */
    fun frameAt(time: Float, shift: Int): Int {
        val frame = (time / frameDuration).toInt() + shift
        return if (loops) frame % frames.size else frame.coerceAtMost(frames.size - 1)
    }

    /** True for the mirrored frames at [time] seconds. */
    fun flippedAt(time: Float) = flipsEveryFrame && (time / frameDuration).toInt() % 2 == 1
}

object WilyMechElectricArt {

    /** The art of the stand-in repeats every 32 rows. Two segments fill the room's height, three its width. */
    const val SEGMENT_LENGTH = 96
    const val MAX_SEGMENTS = 3

    /** The most strips abreast in [WilyMechElectricStrip.columnOffsets]. */
    const val MAX_COLUMNS = 3

    val SHOT_SOUND = SoundAsset.ELECTRIC_1_SOUND

    /** As the pillar starts to burn. */
    val PILLAR_SOUND = SoundAsset.ELECTRIC_2_SOUND
}
