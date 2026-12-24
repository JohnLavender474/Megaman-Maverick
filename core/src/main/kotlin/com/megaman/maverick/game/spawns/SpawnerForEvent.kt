package com.megaman.maverick.game.spawns

import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.interfaces.UpdatePredicate
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener

class SpawnerForEvent(
    private val predicate: (Event) -> Boolean,
    private val spawnSupplier: () -> Spawn,
    override val eventKeyMask: ObjectSet<Any> = ObjectSet(),
    shouldBeCulled: UpdatePredicate = UpdatePredicate { false },
    onCull: () -> Unit = {},
    respawnable: Boolean = true,
    shouldTestPred: UpdatePredicate = UpdatePredicate.ALWAYS_TRUE,
    private val resetRooms: ObjectSet<String> = ObjectSet()
) : Spawner(shouldBeCulled, onCull, respawnable, shouldTestPred), IEventListener {

    private val events = Array<Event>()
    private var respawnQueued = false

    override fun trySpawn(delta: Float): Spawn? {
        val spawn = if (respawnQueued || events.any { predicate(it) }) spawnSupplier() else null
        respawnQueued = false
        events.clear()
        return spawn
    }

    override fun onEvent(event: Event) {
        if (!spawned) events.add(event)
    }

    override fun resetRoom(room: String) {
        if (!resetRooms.contains(room)) return
        get()?.entity?.destroy()
        respawnQueued = true
    }

    override fun toString() = "SpawnerForEvent[eventKeyMask=$eventKeyMask]"
}
