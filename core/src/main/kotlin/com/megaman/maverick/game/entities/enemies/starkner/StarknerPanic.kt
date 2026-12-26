package com.megaman.maverick.game.entities.enemies.starkner

import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle

/**
 * Puts in [out] the spot that a star off screen races back to: the nearest point to [from] that lies [inset] inside
 * each edge of [view]. A view narrower or shorter than twice [inset] gives its middle on that axis.
 */
fun starknerPanicSpot(from: Vector2, view: GameRectangle, inset: Float, out: Vector2): Vector2 {
    val minX = view.getX() + inset
    val maxX = view.getMaxX() - inset
    val minY = view.getY() + inset
    val maxY = view.getMaxY() - inset
    val x = if (minX > maxX) view.getX() + view.getWidth() / 2f else MathUtils.clamp(from.x, minX, maxX)
    val y = if (minY > maxY) view.getY() + view.getHeight() / 2f else MathUtils.clamp(from.y, minY, maxY)
    return out.set(x, y)
}
