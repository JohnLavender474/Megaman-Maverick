package com.megaman.maverick.game.locks

import com.maverick.game.engine.behaviors.BehaviorsComponent
import com.maverick.game.engine.behaviors.FunctionalBehaviorImpl
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.entities.GameEntity
import com.maverick.game.engine.locks.LocksComponent
import com.maverick.game.engine.locks.lock
import com.maverick.game.engine.locks.unlock
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.mockk

private const val DELTA = 0.05f

private class LockedEntity : GameEntity(mockk(relaxed = true)) {
    override fun onSpawn(spawnProps: Properties) {}
    override fun onDestroy() {}
}

class MegaLocksTest : DescribeSpec({

    describe("MegaLockGroup and MegaLockReason") {
        it("have unique indexes in the locks component's range") {
            MegaLockGroup.entries.map { it.index } shouldBe MegaLockGroup.entries.indices.toList()
            MegaLockReason.entries.map { it.index } shouldBe MegaLockReason.entries.indices.toList()
            (MegaLockReason.entries.size <= LocksComponent.MAX_REASONS) shouldBe true
        }
    }

    describe("behaviorsLockHook") {
        it("ends a running behavior once, and allows it again only when the group is free") {
            var pressed = true
            var ends = 0
            val behavior = FunctionalBehaviorImpl(
                evaluate = { pressed },
                end = { ends++ }
            )
            behavior.update(DELTA)
            val behaviors = BehaviorsComponent().also { it.addBehavior("jump", behavior) }
            val entity = LockedEntity()
            entity.addComponent(LocksComponent(MegaLockGroup.entries.size, behaviorsLockHook(entity)))
            entity.addComponent(behaviors)

            entity.lock(MegaLockGroup.BEHAVIORS, MegaLockReason.SPAWN)
            entity.lock(MegaLockGroup.BEHAVIORS, MegaLockReason.SPIDER_WEB)

            behaviors.isBehaviorAllowed("jump") shouldBe false
            behaviors.isBehaviorActive("jump") shouldBe false
            ends shouldBe 1

            entity.unlock(MegaLockGroup.BEHAVIORS, MegaLockReason.SPAWN)
            behaviors.isBehaviorAllowed("jump") shouldBe false

            entity.unlock(MegaLockGroup.BEHAVIORS, MegaLockReason.SPIDER_WEB)
            behaviors.isBehaviorAllowed("jump") shouldBe true

            pressed = false
            behavior.update(DELTA)
            ends shouldBe 1
        }

        it("does not touch behaviors for another group") {
            val behaviors = BehaviorsComponent().also { it.addBehavior("jump", mockk(relaxed = true)) }
            val entity = LockedEntity()
            entity.addComponent(LocksComponent(MegaLockGroup.entries.size, behaviorsLockHook(entity)))
            entity.addComponent(behaviors)

            entity.lock(MegaLockGroup.DAMAGE, MegaLockReason.SPAWN)

            behaviors.isBehaviorAllowed("jump") shouldBe true
        }
    }
})
