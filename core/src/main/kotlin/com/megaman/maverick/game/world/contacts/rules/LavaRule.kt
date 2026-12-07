package com.megaman.maverick.game.world.contacts.rules

import com.maverick.game.engine.components.require
import com.maverick.game.engine.world.body.IFixture
import com.maverick.game.engine.world.contacts.IContactRule
import com.megaman.maverick.game.entities.state.LavaSinkComponent
import com.megaman.maverick.game.world.body.getBody
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getEntity

object LavaRule : IContactRule {

    override fun onBegin(a: IFixture, b: IFixture, delta: Float) = touch(a, b)

    override fun onContinue(a: IFixture, b: IFixture, delta: Float) = touch(a, b)

    private fun touch(listenerFixture: IFixture, lavaFixture: IFixture) {
        val sink = listenerFixture.getEntity().require(LavaSinkComponent::class)
        val surfaceY = lavaFixture.getBody().getBounds().getMaxY()
        sink.touch(surfaceY, listenerFixture.getBody().physics.velocity)
    }
}
