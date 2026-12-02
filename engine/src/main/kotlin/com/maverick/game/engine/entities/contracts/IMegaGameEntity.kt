package com.maverick.game.engine.entities.contracts

import com.maverick.game.engine.common.interfaces.ITypable
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.EntityType
import com.maverick.game.engine.utils.extensions.getRotatedBounds
import com.maverick.game.engine.world.body.getBounds

interface IMegaGameEntity : IGameEntity, ITypable<EntityType>

fun <T> T.overlapsGameCamera() where T : MegaGameEntity, T : IBodyEntity =
    services.gameCamera.getRotatedBounds().overlaps(body.getBounds())
