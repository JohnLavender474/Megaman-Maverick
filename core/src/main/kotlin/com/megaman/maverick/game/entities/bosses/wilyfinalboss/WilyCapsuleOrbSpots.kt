package com.megaman.maverick.game.entities.bosses.wilyfinalboss

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.shapes.GameRectangle
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.projectiles.WilyCapsuleOrb
import com.megaman.maverick.game.utils.OwnedArray

/**
 * The volley of two phase 2 orbs from one capsule place ([WilyCapsuleOrbSpots.plan]): where each orb leaves its hole,
 * where it pauses, and how long it pauses. Index 0 is the left orb, 1 the right one.
 */
class WilyCapsuleOrbVolley {
    val holes: Array<Vector2> = Array.with(Vector2(), Vector2())
    val pauses: Array<Vector2> = Array.with(Vector2(), Vector2())
    val delays = FloatArray(2)
}

/**
 * The preset spots that the phase 2 capsule fires its orb volleys from (`orb_spot_N` in the boss's spawn props: each
 * spot is the body center at a child object's center), the plan of a volley, and the rule that picks the spot.
 *
 * The pick judges each orb that the volley fires (the orbs of whole barrels) by its path from the pause point to
 * Mega Man's box ([verdict]), for his box now and for his box [NEXT_CELL_LEAD] on at his velocity. It ranks the
 * spots by, in order: the fewest orbs at risk of a platform, now and next together; the most sure hits now; the most
 * likely hits now; the most sure hits next; a fair strike (the pause points at least [FAIR_DISTANCE] from him); a spot
 * other than the last one; then the nearest to the capsule. For a Mega Man who stands still, the next box is the box
 * now.
 */
