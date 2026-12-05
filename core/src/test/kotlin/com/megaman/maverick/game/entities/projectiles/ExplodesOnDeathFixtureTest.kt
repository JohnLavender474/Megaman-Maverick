package com.megaman.maverick.game.entities.projectiles

import com.megaman.maverick.game.testServices
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class ExplodesOnDeathFixtureTest : DescribeSpec({

    describe("explodesOnDeathFixture") {
        it("is false for a projectile that does not opt in") {
            KibboHammer(testServices()).explodesOnDeathFixture shouldBe false
        }

        it("is true for the lava projectiles") {
            val services = testServices()
            MagmaMeteor(services).explodesOnDeathFixture shouldBe true
            Fireball(services).explodesOnDeathFixture shouldBe true
            MagmaOrb(services).explodesOnDeathFixture shouldBe true
            MagmaWave(services).explodesOnDeathFixture shouldBe true
        }
    }
})
