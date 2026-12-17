package com.maverick.game.engine.systems

import com.maverick.game.engine.MockGameEntity
import com.maverick.game.engine.common.objects.ImmutableCollection
import com.maverick.game.engine.components.IGameComponent
import com.maverick.game.engine.entities.IGameEntity
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

private class HoldComponent : IGameComponent

private open class HoldSystem : GameSystem(HoldComponent::class) {

    val processed = ArrayList<IGameEntity>()
    var processedOn: Boolean? = null

    override fun process(on: Boolean, entities: ImmutableCollection<IGameEntity>, delta: Float) {
        processedOn = on
        processed.clear()
        processed.addAll(entities)
    }
}

private class SelfHoldingSystem : HoldSystem() {

    override val handlesHeldEntities = true

    val held = ArrayList<IGameEntity>()

    override fun process(on: Boolean, entities: ImmutableCollection<IGameEntity>, delta: Float) {
        super.process(on, entities, delta)
        held.clear()
        entities.forEach { if (isHeld(it)) held.add(it) }
    }
}

private fun member() = MockGameEntity().also { it.addComponent(HoldComponent()) }

class GameSystemHoldTest : DescribeSpec({

    describe("GameSystem entity hold") {

        it("processes every member when no rule is set") {
            val system = HoldSystem()
            val a = member()
            val b = member()
            system.add(a)
            system.add(b)

            system.update(0f)

            system.processed shouldBe listOf(a, b)
        }

        it("processes only the members that the rule does not hold, in member order") {
            val system = HoldSystem()
            val a = member()
            val b = member()
            val c = member()
            system.add(a)
            system.add(b)
            system.add(c)
            system.isEntityHeld = { it === b }

            system.update(0f)

            system.processed shouldBe listOf(a, c)
        }

        it("processes every member again when the rule is cleared") {
            val system = HoldSystem()
            val a = member()
            val b = member()
            system.add(a)
            system.add(b)
            system.isEntityHeld = { it === a }
            system.update(0f)

            system.isEntityHeld = null
            system.update(0f)

            system.processed shouldBe listOf(a, b)
        }

        it("passes off to process when the system is off, also with a rule") {
            val system = HoldSystem()
            system.add(member())
            system.on = false
            system.isEntityHeld = { true }

            system.update(0f)

            system.processedOn shouldBe false
        }

        it("gives a system that handles holds every member and answers isHeld from the rule") {
            val system = SelfHoldingSystem()
            val a = member()
            val b = member()
            system.add(a)
            system.add(b)
            system.isEntityHeld = { it === b }

            system.update(0f)

            system.processed shouldBe listOf(a, b)
            system.held shouldBe listOf(b)
        }
    }
})
