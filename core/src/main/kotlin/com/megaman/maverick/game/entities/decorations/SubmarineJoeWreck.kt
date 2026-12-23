package com.megaman.maverick.game.entities.decorations

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.cullables.CullablesComponent
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ICullableEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.entities.enemies.Junkroid
import com.megaman.maverick.game.entities.explosions.Disintegration
import com.megaman.maverick.game.entities.utils.getGameCameraCullingLogic
import com.megaman.maverick.game.world.body.*

/** The empty sub after a mine blast: it sinks, and breaks into junk pieces when it lands. */
class SubmarineJoeWreck(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity, IAnimatedEntity,
    ICullableEntity {

    companion object {
        const val TAG = "SubmarineJoeWreck"
        private const val REGION = "SubmarineJoe/wreck"
        private const val SINK_SPEED = 3f
        private const val BODY_SIZE = 1.5f

        /** From the center to the lowest drawn row of the hull, which is below the body. */
        private const val HULL_BOTTOM = 1f

        private const val PIECE_SPEED_SCALE = 0.6f

        private val PIECES = Junkroid.DEBRIS + Junkroid.DEBRIS

        private var region: TextureRegion? = null
    }

    private var flip = false

    override fun getType() = EntityType.DECORATION

    override fun init(vararg params: Any) {
        if (region == null) region = services.assets.getTextureRegion(TextureAsset.ENEMIES_1.source, REGION)
        FallingPiece.load(services, Junkroid.DEBRIS)
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(AnimationsComponent(this, Animator(Animation(region!!, 1, 2, 0.2f, true))))
        addComponent(CullablesComponent(objectMapOf(ConstKeys.CULL_OUT_OF_BOUNDS pairTo getGameCameraCullingLogic(this))))
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)
        body.setCenter(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        flip = spawnProps.get(ConstKeys.FLIP, Boolean::class)!!
        body.physics.velocity.set(0f, -SINK_SPEED * ConstVals.PPM)
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({
        if (body.isSensing(BodySense.FEET_ON_GROUND)) {
            val disintegration = MegaEntityFactory.fetch(Disintegration::class)!!
            disintegration.spawn(
                props(
                    ConstKeys.POSITION pairTo body.getCenter(),
                    ConstKeys.SOUND pairTo true
                )
            )
            FallingPiece.throwDebris(
                keys = PIECES,
                position = body.getCenter(),
                random = services.random,
                def = FallingPieceDef.WRECK_DEBRIS,
                speedScale = PIECE_SPEED_SCALE
            )
            destroy()
        }
    })

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.DYNAMIC)
        body.setSize(BODY_SIZE * ConstVals.PPM)
        body.physics.gravityOn = false
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false

        val feetFixture = Fixture(
            body,
            FixtureType.FEET,
            GameRectangle().setSize(BODY_SIZE * ConstVals.PPM, 0.2f * ConstVals.PPM)
        )
        feetFixture.offsetFromBodyAttachment.y = -HULL_BOTTOM * ConstVals.PPM
        body.addFixture(feetFixture)

        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(3f * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.setCenter(body.getCenter())
            sprite.setFlip(flip, false)
        }
        return component
    }
}
