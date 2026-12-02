package com.maverick.game.engine.entities.utils

import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.headFixture
import com.maverick.game.engine.utils.extensions.getCenter
import com.maverick.game.engine.world.body.BodySense
import com.maverick.game.engine.world.body.getBounds
import com.maverick.game.engine.world.body.getContactWater
import com.maverick.game.engine.world.body.isSensing

fun IBodyEntity.isHeadUnderWater() =
    body.isSensing(BodySense.IN_WATER) &&
        !body.isSensing(BodySense.FORCE_APPLIED) &&
        body.getContactWater().any { water ->
            water.body.getBounds().contains(
                this.headFixture.getShape().getCenter()
            )
        }
