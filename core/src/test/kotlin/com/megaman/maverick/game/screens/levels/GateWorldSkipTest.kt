package com.megaman.maverick.game.screens.levels

import com.maverick.game.engine.common.objects.ImmutableCollection
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.systems.GameSystem
import com.maverick.game.engine.world.body.BodyComponent
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.mockk.every
import io.mockk.mockk

private class GateTestSystem : GameSystem(BodyComponent::class) {
    override fun process(on: Boolean, entities: ImmutableCollection<IGameEntity>, delta: Float) {}
}

class GateWorldSkipTest : DescribeSpec({

    fun entityOf(type: EntityType) = mockk<MegaGameEntity> { every { getType() } returns type }

    describe("the world skip of a gate") {

        it("skips every entity but decorations") {
            val world = GateTestSystem()

            GateWorldSkip.begin(world)

            world.isEntitySkipped!!(entityOf(EntityType.DECORATION)) shouldBe false
            world.isEntitySkipped!!(entityOf(EntityType.MEGAMAN)) shouldBe true
            world.isEntitySkipped!!(entityOf(EntityType.BLOCK)) shouldBe true
        }

        it("ends its own rule") {
            val world = GateTestSystem()

            GateWorldSkip.begin(world)
            GateWorldSkip.end(world)

            world.isEntitySkipped shouldBe null
        }

        it("keeps a rule that a boss fill set during the gate") {
            val world = GateTestSystem()
            val fillRule: (IGameEntity) -> Boolean = { true }

            GateWorldSkip.begin(world)
            world.isEntitySkipped = fillRule
            GateWorldSkip.end(world)

            world.isEntitySkipped shouldBeSameInstanceAs fillRule
        }

        it("does not replace a rule that is already set") {
            val world = GateTestSystem()
            val fillRule: (IGameEntity) -> Boolean = { true }
            world.isEntitySkipped = fillRule

            GateWorldSkip.begin(world)

            world.isEntitySkipped shouldBeSameInstanceAs fillRule
        }
    }
})
