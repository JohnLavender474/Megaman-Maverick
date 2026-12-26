package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.projectiles.ReactorShockwave

/**
 * The way of one red wave of a phase 3 fist's crash (`WilyMechFistWave`), in art px of the room ([WilyMechFistMotion]: y
 * down). The room is flat in phase 3, so the way is known at the crash and needs no contacts:
 * - up a wall to the ceiling;
 * - down a wall, around the corner, and under the stuck fist along the floor, as far as the card leaves it free;
 * - along the floor to the wall, and up it with what is left of its reach.
 *
 * A wave turns one corner at most, as Reactor Man's does. It first grows, and hurts nobody: at the fist's edge, or on the
 * way down as far as it is under the stuck fist, so that a player who ducked there is safe. Mega Man cannot jump there.
 */
class WilyMechFistWaveCourse {

    companion object {
        /** The size along the surface and away from it. */
        const val LENGTH = ReactorShockwave.BODY_WIDTH * ConstVals.PPM / ConstVals.GAME_PX_PER_NES_PX
        const val HEIGHT = ReactorShockwave.BODY_HEIGHT * ConstVals.PPM / ConstVals.GAME_PX_PER_NES_PX

        /** Tiles per second. */
        const val SPEED = 10f
        const val SPEED_HARD = 13f

        /** The longest way of a wave that starts on the floor, its climb included, and that of one before cubes. */
        const val REACH = 208f
        const val REACH_BEFORE_CUBES = 112f

        /**
         * How far from its wall a wave that comes down it runs along the floor, its front edge: to the other wall.
         */
        const val FLOOR_REACH = WilyMechElectricAim.WIDTH

        /** Beside a slam, whose own wave runs ahead the same way: two so near to each other leave no jump over both. */
        const val FLOOR_REACH_BESIDE_SLAM = WilyMechElectricAim.WIDTH / 2f

        /** For the first fist of a double punch: gone before the second one's wave comes out from under its fist. */
        const val FLOOR_REACH_BEFORE_SECOND_PUNCH = 160f

        /**
         * For the second fist of a double punch: it ends before the first one, which is still stuck and may hide a
         * player. In a sortie the wave is gone before the head leaves its dock.
         */
        const val FLOOR_REACH_SHORT_OF_FAR_FIST = 192f

        /**
         * The harmless start. On the floor it leaves a player beside the fist the time to jump; up a wall it is shorter,
         * so that the wave has left the top of the fist before he can be there.
         */
        private const val GROW_DUR = 0.45f
        private const val GROW_DUR_HARD = 0.35f
        private const val GROW_DUR_UP = 0.3f
        private const val GROW_DUR_UP_HARD = 0.2f

        /** With less floor than this between the fist and the wall, a player there would be inside the new wave. */
        private const val MIN_FLOOR = 48f

        /** With less floor than this the wave ends at the wall: a player in the corner jumps up in place of over it. */
        private const val MIN_FLOOR_TO_CLIMB = 96f

        /** How far a stuck side fist sticks out of its wall. */
        private const val STUCK_FIST_OUT = WilyMechFistMotion.FIST_LONG - WilyMechFistMotion.STUCK_DEPTH

        private const val RIGHT_WALL_X = WilyMechFistMotion.FAR_WALL_X
        private const val LEFT_WALL_X = WilyMechFistMotion.NEAR_WALL_X

        fun fitsOnFloor(fromX: Float, headingX: Float) = floorAhead(
            fromX = fromX,
            headingX = headingX
        ) >= MIN_FLOOR

        private fun floorAhead(fromX: Float, headingX: Float) =
            if (headingX > 0f) RIGHT_WALL_X - fromX else fromX - LEFT_WALL_X
    }

    /** The center of the wave. */
    val center = Vector2()
    var onWall = false
        private set
    var comesDownWall = false
        private set
    var wallOnRight = false
        private set
    var movingRight = false
        private set

