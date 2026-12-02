package com.megaman.maverick.game.levels

import com.megaman.maverick.game.entities.enemies.Met
import com.megaman.maverick.game.entities.items.MaverickItems
import com.megaman.maverick.game.testServices
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class LevelOverrideCanSpawnTest : DescribeSpec({

    val services = testServices()

    describe("the GAUNTLET_1 spawn filter") {
        val canSpawn = MaverickLevels.GAUNTLET_1.levelOverride!!.canSpawn!!

        it("rejects lives and weapon energy before the entity runs init()") {
            canSpawn(MaverickItems.LIFE.create(services)) shouldBe false
            canSpawn(MaverickItems.WEAPON_ENERGY_BULB.create(services)) shouldBe false
        }

        it("lets other entities spawn before they run init()") {
            canSpawn(Met(services)) shouldBe true
            canSpawn(MaverickItems.HEALTH_BULB.create(services)) shouldBe true
        }
    }
})
