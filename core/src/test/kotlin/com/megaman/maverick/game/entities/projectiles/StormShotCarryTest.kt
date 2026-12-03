package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.weather.STORM_SHOT_CARRY_FACTOR
import com.megaman.maverick.game.weather.StormCarryComponent
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

private fun servicesWithAtlas(): MegaServices {
    val services = testServices()
    val atlas = mockk<TextureAtlas>()
    every { atlas.findRegion(any()) } returns AtlasRegion(mockk<Texture>(relaxed = true), 0, 0, 32, 32)
    every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
    return services
}

class StormShotCarryTest : DescribeSpec({

    describe("the storm carry of enemy shots") {

        it("carries the arcing enemy shots at the shot factor") {
            val services = servicesWithAtlas()
            val shots = listOf(DeathBomb(services), Needle(services), ArigockBall(services))
            shots.forEach { shot ->
                shot.init()
                shot.getComponent(StormCarryComponent::class)!!.factor shouldBe STORM_SHOT_CARRY_FACTOR
            }
        }

        it("does not carry a player shot") {
            val shot = Bullet(servicesWithAtlas())
            shot.init()
            shot.hasComponent(StormCarryComponent::class) shouldBe false
        }
    }
})