class WilyCapsuleOrbSpots(
    private val flyoutX: Float,
    private val flyoutY: Float,
    private val flyoutSpeed: Float,
    private val pauseDuration: Float
) {

    companion object {
        const val SPOT_KEY_PREFIX = "orb_spot_"

        /** The gap, game px, that the bottom orb keeps from a box below its pause point ([bottomPause]). */
        const val BOTTOM_PAUSE_MARGIN = 4f

        /** A pause point closer than this (tiles) to Mega Man's center strikes him too soon to read. */
        const val FAIR_DISTANCE = 3f

        /** The pick also judges the box Mega Man reaches this long (seconds) on at his velocity. */
        const val NEXT_CELL_LEAD = 0.5f

        /** A platform is in the way, and the steer has no clear detour: the orb can crash into the platform. */
        const val RISK = 0

        /** Only a ground box is in the way: the orb can hit the ground, never a platform. */
        const val SAFE = 1

        /** A platform is in the way, but the steer's detour (to its corner, then straight on) is clear. */
        const val LIKELY = 2

        /** The straight path is clear up to Mega Man: the orb flies straight into him. */
        const val SURE = 3

        private val aim = Vector2()
        private val corner = Vector2()

        /**
         * The verdict ([RISK], [SAFE], [LIKELY] or [SURE]) on an orb that launches from [from] at the center of
         * [target], at the orb's radius: the swept path up to where it first touches [target], against the
         * [platforms] and the [grounds] (4 floats per box: min x, min y, max x, max y, game px). With a platform in
         * the way, the detour is the corner that [WilyCapsuleOrb.steerTarget] picks, then straight on.
         */
        fun verdict(
            from: Vector2,
            target: GameRectangle,
            platforms: FloatArray,
            platformCount: Int,
            grounds: FloatArray,
            groundCount: Int
        ): Int {
            target.getCenter(aim)
            if (pathClear(
                from = from,
                to = aim,
                target = target,
                boxes = platforms,
                count = platformCount
            ))
                return if (pathClear(
                    from = from,
                    to = aim,
                    target = target,
                    boxes = grounds,
                    count = groundCount
                )) SURE
                else SAFE
            WilyCapsuleOrb.steerTarget(
                from = from,
                target = aim,
                radius = radius(),
                margin = WilyCapsuleOrb.STEER_DETOUR_MARGIN * ConstVals.PPM,
                boxes = platforms,
                boxCount = platformCount,
                out = corner
            )
            if (corner.epsilonEquals(aim, 0.01f)) return RISK
            val detourClear = !anyHit(
                from = from,
                to = corner,
                boxes = platforms,
                count = platformCount
            ) &&
                pathClear(
                    from = corner,
                    to = aim,
                    target = target,
                    boxes = platforms,
                    count = platformCount
                ) &&
                pathClear(
                    from = corner,
                    to = aim,
                    target = target,
                    boxes = grounds,
                    count = groundCount
                )
            return if (detourClear) LIKELY else RISK
        }

        private fun radius() = WilyCapsuleOrb.BALL_SIZE * ConstVals.PPM / 2f

        /** Whether the swept path from [from] toward [to] misses each box, up to where it first touches [target]. */
        private fun pathClear(from: Vector2, to: Vector2, target: GameRectangle, boxes: FloatArray, count: Int): Boolean {
            val entry = WilyCapsuleOrb.sweptCircleEntry(
                ax = from.x,
                ay = from.y,
                bx = to.x,
                by = to.y,
                radius = radius(),
                minX = target.getX(),
                minY = target.getY(),
                maxX = target.getMaxX(),
                maxY = target.getMaxY()
            )
            val end = if (entry < 0f) 1f else entry
            return !anyHit(
                from = from,
                toX = from.x + (to.x - from.x) * end,
                toY = from.y + (to.y - from.y) * end,
                boxes = boxes,
                count = count
            )
        }

        private fun anyHit(from: Vector2, to: Vector2, boxes: FloatArray, count: Int) = anyHit(
            from = from,
            toX = to.x,
            toY = to.y,
            boxes = boxes,
            count = count
        )

        private fun anyHit(from: Vector2, toX: Float, toY: Float, boxes: FloatArray, count: Int): Boolean {
            for (i in 0 until count) if (WilyCapsuleOrb.sweptCircleHitsBox(
                    ax = from.x,
                    ay = from.y,
                    bx = toX,
                    by = toY,
                    radius = radius(),
                    minX = boxes[i * 4],
                    minY = boxes[i * 4 + 1],
                    maxX = boxes[i * 4 + 2],
                    maxY = boxes[i * 4 + 3]
                )
            ) return true
            return false
        }
    }

    /** The spots, as body centers in game px, in the order of their keys. */
    val spots = OwnedArray { Vector2() }

    /** The index of the last spot picked, -1 for none since [load] or [reset]. */
    var lastSpotIndex = -1
        private set

    private var platforms = FloatArray(8)
    private val platformCount = IntArray(1)
    private var grounds = FloatArray(0)
    private var groundCount = 0
    private val volley = WilyCapsuleOrbVolley()
    private val next = GameRectangle()
    private val targetCenter = Vector2()

    /**
     * Reads the spots `orb_spot_1`, `orb_spot_2` and on from [spawnProps], and the [groundBoxes] the orbs can hit;
     * throws when there is no `orb_spot_1`.
     */
    fun load(spawnProps: Properties, groundBoxes: Array<GameRectangle>) {
        spots.clear()
        var index = 1
        while (spawnProps.containsKey("$SPOT_KEY_PREFIX$index")) {
            val spot = spawnProps.get("$SPOT_KEY_PREFIX$index", RectangleMapObject::class)!!
            spot.rectangle.getCenter(spots.add())
            index++
        }
        if (spots.isEmpty) throw IllegalStateException("WilyCapsuleOrbSpots: no ${SPOT_KEY_PREFIX}1 in the spawn props")
        if (grounds.size < groundBoxes.size * 4) grounds = FloatArray(groundBoxes.size * 4)
        groundCount = groundBoxes.size
        for (i in 0 until groundBoxes.size) {
            val box = groundBoxes[i]
            grounds[i * 4] = box.getX()
            grounds[i * 4 + 1] = box.getY()
            grounds[i * 4 + 2] = box.getMaxX()
            grounds[i * 4 + 3] = box.getMaxY()
        }
        lastSpotIndex = -1
    }

    fun reset() {
        lastSpotIndex = -1
    }

    /**
     * Plans the volley of a capsule whose body center is [center]: the holes from [WilyCapsuleCannons], each pause point
     * [flyoutX] (tiles) to its side and [flyoutY] (tiles) up from the center, moved off the platforms
     * ([WilyCapsuleStations.orbPauseX]), and the delays that launch both orbs [pauseDuration] after the later arrival
     * at [flyoutSpeed] (game px per second).
     */
    fun plan(center: Vector2, room: GameRectangle, out: WilyCapsuleOrbVolley): WilyCapsuleOrbVolley {
        for (side in 0..1) {
            val sign = if (side == 0) -1f else 1f
            out.holes[side].set(
                center.x + sign * WilyCapsuleCannons.SIDE_HOLE_X,
                center.y + WilyCapsuleCannons.SIDE_HOLE_Y
            )
            val flyoutTileX = (center.x + sign * flyoutX * ConstVals.PPM - room.getX()) / ConstVals.PPM
            out.pauses[side].set(
                room.getX() + WilyCapsuleStations.orbPauseX(flyoutTileX) * ConstVals.PPM,
                center.y + flyoutY * ConstVals.PPM
            )
        }
        val leftFlight = out.holes[0].dst(out.pauses[0]) / flyoutSpeed
        val rightFlight = out.holes[1].dst(out.pauses[1]) / flyoutSpeed
        val lastArrival = maxOf(leftFlight, rightFlight)
        out.delays[0] = pauseDuration + lastArrival - leftFlight
        out.delays[1] = pauseDuration + lastArrival - rightFlight
        return out
    }

    /**
     * Sets [out] to the pause point of the hard-mode bottom orb: [distance] (game px) straight down from [mouth], or
     * short of the first platform or ground box on that path, [BOTTOM_PAUSE_MARGIN] game px clear of it, so that the
     * orb's flight out of the mouth never touches a box. The volley and spot tests ([plan], [choose]) judge only the
     * side orbs; nothing there covers the bottom barrel.
     */
    fun bottomPause(mouth: Vector2, distance: Float, out: Vector2): Vector2 {
        platforms = WilyCapsuleOrb.collectPlatformBoxes(
            into = platforms,
            count = platformCount
        )
        val radius = WilyCapsuleOrb.BALL_SIZE * ConstVals.PPM / 2f + BOTTOM_PAUSE_MARGIN
        var reach = shortestReach(
            mouth = mouth,
            distance = distance,
            radius = radius,
            boxes = platforms,
            count = platformCount[0],
            reach = distance
        )
        reach = shortestReach(
            mouth = mouth,
            distance = distance,
            radius = radius,
            boxes = grounds,
            count = groundCount,
            reach = reach
        )
        return out.set(mouth.x, mouth.y - reach)
    }

    private fun shortestReach(
        mouth: Vector2,
        distance: Float,
        radius: Float,
        boxes: FloatArray,
        count: Int,
        reach: Float
    ): Float {
        var shortest = reach
        for (i in 0 until count) {
            val entry = WilyCapsuleOrb.sweptCircleEntry(
                ax = mouth.x,
                ay = mouth.y,
                bx = mouth.x,
                by = mouth.y - distance,
                radius = radius,
                minX = boxes[i * 4],
                minY = boxes[i * 4 + 1],
                maxX = boxes[i * 4 + 2],
                maxY = boxes[i * 4 + 3]
            )
            if (entry >= 0f) shortest = minOf(shortest, entry * distance)
        }
        return shortest
    }

    /**
     * Picks the spot of the next volley for the capsule at [capsule] and Mega Man's box [target] moving at [velocity]
     * (game px per second), in [room] (see the class doc), judging only the orbs that fire: the left one with
     * [leftFires], the right one with [rightFires]; returns its index, which [lastSpotIndex] keeps.
     */
    fun choose(
        capsule: Vector2,
        target: GameRectangle,
        velocity: Vector2,
        room: GameRectangle,
        leftFires: Boolean,
        rightFires: Boolean
    ): Int {
        platforms = WilyCapsuleOrb.collectPlatformBoxes(
            into = platforms,
            count = platformCount
        )
        next.set(target)
        next.setX(
            (target.getX() + velocity.x * NEXT_CELL_LEAD).coerceIn(room.getX(), room.getMaxX() - target.getWidth())
        )
        next.setY(
            (target.getY() + velocity.y * NEXT_CELL_LEAD).coerceIn(room.getY(), room.getMaxY() - target.getHeight())
        )
        target.getCenter(targetCenter)
        var best = -1
        var bestRank = -1
        var bestDistance = Float.MAX_VALUE
        for (i in 0 until spots.size) {
            plan(
                center = spots[i],
                room = room,
                out = volley
            )
            var riskNow = 0
            var sureNow = 0
            var likelyNow = 0
            var riskNext = 0
            var sureNext = 0
            var fair = 1
            for (side in 0..1) {
                if (!(if (side == 0) leftFires else rightFires)) continue
                val pause = volley.pauses[side]
                val now = verdict(
                    from = pause,
                    target = target,
                    platforms = platforms,
                    platformCount = platformCount[0],
                    grounds = grounds,
                    groundCount = groundCount
                )
                if (now == RISK) riskNow++
                if (now == SURE) sureNow++
                if (now >= LIKELY) likelyNow++
                val later = verdict(
                    from = pause,
                    target = next,
                    platforms = platforms,
                    platformCount = platformCount[0],
                    grounds = grounds,
                    groundCount = groundCount
                )
                if (later == RISK) riskNext++
                if (later == SURE) sureNext++
                if (pause.dst(targetCenter) < FAIR_DISTANCE * ConstVals.PPM) fair = 0
            }
            val notLast = if (i != lastSpotIndex) 1 else 0
            val rank = ((((4 - riskNow - riskNext) * 10 + sureNow) * 10 + likelyNow) * 10 + sureNext) * 100 +
                fair * 10 + notLast
            val distance = spots[i].dst(capsule)
            if (rank > bestRank || (rank == bestRank && distance < bestDistance)) {
                best = i
                bestRank = rank
                bestDistance = distance
            }
        }
        lastSpotIndex = best
        return best
    }
}
