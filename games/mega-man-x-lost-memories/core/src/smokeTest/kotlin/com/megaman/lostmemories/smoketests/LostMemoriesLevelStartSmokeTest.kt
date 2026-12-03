package com.megaman.lostmemories.smoketests

import com.megaman.lostmemories.LostMemoriesTitle
import com.maverick.game.engine.smoketests.SMOKE_SPEC_ORDER_LEVEL_START
import com.maverick.game.engine.smoketests.levelStartSmokeSpec
import io.kotest.core.spec.Order
import io.kotest.core.spec.style.DescribeSpec

@Order(SMOKE_SPEC_ORDER_LEVEL_START)
class LostMemoriesLevelStartSmokeTest : DescribeSpec(levelStartSmokeSpec(LostMemoriesTitle))
