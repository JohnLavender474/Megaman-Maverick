package com.megaman.lostmemories.smoketests

import com.megaman.lostmemories.entities.LOST_MEMORIES_ENTITY_CLASS_SCAN
import com.megaman.maverick.game.smoketests.SMOKE_SPEC_ORDER_ENTITY_INIT
import com.megaman.maverick.game.smoketests.entityInitSmokeSpec
import io.kotest.core.spec.Order
import io.kotest.core.spec.style.DescribeSpec

@Order(SMOKE_SPEC_ORDER_ENTITY_INIT)
class LostMemoriesEntityInitSmokeTest : DescribeSpec(entityInitSmokeSpec(LOST_MEMORIES_ENTITY_CLASS_SCAN))
