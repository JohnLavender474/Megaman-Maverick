package com.megaman.maverick.game.smoketests

import com.maverick.game.engine.levels.knownUnresolvedTmxObjects
import com.megaman.maverick.game.titles.MaverickTitle
import io.kotest.core.spec.Order
import io.kotest.core.spec.style.DescribeSpec
import com.maverick.game.engine.smoketests.SMOKE_SPEC_ORDER_LEVEL_START
import com.maverick.game.engine.smoketests.levelStartSmokeSpec

@Order(SMOKE_SPEC_ORDER_LEVEL_START)
class MaverickLevelStartSmokeTest : DescribeSpec(
    levelStartSmokeSpec(
        title = MaverickTitle,
        knownUnresolved = knownUnresolvedTmxObjects("/known-unresolved-tmx-objects.txt")
    )
)
