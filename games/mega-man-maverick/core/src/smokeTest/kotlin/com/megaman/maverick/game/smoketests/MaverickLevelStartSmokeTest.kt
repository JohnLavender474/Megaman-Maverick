package com.megaman.maverick.game.smoketests

import com.megaman.maverick.game.levels.knownUnresolvedTmxObjects
import com.megaman.maverick.game.titles.MaverickTitle
import io.kotest.core.spec.Order
import io.kotest.core.spec.style.DescribeSpec

@Order(SMOKE_SPEC_ORDER_LEVEL_START)
class MaverickLevelStartSmokeTest : DescribeSpec(
    levelStartSmokeSpec(
        title = MaverickTitle,
        knownUnresolved = knownUnresolvedTmxObjects("/known-unresolved-tmx-objects.txt")
    )
)
