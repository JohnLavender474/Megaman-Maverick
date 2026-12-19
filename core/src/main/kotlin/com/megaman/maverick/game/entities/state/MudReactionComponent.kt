package com.megaman.maverick.game.entities.state

import com.maverick.game.engine.components.IGameComponent
import com.maverick.game.engine.entities.IGameEntity

enum class MudReaction { WADE, SKATE }

class MudReactionComponent(val reaction: MudReaction) : IGameComponent

val IGameEntity.mudReaction: MudReaction
    get() = getComponent(MudReactionComponent::class)?.reaction ?: MudReaction.WADE
