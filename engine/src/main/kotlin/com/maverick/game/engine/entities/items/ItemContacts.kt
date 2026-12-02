package com.megaman.maverick.game.entities.items

import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.players.IPlayer
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.events.PlayerEventKeys

object ItemContacts {

    fun submitAmount(eventType: EventType, largeAmount: Int, smallAmount: Int): (Item, IPlayer) -> Unit =
        { item, player ->
            item.services.events.submitEvent(
                Event(
                    eventType, props(
                        ConstKeys.VALUE pairTo if (item.large) largeAmount else smallAmount,
                        PlayerEventKeys.SLOT pairTo player.slot
                    )
                )
            )
        }

    val addLife: (Item, IPlayer) -> Unit = { item, player ->
        if (item.services.gameState.addLife(player.slot)) item.requestToPlaySound(SoundAsset.ONE_UP_SOUND, false)
    }
}
