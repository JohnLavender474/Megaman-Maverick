package com.maverick.game.engine.systems

import com.maverick.game.engine.MockGameEntity
import com.maverick.game.engine.common.objects.ImmutableCollection
import com.maverick.game.engine.components.IGameComponent
import com.maverick.game.engine.entities.IGameEntity
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

private class SkipComponent : IGameComponent

private open class SkipSystem : GameSystem(SkipComponent::class) {

    val processed = ArrayList<IGameEntity>()
    var processedOn: Boolean? = null

    override fun process(on: Boolean, entities: ImmutableCollection<IGameEntity>, delta: Float) {
        processedOn = on
        processed.clear()
        processed.addAll(entities)
    }
}

private class SelfSkippingSystem : SkipSystem() {

    override val handlesSkippedEntities = true

    val skipped = ArrayList<IGameEntity>()

    override fun process(on: Boolean, entities: ImmutableCollection<IGameEntity>, delta: Float) {
        super.process(on, entities, delta)
        skipped.clear()
        entities.forEach { if (isSkipped(it)) skipped.add(it) }
    }
}

private fun member() = MockGameEntity().also { it.addComponent(SkipComponent()) }

class GameSystemSkipTest : DescribeSpec({

    describe("GameSystem entity skip") {

        it("processes every member when no rule is set") {
            val system = SkipSystem()
            val a = member()
            val b = member()
            system.add(a)
            system.add(b)

            system.update(0f)

            system.processed shouldBe listOf(a, b)
        }

        it("processes only the members that the rule does not skip, in member order") {
            val system = SkipSystem()
            val a = member()
            val b = member()
            val c = member()
            system.add(a)
            system.add(b)
            system.add(c)
            system.isEntitySkipped = { it === b }

            system.update(0f)

            system.processed shouldBe listOf(a, c)
        }

        it("processes every member again when the rule is cleared") {
            val system = SkipSystem()
            val a = member()
            val b = member()
            system.add(a)
            system.add(b)
            system.isEntitySkipped = { it === a }
            system.update(0f)

            system.isEntitySkipped = null
            system.update(0f)

            system.processed shouldBe listOf(a, b)
        }

        it("passes off to process when the system is off, also with a rule") {
            val system = SkipSystem()
            system.add(member())
            system.on = false
            system.isEntitySkipped = { true }

            system.update(0f)

            system.processedOn shouldBe false
        }

        it("gives a system that handles skips every member and answers isSkipped from the rule") {
            val system = SelfSkippingSystem()
            val a = member()
            val b = member()
            system.add(a)
            system.add(b)
            system.isEntitySkipped = { it === b }

            system.update(0f)

            system.processed shouldBe listOf(a, b)
            system.skipped shouldBe listOf(b)
        }
    }
})
