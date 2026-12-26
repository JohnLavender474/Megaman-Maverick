package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.bosses.WilyFinalBoss.Phase2ConstVals
import com.megaman.maverick.game.utils.GameObjectPools
import kotlin.math.abs

/**
 * The fixed grab points of the slingshot on the left side of the room, in tiles from its bottom left; the right side
 * mirrors them. ([x], [y]) is the center of the planted claw, and ([directionX], [directionY]) points into its surface.
 * Each one has its job: some place of Mega Man that no other point reaches and leaves a way out of.
 * - [LOW]: the wall just over the wall step, for the level crossing over the floor;
 * - [LEDGE]: over the head of Mega Man on the wall step; the crossing that the bottom barrel fits over the floor;
 * - [MID], [HIGH] and [TOP]: the wall over a Mega Man who slides down it, so that the way down stays open;
 * - [CEILING]: the ceiling in the corner;
 * - [PLATFORM]: the platform's side toward the room's center, for Mega Man on the platform.
 */
enum class WilyCapsuleSlingshotPoint(val x: Float, val y: Float, val directionX: Float, val directionY: Float) {
    LOW(1.25f, 4.35f, -1f, 0f),
    LEDGE(1.25f, 5.65f, -1f, 0f),
    MID(1.25f, 6.3f, -1f, 0f),
    HIGH(1.25f, 8.7f, -1f, 0f),
    TOP(1.25f, 10.8f, -1f, 0f),
    CEILING(2.2f, 12f, 0f, 1f),
    PLATFORM(5f, 6.1f, -1f, 0f)
}

/**
 * Where one snap of the phase 2 slingshot goes (owner, 2026-12-22), in game px; the sizes here are in tiles, and a
 * place is measured from the room's bottom left. Every snap crosses the room: the claw plants at a fixed
 * [WilyCapsuleSlingshotPoint] on the side opposite the hull ([plant], pointing into the surface along
 * [plantDirection]), the hull strains straight back to [strain], flies along that one line to [stop], where it meets
 * the wall, the ceiling or the platform's side, and bounces back a little on the same line to [rest], which leaves it
 * room for the next strain.
 *
 * The room is symmetric, so all planning is for a claw on the left side; the other side mirrors Mega Man and the hull.
 */
class WilyCapsuleSlingshot {

