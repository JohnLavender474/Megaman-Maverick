package com.megaman.maverick.game.players

import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.entities.megaman.Megaman
import com.megaman.maverick.game.entities.megamanx.MegamanX
import com.megaman.maverick.game.oneRegionAtlas
import com.megaman.maverick.game.testServices
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushKind
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every

private fun servicesWithAtlas(): MegaServices {
    val services = testServices()
    val atlas = oneRegionAtlas()
    every { services.assets.get(any<String>(), TextureAtlas::class.java) } returns atlas
    return services
}

class PlayerStormOptInTest : DescribeSpec({

    describe("the storm opt-in of the players") {

        it("opts Megaman in to the storm push at scale 1") {
            val megaman = Megaman(servicesWithAtlas())
            megaman.init()

            megaman.getComponent(PushComponent::class)!!.scale(PushKind.STORM) shouldBe 1f
        }

        it("does not opt X in to the storm push") {
            val x = MegamanX(servicesWithAtlas())
            x.init()

            x.hasComponent(PushComponent::class) shouldBe false
        }
    }
})
