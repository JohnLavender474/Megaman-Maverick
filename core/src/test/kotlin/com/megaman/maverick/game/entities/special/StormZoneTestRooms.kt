package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.events.Event
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.screens.levels.spawns.SpawnType

internal const val STORM_TEST_ROOM = "storm_room"

/** Adds the props that a [SandstormZone] needs at spawn: `spawn_type=spawn_now` and the list of its [rooms]. */
internal fun Properties.asStormZone(rooms: String = STORM_TEST_ROOM): Properties {
    put(ConstKeys.SPAWN_TYPE, SpawnType.SPAWN_NOW)
    put(ConstKeys.ROOM, rooms)
    return this
}

/** A room of the test level, with the room props of [roomProps] (for example `storm_gust`). */
internal fun stormTestRoom(name: String = STORM_TEST_ROOM, vararg roomProps: Pair<String, Any>) =
    RectangleMapObject().apply {
        this.name = name
        roomProps.forEach { (key, value) -> properties.put(key, value) }
    }

/**
 * Puts the player in [room] and sends PLAYER_READY, as a level does at its start and after a death: each spawned zone
 * that lists the room wakes. A zone spawns in an engine update, so call this after that update. The phase event that a
 * wake sends is delivered before this returns.
 */
internal fun wakeStormZones(services: MegaServices, room: RectangleMapObject = stormTestRoom()) {
    services.levelState.currentRoomSupplier = { room }
    sendAndDeliver(services, Event(EventType.PLAYER_READY))
}

/** Sends a room event of [type] into [room], with the room as its `room` property, and delivers the phase events. */
internal fun sendRoomEvent(services: MegaServices, type: EventType, room: RectangleMapObject?) {
    val event = Event(type)
    if (room != null) event.properties.put(ConstKeys.ROOM, room)
    sendAndDeliver(services, event)
}

// An event that a listener sends during a run waits for the next run, so the second run delivers the phase events.
private fun sendAndDeliver(services: MegaServices, event: Event) {
    services.events.submitEvent(event)
    services.events.run()
    services.events.run()
}
