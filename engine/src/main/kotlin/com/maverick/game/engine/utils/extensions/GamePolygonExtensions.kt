package com.maverick.game.engine.utils.extensions

import com.maverick.game.engine.common.shapes.GamePolygon
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.utils.GameObjectPools

fun GamePolygon.getBoundingRectangle() = getBoundingRectangle(GameObjectPools.fetch(GameRectangle::class))
