package com.megaman.maverick.game.utils.misc

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.EventsManager
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.utils.OwnedArray

class LightSourcePayload {

    lateinit var keys: ObjectSet<Int>
    val center = Vector2()
    var radius = 0
    var radiance = 0f
}

/**
 * The lights that one sender sends in one frame, in one reused `ADD_LIGHT_SOURCE` event: its properties hold the
 * owner ([ConstKeys.OWNER]) and this batch ([ConstKeys.SOURCE]).
 *
 * The first [add] after an [EventsManager.run] clears the list and submits the event; later adds in the same frame
 * only append. So the list is never cleared while its event waits in the events manager. An add during
 * [EventsManager.run] (none today) appends to a list that listeners may be reading, or submits the event a frame late.
 */
class LightSourceBatch(owner: IGameEntity, private val events: EventsManager) {

    private val event = Event(
        key = EventType.ADD_LIGHT_SOURCE,
        properties = props(ConstKeys.OWNER pairTo owner, ConstKeys.SOURCE pairTo this)
    )
    private val lights = OwnedArray { LightSourcePayload() }
    private var submittedInRun = -1L

    val size: Int
        get() = lights.size

    operator fun get(index: Int) = lights[index]

    /**
     * @param keys kept by reference until the event runs, as before the batch.
     * @param center copied at once: the caller may pass a pool scratch.
     * @param radius in world units (tiles already multiplied by `ConstVals.PPM`).
     */
    fun add(keys: ObjectSet<Int>, center: Vector2, radius: Int, radiance: Float) {
        if (submittedInRun != events.runCount) {
            submittedInRun = events.runCount
            lights.clear()
            events.submitEvent(event)
        }
        val light = lights.add()
        light.keys = keys
        light.center.set(center)
        light.radius = radius
        light.radiance = radiance
    }
}
