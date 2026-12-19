package com.megaman.maverick.game.entities.megaman

import com.maverick.game.engine.components.require
import com.megaman.maverick.game.behaviors.BehaviorType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.megaman.sprites.MegamanTrailSpriteV2
import com.megaman.maverick.game.entities.special.Mud
import com.megaman.maverick.game.entities.special.Water
import com.megaman.maverick.game.entities.state.TrailSpriteComponent
import com.megaman.maverick.game.world.body.addContactWater
import com.megaman.maverick.game.world.body.getContactWater
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import io.mockk.verify

class MegamanMudSlideTest : DescribeSpec({

    lateinit var rig: MegamanSpawnedRig
    lateinit var trail: MegamanTrailSpriteV2

    beforeEach {
        rig = MegamanSpawnedRig()
        trail = mockk(relaxed = true)
        every { trail.spawn(any()) } returns true
        mockkObject(MegaEntityFactory)
        every { MegaEntityFactory.fetch(MegamanTrailSpriteV2::class) } returns trail
    }

    afterEach {
        unmockkObject(MegaEntityFactory)
    }

    fun trySpawnTrail() = rig.megaman.require(TrailSpriteComponent::class).trySpawn()

    describe("the ground-slide trail") {
        it("spawns no trail sprite in mud") {
            rig.setActive(BehaviorType.GROUND_SLIDING)
            rig.body.addContactWater(mockk<Mud>(relaxed = true))
            trySpawnTrail() shouldBe false
            verify(exactly = 0) { trail.spawn(any()) }
        }

        it("spawns a trail sprite on dry ground") {
            rig.setActive(BehaviorType.GROUND_SLIDING)
            trySpawnTrail() shouldBe true
            verify(exactly = 1) { trail.spawn(any()) }
        }

        it("spawns a trail sprite in other water") {
            rig.setActive(BehaviorType.GROUND_SLIDING)
            rig.body.addContactWater(mockk<Water>(relaxed = true))
            trySpawnTrail() shouldBe true
        }

        it("still spawns an air-dash trail in mud") {
            rig.setActive(BehaviorType.AIR_DASHING)
            rig.body.addContactWater(mockk<Mud>(relaxed = true))
            trySpawnTrail() shouldBe true
        }
    }

    describe("a body reset") {
        it("empties the water contact set") {
            rig.body.addContactWater(mockk<Mud>(relaxed = true))
            rig.body.addContactWater(mockk<Water>(relaxed = true))
            rig.body.reset()
            rig.body.getContactWater().size shouldBe 0
        }
    }
})
