package com.megaman.maverick.game.smoketests

import io.kotest.core.config.AbstractProjectConfig
import io.kotest.core.spec.SpecExecutionOrder

const val SMOKE_SPEC_ORDER_ENTITY_INIT = 0
const val SMOKE_SPEC_ORDER_LEVEL_START = 1

object SmokeSpecOrderConfig : AbstractProjectConfig() {
    override val specExecutionOrder = SpecExecutionOrder.Annotated
}
