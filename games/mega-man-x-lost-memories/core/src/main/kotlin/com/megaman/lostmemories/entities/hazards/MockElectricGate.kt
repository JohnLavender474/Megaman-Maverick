package com.megaman.lostmemories.entities.hazards

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.megaman.lostmemories.assets.LostMemoriesTextureAsset
import com.megaman.maverick.game.MegaServices

class MockElectricGate(services: MegaServices) : AbstractMockTimedHazard(services) {

    companion object {
        const val TAG = "MockElectricGate"
        private const val DAMAGE = 4
        private var region: TextureRegion? = null
    }

    override fun init(vararg params: Any) {
        // TODO: temporary art reused from Hazards1/Bolt (item 185)
        if (region == null) region = services.assets.getTextureRegion(LostMemoriesTextureAsset.HAZARDS_1.source, "Bolt")
        super.init()
    }

    override fun defineSegmentAnimation() = Animation(region!!, 1, 2, 0.1f, loop = true)

    override fun getDamageToMegaman() = DAMAGE
}
