package com.maverick.game.engine.players

import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.players.IPlayer
import com.maverick.game.engine.players.PlayerSlot
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.entities.EntityType
import com.maverick.game.engine.entities.contracts.MegaGameEntity
import com.maverick.game.engine.testServices

class SecondPlayerEntity(services: MegaServices) : MegaGameEntity(services), IBodyEntity, IPlayer {

    init {
        addComponent(BodyComponent(Body(BodyType.DYNAMIC)))
    }

    override fun getType() = EntityType.SPECIAL
}

fun registeredPlayer(): SecondPlayerEntity {
    val players = MegaPlayers()
    val player = SecondPlayerEntity(testServices(players = players))
    players.register(PlayerSlot(0), player)
    return player
}

fun nonPlayer() = SecondPlayerEntity(testServices())
