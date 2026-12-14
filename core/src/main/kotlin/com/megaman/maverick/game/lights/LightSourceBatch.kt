package com.megaman.maverick.game.lights

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectSet
import com.megaman.maverick.game.utils.OwnedArray

/**
 * The lights that all senders add in one frame. The game holds one batch (`MegaServices.lights`); a game updatable
 * clears it after each `events.run()`, and the darkness reads it in that run.
 */
class LightSourceBatch {

    private class LightSource {
        lateinit var keys: ObjectSet<Int>
        val center = Vector2()
        var radius = 0
        var radiance = 0f
    }

    private val lights = OwnedArray { LightSource() }

    /**
     * @param keys kept by reference until the event runs (the frame's `events.run()`): do not change them before.
     * @param center copied at once: the caller may pass a pool scratch.
     * @param radius in world units (tiles already multiplied by `ConstVals.PPM`).
     *
     * An add during `events.run()` is cleared after that run without being delivered (none today).
     */
    fun add(keys: ObjectSet<Int>, center: Vector2, radius: Int, radiance: Float) {
        val light = lights.add()
        light.keys = keys
        light.center.set(center)
        light.radius = radius
        light.radiance = radiance
    }

    /** Visits the lights in add order. */
    fun forEachLight(consumer: LightConsumer) {
        for (i in 0 until lights.size) {
            val light = lights[i]
            consumer.accept(
                keys = light.keys,
                center = light.center,
                radius = light.radius,
                radiance = light.radiance
            )
        }
    }

    fun clear() = lights.clear()
}
