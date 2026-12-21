package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.explosions.IceShard
import com.megaman.maverick.game.world.body.getCenter

class ThickIce(services: MegaServices) : ShatterableIce(services) {

    companion object {
        const val TAG = "ThickIce"
        private const val SPRITE_SIZE = 2f
        private var region: TextureRegion? = null
    }

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (region == null)
            region = services.assets.getTextureRegion(TextureAsset.PLATFORMS_1.source, "$TAG/block")
        super.init()
        addComponent(defineSpritesComponent())
    }

    override fun hitByOtherProjectile(projectile: IProjectileEntity) {
        GameLogger.debug(TAG, "hitByOtherProjectile(): projectile=$projectile")
        IceShard.spawnQuietChip(projectile.body.getCenter())
        if (overlapsGameCamera()) requestToPlaySound(SoundAsset.DINK_SOUND, false)
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(region!!)
        sprite.setSize(SPRITE_SIZE * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ -> sprite.setCenter(body.getCenter()) }
        return component
    }
}
