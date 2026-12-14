package com.maverick.game.engine.events

import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.mockk.*

class EventsManagerTest :
    DescribeSpec({
        describe("EventManager") {
            var eventHandled = false
            lateinit var eventsManager: EventsManager

            beforeEach {
                eventHandled = false
                eventsManager = EventsManager()
            }

            it("counts each run") {
                eventsManager.runCount shouldBe 0L

                eventsManager.run()
                eventsManager.run()

                eventsManager.runCount shouldBe 2L
            }

            it("should queue an event") {
                // if
                val event = Event("testEvent", Properties())

                // when
                eventsManager.submitEvent(event)

                // then
                eventsManager.eventsMap.containsKey(event.key) shouldBe true
            }

            it("should add and remove a listener") {
                // if
                val listener =
                    object : IEventListener {
                        override val eventKeyMask = ObjectSet<Any>()

                        override fun onEvent(event: Event) {
                            eventHandled = true
                        }
                    }

                // when
                eventsManager.addListener(listener)

                // then
                eventsManager.listeners.size shouldBe 1

                // when
                eventsManager.removeListener(listener)

                // then
                eventsManager.listeners.shouldBeEmpty()
            }

            it("should clear all listeners") {
                // if
                val listener1 =
                    object : IEventListener {
                        override val eventKeyMask = ObjectSet<Any>()

                        override fun onEvent(event: Event) {
                            eventHandled = true
                        }
                    }
                val listener2 =
                    object : IEventListener {
                        override val eventKeyMask = ObjectSet<Any>()

                        override fun onEvent(event: Event) {
                            eventHandled = true
                        }
                    }

                // when
                eventsManager.addListener(listener1)
                eventsManager.addListener(listener2)
                eventsManager.clearListeners()

                // then
                eventsManager.listeners.shouldBeEmpty()
            }

            it("should run and handle an event") {
                // if
                val listener =
                    object : IEventListener {
                        override val eventKeyMask = objectSetOf<Any>("testEvent")

                        override fun onEvent(event: Event) {
                            eventHandled = true
                        }
                    }
                val event = Event("testEvent", Properties())

                // when
                eventsManager.addListener(listener)
                eventsManager.submitEvent(event)
                eventsManager.run()

                // then
                eventHandled shouldBe true
                eventsManager.eventsMap["testEvent"].shouldBeEmpty()
            }

            it("reuses a key's array across runs and does not deliver an event twice") {
                // if
                val received = Array<Event>()
                val listener =
                    object : IEventListener {
                        override val eventKeyMask = objectSetOf<Any>("testEvent")

                        override fun onEvent(event: Event) {
                            received.add(event)
                        }
                    }
                eventsManager.addListener(listener)
                val firstEvent = Event("testEvent", Properties())
                val secondEvent = Event("testEvent", Properties())

                // when
                eventsManager.submitEvent(firstEvent)
                val arrayOfFirstRun = eventsManager.eventsMap["testEvent"]
                eventsManager.run()
                eventsManager.submitEvent(secondEvent)
                val arrayOfSecondRun = eventsManager.eventsMap["testEvent"]
                eventsManager.run()
                eventsManager.run()

                // then
                (arrayOfSecondRun === arrayOfFirstRun) shouldBe true
                received.size shouldBe 2
                (received[0] === firstEvent) shouldBe true
                (received[1] === secondEvent) shouldBe true
            }

            it("should handle multiple listeners") {
                // if
                val listener1 =
                    mockk<IEventListener> {
                        every { eventKeyMask } returns objectSetOf("testEvent")
                        every { onEvent(any()) } just Runs
                    }
                val listener2 =
                    mockk<IEventListener> {
                        every { eventKeyMask } returns objectSetOf("testEvent")
                        every { onEvent(any()) } just Runs
                    }

                // when
                eventsManager.addListener(listener1)
                eventsManager.addListener(listener2)
                val event = Event("testEvent", Properties())
                eventsManager.submitEvent(event)
                eventsManager.run()

                // then
                verify(exactly = 1) {
                    listener1.onEvent(any())
                    listener2.onEvent(any())
                }
            }
        }
    })
