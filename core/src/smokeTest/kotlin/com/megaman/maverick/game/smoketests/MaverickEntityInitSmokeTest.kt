package com.megaman.maverick.game.smoketests

import com.megaman.maverick.game.entities.MAVERICK_ENTITY_CLASS_SCAN
import io.kotest.core.spec.style.DescribeSpec

class MaverickEntityInitSmokeTest : DescribeSpec(entityInitSmokeSpec(MAVERICK_ENTITY_CLASS_SCAN))
