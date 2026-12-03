package com.megaman.maverick.game.smoketests

import com.megaman.maverick.game.entities.MAVERICK_ENTITY_CLASS_SCAN
import io.kotest.core.spec.Order
import io.kotest.core.spec.style.DescribeSpec
import com.maverick.game.engine.smoketests.SMOKE_SPEC_ORDER_ENTITY_INIT
import com.maverick.game.engine.smoketests.entityInitSmokeSpec

@Order(SMOKE_SPEC_ORDER_ENTITY_INIT)
class MaverickEntityInitSmokeTest : DescribeSpec(entityInitSmokeSpec(MAVERICK_ENTITY_CLASS_SCAN))
