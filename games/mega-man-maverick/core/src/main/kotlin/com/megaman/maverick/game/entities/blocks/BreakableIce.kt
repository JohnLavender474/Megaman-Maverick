package com.megaman.maverick.game.entities.blocks

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.IFixture
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.assets.SoundAsset
import com.maverick.game.engine.assets.TextureAsset
import com.maverick.game.engine.entities.MegaEntityFactory
import com.maverick.game.engine.entities.contracts.IFireEntity
import com.maverick.game.engine.entities.contracts.IProjectileEntity
import com.maverick.game.engine.entities.contracts.overlapsGameCamera
import com.maverick.game.engine.entities.explosions.IceShard
import com.megaman.maverick.game.entities.projectiles.*
import com.maverick.game.engine.entities.projectiles.*
import com.maverick.game.engine.world.body.FixtureType
import com.maverick.game.engine.world.body.Receivers
import com.maverick.game.engine.world.body.getCenter
import com.maverick.game.engine.world.body.getEntity
import com.maverick.game.engine.world.body.setReceiver

class BreakableIce(services: MegaServices) : IceBlock(services), ISpritesEntity, IAudioEntity {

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
        addComponent(AudioComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        hit = false
        index = 1
    }

    override fun hitByFeet(processState: ProcessState, feetFixture: IFixture) {
        if (feetFixture.getEntity() is IFireEntity) {
            explodeAndDie()
            return
        }

        if (processState == ProcessState.BEGIN) hit()
    }

    override fun hitByHead(processState: ProcessState, headFixture: IFixture) {
        if (processState == ProcessState.BEGIN) hit()
    }

    override fun hitByProjectile(projectileFixture: IFixture) {
        when (val projectile = projectileFixture.getEntity() as IProjectileEntity) {
            is Bullet, is TeardropBlast, is SlashWave -> hit()
            is MoonScythe, is IFireEntity -> explodeAndDie()
            is ChargedShot -> if (projectile.fullyCharged) explodeAndDie() else hit(2)
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val component = super.defineBodyComponent()
        val body = component.body
        body.forEachFixture { fixture ->
            if (fixture.getType() == FixtureType.SHIELD) {
                fixture.setReceiver(Receivers.HIT_BY_PROJECTILE) { projectile ->
                    when (projectile) {
                        is Bullet, is TeardropBlast, is SlashWave -> hit()
                        is MoonScythe, is IFireEntity -> explodeAndDie()
                        is ChargedShot -> if (projectile.fullyCharged) explodeAndDie() else hit(2)
                    }
                }
            }
        }
        return component
    }

    private fun hit(increment: Int = 1) {
        GameLogger.debug(TAG, "hit(): increment=$increment")
        index += increment
        when {
            index >= BREAK_INDEX -> explodeAndDie()
            overlapsGameCamera() -> requestToPlaySound(SoundAsset.ICE_SHARD_1_SOUND, false)
        }
    }

    private fun explodeAndDie() {
        GameLogger.debug(TAG, "explodeAndDie()")
        for (i in 0 until 5) {
            val shard = MegaEntityFactory.fetch(IceShard::class)!!
            shard.spawn(props(ConstKeys.POSITION pairTo body.getCenter(), ConstKeys.INDEX pairTo i))
        }
        destroy()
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

