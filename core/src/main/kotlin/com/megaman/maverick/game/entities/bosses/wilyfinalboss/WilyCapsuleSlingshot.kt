package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import kotlin.math.abs

/** Where Mega Man is when a slingshot snap picks its place. */
enum class WilyCapsuleSlingshotZone { FLOOR, WALL, PLATFORM }

/**
 * Where one snap of the phase 2 slingshot goes (owner, 2026-12-21), in game px; the sizes here are in tiles, and a place
 * is measured from the room's bottom left. The claw plants at [plant], pointing into the surface along [plantDirection],
 * and marks where the hull goes: the hull strains straight back to [strain], then flies along that one line to [stop].
 * - floor: the stop is over the claw, on the low line. The open spot is past the hull, on Mega Man's far side. On a wall
 *   step it is the floor right beside the step; in the corner beside a step the hull stops higher, and he ducks;
 * - wall: the line ends in the claw, on the wall over Mega Man or on the ceiling, and the hull stops where it meets the
 *   wall or the ceiling. The open spot is the wall step under the hull;
 * - platform: the claw grabs the platform's side toward the room's center, and the hull flies level onto it. The open
 *   spot is off the platform's wall side.
 *
 * The room is symmetric, so the numbers are those of its left half; the right half mirrors them.
 */
class WilyCapsuleSlingshot {

