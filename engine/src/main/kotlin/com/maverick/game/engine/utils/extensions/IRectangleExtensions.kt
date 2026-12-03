package com.maverick.game.engine.utils.extensions

import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.common.interfaces.IRectangle
import com.maverick.game.engine.common.random.GameRandom
import com.maverick.game.engine.utils.GameObjectPools

fun IRectangle.getPosition() = getPosition(GameObjectPools.fetch(Vector2::class))

fun IRectangle.getCenter() = getCenter(GameObjectPools.fetch(Vector2::class))

fun IRectangle.getRandomPositionInBounds(random: GameRandom) =
    getRandomPositionInBounds(random, GameObjectPools.fetch(Vector2::class))
