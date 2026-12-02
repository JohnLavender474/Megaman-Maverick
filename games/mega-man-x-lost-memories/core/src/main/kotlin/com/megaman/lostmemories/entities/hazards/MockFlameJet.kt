package com.megaman.lostmemories.entities.hazards

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.megaman.lostmemories.assets.LostMemoriesTextureAsset
import com.megaman.maverick.game.MegaServices

class MockFlameJet(services: MegaServices) : AbstractMockTimedHazard(services) {

    companion object {
        const val TAG = "MockFlameJet"
        private const val DAMAGE = 3
        private var region: TextureRegion? = null
    }

    override fun init(vararg params: Any) {
        // TODO: temporary art reused from Hazards1/Flame (item 185)
        if (region == null) region = services.assets.getTextureRegion(LostMemoriesTextureAsset.HAZARDS_1.source, "Flame")
        super.init()
    }

    override fun defineSegmentAnimation() = Animation(region!!, 1, 4, 0.1f, loop = true)

    override fun getDamageToMegaman() = DAMAGE
}
