package com.megaman.maverick.game.entities.special

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IAudioEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.world.body.IFixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.decorations.Splash
import com.megaman.maverick.game.entities.decorations.Splash.SplashType
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.Receivers
import com.megaman.maverick.game.world.body.getBody
import com.megaman.maverick.game.world.body.getEntity
import com.megaman.maverick.game.world.body.setReceiver

/** A pad on a `Mud` that bounces a player who lands on it from above, as a `SpringBouncer` pointing up. Not a block. */
class LilyPad(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IAnimatedEntity,
    IAudioEntity {

    companion object {
        const val TAG = "LilyPad"

        private const val BOUNCE_DUR = 0.25f
        private const val BOUNCE_FRAME_DUR = 0.05f
        private const val STILL_FRAME_DUR = 0.5f

        private const val SPRITE_WIDTH = 2f
        private const val SPRITE_HEIGHT = 1f
        private const val SPRITE_BELOW_BOTTOM = 4f

        private val regions = ObjectMap<String, TextureRegion>()
    }

    private val bounceTimer = Timer(BOUNCE_DUR)
    private val bounceFilter: (IFixture) -> Boolean = { other ->
        other.getType() == FixtureType.FEET && other.getEntity().asPlayer != null &&
            other.getBody().physics.velocity.y <= 0f
    }

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.SPECIALS_1.source)
            regions.put("still", atlas.findRegion("$TAG/still"))
            regions.put("bounce", atlas.findRegion("$TAG/bounce"))
        }
        super.init()
        addComponent(AudioComponent())
        addComponent(defineBodyComponent())
        addComponent(UpdatablesComponent({ delta -> bounceTimer.update(delta) }))
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        body.set(spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!)
        bounceTimer.setToEnd()
    }

    private fun onBounce() {
        bounceTimer.reset()
        requestToPlaySound(SoundAsset.DINK_SOUND, false)

        val position = GameObjectPools.fetch(Vector2::class).set(body.getCenter().x, body.getY())
        MegaEntityFactory.fetch(Splash::class)!!.spawn(
            props(
                ConstKeys.POSITION pairTo position,
                ConstKeys.TYPE pairTo SplashType.MUD,
                ConstKeys.SOUND pairTo true
            )
        )
    }

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.STATIC)
        body.physics.collisionOn = false

        val debugShapes = Array<() -> IDrawableShape?>()

        val bounceFixture = Fixture(body, FixtureType.BOUNCER, GameRectangle())
        bounceFixture.setReceiver(Receivers.FILTER, bounceFilter)
        bounceFixture.setReceiver(Receivers.VELOCITY_ALTERATION) { fixture, _, state ->
            if (state == ProcessState.BEGIN) onBounce()
            springBounce(
                direction = Direction.UP,
                fixture = fixture
            )
        }
        body.addFixture(bounceFixture)
        debugShapes.add { bounceFixture }

        body.preProcess.put(ConstKeys.DEFAULT) { (bounceFixture.rawShape as GameRectangle).set(body) }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, Mud.SURFACE_DECOR_PRIORITY))
        sprite.setSize(SPRITE_WIDTH * ConstVals.PPM, SPRITE_HEIGHT * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.setPosition(body.getCenter().x - sprite.width / 2f, body.getY() - SPRITE_BELOW_BOTTOM)
        }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val animations = objectMapOf<String, IAnimation>(
            "still" pairTo Animation(regions["still"], 1, 2, STILL_FRAME_DUR, true),
            "bounce" pairTo Animation(regions["bounce"], 1, 5, BOUNCE_FRAME_DUR, false)
        )
        val animator = Animator({ if (bounceTimer.isFinished()) "still" else "bounce" }, animations)
        return AnimationsComponent(this, animator)
    }

    override fun getType() = EntityType.SPECIAL
}
