package com.megaman.lostmemories.smoketests

import com.megaman.lostmemories.LostMemoriesTitle
import com.megaman.maverick.game.smoketests.levelStartSmokeSpec
import io.kotest.core.spec.style.DescribeSpec

class LostMemoriesLevelStartSmokeTest : DescribeSpec(levelStartSmokeSpec(LostMemoriesTitle))
