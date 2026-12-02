package com.megaman.lostmemories.smoketests

import com.megaman.lostmemories.LostMemoriesTitle
import com.megaman.maverick.game.smoketests.SMOKE_SPEC_ORDER_LEVEL_START
import com.megaman.maverick.game.smoketests.levelStartSmokeSpec
import io.kotest.core.spec.Order
import io.kotest.core.spec.style.DescribeSpec

@Order(SMOKE_SPEC_ORDER_LEVEL_START)
class LostMemoriesLevelStartSmokeTest : DescribeSpec(levelStartSmokeSpec(LostMemoriesTitle))
