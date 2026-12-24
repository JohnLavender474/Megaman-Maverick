package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.megaman.maverick.game.entities.decorations.FallingPieceDef

/** Each strip has two fixed cuts of glass. The spawn angle selects a cut once ([FallingPieceDef.WILY_CUBE_JUNK]). */
enum class WilyMechCubeJunkPiece(key: String, val speedScale: Float, val halfSizeArtPx: Int) {
    CORNER("corner", 0.8f, 6),
    BLADE("blade", 0.8f, 6),
    WEDGE("wedge", 0.9f, 4),
    SLIVER("sliver", 0.9f, 4),
    FLAKE("flake", 1f, 3),
    NEEDLE("needle", 1f, 3),
    CHIP("chip", 1f, 2);

    val region = "phase_3/cube/junk/$key"
}

enum class WilyMechCubeJunkEffect(
    val region: String,
    val frames: Int,
    val width: Int,
    val height: Int,
    val frameDur: Float
) {
    DUST("phase_3/cube/dust", 4, 48, 20, 0.05f),
    SPRAY("phase_3/cube/spray", 4, 40, 40, 0.05f),
    GLINT("phase_3/cube/kick", 4, 24, 24, 0.05f)
}

/**
 * What a cube throws at one moment of its life. The [pieces] fan out by [fan] degrees to each side of the throw
 * direction, at [minSpeed] to [maxSpeed] tiles/s plus [lift] tiles/s upward, and then fall off the screen.
 * [centerEffect] plays where the throw starts; [surfaceEffect] lies on the surface that was hit.
 */
enum class WilyMechCubeBurst(
    val pieces: Array<WilyMechCubeJunkPiece>,
    val minSpeed: Float,
    val maxSpeed: Float,
    val fan: Float,
    val lift: Float,
    val centerEffect: WilyMechCubeJunkEffect?,
    val surfaceEffect: WilyMechCubeJunkEffect?
) {
    /** The outermost shard must clear the surface even when the bounce tilts the fan by 26.6 degrees. */
    CRASH(
        pieces = gdxArrayOf(
            WilyMechCubeJunkPiece.CORNER,
            WilyMechCubeJunkPiece.NEEDLE,
            WilyMechCubeJunkPiece.WEDGE,
            WilyMechCubeJunkPiece.CHIP,
            WilyMechCubeJunkPiece.BLADE,
            WilyMechCubeJunkPiece.FLAKE,
            WilyMechCubeJunkPiece.SLIVER,
            WilyMechCubeJunkPiece.CHIP,
            WilyMechCubeJunkPiece.WEDGE,
            WilyMechCubeJunkPiece.NEEDLE,
            WilyMechCubeJunkPiece.SLIVER,
            WilyMechCubeJunkPiece.FLAKE,
            WilyMechCubeJunkPiece.WEDGE,
            WilyMechCubeJunkPiece.CHIP
        ),
        minSpeed = 6f,
        maxSpeed = 13f,
        fan = 64f,
        lift = 0f,
        centerEffect = WilyMechCubeJunkEffect.GLINT,
        surfaceEffect = WilyMechCubeJunkEffect.DUST
    ),

    /** The break by Mega Man's shots, on Mega Man, out of the room, and at the mech's defeat. */
    BREAK(
        pieces = gdxArrayOf(
            WilyMechCubeJunkPiece.WEDGE,
            WilyMechCubeJunkPiece.NEEDLE,
            WilyMechCubeJunkPiece.SLIVER,
            WilyMechCubeJunkPiece.CHIP,
            WilyMechCubeJunkPiece.BLADE,
            WilyMechCubeJunkPiece.FLAKE,
            WilyMechCubeJunkPiece.SLIVER,
            WilyMechCubeJunkPiece.CHIP,
            WilyMechCubeJunkPiece.CORNER
        ),
        minSpeed = 4f,
        maxSpeed = 9f,
        fan = 95f,
        lift = 4f,
        centerEffect = WilyMechCubeJunkEffect.SPRAY,
        surfaceEffect = null
    ),

    /** A shot that does not break the cube knocks 2 small pieces off it. */
    CHIP(
        pieces = gdxArrayOf(
            WilyMechCubeJunkPiece.NEEDLE,
            WilyMechCubeJunkPiece.CHIP
        ),
        minSpeed = 5f,
        maxSpeed = 7f,
        fan = 35f,
        lift = 4f,
        centerEffect = null,
        surfaceEffect = null
    ),

    /** The launch: a glint where the cube kicks off, and no pieces. */
    LAUNCH(
        pieces = gdxArrayOf(),
        minSpeed = 0f,
        maxSpeed = 0f,
        fan = 0f,
        lift = 0f,
        centerEffect = WilyMechCubeJunkEffect.GLINT,
        surfaceEffect = null
    )
}

/**
 * The tunings of the shards that a cube of the phase 3 mech throws ([WilyMechCubeBurst]): `WilyMechCubeDebris` throws the
 * pieces as `FallingPiece`s and [WilyMechCubeJunkField] plays the effects. Speeds are tiles/s and y is up. The glass is
 * only for show.
 */
object WilyMechCubeJunk {

    /** The pieces start along a line of this many art px to each side, across the throw direction. */
    const val START_SPREAD_ART_PX = 6f

    private const val SPEED_STEPS = 7

    fun normalX(surface: Direction) = when (surface) {
        Direction.LEFT -> -1f
        Direction.RIGHT -> 1f
        else -> 0f
    }

    fun normalY(surface: Direction) = when (surface) {
        Direction.UP -> 1f
        Direction.DOWN -> -1f
        else -> 0f
    }

    /**
     * Where piece [index] of [count] lies in the fan, -1 to 1. Neighbors in the list land far apart in the fan, and
     * [seed] turns the order, so two bursts differ. [count] is not a multiple of 5.
     */
    fun fanOffset(index: Int, count: Int, seed: Int) = (((index * 5 + seed) % count) + 0.5f) / count * 2f - 1f

    /** The speed in tiles/s of piece [index] of [burst]. */
    fun speed(burst: WilyMechCubeBurst, index: Int, seed: Int): Float {
        val ratio = ((index * 3 + seed * 2) % SPEED_STEPS) / (SPEED_STEPS - 1f)
        return (burst.minSpeed + (burst.maxSpeed - burst.minSpeed) * ratio) * burst.pieces[index].speedScale
    }
}
