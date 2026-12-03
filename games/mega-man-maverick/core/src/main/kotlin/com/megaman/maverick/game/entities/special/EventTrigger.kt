package com.megaman.maverick.game.entities.special

import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.entities.EntityType
import com.maverick.game.engine.entities.contracts.MegaGameEntity
import com.maverick.game.engine.events.EventType

class EventTrigger(services: MegaServices) : MegaGameEntity(services), ICullableEntity {

    companion object {
        const val TAG = "EventTrigger"
        const val EVENT_TYPE = "${ConstKeys.EVENT}_${ConstKeys.TYPE}"
    }

    override fun getType() = EntityType.SPECIAL

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        lateinit var eventType: EventType
        val eventProps = Properties()
        spawnProps.forEach { key, value ->
            if (key == EVENT_TYPE) eventType = EventType.valueOf(value.toString().uppercase())
            else eventProps.put(key, value)
        }
        val event = Event(eventType, eventProps)
        GameLogger.debug(TAG, "onSpawn(): event=$event, spawnProps=$spawnProps")
        services.events.submitEvent(event)
        destroy()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
    }
}
