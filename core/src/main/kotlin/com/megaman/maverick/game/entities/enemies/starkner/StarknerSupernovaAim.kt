package com.megaman.maverick.game.entities.enemies.starkner

import com.badlogic.gdx.math.Intersector
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SUPERNOVA_AIM_DISTANCE_STEP
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SUPERNOVA_AIM_HIT_RADIUS
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SUPERNOVA_AIM_SHOT_STEP
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SUPERNOVA_SHARDS
import com.megaman.maverick.game.entities.enemies.Starkner.Companion.SUPERNOVA_SHARD_START_DISTANCE
import com.megaman.maverick.game.utils.GameObjectPools
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Puts in [out] the spot that the supernova star moves to before it bursts, and returns how far the best of its
 * [SUPERNOVA_SHARDS] shards passes from [target] there: 0 for a hit. All lengths are in game px.
 *
 * The candidates are the star's own spot [from], and spots on each shard line through [target], from [minDistance] to
 * [maxDistance] before it: the nearest point of the line to [from] and a spot every [SUPERNOVA_AIM_DISTANCE_STEP]
 * tiles. A spot counts only when [canFlyTo] allows the flight to it and that flight keeps [minDistance] from [target],
 * so the star does not fly into the player. A shard flies from [SUPERNOVA_SHARD_START_DISTANCE] tiles out until
 * [isShotBlocked] says a block stops it. A hit (within [SUPERNOVA_AIM_HIT_RADIUS] tiles) beats a miss; between two
 * hits the shorter flight wins, between two misses the nearer miss.
 */
fun starknerSupernovaAim(
    from: Vector2,
    target: Vector2,
    minDistance: Float,
    maxDistance: Float,
    canFlyTo: (from: Vector2, to: Vector2) -> Boolean,
    isShotBlocked: (point: Vector2) -> Boolean,
    out: Vector2
): Float {
    val direction = GameObjectPools.fetch(Vector2::class)
    val spot = GameObjectPools.fetch(Vector2::class)
    var bestMiss = Float.MAX_VALUE
    var bestTravel = Float.MAX_VALUE

    fun consider(candidate: Vector2, miss: Float) {
        val hit = miss <= SUPERNOVA_AIM_HIT_RADIUS * ConstVals.PPM
        val effectiveMiss = if (hit) 0f else miss
        val travel = candidate.dst(from)
        val better = effectiveMiss < bestMiss || (effectiveMiss == bestMiss && travel < bestTravel)
        if (!better) return
        bestMiss = effectiveMiss
        bestTravel = travel
        out.set(candidate)
    }

    var stayMiss = Float.MAX_VALUE
    for (i in 0 until SUPERNOVA_SHARDS) {
        starknerShardDirection(i, direction)
        stayMiss = min(stayMiss, shotMiss(from, direction, target, from.dst(target), isShotBlocked))
    }
    consider(from, stayMiss)

    fun considerLineSpot(along: Float) {
        spot.set(target).mulAdd(direction, -along)
        if (Intersector.distanceSegmentPoint(from, spot, target) < minDistance - 1f) return
        if (!canFlyTo(from, spot)) return
        consider(spot, shotMiss(spot, direction, target, along, isShotBlocked))
    }

    val step = SUPERNOVA_AIM_DISTANCE_STEP * ConstVals.PPM
    for (i in 0 until SUPERNOVA_SHARDS) {
        starknerShardDirection(i, direction)
        considerLineSpot(
            MathUtils.clamp(
                (target.x - from.x) * direction.x + (target.y - from.y) * direction.y,
                minDistance,
                maxDistance
            )
        )
        var along = minDistance
        while (along <= maxDistance) {
            considerLineSpot(along)
            along += step
        }
    }
    return bestMiss
}

/**
 * The unit direction of shard [index]: shard 0 flies along +x, and each next one 360 / [SUPERNOVA_SHARDS] more. It
 * uses `kotlin.math`, not the `MathUtils` sine table, whose 45° is 0.011° off.
 */
fun starknerShardDirection(index: Int, out: Vector2): Vector2 {
    val radians = index * 2.0 * PI / SUPERNOVA_SHARDS
    return out.set(cos(radians).toFloat(), sin(radians).toFloat())
}

/**
 * How near a shard that flies from [spot] along [direction] passes [target] before a block stops it; it is followed
 * to [targetDistance] plus a tile.
 */
private fun shotMiss(
    spot: Vector2,
    direction: Vector2,
    target: Vector2,
    targetDistance: Float,
    isShotBlocked: (point: Vector2) -> Boolean
): Float {
    val point = GameObjectPools.fetch(Vector2::class)
    val reach = max(targetDistance, 0f) + ConstVals.PPM
    var travelled = SUPERNOVA_SHARD_START_DISTANCE * ConstVals.PPM
    var miss = Float.MAX_VALUE
    while (travelled <= reach) {
        point.set(spot).mulAdd(direction, travelled)
        if (isShotBlocked(point)) break
        miss = min(miss, point.dst(target))
        travelled += SUPERNOVA_AIM_SHOT_STEP * ConstVals.PPM
    }
    return miss
}
