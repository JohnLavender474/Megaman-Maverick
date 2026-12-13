package com.megaman.maverick.game.utils.misc

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.EventsManager
import com.maverick.game.engine.events.IEventListener
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.events.EventType
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.mockk.mockk

private class ReceivedLight(val center: Vector2, val radius: Int, val radiance: Float)

private class LightRecorder : IEventListener {

    override val eventKeyMask = objectSetOf<Any>(EventType.ADD_LIGHT_SOURCE)

    val events = Array<Event>()
    val lightsPerEvent = Array<Array<ReceivedLight>>()

    override fun onEvent(event: Event) {
        events.add(event)
        val batch = event.getProperty(
            key = ConstKeys.SOURCE,
            type = LightSourceBatch::class
        )!!
        val lights = Array<ReceivedLight>()
        for (i in 0 until batch.size) {
            val light = batch[i]
            lights.add(
                ReceivedLight(
                    center = Vector2(light.center),
                    radius = light.radius,
                    radiance = light.radiance
                )
            )
        }
        lightsPerEvent.add(lights)
    }
}

class LightSourceBatchTest : DescribeSpec({

    val keys: ObjectSet<Int> = objectSetOf(1)

    describe("a light-source batch") {

        it("submits its event once for two adds in one run and delivers both lights") {
            val events = EventsManager()
            val recorder = LightRecorder()
            events.addListener(recorder)
            val owner = mockk<IGameEntity>(relaxed = true)
            val batch = LightSourceBatch(
                owner = owner,
                events = events
            )
            val scratch = Vector2(1f, 2f)

            batch.add(
                keys = keys,
                center = scratch,
                radius = 32,
                radiance = 1f
            )
            scratch.set(-9f, -9f)
            batch.add(
                keys = keys,
                center = Vector2(3f, 4f),
                radius = 64,
                radiance = 2f
            )
            events.run()

            recorder.events.size shouldBe 1
            recorder.events[0].getProperty(ConstKeys.OWNER) shouldBeSameInstanceAs owner
            val lights = recorder.lightsPerEvent[0]
            lights.size shouldBe 2
            lights[0].center shouldBe Vector2(1f, 2f)
            lights[0].radius shouldBe 32
            lights[0].radiance shouldBe 1f
            lights[1].center shouldBe Vector2(3f, 4f)
            lights[1].radius shouldBe 64
            lights[1].radiance shouldBe 2f
        }

        it("clears its lights and submits again on the first add after a run") {
            val events = EventsManager()
            val recorder = LightRecorder()
            events.addListener(recorder)
            val batch = LightSourceBatch(
                owner = mockk(relaxed = true),
                events = events
            )

            batch.add(
                keys = keys,
                center = Vector2(1f, 2f),
                radius = 32,
                radiance = 1f
            )
            batch.add(
                keys = keys,
                center = Vector2(3f, 4f),
                radius = 64,
                radiance = 2f
            )
            events.run()
            batch.add(
                keys = keys,
                center = Vector2(5f, 6f),
                radius = 96,
                radiance = 3f
            )
            events.run()

            recorder.events.size shouldBe 2
            batch.size shouldBe 1
            val lights = recorder.lightsPerEvent[1]
            lights.size shouldBe 1
            lights[0].center shouldBe Vector2(5f, 6f)
            lights[0].radius shouldBe 96
            lights[0].radiance shouldBe 3f
        }

        it("submits nothing in a run with no add") {
            val events = EventsManager()
            val recorder = LightRecorder()
            events.addListener(recorder)
            val batch = LightSourceBatch(
                owner = mockk(relaxed = true),
                events = events
            )

            batch.add(
                keys = keys,
                center = Vector2(1f, 2f),
                radius = 32,
                radiance = 1f
            )
            events.run()
            events.run()

            recorder.events.size shouldBe 1
        }
    }
})
