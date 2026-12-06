package com.maverick.game.engine.world

import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.MockGameEntity
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.IBody
import com.maverick.game.engine.world.body.IFixture
import com.maverick.game.engine.world.collisions.ICollisionHandler
import com.maverick.game.engine.world.contacts.IContactFilter
import com.maverick.game.engine.world.contacts.IContactListener
import com.maverick.game.engine.world.container.IWorldContainer
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.mockk

class WorldStepHookTest : DescribeSpec({
    val fixedStep = 0.25f

    lateinit var worldSystem: WorldSystem
    lateinit var bodyA: Body
    lateinit var bodyB: Body
    lateinit var bodyNames: Map<IBody, String>
    val calls = ArrayList<String>()

    class RecordingHook(val name: String, val calls: ArrayList<String>, val names: () -> Map<IBody, String>) :
        IWorldStepHook {
        override fun preStep(body: IBody, delta: Float) {
            calls.add("$name:${names()[body]}:${body.stepSerial}:$delta")
        }

        override fun postStep(body: IBody, delta: Float) {
            calls.add("$name-post:${names()[body]}:${body.stepSerial}:$delta")
        }
    }

    fun addEntity(body: Body) {
        worldSystem.add(MockGameEntity().apply { addComponent(BodyComponent(body)) })
    }

    beforeEach {
        calls.clear()
        worldSystem = WorldSystem(
            ppm = 1,
            fixedStep = fixedStep,
            worldContainerSupplier = { mockk<IWorldContainer>(relaxed = true) },
            contactListener = mockk<IContactListener>(relaxed = true),
            collisionHandler = mockk<ICollisionHandler>(relaxed = true),
            contactFilter = object : IContactFilter {
                override fun shouldProceedFiltering(fixture: IFixture) = true

                override fun filter(fixture1: IFixture, fixture2: IFixture) = true
            }
        )
        bodyA = Body(BodyType.DYNAMIC)
        bodyB = Body(BodyType.DYNAMIC)
        bodyNames = mapOf(bodyA to "A", bodyB to "B")
        bodyA.preProcess.put("record") { calls.add("preProcess:A:${it.stepSerial}") }
        bodyB.preProcess.put("record") { calls.add("preProcess:B:${it.stepSerial}") }
        bodyA.postProcess.put("record") { calls.add("postProcess:A:${it.stepSerial}") }
        bodyB.postProcess.put("record") { calls.add("postProcess:B:${it.stepSerial}") }
        addEntity(bodyA)
        addEntity(bodyB)
    }

    describe("preStep and postStep") {
        it("run for each body in each sub-step, in hook order, around the body's lambdas") {
            worldSystem.stepHooks.add(RecordingHook("h1", calls) { bodyNames })
            worldSystem.stepHooks.add(RecordingHook("h2", calls) { bodyNames })

            worldSystem.update(2 * fixedStep)

            calls shouldBe listOf(
                "h1:A:1:$fixedStep", "h2:A:1:$fixedStep", "preProcess:A:1",
                "h1:B:1:$fixedStep", "h2:B:1:$fixedStep", "preProcess:B:1",
                "postProcess:A:1", "h1-post:A:1:$fixedStep", "h2-post:A:1:$fixedStep",
                "postProcess:B:1", "h1-post:B:1:$fixedStep", "h2-post:B:1:$fixedStep",
                "h1:A:2:$fixedStep", "h2:A:2:$fixedStep", "preProcess:A:2",
                "h1:B:2:$fixedStep", "h2:B:2:$fixedStep", "preProcess:B:2",
                "postProcess:A:2", "h1-post:A:2:$fixedStep", "h2-post:A:2:$fixedStep",
                "postProcess:B:2", "h1-post:B:2:$fixedStep", "h2-post:B:2:$fixedStep"
            )
        }

        it("gets the fixed step as delta when the fixed step scalar runs more sub-steps") {
            worldSystem.fixedStepScalar = 2f
            worldSystem.stepHooks.add(RecordingHook("h", calls) { bodyNames })

            worldSystem.update(2 * fixedStep)

            worldSystem.iteration shouldBe 3
            val hookCalls = calls.filter { it.startsWith("h:") || it.startsWith("h-post:") }
            hookCalls.size shouldBe 12
            hookCalls.all { it.endsWith(":$fixedStep") } shouldBe true
        }

        it("lets a preProcess lambda overwrite what the hook wrote") {
            val gravityHook = object : IWorldStepHook {
                override fun preStep(body: IBody, delta: Float) {
                    body.physics.gravity.set(0f, -1f)
                }
            }
            worldSystem.stepHooks.add(gravityHook)
            bodyB.preProcess.put("gravity") { it.physics.gravity.set(0f, -5f) }

            worldSystem.update(fixedStep)

            bodyA.physics.gravity.y shouldBe -1f
            bodyB.physics.gravity.y shouldBe -5f
        }

        it("does not run when the frame has no full sub-step") {
            worldSystem.stepHooks.add(RecordingHook("h", calls) { bodyNames })

            worldSystem.update(fixedStep / 2f)

            calls shouldBe emptyList()
        }

        it("does not run for a body whose component skips the update") {
            val bodyC = Body(BodyType.DYNAMIC)
            worldSystem.add(MockGameEntity().apply { addComponent(BodyComponent(bodyC) { false }) })
            val seen = Array<IBody>()
            worldSystem.stepHooks.add(object : IWorldStepHook {
                override fun preStep(body: IBody, delta: Float) {
                    seen.add(body)
                }
            })

            worldSystem.update(fixedStep)

            seen.contains(bodyC, true) shouldBe false
            seen.size shouldBe 2
        }
    }
})
