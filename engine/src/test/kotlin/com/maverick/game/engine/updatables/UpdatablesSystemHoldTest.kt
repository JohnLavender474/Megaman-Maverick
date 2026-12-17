package com.maverick.game.engine.updatables

import com.maverick.game.engine.MockGameEntity
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

private class UpdatablesHoldCase {

    val calls = ArrayList<String>()
    val system = UpdatablesSystem()
    val held = MockGameEntity()
    val free = MockGameEntity()

    init {
        listOf("held" to held, "free" to free).forEach { (name, entity) ->
            val component = UpdatablesComponent()
            component.add { calls.add("$name:logic") }
            component.addVisual { calls.add("$name:visual") }
            entity.addComponent(component)
            system.add(entity)
        }
        system.isEntityHeld = { it === held }
    }
}

class UpdatablesSystemHoldTest : DescribeSpec({

    describe("UpdatablesSystem with a hold") {

        it("runs only the visual updatables of a held entity, and the logic then the visual ones of a free one") {
            val case = UpdatablesHoldCase()

            case.system.update(0.1f)

            case.calls shouldBe listOf("held:visual", "free:logic", "free:visual")
        }

        it("runs the logic updatables before the visual ones when no rule is set") {
            val case = UpdatablesHoldCase()
            case.system.isEntityHeld = null

            case.system.update(0.1f)

            case.calls shouldBe listOf("held:logic", "held:visual", "free:logic", "free:visual")
        }

        it("runs no updatable when the system is off") {
            val case = UpdatablesHoldCase()
            case.system.on = false

            case.system.update(0.1f)

            case.calls shouldBe emptyList()
        }
    }
})
