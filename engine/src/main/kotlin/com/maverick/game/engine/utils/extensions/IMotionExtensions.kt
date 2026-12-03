package com.maverick.game.engine.utils.extensions

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.motion.IMotion
import com.maverick.game.engine.utils.GameObjectPools

fun IMotion.getMotionValue() = getMotionValue(GameObjectPools.fetch(Vector2::class))
