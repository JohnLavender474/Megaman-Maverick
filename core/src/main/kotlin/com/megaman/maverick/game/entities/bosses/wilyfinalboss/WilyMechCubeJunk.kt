package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.extensions.gdxArrayOf

/**
 * A junk piece of a broken cube. Its strip `phase_3/cube/junk/<key>` has 2 frames of [size] art px: upright and
 * turned. [restArtPx] is how far under its center it meets the ground, [stepTime] the seconds of one tumble step, and
 * [speedScale] makes a heavy piece slower.
 */
enum class WilyMechCubeJunkPiece(
    val key: String,
    val size: Int,
    val restArtPx: Int,
    val stepTime: Float,
    val speedScale: Float
) {
    PLATE("plate", 16, 6, 0.09f, 0.8f),
    EYE("eye", 16, 6, 0.09f, 0.8f),
    TEETH("teeth", 16, 5, 0.09f, 0.8f),
    GEAR("gear", 12, 6, 0.07f, 0.9f),
    PIPE("pipe", 12, 5, 0.07f, 0.9f),
    SPRING("spring", 12, 6, 0.07f, 0.9f),
    BOLT("bolt", 8, 4, 0.05f, 1f),
    NUT("nut", 8, 4, 0.05f, 1f),
    SHARD("shard", 8, 3, 0.05f, 1f);

    val region = WilyMechCubeJunk.REGION_PREFIX + key
}

/**
 * An effect of a cube's break that plays once, from art that the fight already has. The frames of [region] are
 * [width] x [height] art px, side by side, or one under the other when [stacked].
 */
enum class WilyMechCubeJunkEffect(
    val region: String,
    val frames: Int,
    val width: Int,
    val height: Int,
    val frameDur: Float,
    val stacked: Boolean
) {
    DUST("phase_2/fx/claw_dust", 4, 48, 24, 0.06f, true),
    SPARK("phase_2/fx/hit_spark", 4, 40, 40, 0.05f, false),
    SMOKE("breakup/fx/smoke", 5, 16, 16, 0.05f, false)
}

/**
 * What a cube throws at one moment of its life. The [pieces] fan out by [fan] degrees to each side of the throw
 * direction, at [minSpeed] to [maxSpeed] tiles/s plus [lift] tiles/s upward, and start to blink out after [life]
 * seconds. [centerEffect] plays where the throw starts; [surfaceEffect] lies on the surface that was hit.
 */
enum class WilyMechCubeBurst(
    val pieces: Array<WilyMechCubeJunkPiece>,
    val minSpeed: Float,
    val maxSpeed: Float,
    val fan: Float,
    val lift: Float,
    val life: Float,
    val centerEffect: WilyMechCubeJunkEffect?,
    val surfaceEffect: WilyMechCubeJunkEffect?
) {
    /** The crash on a block. */
    CRASH(
        pieces = gdxArrayOf(
            WilyMechCubeJunkPiece.PLATE, WilyMechCubeJunkPiece.BOLT, WilyMechCubeJunkPiece.GEAR,
            WilyMechCubeJunkPiece.SHARD, WilyMechCubeJunkPiece.EYE, WilyMechCubeJunkPiece.NUT,
            WilyMechCubeJunkPiece.PIPE, WilyMechCubeJunkPiece.SHARD, WilyMechCubeJunkPiece.TEETH,
            WilyMechCubeJunkPiece.BOLT, WilyMechCubeJunkPiece.SPRING, WilyMechCubeJunkPiece.NUT,
            WilyMechCubeJunkPiece.GEAR, WilyMechCubeJunkPiece.SHARD
        ),
        minSpeed = 6f,
        maxSpeed = 13f,
        fan = 75f,
        lift = 0f,
        life = 1.1f,
        centerEffect = WilyMechCubeJunkEffect.SPARK,
        surfaceEffect = WilyMechCubeJunkEffect.DUST
    ),

    /** The break by Mega Man's shots, on Mega Man, out of the room, and at the mech's defeat. */
    BREAK(
        pieces = gdxArrayOf(
            WilyMechCubeJunkPiece.EYE, WilyMechCubeJunkPiece.BOLT, WilyMechCubeJunkPiece.GEAR,
            WilyMechCubeJunkPiece.SHARD, WilyMechCubeJunkPiece.TEETH, WilyMechCubeJunkPiece.NUT,
            WilyMechCubeJunkPiece.SPRING, WilyMechCubeJunkPiece.SHARD, WilyMechCubeJunkPiece.PLATE
        ),
        minSpeed = 4f,
        maxSpeed = 9f,
        fan = 95f,
        lift = 4f,
        life = 0.8f,
        centerEffect = WilyMechCubeJunkEffect.SPARK,
        surfaceEffect = null
    ),

    /** A shot that does not break the cube knocks 2 small pieces off it. */
    CHIP(
        pieces = gdxArrayOf(WilyMechCubeJunkPiece.BOLT, WilyMechCubeJunkPiece.SHARD),
        minSpeed = 5f,
        maxSpeed = 7f,
        fan = 35f,
        lift = 4f,
        life = 0.45f,
        centerEffect = null,
        surfaceEffect = null
    ),

    /** The launch: a puff where the cube kicks off, and no pieces. */
    LAUNCH(
        pieces = gdxArrayOf(),
        minSpeed = 0f,
        maxSpeed = 0f,
        fan = 0f,
        lift = 0f,
        life = 0f,
        centerEffect = WilyMechCubeJunkEffect.SMOKE,
        surfaceEffect = null
    )
}

/**
 * The tunings of the junk that a cube of the phase 3 mech throws ([WilyMechCubeBurst]); [WilyMechCubeJunkField] moves
 * it. Speeds are tiles/s, accelerations tiles/s^2, and y is up. The junk is only for show.
 */
object WilyMechCubeJunk {

    const val REGION_PREFIX = "phase_3/cube/junk/"

    const val GRAVITY = -30f

    /** A piece keeps this much of its fall speed in a bounce, and this much of its speed along the ground. */
    const val BOUNCE = 0.4f
    const val BOUNCE_FRICTION = 0.6f
    const val MAX_BOUNCES = 2

    /** A bounce that would rise slower than this ends in a slide, which [SLIDE_DECEL] stops. */
    const val REST_SPEED = 2.5f
    const val SLIDE_DECEL = 25f

    /** A piece turns back from a wall, or from a step higher than [WALL_STEP_ART_PX], with this much of its speed. */
    const val WALL_BOUNCE = 0.5f
    const val WALL_STEP_ART_PX = 4

    /** After its life a piece shows in every other step of [BLINK_STEP] for [BLINK_DUR], then goes. */
    const val BLINK_DUR = 0.3f
    const val BLINK_STEP = 1f / 30f

    /** The pieces start along a line of this many art px to each side, across the throw direction. */
    const val START_SPREAD_ART_PX = 6f

    private const val LIFE_STAGGER = 0.06f
    private const val LIFE_STEPS = 4
    private const val SPEED_STEPS = 7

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

    /** The seconds before piece [index] of [burst] starts to blink out. */
    fun life(burst: WilyMechCubeBurst, index: Int) = burst.life + LIFE_STAGGER * (index % LIFE_STEPS)

    /** False in the dark steps of the blink at the end of a piece's [life]. */
    fun shown(age: Float, life: Float) = age < life || ((age - life) / BLINK_STEP).toInt() % 2 == 1
}
