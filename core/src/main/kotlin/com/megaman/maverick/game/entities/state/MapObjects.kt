package com.megaman.maverick.game.entities.state

import com.maverick.game.engine.entities.IGameEntity

/**
 * Level data, not a unique key: successors and children can share it. Keep an entity reference to remember an entity.
 */
val IGameEntity.mapObjectId: Int?
    get() = getComponent(MapObjectComponent::class)?.id