    companion object {
        /** The hull center stays this far from each side of the room, and at most this high: its art meets the wall. */
        const val HULL_WALL_GAP = 3.35f
        const val HULL_MAX_Y = 11.25f

        /** The aim leads Mega Man by this many seconds of his movement, about the flight of the claw. */
        const val LEAD_TIME = 0.2f

        /** The hull strains back this far, less where it meets a side of the room or the ceiling. */
        const val STRAIN_DISTANCE = 1.4f

        /** A strain on a line that rises from the low line may go this far under it. */
        const val STRAIN_DIP = 0.25f

        /** A fake, which strains toward Mega Man, stops this far from him. */
        const val STRAIN_CLEARANCE = 4f

        /** A snap speeds up in the first time and stops in the second, and takes no less than the third. */
        const val SNAP_SPEED_UP_TIME = 0.15f
        const val SNAP_STOP_TIME = 0.12f
        const val SNAP_MIN_DURATION = 0.5f

        /** A floor claw plants this far from Mega Man, on the hull's side, and [PLANT_WALL_GAP] from the room's sides. */
        const val FLOOR_PLANT_CLEARANCE = 2f
        const val PLANT_WALL_GAP = 2f

        /**
         * The nearest a floor snap stops to the wall, but for the corner: a barrel reaches Mega Man on the step, and the
         * arm stays off the floor beside it.
         */
        const val FLOOR_HULL_MIN_X = 4.3f

        /**
         * A hull this near Mega Man (x) has no side to come from: it goes to his side toward the room's center. So does a
         * hull over the low line when the wall side has no room for the claw.
         */
        const val MIN_SIDE_DISTANCE = 1f

        /** A hull on the low line flies at least this far toward Mega Man, if that keeps the claw this far from him. */
        const val FLOOR_MIN_FLIGHT = 0.5f
        const val FLOOR_PLANT_MIN_CLEARANCE = 1.5f

        /**
         * Mega Man on the floor nearer the wall than this is in the corner: a hull on the low line would leave him no way
         * out. The hull's height there: its arm hits him standing, not ducking.
         */
        const val CORNER_X = 2.35f
        const val CORNER_HULL_Y = 4.4f
        const val CORNER_PLANT_CLEARANCE = 2.1f

        /** Mega Man is on the wall nearer than [WALL_X] with his feet over [WALL_FEET_Y], 1 tile over the step's top. */
        const val WALL_X = 2f
        const val WALL_FEET_Y = 4f
        private const val WALL_FACE_X = 0.25f

        /** The hull x where a wall snap stops at the wall: a barrel is over the step, and the slack arm stays off it. */
        const val WALL_HULL_X = 4f

        /** The lowest stop of a wall snap: the barrels and the arm stay off Mega Man standing on the step. */
        const val WALL_HULL_MIN_Y = 5.7f

        /** A wall claw plants this far over Mega Man's center; with no room for that, it takes the ceiling. */
        const val WALL_PLANT_ABOVE = 2f
        const val CEILING_Y = 13f

        /** A wall snap starts this far over the low line, for a strain down, and no farther to Mega Man's side than this. */
        const val WALL_START_ABOVE_LINE = 0.7f
        const val WALL_START_MIN_X = 6.5f

        private const val PLATFORM_X = 3f
        private const val PLATFORM_HALF_WIDTH = 1f
        private const val STANDING_HALF_WIDTH = 0.5f

        /** The height of a platform snap, level with the platform: a barrel reaches Mega Man at its far edge. */
        const val PLATFORM_LINE_Y = 6.5f

        /** The claw on the platform's side, a little under the line so that it stays off the feet of Mega Man over it. */
        const val PLATFORM_PLANT_Y = 6.2f
        const val PLATFORM_PLANT_X = PLATFORM_X + PLATFORM_HALF_WIDTH + WilyCapsuleWalkGait.PLANT_HEIGHT

        /** A platform snap starts here, where the hull is clear of the platform, or up to [PLATFORM_START_MIN_X]. */
        const val PLATFORM_START_X = 9f
        const val PLATFORM_START_MIN_X = 7.5f

        /** The planted claw of a fake is this far from the hull, on the side away from Mega Man. */
        const val FAKE_PLANT_DISTANCE = 4f

        private const val STEP_REACH_X = 1.5f
        private const val FEET_ON_STEP_Y = 2.5f
        private const val ROOM_WIDTH = 16f
        private const val START_TOLERANCE = 0.05f
        private const val SNAP_RAMPS_TIME = (SNAP_SPEED_UP_TIME + SNAP_STOP_TIME) / 2f

        /** The seconds that a snap of [distance] tiles takes at a top speed of [topSpeed] tiles per second. */
        fun snapDuration(distance: Float, topSpeed: Float) =
            maxOf(SNAP_MIN_DURATION, distance / topSpeed + SNAP_RAMPS_TIME)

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

    var zone = WilyCapsuleSlingshotZone.FLOOR
        private set

    /** The claw that plants: the one on the plant's side of the hull. */
    var leftClaw = true
        private set

    val plant = Vector2()
    val plantDirection = Vector2(0f, -1f)
    val strain = Vector2()
    val stop = Vector2()

    /**
     * Sets [out] to where the hull starts a snap at [megaman]: the room's center, on the low line or a little over it for
     * the wall; or beside the platform he is on, level with it.
     */
    fun startPoint(megaman: GameRectangle, room: GameRectangle, lineY: Float, out: Vector2): Vector2 {
        val tile = ConstVals.PPM.toFloat()
        val centerX = room.getX() + room.getWidth() / 2f
        return when (zoneOf(megaman = megaman, room = room)) {
            WilyCapsuleSlingshotZone.FLOOR -> out.set(centerX, lineY)
            WilyCapsuleSlingshotZone.WALL -> out.set(centerX, lineY + WALL_START_ABOVE_LINE * tile)
            WilyCapsuleSlingshotZone.PLATFORM -> {
                val x = if (isMirrored(megaman = megaman, room = room)) ROOM_WIDTH - PLATFORM_START_X else PLATFORM_START_X
                out.set(room.getX() + x * tile, room.getY() + PLATFORM_LINE_Y * tile)
            }
        }
    }

    /**
     * Whether a snap at [megaman] can start from [hull]. A floor snap starts anywhere; a wall or a platform snap needs its
     * own height, and its line would close the open spot from right beside him.
     */
    fun startsWell(hull: Vector2, megaman: GameRectangle, room: GameRectangle, lineY: Float): Boolean {
        val tile = ConstVals.PPM.toFloat()
        val roomX = (hull.x - room.getX()) / tile
        val x = if (isMirrored(megaman = megaman, room = room)) ROOM_WIDTH - roomX else roomX
        return when (zoneOf(megaman = megaman, room = room)) {
            WilyCapsuleSlingshotZone.FLOOR -> true
            WilyCapsuleSlingshotZone.WALL -> x >= WALL_START_MIN_X &&
                abs(hull.y - lineY - WALL_START_ABOVE_LINE * tile) <= START_TOLERANCE * tile

            WilyCapsuleSlingshotZone.PLATFORM -> x >= PLATFORM_START_MIN_X &&
                abs(hull.y - room.getY() - PLATFORM_LINE_Y * tile) <= START_TOLERANCE * tile
        }
    }

    /**
     * Aims a snap of the hull at [hull], a good start ([startsWell]), at Mega Man ([megaman] his bounds, [velocity] in game
     * px per second), in [room] over [grounds]; the low line is at [lineY]. Nothing moves the aim after that.
     */
    fun aim(
        hull: Vector2,
        megaman: GameRectangle,
        velocity: Vector2,
        room: GameRectangle,
        grounds: Array<GameRectangle>,
        lineY: Float
    ) {
        val tile = ConstVals.PPM.toFloat()
        val mirrored = isMirrored(megaman = megaman, room = room)
        val roomX = (megaman.getX() + megaman.getWidth() / 2f - room.getX()) / tile
        val x = if (mirrored) ROOM_WIDTH - roomX else roomX
        val feet = (megaman.getY() - room.getY()) / tile
        val roomHullX = (hull.x - room.getX()) / tile
        val hullX = if (mirrored) ROOM_WIDTH - roomHullX else roomHullX
        val hullY = (hull.y - room.getY()) / tile
        val leadX = velocity.x * (if (mirrored) -1f else 1f) / tile * LEAD_TIME
        zone = zoneOf(megaman = megaman, room = room)
        when (zone) {
            WilyCapsuleSlingshotZone.PLATFORM -> {
                plantDirection.set(-1f, 0f)
                plant.set(PLATFORM_PLANT_X, PLATFORM_PLANT_Y)
                stop.set(PLATFORM_PLANT_X, PLATFORM_LINE_Y)
            }

            WilyCapsuleSlingshotZone.WALL -> aimAtWall(
                centerY = feet + megaman.getHeight() / tile / 2f,
                leadY = velocity.y / tile * LEAD_TIME,
                hullX = hullX,
                hullY = hullY
            )

            WilyCapsuleSlingshotZone.FLOOR -> aimAtFloor(
                x = x,
                leadX = leadX,
                feet = feet,
                hullX = hullX,
                hullY = hullY,
                lineY = (lineY - room.getY()) / tile
            )
        }
        if (mirrored) {
            plant.x = ROOM_WIDTH - plant.x
            stop.x = ROOM_WIDTH - stop.x
            plantDirection.x = -plantDirection.x
        }
        plant.scl(tile).add(room.getX(), room.getY())
        stop.scl(tile).add(room.getX(), room.getY())
        if (zone == WilyCapsuleSlingshotZone.FLOOR) plant.y = floorPlantY(x = plant.x, grounds = grounds)
        leftClaw = plant.x < hull.x
        planStrain(
            hull = hull,
            room = room,
            lineY = lineY,
            distance = STRAIN_DISTANCE * tile
        )
    }

    /**
     * Sets a fake: the claw on the side away from Mega Man ([megaman] his center) plants in the ground there, and the hull
     * only strains, level. Returns false when no spot there is clear of him.
     */
    fun aimFake(
        hull: Vector2,
        megaman: Vector2,
        room: GameRectangle,
        grounds: Array<GameRectangle>,
        lineY: Float
    ): Boolean {
        val tile = ConstVals.PPM.toFloat()
        val side = if (megaman.x < hull.x) 1f else -1f
        val x = (hull.x + side * FAKE_PLANT_DISTANCE * tile)
            .coerceIn(room.getX() + PLANT_WALL_GAP * tile, room.getMaxX() - PLANT_WALL_GAP * tile)
        if (abs(x - megaman.x) < FLOOR_PLANT_CLEARANCE * tile) return false
        zone = WilyCapsuleSlingshotZone.FLOOR
        plant.set(x, floorPlantY(x = x, grounds = grounds))
        plantDirection.set(0f, -1f)
        stop.set(x, hull.y)
        leftClaw = side < 0f
        planStrain(
            hull = hull,
            room = room,
            lineY = lineY,
            distance = (hull.dst(megaman) - STRAIN_CLEARANCE * tile).coerceIn(0f, STRAIN_DISTANCE * tile)
        )
        return true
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

    private fun zoneOf(megaman: GameRectangle, room: GameRectangle): WilyCapsuleSlingshotZone {
        val roomX = (megaman.getX() + megaman.getWidth() / 2f - room.getX()) / ConstVals.PPM
        val x = minOf(roomX, ROOM_WIDTH - roomX)
        val feet = (megaman.getY() - room.getY()) / ConstVals.PPM
        val overPlatform = abs(x - PLATFORM_X) <= PLATFORM_HALF_WIDTH + STANDING_HALF_WIDTH
        return when {
            overPlatform && !WilyCapsuleStations.feetBelowPlatforms(feet) -> WilyCapsuleSlingshotZone.PLATFORM
            x <= WALL_X && feet >= WALL_FEET_Y -> WilyCapsuleSlingshotZone.WALL
            else -> WilyCapsuleSlingshotZone.FLOOR
        }
    }

    private fun isMirrored(megaman: GameRectangle, room: GameRectangle) =
        megaman.getX() + megaman.getWidth() / 2f > room.getX() + room.getWidth() / 2f

    private fun floorPlantY(x: Float, grounds: Array<GameRectangle>) = WilyCapsuleWalkGait.floorTopAt(
        x = x,
        grounds = grounds
    ) + WilyCapsuleWalkGait.PLANT_HEIGHT * ConstVals.PPM

    private fun aimAtFloor(x: Float, leadX: Float, feet: Float, hullX: Float, hullY: Float, lineY: Float) {
        plantDirection.set(0f, -1f)
        val nearestX = WALL_FACE_X + STANDING_HALF_WIDTH
        val aimX = (x + leadX).coerceIn(nearestX, ROOM_WIDTH - nearestX)
        val onStep = x <= STEP_REACH_X && feet >= FEET_ON_STEP_Y
        if (!onStep && maxOf(x, aimX) < CORNER_X) {
            plant.x = maxOf(HULL_WALL_GAP, maxOf(x, aimX) + CORNER_PLANT_CLEARANCE)
            stop.set(plant.x, CORNER_HULL_Y)
            return
        }
        val onLine = hullY <= lineY + START_TOLERANCE
        val fromWallSide = aimX - hullX >= MIN_SIDE_DISTANCE &&
            (onLine || minOf(x, aimX) - FLOOR_PLANT_CLEARANCE >= FLOOR_HULL_MIN_X)
        val side = if (fromWallSide) 1f else -1f
        val nearer = if (side < 0f) maxOf(x, aimX) else minOf(x, aimX)
        var short = FLOOR_PLANT_CLEARANCE
        if (onLine) short = minOf(short, (nearer - hullX) * side - FLOOR_MIN_FLIGHT)
        short = maxOf(short, FLOOR_PLANT_MIN_CLEARANCE)
        plant.x = (nearer - side * short).coerceIn(FLOOR_HULL_MIN_X, ROOM_WIDTH - FLOOR_HULL_MIN_X)
        stop.set(plant.x, lineY)
    }

    private fun aimAtWall(centerY: Float, leadY: Float, hullX: Float, hullY: Float) {
        val highest = CEILING_Y - WilyCapsuleWalkGait.SOLE_HALF_WIDTH
        if (centerY + WALL_PLANT_ABOVE <= highest) {
            plantDirection.set(-1f, 0f)
            plant.x = WALL_FACE_X + WilyCapsuleWalkGait.PLANT_HEIGHT
            val wayToStop = (hullX - WALL_HULL_X) / (hullX - plant.x)
            val lowest = hullY + (WALL_HULL_MIN_Y - hullY) / wayToStop
            plant.y = minOf(highest, maxOf(lowest, centerY + maxOf(0f, leadY) + WALL_PLANT_ABOVE))
            stop.set(plant).sub(hullX, hullY).scl(wayToStop).add(hullX, hullY)
        } else {
            plantDirection.set(0f, 1f)
            stop.set(WALL_HULL_X, HULL_MAX_Y)
            val plantY = CEILING_Y - WilyCapsuleWalkGait.PLANT_HEIGHT
            plant.set(stop).sub(hullX, hullY).scl((plantY - hullY) / (HULL_MAX_Y - hullY)).add(hullX, hullY)
        }
    }

    /** Sets [strain]: up to [distance] from [hull] straight away from [stop], as far as the room leaves it. */
    private fun planStrain(hull: Vector2, room: GameRectangle, lineY: Float, distance: Float) {
        val tile = ConstVals.PPM.toFloat()
        val gap = HULL_WALL_GAP * tile
        strain.set(hull).sub(stop).nor()
        val roomX = roomAlong(
            at = hull.x,
            direction = strain.x,
            lowest = room.getX() + gap,
            highest = room.getMaxX() - gap
        )
        val roomY = roomAlong(
            at = hull.y,
            direction = strain.y,
            lowest = lineY - STRAIN_DIP * tile,
            highest = room.getY() + HULL_MAX_Y * tile
        )
        strain.scl(minOf(distance, roomX, roomY)).add(hull)
    }

    /** How far a point at [at] goes along [direction] before it leaves [lowest] to [highest]. */
    private fun roomAlong(at: Float, direction: Float, lowest: Float, highest: Float) = when {
        direction > 0f -> maxOf(0f, (highest - at) / direction)
        direction < 0f -> maxOf(0f, (lowest - at) / direction)
        else -> Float.MAX_VALUE
    }
}
