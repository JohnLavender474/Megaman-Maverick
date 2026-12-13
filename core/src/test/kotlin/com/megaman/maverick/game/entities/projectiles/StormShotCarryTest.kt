package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.weather.STORM_PUSH_SPEED
import com.megaman.maverick.game.weather.STORM_SHOT_PUSH_SCALE
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushKind
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.floats.plusOrMinus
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

    describe("the storm push of enemy shots") {

        it("opts the Arigock ball in to the storm at 3 tiles per second") {
            val ball = ArigockBall(servicesWithAtlas())
            ball.init()
            val scale = ball.getComponent(PushComponent::class)!!.scale(PushKind.STORM)
            scale shouldBe STORM_SHOT_PUSH_SCALE
            scale * STORM_PUSH_SPEED shouldBe (3f plusOrMinus 0.0001f)
        }

        it("blows a needle with the full wind") {
            val needle = Needle(servicesWithAtlas())
            needle.init()
            val scale = needle.getComponent(PushComponent::class)!!.scale(PushKind.STORM)
            scale * STORM_PUSH_SPEED shouldBe (STORM_PUSH_SPEED plusOrMinus 0.0001f)
        }

        it("blows a death bomb with twice the full wind") {
            val bomb = DeathBomb(servicesWithAtlas())
            bomb.init()
            val scale = bomb.getComponent(PushComponent::class)!!.scale(PushKind.STORM)
            scale * STORM_PUSH_SPEED shouldBe (2f * STORM_PUSH_SPEED plusOrMinus 0.0001f)
        }

        it("does not opt a player shot in") {
            val shot = Bullet(servicesWithAtlas())
            shot.init()
            shot.hasComponent(PushComponent::class) shouldBe false
        }
    }
})
