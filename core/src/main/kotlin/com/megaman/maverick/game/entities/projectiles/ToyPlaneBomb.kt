package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.entities.utils.DrawableShapesComponentBuilder
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.world.body.*

class ToyPlaneBomb(services: MegaServices) : AbstractProjectile(services), IAnimatedEntity {

    companion object {
        const val TAG = "ToyPlaneBomb"
        private const val REGION = "ToyPlane/bomb"
        private const val GRAVITY = 15f
        private const val MAX_FALL_SPEED = 10f
        private const val SIZE = 0.5f
        private var region: TextureRegion? = null
    }

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (region == null) region = services.assets.getTextureRegion(TextureAsset.CHRISTMAS_1.source, REGION)
        super.init()
        addComponent(
            AnimationsComponent(
                entity = this,
                animator = Animator(
                    Animation(
                        region = region!!,
                        rows = 1,
                        columns = 2,
                        frameDuration = 0.1f,
                        loop = true
                    )
                )
            )
        )
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        body.setCenter(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
    }

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) = explodeAndDie()

    override fun hitBody(bodyFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        if (bodyFixture.getEntity().asPlayer != null) explodeAndDie()
    }

    override fun explodeAndDie(vararg params: Any?) {
        destroy()
        MegaEntityFactory.fetch(Explosion::class)!!.spawn(
            props(
                ConstKeys.OWNER pairTo owner,
                ConstKeys.POSITION pairTo body.getCenter(),
                ConstKeys.SOUND pairTo SoundAsset.EXPLOSION_2_SOUND
            )
        )
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(SIZE * ConstVals.PPM)
        body.physics.gravity.y = -GRAVITY * ConstVals.PPM
        body.physics.velocityClamp.y = MAX_FALL_SPEED * ConstVals.PPM
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        addComponent(DrawableShapesComponentBuilder().addDebug { body.getBounds() }.build())
        return BodyComponentCreator.create(
            entity = this,
            body = body,
            bodyFixtureDefs = BodyFixtureDef.of(FixtureType.PROJECTILE)
        )
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(SIZE * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ -> sprite.setCenter(body.getCenter()) }
        return component
    }
}