    private val from = Vector2()
    private var startsOnFloor = false
    private var speed = 0f

    /** The way to the corner, and the way at whose end the wave ends. */
    private var cornerDistance = 0f
    private var endDistance = 0f
    private var growDistance = 0f
    private var growDuration = 0f

    /**
     * @param fromX the point of the surface at the fist's edge
     * @param headingX 1 or -1 on the floor, 0 on a wall
     * @param headingY 1 up a wall, -1 down it, 0 on the floor
     * @param reach the longest way of a wave that starts on the floor, or how far from its wall one that comes down
     * runs along the floor
     * @param tilesPerSecond the speed of the grown wave
     */
    fun start(
        fromX: Float,
        fromY: Float,
        headingX: Float,
        headingY: Float,
        reach: Float,
        tilesPerSecond: Float,
        inHardMode: Boolean
    ) {
        from.set(fromX, fromY)
        speed = tilesPerSecond * ConstVals.PPM / ConstVals.GAME_PX_PER_NES_PX
        startsOnFloor = headingX != 0f
        comesDownWall = headingY < 0f
        growDistance = 0f
        growDuration = if (inHardMode) GROW_DUR_HARD else GROW_DUR
        when {
            startsOnFloor -> {
                val floor = floorAhead(
                    fromX = fromX,
                    headingX = headingX
                )
                val climb = if (floor >= MIN_FLOOR_TO_CLIMB) WilyMechElectricAim.HEIGHT - LENGTH else 0f
                wallOnRight = headingX > 0f
                movingRight = wallOnRight
                cornerDistance = floor - LENGTH
                endDistance = minOf(reach, cornerDistance + climb)
            }

            comesDownWall -> {
                wallOnRight = fromX > WilyMechPose.BODY_CELL_WIDTH / 2f
                movingRight = !wallOnRight
                cornerDistance = maxOf(0f, WilyMechElectricAim.FLOOR_Y - fromY - LENGTH)
                endDistance = cornerDistance + reach - LENGTH
                growDistance = cornerDistance + STUCK_FIST_OUT
                growDuration = maxOf(growDuration, growDistance / speed)
            }

            else -> {
                wallOnRight = fromX > WilyMechPose.BODY_CELL_WIDTH / 2f
                movingRight = wallOnRight
                cornerDistance = fromY - WilyMechElectricAim.CEILING_Y - LENGTH
                endDistance = cornerDistance
                growDuration = if (inHardMode) GROW_DUR_UP_HARD else GROW_DUR_UP
            }
        }
        placeAt(0f)
    }

    /** How far the wave has grown after [time], 0 to 1: it hurts from 1 on. */
    fun growth(time: Float) = (time / growDuration).coerceIn(0f, 1f)

    /** Places the wave where it is after [time]; true when it is at the end of its way. */
    fun placeAt(time: Float): Boolean {
        val distance = minOf(
            endDistance,
            if (time < growDuration) growDistance * time / growDuration
            else growDistance + speed * (time - growDuration)
        )
        val hasTurned = if (startsOnFloor) distance > cornerDistance else comesDownWall && distance >= cornerDistance
        val legDistance = LENGTH / 2f + if (hasTurned) distance - cornerDistance else distance
        val wallX = if (wallOnRight) RIGHT_WALL_X else LEFT_WALL_X
        onWall = startsOnFloor == hasTurned
        if (onWall) {
            val startY = if (hasTurned) WilyMechElectricAim.FLOOR_Y else from.y
            center.set(
                wallX + if (wallOnRight) -HEIGHT / 2f else HEIGHT / 2f,
                startY + if (comesDownWall) legDistance else -legDistance
            )
        } else {
            val startX = if (hasTurned) wallX else from.x
            center.set(
                startX + if (movingRight) legDistance else -legDistance,
                WilyMechElectricAim.FLOOR_Y - HEIGHT / 2f
            )
        }
        return distance >= endDistance
    }
}