    companion object {
        /** The hull center stays this far from each side of the room, and at most this high: its art meets the wall. */
        const val HULL_WALL_GAP = 3.35f
        const val HULL_MAX_Y = 11.25f

        /** The hull bounces this far back off the wall. */
        const val BOUNCE_DISTANCE = 1f

        /** The hull strains back this far, less where it meets the room, the floor's space or Mega Man behind it. */
        const val STRAIN_DISTANCE = 1.4f
        const val STRAIN_MIN_Y = 3.75f
        private const val STRAIN_STEP = 0.1f
        private const val STRAIN_CLEARANCE = 0.3f

        /** The strain of a fake takes this part of the way, so that the real strain after it still shows. */
        private const val FAKE_STRAIN_RATIO = 0.5f

        /** The shortest flight, from the strain to the stop. */
        const val MIN_FLIGHT = 6f

        /** A snap speeds up in the first time and stops in the second. */
        const val SNAP_SPEED_UP_TIME = 0.15f
        const val SNAP_STOP_TIME = 0.12f
        private const val SNAP_RAMPS_TIME = (SNAP_SPEED_UP_TIME + SNAP_STOP_TIME) / 2f

        /** One snap in this many takes any point it may, not one whose line meets Mega Man. */
        const val ANY_POINT_ODDS = 4

        /** What hurts on the hull, from its center: the body and the claws' first joints, the side barrels, the skull. */
        private const val BODY_HALF_WIDTH = 2f
        private const val BODY_HALF_HEIGHT = 2f
        private const val BARRELS_HALF_WIDTH = 3.125f
        private const val BARRELS_BOTTOM = -0.5625f
        private const val BARRELS_TOP = 1.25f
        private const val SKULL_HALF_WIDTH = 3f
        private const val SKULL_TOP = 2.5f
        private const val SKULL_CAP_HALF_WIDTH = 2f
        private const val SKULL_CAP_TOP = 3.25f

        /** The bottom barrel's tip under the hull center, and half its width. */
        private const val BOTTOM_BARREL_REACH = 3.4375f
        private const val BOTTOM_BARREL_HALF_WIDTH = 0.75f

        /** What a claw that shoots out touches: half its box, and the radius of its body's joints. */
        private const val CLAW_HALF_WIDTH = 0.625f
        private const val CLAW_HALF_HEIGHT = 0.5f
        private const val JOINT_RADIUS = 0.5f

        /** The shot leaves this much space to Mega Man, so that he can start late; on the floor he ducks under it. */
        private const val SHOT_CLEARANCE = 0.25f
        private const val SHOT_CLEARANCE_ON_FLOOR = 0.1f
        private const val ON_FLOOR_MAX_Y = 1.1f

        /** Mega Man on the wall or a platform drops between the two, up to this x; a claw on the wall stops him. */
        private const val DROP_GAP_MAX_X = 2f
        private const val PLATFORM_RIDER_MAX_X = 4.5f
        private const val PASSING_GAP = 0.25f

        /** The bottom barrel passes this high over the floor or higher: over a ducking Mega Man, with 0.25 to spare. */
        private const val DUCKING_SPACE_TOP = 2.15f

        /**
         * The way out of a stab: Mega Man, upright, goes this far to a side of its place, or down the wall, with
         * [STAB_CLEARANCE] to the hull. On the floor the wall steps stop him.
         */
        private const val STAB_WAY_OUT = 1.2f
        private const val STAB_CLEARANCE = 0.1f
        private const val STANDING_HEIGHT = 1.5f
        private const val WALL_X = 0.25f
        private const val WALL_STEP_WIDTH = 1f
        private const val WALL_STEP_TOP = 3f
        private const val FLOOR_TOP = 1f

        private const val SAMPLES = 32
        private const val ROOM_WIDTH = 16f
        private const val NO_POINT = -1

        private val POINTS = Array<WilyCapsuleSlingshotPoint>().also { points ->
            for (point in WilyCapsuleSlingshotPoint.entries) points.add(point)
        }

        /** The seconds that a snap of [distance] tiles takes at a top speed of [topSpeed] tiles per second. */
        fun snapDuration(distance: Float, topSpeed: Float) = distance / topSpeed + SNAP_RAMPS_TIME

        /** How far along its way (0 to 1) the hull is [time] seconds into a snap of [duration] seconds. */
        fun snapProgress(time: Float, duration: Float): Float {
            val t = time.coerceIn(0f, duration)
            val topRate = 1f / (duration - SNAP_RAMPS_TIME)
            if (t < SNAP_SPEED_UP_TIME) return topRate * t * t / (2f * SNAP_SPEED_UP_TIME)
            val left = duration - t
            if (left < SNAP_STOP_TIME) return 1f - topRate * left * left / (2f * SNAP_STOP_TIME)
            return topRate * (t - SNAP_SPEED_UP_TIME / 2f)
        }
    }

    var point = WilyCapsuleSlingshotPoint.LOW
        private set

    /** The claw that plants: the one on the plant's side of the hull, for a fake the other one. */
    var leftClaw = true
        private set

    val plant = Vector2()
    val plantDirection = Vector2(0f, -1f)
    val strain = Vector2()
    val stop = Vector2()
    val rest = Vector2()

    /** The hull, Mega Man and a line in tiles from the room's bottom left, mirrored: the claw plants on the left. */
    private val hull = Vector2()
    private val megaman = GameRectangle()
    private val lineStop = Vector2()
    private val lineStrain = Vector2()
    private val gaps = FloatArray(POINTS.size)

    /**
     * Sets [out] to where the attack starts: beside the wall on the side of the room away from [megamanX], level with
     * [WilyCapsuleSlingshotPoint.LOW]; with the [bottomBarrel] on, whole or broken, level with
     * [WilyCapsuleSlingshotPoint.LEDGE], so that Mega Man fits under it.
     */
    fun startPoint(megamanX: Float, room: GameRectangle, bottomBarrel: Boolean, out: Vector2): Vector2 {
        val gap = (HULL_WALL_GAP + BOUNCE_DISTANCE) * ConstVals.PPM
        val x = if (megamanX > room.getX() + room.getWidth() / 2f) room.getX() + gap else room.getMaxX() - gap
        val level = if (bottomBarrel) WilyCapsuleSlingshotPoint.LEDGE else WilyCapsuleSlingshotPoint.LOW
        return out.set(x, room.getY() + level.y * ConstVals.PPM)
    }

