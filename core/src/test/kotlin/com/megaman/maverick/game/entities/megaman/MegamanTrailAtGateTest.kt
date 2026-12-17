package com.megaman.maverick.game.entities.megaman

import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.components.require
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.events.Event
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.megaman.sprites.MegamanTrailSpriteV2
import com.megaman.maverick.game.entities.state.TrailSpriteComponent
import com.megaman.maverick.game.events.EventType
import io.kotest.assertions.withClue
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every

class MegamanTrailAtGateTest : DescribeSpec({

    lateinit var rig: MegamanSpawnedRig
    val trails = mutableListOf<Pair<MegamanTrailSpriteV2, Properties>>()

    beforeEach {
        trails.clear()
        rig = MegamanSpawnedRig()
        MegaEntityFactory.init(rig.services)
        every { rig.services.engine.spawn(any(), any()) } answers {
            val entity = firstArg<IGameEntity>()
            if (entity is MegamanTrailSpriteV2) trails.add(entity to secondArg())
            true
        }
        rig.setActive(BehaviorType.GROUND_SLIDING)
    }

    afterEach { MegaEntityFactory.reset() }

    fun send(type: EventType) = rig.megaman.onEvent(Event(type))

    fun emit() = rig.megaman.require(TrailSpriteComponent::class).update(0.1f)

    describe("the trail sprites at a gate") {
        it("are not made from the start of the opening to the end of the closing, and come back after it") {
            emit()
            trails.size shouldBe 1

            listOf(EventType.GATE_INIT_OPENING, EventType.GATE_FINISH_OPENING, EventType.GATE_INIT_CLOSING).forEach {
                send(it)
                emit()
                withClue("after $it") { trails.size shouldBe 1 }
            }

            send(EventType.GATE_FINISH_CLOSING)
            emit()
            trails.size shouldBe 2
        }

        it("that are already shown hide while the gate runs") {
            emit()
            val (trail, spawnProps) = trails.single()
            trail.init()
            trail.onSpawn(spawnProps)
            val sprites = trail.require(SpritesComponent::class)
            fun hidden(): Boolean {
                sprites.preProcess(0.05f)
                return sprites.sprites.values().first().hidden
            }

            hidden() shouldBe false
            send(EventType.GATE_INIT_OPENING)
            hidden() shouldBe true
            send(EventType.GATE_FINISH_CLOSING)
            hidden() shouldBe false
        }
    }
})
