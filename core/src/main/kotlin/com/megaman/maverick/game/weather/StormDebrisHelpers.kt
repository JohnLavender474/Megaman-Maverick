package com.megaman.maverick.game.weather

import com.badlogic.gdx.graphics.g2d.Batch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.shapes.GameRectangle
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

private const val GRID = StormRoomMap.GAME_PX_PER_NES_PX

fun upwindEdgeX(view: GameRectangle, zone: GameRectangle, wind: Facing) =
    if (wind == Facing.LEFT) min(view.getMaxX(), zone.getMaxX()) else max(view.getX(), zone.getX())

fun isPastDownwindEdge(x: Float, halfSize: Float, view: GameRectangle, wind: Facing) =
    if (wind == Facing.LEFT) x + halfSize < view.getX() else x - halfSize > view.getMaxX()

fun hasClearRun(map: StormRoomMap, x: Float, floorY: Float, wind: Facing, run: Float, def: StormDebrisDef): Boolean {
    var dx = 0f
    while (dx <= run) {
        if (map.isBlockAtWorld(x + wind.value * (dx + def.reach), floorY + def.stepUp)) return false
        dx += GRID
    }
    return true
}

fun DebrisPieces.fly(i: Int, delta: Float) {
    x[i] += velocityX[i] * delta
    y[i] += velocityY[i] * delta
}

fun DebrisPieces.bounceOnceOffFloorTop(i: Int, lastY: Float, map: StormRoomMap): Boolean {
    val fromAbove = velocityY[i] < 0f && !map.isBlockAtWorld(x[i], lastY)
    if (bounced[i] || !fromAbove) return false
    y[i] = lastY
    velocityY[i] = -velocityY[i]
    bounced[i] = true
    return true
}

fun DebrisPieces.hop(
    i: Int,
    delta: Float,
    map: StormRoomMap,
    wind: Facing,
    def: StormDebrisDef,
    groundSearchDepth: Float
): Boolean {
    val nextX = x[i] + velocityX[i] * delta
    val hitFace = map.isBlockAtWorld(nextX + wind.value * def.reach, y[i] + def.stepUp)
    if (!hitFace) x[i] = nextX
    velocityY[i] -= def.gravity * delta
    y[i] += velocityY[i] * delta
    val ground = map.floorTopBelow(x[i], y[i] + def.stepUp, groundSearchDepth)
    if (!ground.isNaN() && y[i] <= ground) {
        y[i] = ground
        velocityY[i] = def.hopSpeed
    }
    return hitFace
}

fun drawDebrisPiece(
    batch: Batch,
    region: TextureRegion,
    centerX: Float,
    centerY: Float,
    size: Float,
    scaleX: Float,
    rotation: Float
) {
    val half = size / 2f
    val left = snapToGrid(centerX - half)
    val bottom = snapToGrid(centerY - half)
    batch.draw(region, left, bottom, half, half, size, size, scaleX, 1f, rotation)
}

fun drawDebrisRect(
    batch: Batch,
    region: TextureRegion,
    left: Float,
    bottom: Float,
    width: Float,
    height: Float,
    scaleX: Float
) {
    batch.draw(region, snapToGrid(left), snapToGrid(bottom), width / 2f, height / 2f, width, height, scaleX, 1f, 0f)
}

private fun snapToGrid(value: Float) = floor(value / GRID) * GRID