    /**
     * Aims a snap of the hull at [hullCenter] at a point on the other side of [room], for Mega Man in [megamanBounds].
     * It picks among the points whose shot does not touch him and whose line leaves him a way out: at random one of
     * those whose line meets him, else the one that passes nearest; once in [ANY_POINT_ODDS] any of them, so that one
     * line does not come again and again while he stays. A fake ([isFakeSnap]) uses the other claw and half the
     * strain; the snap after it passes the fake's point as [avoid], and takes it only when no other fits. Nothing
     * moves the aim after that.
     *
     * Returns false, and leaves the last aim, when no point fits him where he is now and the hull still waits for him
     * to go ([hullWaits]); else every point fits.
     */
    fun aim(
        hullCenter: Vector2,
        megamanBounds: GameRectangle,
        room: GameRectangle,
        bottomBarrel: Boolean,
        random: GameRandom,
        isFakeSnap: Boolean,
        avoid: WilyCapsuleSlingshotPoint?,
        hullWaits: Boolean
    ): Boolean {
        val tile = ConstVals.PPM.toFloat()
        hull.set(hullCenter).sub(room.getX(), room.getY()).scl(1f / tile)
        megaman.set(
            x = (megamanBounds.getX() - room.getX()) / tile,
            y = (megamanBounds.getY() - room.getY()) / tile,
            width = megamanBounds.getWidth() / tile,
            height = megamanBounds.getHeight() / tile
        )
        val roomMirrored = hull.x < ROOM_WIDTH / 2f
        if (roomMirrored) {
            hull.x = ROOM_WIDTH - hull.x
            megaman.setX(ROOM_WIDTH - megaman.getMaxX())
        }
        val shotClearance = if (megaman.getY() < ON_FLOOR_MAX_Y) SHOT_CLEARANCE_ON_FLOOR else SHOT_CLEARANCE
        val anchorX = if (isFakeSnap) Phase2ConstVals.TENTACLE_OFFSET_X else -Phase2ConstVals.TENTACLE_OFFSET_X
        for (i in 0 until POINTS.size) {
            planLine(
                point = POINTS[i],
                bottomBarrel = bottomBarrel,
                strainRatio = 1f
            )
            val flightLongEnough = POINTS[i] != avoid && lineStrain.dst(lineStop) >= MIN_FLIGHT
            val gap = if (flightLongEnough) lineGap(POINTS[i]) else Float.NaN
            val shotLeavesSpace = shotGap(
                anchorX = anchorX,
                point = POINTS[i]
            ) >= shotClearance &&
                (!bottomBarrel || fitsUnderBottomBarrel(stepOut = STAB_WAY_OUT)) &&
                (gap >= PASSING_GAP || !stopsDrop(POINTS[i]))
            gaps[i] = if (shotLeavesSpace || !hullWaits) gap else Float.NaN
        }
        val picked = pick(random)
        if (picked == NO_POINT) return avoid != null && aim(
            hullCenter = hullCenter,
            megamanBounds = megamanBounds,
            room = room,
            bottomBarrel = bottomBarrel,
            random = random,
            isFakeSnap = isFakeSnap,
            avoid = null,
            hullWaits = hullWaits
        )

        point = POINTS[picked]
        leftClaw = roomMirrored == isFakeSnap
        planLine(
            point = point,
            bottomBarrel = bottomBarrel,
            strainRatio = if (isFakeSnap) FAKE_STRAIN_RATIO else 1f
        )
        plantDirection.set(if (roomMirrored) -point.directionX else point.directionX, point.directionY)
        toRoom(
            x = point.x,
            y = point.y,
            roomMirrored = roomMirrored,
            room = room,
            out = plant
        )
        toRoom(
            x = lineStrain.x,
            y = lineStrain.y,
            roomMirrored = roomMirrored,
            room = room,
            out = strain
        )
        toRoom(
            x = lineStop.x,
            y = lineStop.y,
            roomMirrored = roomMirrored,
            room = room,
            out = stop
        )
        rest.set(strain).sub(stop).nor().scl(BOUNCE_DISTANCE * tile).add(stop)
        return true
    }

