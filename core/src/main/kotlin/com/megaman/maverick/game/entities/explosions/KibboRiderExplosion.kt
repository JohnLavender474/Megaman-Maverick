package com.megaman.maverick.game.entities.explosions

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Facing
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.interfaces.IFaceable
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.MegaGameEntity
import com.megaman.maverick.game.world.body.getPositionPoint
import com.megaman.maverick.game.world.body.BodyComponentCreator

class KibboRiderExplosion(services: MegaServices) : MegaGameEntity(services), IBodyEntity, ISpritesEntity,
    IAnimatedEntity, IFaceable {

    companion object {
        const val TAG = "KibboRiderExplosion"

        private const val FRAMES = 8
        private const val FRAME_DUR = 0.08f
        private const val SPRITE_SIZE = 4f

        private var region: TextureRegion? = null
    }

    override lateinit var facing: Facing

    private val durationTimer = Timer(FRAMES * FRAME_DUR)

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (region == null) region = services.assets.getTextureRegion(
            atlas = TextureAsset.ENEMIES_1.source,
            region = "$TAG/explode"
        )
        super.init()
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
        addComponent(defineUpdatablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        body.setBottomCenterToPoint(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        facing = spawnProps.get(ConstKeys.FACING, Facing::class)!!
        durationTimer.reset()
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        durationTimer.update(delta)
        if (durationTimer.isFinished()) destroy()
    })

    private fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(SPRITE_SIZE * ConstVals.PPM)
        body.physics.collisionOn = false
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        return BodyComponentCreator.create(this, body)
    }

    private fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            GameSprite(
                DrawingPriority(
                    section = DrawingSection.FOREGROUND,
                    value = 10
                )
            ).also { sprite -> sprite.setSize(SPRITE_SIZE * ConstVals.PPM) }
        )
        .preProcess { _, sprite ->
            sprite.setFlip(isFacing(Facing.RIGHT), false)
            val position = Position.BOTTOM_CENTER
            sprite.setPosition(
                p = body.getPositionPoint(position),
                pos = position
            )
        }
        .build()

    private fun defineAnimationsComponent() = AnimationsComponent(
        entity = this,
        animator = Animator(
            Animation(
                region = region!!,
                rows = FRAMES,
                columns = 1,
                frameDuration = FRAME_DUR,
                loop = false
            )
        )
    )

    override fun getType() = EntityType.EXPLOSION
}
