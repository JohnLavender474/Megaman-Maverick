package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.contracts.IFireEntity
import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.projectiles.*
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.getEntity

class BreakableIce(services: MegaServices) : ShatterableIce(services) {

    companion object {
        const val TAG = "BreakableIce"
        private const val BREAK_INDEX = 4
        private var region1: TextureRegion? = null
        private var region2: TextureRegion? = null
        private var region3: TextureRegion? = null
    }

    private var index = 1
    private var hit = false

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (region1 == null || region2 == null || region3 == null) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.PLATFORMS_1.source)
            region1 = atlas.findRegion("$TAG/1")
            region2 = atlas.findRegion("$TAG/2")
            region3 = atlas.findRegion("$TAG/3")
        }
        super.init()
        addComponent(defineSpritesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        hit = false
        index = 1
    }

    override fun hitByFeet(processState: ProcessState, feetFixture: IFixture) {
        if (feetFixture.getEntity() is IFireEntity) {
            shatter()
            return
        }

        if (processState == ProcessState.BEGIN) hit()
    }

    override fun hitByHead(processState: ProcessState, headFixture: IFixture) {
        if (processState == ProcessState.BEGIN) hit()
    }

    override fun hitByOtherProjectile(projectile: IProjectileEntity) {
        when (projectile) {
            is Bullet, is TeardropBlast, is SlashWave -> hit()
            is MoonScythe, is IFireEntity -> shatter()
            is ChargedShot -> if (projectile.fullyCharged) shatter() else hit(2)
        }
    }

    private fun hit(increment: Int = 1) {
        GameLogger.debug(TAG, "hit(): increment=$increment")
        index += increment
        when {
            index >= BREAK_INDEX -> shatter()
            overlapsGameCamera() -> requestToPlaySound(SoundAsset.ICE_SHARD_1_SOUND, false)
        }
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(2f * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.setCenter(body.getCenter())
            sprite.setRegion(
                when (index) {
                    1 -> region1
                    2 -> region2
                    else -> region3
                }
            )
        }
        return component
    }
}

