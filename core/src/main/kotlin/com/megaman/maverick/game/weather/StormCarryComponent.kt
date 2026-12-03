package com.megaman.maverick.game.weather

import com.maverick.game.engine.components.IGameComponent
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.world.body.IBody
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.special.SandTornado
import com.megaman.maverick.game.entities.special.SandstormZone

const val STORM_SHOT_CARRY_FACTOR = 3f / 4f

class StormCarryComponent(val factor: Float) : IGameComponent

fun <T> T.addStormCarry(factor: Float) where T : MegaGameEntity, T : IBodyEntity {
    val component = StormCarryComponent(factor)
    addComponent(component)
    val settings = services.settings
    body.preProcess.put(ConstKeys.STORM_CARRY) { body ->
        val velocityX = stormCarryVelocityX(body) * component.factor
        if (velocityX != 0f) body.translate(velocityX * settings.performance.fixedStep, 0f)
    }
}

private fun stormCarryVelocityX(body: IBody): Float {
    val tornadoes = MegaGameEntities.getOfTag(SandTornado.TAG).orderedItems()
    for (i in 0 until tornadoes.size) if ((tornadoes[i] as SandTornado).holdsBody(body)) return 0f
    val zones = MegaGameEntities.getOfTag(SandstormZone.TAG).orderedItems()
    var velocityX = 0f
    for (i in 0 until zones.size) velocityX += (zones[i] as SandstormZone).getCarryVelocityX(body)
    return velocityX
}
