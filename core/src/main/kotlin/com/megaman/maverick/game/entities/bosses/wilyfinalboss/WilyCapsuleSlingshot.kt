package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import kotlin.math.abs

/** Where Mega Man is when a slingshot snap picks its place. */
enum class WilyCapsuleSlingshotZone { FLOOR, WALL, PLATFORM }

/**
 * Where one snap of the phase 2 slingshot goes (owner, 2026-12-21), in game px; the sizes here are in tiles, and a place
 * is measured from the room's bottom left. The claw plants at [plant], pointing into the surface along [plantDirection];
 * the hull strains away from it to [strain], then snaps to [landing]. Each zone leaves one open spot:
 * - floor: past the hull, on Mega Man's far side. On a wall step the open spot is the floor right beside it; in the
 *   corner beside a step the hull stays higher, and he ducks under it;
 * - wall: under the hull. It stays high enough that Mega Man is safe on the wall step;
 * - platform: under the platform, off its wall side.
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

        /** The hull strains back this far, and never nearer to Mega Man than [STRAIN_CLEARANCE] when it backs toward him. */
        const val STRAIN_DISTANCE = 1.4f
        const val STRAIN_CLEARANCE = 4f

        /**
         * A hull this near the wall or the platform rider it aims at (x) strains level toward the room's center instead, so
         * it opens the way down beside the wall.
         */
        const val STRAIN_NEAR_X = 5f

        /** A floor snap lands this far short of Mega Man: its core covers him, and the way past it is short. */
        const val FLOOR_LANDING_SHORT = 1f

        /** The nearest a floor snap lands to the wall, with no overshoot: its slack arm stays off the floor beside the step. */
        const val FLOOR_HULL_MIN_X = 4.3f

        /** A floor claw plants this far from Mega Man, on the hull's side, and [PLANT_WALL_GAP] from the room's sides. */
        const val FLOOR_PLANT_CLEARANCE = 2f
        const val PLANT_WALL_GAP = 2f

        /** A hull this near Mega Man (x) has no side to come from: it goes to his side toward the room's center. */
        const val MIN_SIDE_DISTANCE = 1f

        /** The hull x over a wall step snap: a barrel reaches the step, the core stops short of the floor beside it. */
        const val STEP_HULL_X = 4.1f

        /** The claw of a wall step snap plants this far from the wall, so that the slack arm stays off that floor. */
        const val STEP_PLANT_X = 3.75f

        /**
         * Mega Man on the floor nearer the wall than this is in the corner: a hull on the low line would leave him no way
         * out. The hull's height there: its core hits him standing, not ducking.
         */
        const val CORNER_X = 2.35f
        const val CORNER_HULL_Y = 4.3f

        /** Mega Man is on the wall nearer than [WALL_X] with his feet over [WALL_FEET_Y], 1 tile over the step's top. */
        const val WALL_X = 2f
        const val WALL_FEET_Y = 4f
        private const val WALL_FACE_X = 0.25f

        /** A wall snap's hull x: the skull and a barrel reach the wall, the claw's arm stays off the step. */
        const val WALL_HULL_X = 3.85f

        /** A wall snap's hull center is this far under his, so that the skull and a barrel cover him. */
        const val WALL_HULL_BELOW = 1f

        /** The lowest hull of a wall snap: its barrels pass over the head of Mega Man standing on the step. */
        const val WALL_HULL_MIN_Y = 5.5f

        /**
         * A wall claw plants this far over his center. With no room for that, or with its arm (from the claw's anchor, off
         * the hull center by [ARM_X] and [ARM_Y]) less than [ARM_CLEARANCE] from him, it takes the ceiling at
         * [CEILING_PLANT_X].
         */
        const val WALL_PLANT_ABOVE = 2.5f
        const val CEILING_Y = 13f
        const val CEILING_PLANT_X = 3.75f
        const val ARM_X = 1.5f
        const val ARM_Y = -1.5f
        const val ARM_CLEARANCE = 0.6f

        private const val PLATFORM_X = 3f
        private const val PLATFORM_HALF_WIDTH = 1f
        private const val PLATFORM_BOTTOM = 6f
        private const val PLATFORM_TOP = 7f
        private const val STANDING_HALF_WIDTH = 0.5f

        /** The hull over a platform: its core covers Mega Man there. */
        const val PLATFORM_HULL_Y = 8.5f
        const val PLATFORM_HULL_MAX_X = 4.3f

        /**
         * A claw takes the platform's top only from above, with Mega Man at least this far past the platform's center on
         * the side away from the hull; else it takes the underside.
         */
        const val TOP_PLANT_CLEARANCE = 1.25f

        /** The planted claw of a fake is this far from the hull, on the side away from Mega Man. */
        const val FAKE_PLANT_DISTANCE = 4f

        private const val STEP_REACH_X = 1.5f
        private const val FEET_ON_STEP_Y = 2.5f
        private const val ROOM_WIDTH = 16f
        private const val SNAP_PULL_RATIO = 0.8f
        private const val SNAP_OVERSHOOT = 0.05f

        /**
         * How far along its way (0 to 1) the hull is after [ratio] of the snap's time: a slow first pull, a fast middle and
         * a small overshoot.
         */
        fun snapProgress(ratio: Float): Float {
            val r = ratio.coerceIn(0f, 1f)
            if (r < SNAP_PULL_RATIO) {
                val pull = r / SNAP_PULL_RATIO
                return pull * pull * pull * (3.3f - 2.3f * pull)
            }
            return 1f + SNAP_OVERSHOOT * MathUtils.sin(MathUtils.PI * (r - SNAP_PULL_RATIO) / (1f - SNAP_PULL_RATIO))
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
    val landing = Vector2()

    private var megamanRightOfPlant = false
    private val aimedPlant = Vector2()
    private val aimedLanding = Vector2()
    private var aimedZone = WilyCapsuleSlingshotZone.FLOOR
    private val aimedDirection = Vector2()
    private var aimedByWall = false

    /** The landing is close beside the wall or its step: an overshoot would close the open spot there. */
    private var landsByWall = false

    /**
     * Aims a snap of the hull at [hull] at Mega Man ([megaman] his bounds, [velocity] in game px per second), in [room]
     * over [grounds]; the low line is at [lineY].
     */
    fun aim(
        hull: Vector2,
        megaman: GameRectangle,
        velocity: Vector2,
        room: GameRectangle,
        grounds: Array<GameRectangle>,
        lineY: Float
    ) {
        pick(
            hull = hull,
            megaman = megaman,
            velocity = velocity,
            room = room,
            grounds = grounds,
            lineY = lineY
        )
        zone = aimedZone
        plant.set(aimedPlant)
        plantDirection.set(aimedDirection)
        landing.set(aimedLanding)
        landsByWall = aimedByWall
        leftClaw = plant.x < hull.x
        megamanRightOfPlant = megaman.getX() + megaman.getWidth() / 2f > plant.x
    }

    /**
     * Locks the landing as the claw plants: it moves to where Mega Man is now, unless he left the zone or crossed the
     * planted claw. Nothing moves it after that.
     */
    fun lockLanding(
        hull: Vector2,
        megaman: GameRectangle,
        velocity: Vector2,
        room: GameRectangle,
        grounds: Array<GameRectangle>,
        lineY: Float
    ) {
        pick(
            hull = hull,
            megaman = megaman,
            velocity = velocity,
            room = room,
            grounds = grounds,
            lineY = lineY
        )
        if (aimedZone != zone) return
        val rightOfPlant = megaman.getX() + megaman.getWidth() / 2f > plant.x
        if (zone == WilyCapsuleSlingshotZone.FLOOR && rightOfPlant != megamanRightOfPlant) return
        landing.set(aimedLanding)
        landsByWall = aimedByWall
    }

    /**
     * Sets a fake: the claw on the side away from Mega Man at [megamanX] plants in the ground there, and the hull only
     * strains. Returns false when no spot there is clear of him.
     */
    fun aimFake(
        hull: Vector2,
        megamanX: Float,
        room: GameRectangle,
        grounds: Array<GameRectangle>
    ): Boolean {
        val tile = ConstVals.PPM.toFloat()
        val side = if (megamanX < hull.x) 1f else -1f
        val x = (hull.x + side * FAKE_PLANT_DISTANCE * tile)
            .coerceIn(room.getX() + PLANT_WALL_GAP * tile, room.getMaxX() - PLANT_WALL_GAP * tile)
        if (abs(x - megamanX) < FLOOR_PLANT_CLEARANCE * tile) return false
        zone = WilyCapsuleSlingshotZone.FLOOR
        plant.set(x, WilyCapsuleWalkGait.floorTopAt(x, grounds) + WilyCapsuleWalkGait.PLANT_HEIGHT * tile)
        plantDirection.set(0f, -1f)
        landing.set(hull)
        landsByWall = false
        leftClaw = side < 0f
        return true
    }

    /**
     * Sets [strain]: [STRAIN_DISTANCE] from [hull] straight away from the claw, inside the room and never under [lineY]. A
     * hull on the low line stays on it, under the platforms. A strain that backs toward Mega Man at [megaman] stops
     * [STRAIN_CLEARANCE] short of him, and one beside the wall he is on goes level ([STRAIN_NEAR_X]).
     */
    fun planStrain(hull: Vector2, megaman: Vector2, room: GameRectangle, lineY: Float) {
        val tile = ConstVals.PPM.toFloat()
        if (zone != WilyCapsuleSlingshotZone.FLOOR && abs(hull.x - megaman.x) < STRAIN_NEAR_X * tile) {
            val inward = if (megaman.x < room.getX() + room.getWidth() / 2f) 1f else -1f
            strain.set(hull.x + inward * STRAIN_DISTANCE * tile, hull.y)
            clampHull(point = strain, room = room, lineY = lineY)
            return
        }
        val awayX = hull.x - plant.x
        val awayY = hull.y - plant.y
        val length = Vector2.len(awayX, awayY)
        val scale = if (length < 1f) 0f else STRAIN_DISTANCE * tile / length
        strain.set(hull.x + awayX * scale, hull.y + awayY * scale)
        if (hull.y <= lineY + 1f) strain.y = lineY
        clampHull(point = strain, room = room, lineY = lineY)
        val near = STRAIN_CLEARANCE * tile
        val distance = strain.dst(megaman)
        if (distance >= near || distance >= hull.dst(megaman)) return
        val spare = maxOf(0f, hull.dst(megaman) - near)
        strain.sub(hull).limit(spare).add(hull)
    }

    /** Sets [out] to the hull's place after [ratio] of the snap's time; a snap that lands by the wall has no overshoot. */
    fun snapPoint(ratio: Float, room: GameRectangle, lineY: Float, out: Vector2): Vector2 {
        val progress = if (landsByWall) minOf(1f, snapProgress(ratio)) else snapProgress(ratio)
        out.set(landing).sub(strain).scl(progress).add(strain)
        return clampHull(point = out, room = room, lineY = lineY)
    }

    private fun clampHull(point: Vector2, room: GameRectangle, lineY: Float): Vector2 {
        val gap = HULL_WALL_GAP * ConstVals.PPM
        point.x = point.x.coerceIn(room.getX() + gap, room.getMaxX() - gap)
        point.y = point.y.coerceIn(lineY, room.getY() + HULL_MAX_Y * ConstVals.PPM)
        return point
    }

    private fun pick(
        hull: Vector2,
        megaman: GameRectangle,
        velocity: Vector2,
        room: GameRectangle,
        grounds: Array<GameRectangle>,
        lineY: Float
    ) {
        val tile = ConstVals.PPM.toFloat()
        val roomX = (megaman.getX() + megaman.getWidth() / 2f - room.getX()) / tile
        val feet = (megaman.getY() - room.getY()) / tile
        val mirrored = roomX > ROOM_WIDTH / 2f
        val out = if (mirrored) -1f else 1f
        val x = if (mirrored) ROOM_WIDTH - roomX else roomX
        val hullX = (hull.x - room.getX()) / tile
        val leadX = velocity.x * out / tile * LEAD_TIME
        val centerY = feet + megaman.getHeight() / tile / 2f + velocity.y / tile * LEAD_TIME
        val overPlatform = abs(x - PLATFORM_X) <= PLATFORM_HALF_WIDTH + STANDING_HALF_WIDTH
        when {
            overPlatform && !WilyCapsuleStations.feetBelowPlatforms(feet) -> pickPlatform(
                x = x,
                leadX = leadX,
                hullX = if (mirrored) ROOM_WIDTH - hullX else hullX,
                hullY = (hull.y - room.getY()) / tile
            )

            x <= WALL_X && feet >= WALL_FEET_Y -> pickWall(
                x = x,
                centerY = centerY,
                headY = feet + megaman.getHeight() / tile,
                hullX = if (mirrored) ROOM_WIDTH - hullX else hullX,
                hullY = (hull.y - room.getY()) / tile
            )

            else -> pickFloor(
                x = x,
                leadX = leadX,
                feet = feet,
                hullX = if (mirrored) ROOM_WIDTH - hullX else hullX,
                lineY = (lineY - room.getY()) / tile
            )
        }
        if (mirrored) {
            aimedPlant.x = ROOM_WIDTH - aimedPlant.x
            aimedLanding.x = ROOM_WIDTH - aimedLanding.x
            aimedDirection.x = -aimedDirection.x
        }
        aimedPlant.scl(tile).add(room.getX(), room.getY())
        aimedLanding.scl(tile).add(room.getX(), room.getY())
        if (aimedZone == WilyCapsuleSlingshotZone.FLOOR)
            aimedPlant.y = WilyCapsuleWalkGait.floorTopAt(aimedPlant.x, grounds) + WilyCapsuleWalkGait.PLANT_HEIGHT * tile
    }

    private fun pickFloor(x: Float, leadX: Float, feet: Float, hullX: Float, lineY: Float) {
        aimedZone = WilyCapsuleSlingshotZone.FLOOR
        aimedDirection.set(0f, -1f)
        val nearestX = WALL_FACE_X + STANDING_HALF_WIDTH
        val aimX = (x + leadX).coerceIn(nearestX, ROOM_WIDTH - nearestX)
        val side = if (abs(aimX - hullX) < MIN_SIDE_DISTANCE || aimX < CORNER_X || aimX < hullX) -1f else 1f
        val nearer = if (side < 0f) maxOf(x, aimX) else minOf(x, aimX)
        aimedPlant.x = (nearer - side * FLOOR_PLANT_CLEARANCE).coerceIn(PLANT_WALL_GAP, ROOM_WIDTH - PLANT_WALL_GAP)
        val onStep = x <= STEP_REACH_X && feet >= FEET_ON_STEP_Y
        val landingX = aimX - side * FLOOR_LANDING_SHORT
        aimedByWall = onStep || landingX <= FLOOR_HULL_MIN_X
        when {
            onStep -> {
                aimedPlant.x = STEP_PLANT_X
                aimedLanding.set(STEP_HULL_X, lineY)
            }

            aimX < CORNER_X -> aimedLanding.set(HULL_WALL_GAP, CORNER_HULL_Y)
            else -> aimedLanding.set(maxOf(FLOOR_HULL_MIN_X, landingX), lineY)
        }
    }

    private fun pickWall(x: Float, centerY: Float, headY: Float, hullX: Float, hullY: Float) {
        aimedZone = WilyCapsuleSlingshotZone.WALL
        aimedByWall = true
        aimedLanding.set(WALL_HULL_X, (centerY - WALL_HULL_BELOW).coerceIn(WALL_HULL_MIN_Y, HULL_MAX_Y))
        val plantX = WALL_FACE_X + WilyCapsuleWalkGait.PLANT_HEIGHT
        val plantY = centerY + WALL_PLANT_ABOVE
        if (plantY <= CEILING_Y - WilyCapsuleWalkGait.SOLE_HALF_WIDTH && armClears(
                x = x,
                headY = headY,
                plantX = plantX,
                plantY = plantY,
                hullX = hullX,
                hullY = hullY
            )
        ) {
            aimedDirection.set(-1f, 0f)
            aimedPlant.set(plantX, plantY)
        } else {
            aimedDirection.set(0f, 1f)
            aimedPlant.set(CEILING_PLANT_X, CEILING_Y - WilyCapsuleWalkGait.PLANT_HEIGHT)
        }
    }

    /** Whether the arm from a hull at ([hullX], [hullY]) passes over the head of Mega Man, who is at [x] by the wall. */
    private fun armClears(
        x: Float,
        headY: Float,
        plantX: Float,
        plantY: Float,
        hullX: Float,
        hullY: Float
    ): Boolean {
        val anchorX = hullX - ARM_X
        val anchorY = hullY + ARM_Y
        val overHead = headY + ARM_CLEARANCE
        if (anchorY >= overHead) return true
        val armX = anchorX + (plantX - anchorX) * (overHead - anchorY) / (plantY - anchorY)
        return armX >= x + STANDING_HALF_WIDTH + ARM_CLEARANCE
    }

    private fun pickPlatform(x: Float, leadX: Float, hullX: Float, hullY: Float) {
        aimedZone = WilyCapsuleSlingshotZone.PLATFORM
        aimedByWall = false
        aimedLanding.set((x + leadX).coerceIn(HULL_WALL_GAP, PLATFORM_HULL_MAX_X), PLATFORM_HULL_Y)
        val awaySide = if (hullX < PLATFORM_X) 1f else -1f
        if (hullY >= PLATFORM_HULL_Y - 1f && (x - PLATFORM_X) * awaySide >= TOP_PLANT_CLEARANCE) {
            aimedDirection.set(0f, -1f)
            aimedPlant.set(PLATFORM_X, PLATFORM_TOP + WilyCapsuleWalkGait.PLANT_HEIGHT)
        } else {
            aimedDirection.set(0f, 1f)
            aimedPlant.set(PLATFORM_X, PLATFORM_BOTTOM - WilyCapsuleWalkGait.PLANT_HEIGHT)
        }
    }
}
