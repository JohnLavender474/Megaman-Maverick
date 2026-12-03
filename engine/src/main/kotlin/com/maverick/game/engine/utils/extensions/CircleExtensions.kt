package com.maverick.game.engine.utils.extensions

import com.badlogic.gdx.math.Circle
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.toGameCircle
import com.maverick.game.engine.utils.GameObjectPools

fun Circle.toGameCircle() = toGameCircle(GameObjectPools.fetch(GameCircle::class))
