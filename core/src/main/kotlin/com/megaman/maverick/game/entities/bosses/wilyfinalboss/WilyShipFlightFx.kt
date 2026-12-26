package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.utils.Array
import kotlin.math.floor

/** A strip of the flight effects, one row of frames. The sizes are art px (1 art px = 1 NES px). */
enum class WilyShipFxStrip(val key: String, val frames: Int, val frameWidth: Int, val frameHeight: Int) {
    LAUNCH_BOOM("phase_1/launch_boom", 6, 32, 96),
    SHOCK_ARC("phase_1/shock_arc", 4, 32, 64),
    SPEED_STREAK("phase_1/speed_streak", 4, 48, 16),
    AFTERIMAGE_FLY("phase_1/afterimage_fly_by", 2, 208, 112),
    AFTERIMAGE_TILT("phase_1/afterimage_tilt", 2, 248, 112)
}

/** A hull silhouette or the boom: it stays where it spawned. [x] / [y] are the world position of its center. */
class WilyShipFxGhost {

    var x = 0f
        internal set
    var y = 0f
        internal set
    var flipX = false
        internal set
    var inTiltPose = false
        internal set
    internal var age = Float.MAX_VALUE
}

/**
 * The effects of the Wily ship's side flight: a launch boom, a shock arc at the nose, speed streaks, short-lived hull
 * silhouettes and the pull-back before a fly-by. Pure: it reads only its inputs. All offsets are NES px from the ship
 * draw center, x right and y up, for the unflipped art, which moves left; a flipped ship negates x.
 */
class WilyShipFlightFx {

    companion object {
        const val FRAME_DUR = 0.05f
        const val AFTERIMAGE_DELAY = 0.05f
        const val AFTERIMAGE_LIFE = 0.1f
        const val AFTERIMAGE_COUNT = 3
        const val STREAK_COUNT = 4
        const val PULL_BACK_PX = 8f
        const val BOOM_BEHIND_PX = 88f

        private const val LOOP_FRAMES = 4

        val SHOCK_ARC_FLY = intArrayOf(-95, -10)
        val SHOCK_ARC_TILT = intArrayOf(-114, -18)
        private val FLY_STREAKS =
            arrayOf(intArrayOf(-23, 38), intArrayOf(26, 40), intArrayOf(104, 50), intArrayOf(56, -53))
        private val TILT_STREAKS = arrayOf(intArrayOf(-3, 40), intArrayOf(45, 43), intArrayOf(146, 17))

        /** The offset of streak [index] for the pose, or null when the pose has no such streak. */
        fun streakOffset(index: Int, inTiltPose: Boolean): IntArray? = (if (inTiltPose) TILT_STREAKS else FLY_STREAKS)
            .getOrNull(index)

        /** The draw offset in NES px against the travel while the fly-by waits to launch. */
        fun pullBack(delayRatio: Float, movingRight: Boolean): Float {
            val distance = floor(PULL_BACK_PX * delayRatio.coerceIn(0f, 1f))
            return if (movingRight) 0f - distance else distance
        }
    }

    val afterimages = Array<WilyShipFxGhost>().also { ghosts -> repeat(AFTERIMAGE_COUNT) { ghosts.add(WilyShipFxGhost()) } }
    val boom = WilyShipFxGhost()

    /** True while the ship is in fast side flight: the arc and the streaks show. */
    var flying = false
        private set

    private var clock = 0f
    private var spawnClock = 0f
    private var nextAfterimage = 0

    val boomVisible: Boolean
        get() = boom.age < WilyShipFxStrip.LAUNCH_BOOM.frames * FRAME_DUR

    val boomFrame: Int
        get() = (boom.age / FRAME_DUR).toInt().coerceAtMost(WilyShipFxStrip.LAUNCH_BOOM.frames - 1)

    /** The frame of a looping strip; each instance [lag] starts one frame later. */
    fun loopFrame(lag: Int = 0) = ((clock / FRAME_DUR).toInt() + lag) % LOOP_FRAMES

    fun visible(afterimage: WilyShipFxGhost) = afterimage.age < AFTERIMAGE_LIFE

    fun frame(afterimage: WilyShipFxGhost) = if (afterimage.age < AFTERIMAGE_DELAY) 0 else 1

    fun reset() {
        flying = false
        clock = 0f
        spawnClock = 0f
        nextAfterimage = 0
        boom.age = Float.MAX_VALUE
        for (i in 0 until afterimages.size) afterimages[i].age = Float.MAX_VALUE
    }

    /** @param x the world position of the ship draw center, where a new afterimage stays. */
    fun update(delta: Float, flying: Boolean, x: Float, y: Float, flipX: Boolean, inTiltPose: Boolean) {
        this.flying = flying
        clock = (clock + delta) % (LOOP_FRAMES * FRAME_DUR)
        boom.age += delta
        for (i in 0 until afterimages.size) afterimages[i].age += delta

        if (!flying) {
            spawnClock = 0f
            return
        }
        spawnClock += delta
        if (spawnClock < AFTERIMAGE_DELAY) return
        spawnClock -= AFTERIMAGE_DELAY
        place(
            ghost = afterimages[nextAfterimage],
            x = x,
            y = y,
            flipX = flipX,
            inTiltPose = inTiltPose
        )
        nextAfterimage = (nextAfterimage + 1) % AFTERIMAGE_COUNT
    }

    fun launch(x: Float, y: Float, flipX: Boolean) = place(
        ghost = boom,
        x = x,
        y = y,
        flipX = flipX,
        inTiltPose = false
    )

    private fun place(ghost: WilyShipFxGhost, x: Float, y: Float, flipX: Boolean, inTiltPose: Boolean) {
        ghost.x = x
        ghost.y = y
        ghost.flipX = flipX
        ghost.inTiltPose = inTiltPose
        ghost.age = 0f
    }
}
