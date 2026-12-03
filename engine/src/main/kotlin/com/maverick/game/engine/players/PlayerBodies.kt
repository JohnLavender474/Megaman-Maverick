package com.maverick.game.engine.players

import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.ConstKeys

val IBodyEntity.bodyOverGround: Boolean
    get() = (body.getProperty(ConstKeys.BODY_OVER_GROUND) as () -> Boolean).invoke()
