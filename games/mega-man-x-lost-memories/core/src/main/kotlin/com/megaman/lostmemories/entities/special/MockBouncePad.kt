package com.megaman.lostmemories.entities.special

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.VelocityAlteration
import com.megaman.maverick.game.utils.VelocityAlterationType
import com.megaman.maverick.game.world.body.getEntity
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getPositionPoint
import com.megaman.maverick.game.world.body.setReceiver

class MockBouncePad(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IAudioEntity,
    IAnimatedEntity {

    companion object {
        const val TAG = "MockBouncePad"
        private const val BOUNCE_ANIM_DUR = 0.5f
        private const val BOUNCE_IMPULSE = 25f
        private val regions = ObjectMap<String, TextureRegion>()
    }

    private val bounce =
        VelocityAlteration(actionX = VelocityAlterationType.ADD, actionY = VelocityAlterationType.SET)
    private val bounceAnimTimer = Timer(BOUNCE_ANIM_DUR)

    override fun init(vararg params: Any) {
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.SPECIALS_1.source)
            // TODO: temporary art reused from Specials1/SpringBouncer/still (item 185)
            regions.put("still", atlas.findRegion("SpringBouncer/still"))
            // TODO: temporary art reused from Specials1/SpringBouncer/bounce (item 185)
            regions.put("bounce", atlas.findRegion("SpringBouncer/bounce"))
        }
        super.init()
        addComponent(AudioComponent())
        addComponent(defineBodyComponent())
        addComponent(defineUpdatablesComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        body.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        bounceAnimTimer.setToEnd()
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.STATIC)
        val bounceBounds = GameRectangle()
        val bounceFixture = Fixture(body, FixtureType.BOUNCER, bounceBounds)
        bounceFixture.setReceiver(Receivers.VELOCITY_ALTERATION) { fixture, _, state ->
            if (state == ProcessState.BEGIN && fixture.getEntity().asPlayer != null) {
                requestToPlaySound(SoundAsset.DINK_SOUND, loop = false)
                bounceAnimTimer.reset()
            }
            bounce.forceX = 0f
            bounce.forceY = BOUNCE_IMPULSE * ConstVals.PPM
            bounce
        }
        body.addFixture(bounceFixture)
        body.preProcess.put(ConstKeys.DEFAULT) { bounceBounds.set(body) }
        return BodyComponentCreator.create(this, body)
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta -> bounceAnimTimer.update(delta) })

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(ConstVals.PPM.toFloat(), 2f * ConstVals.PPM)
        val spritesComponent = SpritesComponent(sprite)
        spritesComponent.putPreProcess { _, _ ->
            sprite.setPosition(body.getPositionPoint(Position.BOTTOM_CENTER), Position.BOTTOM_CENTER)
        }
        return spritesComponent
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = { if (bounceAnimTimer.isFinished()) "still" else "bounce" }
        val animations = objectMapOf<String, IAnimation>(
            "still" pairTo Animation(regions["still"]),
            "bounce" pairTo Animation(regions["bounce"], 1, 5, 0.05f, loop = true)
        )
        return AnimationsComponent(this, Animator(keySupplier, animations))
    }

    override fun getType() = EntityType.SPECIAL
}
