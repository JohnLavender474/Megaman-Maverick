package com.megaman.maverick.game.world.push

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.shapes.GameRectangle

interface PushHazard {

    val pushKind: PushKind

    fun covers(point: Vector2): Boolean

    fun findNearestCover(bounds: GameRectangle, out: GameRectangle): Boolean
}