    /**
     * Whether a stab of the free claw at Mega Man's place, at the time of the last [aim], leaves him a way out: a place
     * beside it that he reaches upright, clear of the hull where it is and where it strains to and clear of the claw's
     * shot, and that the bottom barrel then passes over a duck. A hull that hangs low over a ducking Mega Man leaves him
     * none. On the wall ([onWall]) he drops to the wall step, or to the floor beside it when the stab reaches the step;
     * neither the hull nor the planted claw may be under him.
     */
    fun stabLeavesWayOut(onWall: Boolean, bottomBarrel: Boolean): Boolean {
        val left = megaman.getX()
        val feet = megaman.getY()
        if (onWall) {
            val onStep = feet - STAB_WAY_OUT >= WALL_STEP_TOP
            val inward = if (left < ROOM_WIDTH / 2f) STAB_WAY_OUT else -STAB_WAY_OUT
            return !stopsDrop(point) && wayOutClear(
                toX = if (onStep) left else left + inward,
                bottom = if (onStep) WALL_STEP_TOP else FLOOR_TOP,
                bottomBarrel = bottomBarrel
            )
        }
        val lowest = if (feet < WALL_STEP_TOP) WALL_STEP_WIDTH else WALL_X
        val highest = ROOM_WIDTH - lowest - megaman.getWidth()
        for (toX in floatArrayOf(left - STAB_WAY_OUT, left + STAB_WAY_OUT)) {
            if (toX in lowest..highest && wayOutClear(
                toX = toX,
                bottom = feet,
                bottomBarrel = bottomBarrel
            )) return true
        }
        return false
    }

    /** Whether an upright Mega Man goes from his place to [toX] (his left side), down to [bottom], and ducks there. */
    private fun wayOutClear(toX: Float, bottom: Float, bottomBarrel: Boolean): Boolean {
        val left = megaman.getX()
        val feet = megaman.getY()
        val width = megaman.getWidth()
        val height = megaman.getHeight()
        megaman.set(
            x = minOf(left, toX),
            y = bottom,
            width = abs(toX - left) + width,
            height = feet + STANDING_HEIGHT - bottom
        )
        val lineClearOfMegaman = hullGap(hull) >= STAB_CLEARANCE && hullGap(lineStrain) >= STAB_CLEARANCE &&
            shotGap(
                anchorX = -Phase2ConstVals.TENTACLE_OFFSET_X,
                point = point
            ) > 0f &&
            (!bottomBarrel || (bottomBarrelGap(hull) >= STAB_CLEARANCE && bottomBarrelGap(lineStrain) >= STAB_CLEARANCE))
        megaman.set(
            x = toX,
            y = bottom,
            width = width,
            height = height
        )
        val fits = lineClearOfMegaman && (!bottomBarrel || fitsUnderBottomBarrel(stepOut = 0f))
        megaman.set(
            x = left,
            y = feet,
            width = width,
            height = height
        )
        return fits
    }

    /** The seconds that the snap takes at a top speed of [topSpeed] tiles per second. */
    fun snapDuration(topSpeed: Float) = snapDuration(
        distance = strain.dst(stop) / ConstVals.PPM,
        topSpeed = topSpeed
    )

    /** Sets [out] to the hull's place [time] seconds into a snap of [duration] seconds. */
    fun snapPoint(time: Float, duration: Float, out: Vector2): Vector2 {
        val progress = snapProgress(
            time = time,
            duration = duration
        )
        return out.set(strain).lerp(stop, progress)
    }

    /** The index of the point to take from [gaps] (NaN: the point does not fit), or [NO_POINT]. */
    private fun pick(random: GameRandom): Int {
        var nearest = Float.MAX_VALUE
        for (gap in gaps) if (!gap.isNaN()) nearest = minOf(nearest, gap)
        val widest = if (random.nextInt(
            min = 1,
            maxInclusive = ANY_POINT_ODDS
        ) == 1) Float.MAX_VALUE else nearest
        var count = 0
        for (gap in gaps) if (gap <= widest) count++
        if (count == 0) return NO_POINT
        var left = random.nextInt(
            min = 0,
            maxInclusive = count - 1
        )
        for (i in gaps.indices) if (gaps[i] <= widest && left-- == 0) return i
        return NO_POINT
    }

