package com.megaman.maverick.game.updatables

import com.maverick.game.engine.common.objects.ImmutableCollection
import com.maverick.game.engine.diagnostics.RuntimeDiagnostics
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.systems.GameSystem

class VisualUpdatesSystem(
    private val diagnostics: RuntimeDiagnostics? = null
) : GameSystem(VisualUpdatesComponent::class) {

    override fun process(on: Boolean, entities: ImmutableCollection<IGameEntity>, delta: Float) {
        if (!on) return

        diagnostics?.beginEntry("VisualUpdatesSystem")

        entities.forEach { entity ->
            try {
                val updatables = entity.getComponent(VisualUpdatesComponent::class)!!.updatables
                for (i in 0 until updatables.size) updatables[i].update(delta)
            } catch (e: Exception) {
                throw Exception("Exception occurred while processing visual updates for entity: $entity", e)
            }
        }

        diagnostics?.endEntry()
    }
}
