package com.maverick.game.engine.common.extensions

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.math.Vector3
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.objects.IntPair

fun Vector2.rotateAroundOrigin(degrees: Float, originX: Float, originY: Float): Vector2 {
    val radians = degrees * MathUtils.degreesToRadians
    val newX = (x - originX) * MathUtils.cos(radians) - (y - originY) * MathUtils.sin(radians) + originX
    val newY = (x - originX) * MathUtils.sin(radians) + (y - originY) * MathUtils.cos(radians) + originY
    return set(newX, newY)
}

/** Rounds x and y to the nearest whole number, for drawing on whole world units. */
fun Vector2.roundToWholeUnits(): Vector2 = set(MathUtils.round(x).toFloat(), MathUtils.round(y).toFloat())

fun Vector2.toIntPair(out: IntPair): IntPair = out.set(x.toInt(), y.toInt())

fun Vector2.swapped(): Vector2 = set(y, x)

fun Vector2.flipped(): Vector2 = set(-x, -y)

fun Vector2.toVector3(out: Vector3, z: Float = 0f): Vector3 = out.set(x, y, z)

fun Vector2.set(value: Float): Vector2 = set(value, value)

fun Vector2.coerceX(min: Float, max: Float): Vector2 {
    x = x.coerceIn(min, max)
    return this
}

fun Vector2.coerceY(min: Float, max: Float): Vector2 {
    y = y.coerceIn(min, max)
    return this
}

fun Vector2.coerce(min: Float, max: Float): Vector2 {
    x = x.coerceIn(min, max)
    y = y.coerceIn(min, max)
    return this
}

fun Vector2.coerce(min: Vector2, max: Vector2): Vector2 {
    x = x.coerceIn(min.x, max.x)
    y = y.coerceIn(min.y, max.y)
    return this
}

fun Vector2.setX(x: Float): Vector2 = set(x, y)

fun Vector2.setY(y: Float): Vector2 = set(x, y)

fun Vector2.add(length: Float, direction: Direction): Vector2 {
    when (direction) {
        Direction.UP -> y += length
        Direction.DOWN -> y -= length
        Direction.LEFT -> x -= length
        Direction.RIGHT -> x += length
    }
    return this
}

fun Vector2.add(delta: Float): Vector2 = add(delta, delta)


fun Vector2.setToDirection(direction: Direction): Vector2 = when (direction) {
    Direction.UP -> set(0f, 1f)
    Direction.DOWN -> set(0f, -1f)
    Direction.LEFT -> set(-1f, 0f)
    Direction.RIGHT -> set(1f, 0f)
}

/**
 * Sets this vector to the local offset ([localX] along the floor, [localY] toward the head) turned by the quarter
 * turn of [direction], the way a body with that up direction turns. Exact, with no float error.
 */
fun Vector2.setTurnedBy(direction: Direction, localX: Float, localY: Float): Vector2 = when (direction) {
    Direction.UP -> set(localX, localY)
    Direction.LEFT -> set(-localY, localX)
    Direction.DOWN -> set(-localX, -localY)
    Direction.RIGHT -> set(localY, -localX)
}

fun Vector2.midPoint(other: Vector2, out: Vector2): Vector2 {
    val midX = (x + other.x) / 2f
    val midY = (y + other.y) / 2f
    return out.set(midX, midY)
}
