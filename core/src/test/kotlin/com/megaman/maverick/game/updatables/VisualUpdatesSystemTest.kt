package com.megaman.maverick.game.updatables

import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.entities.GameEntity
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.mockk

private class VisualUpdatesEntity(name: String, calls: ArrayList<String>) : GameEntity(mockk(relaxed = true)) {

    init {
        addComponent(
            VisualUpdatesComponent(
                { calls.add("$name:first $it") },
                { calls.add("$name:second $it") }
            )
        )
    }

    override fun onSpawn(spawnProps: Properties) {}

    override fun onDestroy() {}
}

class VisualUpdatesSystemTest : DescribeSpec({

    describe("VisualUpdatesSystem") {

        it("runs each visual update of each entity in order, with the delta") {
            val calls = ArrayList<String>()
            val system = VisualUpdatesSystem()
            system.add(VisualUpdatesEntity(name = "a", calls = calls))
            system.add(VisualUpdatesEntity(name = "b", calls = calls))

            system.update(0.5f)

            calls shouldBe listOf("a:first 0.5", "a:second 0.5", "b:first 0.5", "b:second 0.5")
        }

        it("runs nothing while it is off") {
            val calls = ArrayList<String>()
            val system = VisualUpdatesSystem()
            system.add(VisualUpdatesEntity(name = "a", calls = calls))
            system.on = false

            system.update(0.5f)

            calls shouldBe emptyList()
        }
    }
})
