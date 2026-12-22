package com.maverick.game.engine.behaviors

import com.maverick.game.engine.MockGameEntity
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

private const val KEY = "key"
private const val DELTA = 0.1f

class BehaviorsComponentTest : DescribeSpec({

    var wanted = true
    var inits = 0
    var ends = 0
    lateinit var component: BehaviorsComponent
    lateinit var system: BehaviorsSystem

    beforeEach {
        wanted = true
        inits = 0
        ends = 0
        component = BehaviorsComponent()
        component.addBehavior(
            key = KEY,
            behavior = FunctionalBehaviorImpl(
                evaluate = { wanted },
                init = { inits++ },
                end = { ends++ }
            )
        )
        val entity = MockGameEntity()
        entity.addComponent(component)
        system = BehaviorsSystem()
        system.add(entity)
    }

    describe("a behavior that is disallowed") {

        it("ends once and is not active when it was running") {
            system.update(DELTA)
            component.isBehaviorActive(KEY) shouldBe true

            component.setAllBehaviorsAllowed(false)
            component.isBehaviorActive(KEY) shouldBe false
            ends shouldBe 1

            component.setAllBehaviorsAllowed(false)
            system.update(DELTA)
            component.isBehaviorActive(KEY) shouldBe false
            ends shouldBe 1
        }

        it("does not end when it was not running") {
            component.setAllBehaviorsAllowed(false)
            ends shouldBe 0
        }

        it("does not end a second time when it is allowed again and evaluates to false") {
            system.update(DELTA)
            component.setAllBehaviorsAllowed(false)

            wanted = false
            component.setAllBehaviorsAllowed(true)
            system.update(DELTA)

            component.isBehaviorActive(KEY) shouldBe false
            ends shouldBe 1
        }

        it("starts from init when it is allowed again and evaluates to true") {
            system.update(DELTA)
            component.setAllBehaviorsAllowed(false)

            component.setAllBehaviorsAllowed(true)
            system.update(DELTA)

            component.isBehaviorActive(KEY) shouldBe true
            inits shouldBe 2
        }
    }
})