    /**
     * Sets [lineStop] to where the hull on its way to [point] meets the wall, the ceiling or the claw itself, and
     * [lineStrain] to where it strains back to.
     */
    private fun planLine(point: WilyCapsuleSlingshotPoint, bottomBarrel: Boolean, strainRatio: Float) {
        val toWall = if (point.x < HULL_WALL_GAP) (hull.x - HULL_WALL_GAP) / (hull.x - point.x) else 1f
        val toCeiling = if (point.y > HULL_MAX_Y) (HULL_MAX_Y - hull.y) / (point.y - hull.y) else 1f
        val way = minOf(toWall, toCeiling)
        lineStop.set(hull.x + (point.x - hull.x) * way, hull.y + (point.y - hull.y) * way)

        val backX = hull.x - lineStop.x
        val backY = hull.y - lineStop.y
        val length = Vector2.len(backX, backY)
        var distance = minOf(
            STRAIN_DISTANCE,
            roomAlong(
                at = hull.x,
                direction = backX / length,
                lowest = HULL_WALL_GAP,
                highest = ROOM_WIDTH - HULL_WALL_GAP
            ),
            roomAlong(
                at = hull.y,
                direction = backY / length,
                lowest = STRAIN_MIN_Y,
                highest = HULL_MAX_Y
            )
        ) * strainRatio
        lineStrain.set(hull)
        while (distance > 0f) {
            lineStrain.set(hull.x + backX / length * distance, hull.y + backY / length * distance)
            if (hullGap(lineStrain) >= STRAIN_CLEARANCE &&
                (!bottomBarrel || bottomBarrelGap(lineStrain) >= STRAIN_CLEARANCE)
            ) return
            distance -= STRAIN_STEP
        }
        lineStrain.set(hull)
    }

    /** How far a point at [at] goes along [direction] before it leaves [lowest] to [highest]. */
    private fun roomAlong(at: Float, direction: Float, lowest: Float, highest: Float) = when {
        direction > 0f -> maxOf(0f, (highest - at) / direction)
        direction < 0f -> maxOf(0f, (lowest - at) / direction)
        else -> Float.MAX_VALUE
    }

    /** The least space (tiles) between Mega Man and the hull on its line, or its arm at the stop; 0 when they meet. */
    private fun lineGap(point: WilyCapsuleSlingshotPoint): Float {
        var gap = armGap(
            from = lineStop,
            anchorX = -Phase2ConstVals.TENTACLE_OFFSET_X,
            point = point
        )
        val sample = GameObjectPools.fetch(Vector2::class)
        for (i in 0..SAMPLES) gap = minOf(gap, hullGap(sample.set(hull).lerp(lineStop, i / SAMPLES.toFloat())))
        return maxOf(0f, gap)
    }

    /**
     * Whether the bottom barrel passes over a ducking Mega Man, or stops before it reaches him; also when a stab sends
     * him [stepOut] tiles out of the corner that the barrel stops short of.
     */
    private fun fitsUnderBottomBarrel(stepOut: Float): Boolean {
        if (!WilyCapsuleStations.feetBelowPlatforms(megaman.getY())) return true
        val sample = GameObjectPools.fetch(Vector2::class)
        for (i in 0..SAMPLES) {
            sample.set(hull).lerp(lineStop, i / SAMPLES.toFloat())
            val overMegaman = sample.x + BOTTOM_BARREL_HALF_WIDTH > megaman.getX() &&
                sample.x - BOTTOM_BARREL_HALF_WIDTH < megaman.getMaxX() + stepOut
            if (overMegaman && sample.y - BOTTOM_BARREL_REACH < DUCKING_SPACE_TOP) return false
        }
        return true
    }

