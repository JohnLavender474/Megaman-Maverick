package com.maverick.game.engine.utils.extensions

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.motion.RotatingLine
import com.maverick.game.engine.utils.GameObjectPools

fun RotatingLine.getOrigin() = getOrigin(GameObjectPools.fetch(Vector2::class))

fun RotatingLine.getStartPoint() = getStartPoint(GameObjectPools.fetch(Vector2::class))

fun RotatingLine.getEndPoint() = getEndPoint(GameObjectPools.fetch(Vector2::class))