    /** The space between Mega Man and what hurts on a hull at [center]. */
    private fun hullGap(center: Vector2) = minOf(
        gapToMegaman(
            left = center.x - BODY_HALF_WIDTH,
            right = center.x + BODY_HALF_WIDTH,
            bottom = center.y - BODY_HALF_HEIGHT,
            top = center.y + BODY_HALF_HEIGHT
        ),
        gapToMegaman(
            left = center.x - BARRELS_HALF_WIDTH,
            right = center.x + BARRELS_HALF_WIDTH,
            bottom = center.y + BARRELS_BOTTOM,
            top = center.y + BARRELS_TOP
        ),
        gapToMegaman(
            left = center.x - SKULL_HALF_WIDTH,
            right = center.x + SKULL_HALF_WIDTH,
            bottom = center.y + BARRELS_TOP,
            top = center.y + SKULL_TOP
        ),
        gapToMegaman(
            left = center.x - SKULL_CAP_HALF_WIDTH,
            right = center.x + SKULL_CAP_HALF_WIDTH,
            bottom = center.y + SKULL_TOP,
            top = center.y + SKULL_CAP_TOP
        )
    )

    private fun bottomBarrelGap(center: Vector2) = gapToMegaman(
        left = center.x - BOTTOM_BARREL_HALF_WIDTH,
        right = center.x + BOTTOM_BARREL_HALF_WIDTH,
        bottom = center.y - BOTTOM_BARREL_REACH,
        top = center.y
    )

    /** Whether a claw at [point] is under Mega Man in the gap that he drops through from the wall or the platform. */
    private fun stopsDrop(point: WilyCapsuleSlingshotPoint) = point.x < DROP_GAP_MAX_X &&
        megaman.getY() >= point.y && megaman.getX() < PLATFORM_RIDER_MAX_X

    /** The space between Mega Man and the way of the claw from its folded place to [point], and its arm there. */
    private fun shotGap(anchorX: Float, point: WilyCapsuleSlingshotPoint): Float {
        val tip = WilyCapsuleTells.foldPose(
            leftClaw = anchorX < 0f,
            out = GameObjectPools.fetch(Vector2::class)
        ).add(hull.x + anchorX, hull.y + Phase2ConstVals.TENTACLE_OFFSET_Y)
        val fromX = tip.x
        val fromY = tip.y
        var gap = armGap(
            from = hull,
            anchorX = anchorX,
            point = point
        )
        for (i in 0..SAMPLES) {
            val x = fromX + (point.x - fromX) * i / SAMPLES
            val y = fromY + (point.y - fromY) * i / SAMPLES
            gap = minOf(
                gap,
                gapToMegaman(
                    left = x - CLAW_HALF_WIDTH,
                    right = x + CLAW_HALF_WIDTH,
                    bottom = y - CLAW_HALF_HEIGHT,
                    top = y + CLAW_HALF_HEIGHT
                )
            )
        }
        return gap
    }

    /** The space between Mega Man and a straight arm from the anchor at [anchorX] of a hull at [from] to its claw. */
    private fun armGap(from: Vector2, anchorX: Float, point: WilyCapsuleSlingshotPoint): Float {
        var gap = gapToMegaman(
            left = point.x - CLAW_HALF_WIDTH,
            right = point.x + CLAW_HALF_WIDTH,
            bottom = point.y - CLAW_HALF_HEIGHT,
            top = point.y + CLAW_HALF_HEIGHT
        )
        val startX = from.x + anchorX
        val startY = from.y + Phase2ConstVals.TENTACLE_OFFSET_Y
        for (i in 0..SAMPLES) {
            val x = startX + (point.x - startX) * i / SAMPLES
            val y = startY + (point.y - startY) * i / SAMPLES
            gap = minOf(gap, gapToMegaman(
                left = x,
                right = x,
                bottom = y,
                top = y
            ) - JOINT_RADIUS)
        }
        return gap
    }

    private fun gapToMegaman(left: Float, right: Float, bottom: Float, top: Float) = Vector2.len(
        maxOf(0f, left - megaman.getMaxX(), megaman.getX() - right),
        maxOf(0f, bottom - megaman.getMaxY(), megaman.getY() - top)
    )

    private fun toRoom(x: Float, y: Float, roomMirrored: Boolean, room: GameRectangle, out: Vector2): Vector2 =
        out.set(if (roomMirrored) ROOM_WIDTH - x else x, y).scl(ConstVals.PPM.toFloat()).add(room.getX(), room.getY())
}
