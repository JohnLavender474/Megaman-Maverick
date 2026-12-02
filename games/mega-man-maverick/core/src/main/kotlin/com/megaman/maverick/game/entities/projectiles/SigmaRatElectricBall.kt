package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.UtilMethods.getOverlapPushDirection
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.GameEntity
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.*
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.MaverickSoundAsset
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.entities.EntityType
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.factories.EntityFactories
import com.megaman.maverick.game.entities.factories.impl.ExplosionsFactory
import com.megaman.maverick.game.world.body.*

class SigmaRatElectricBall(services: MegaServices) : AbstractProjectile(services), IAnimatedEntity {

    companion object {
        const val TAG = "SigmaRatElectricBall"
        private const val HIT_DUR = 0.1f
        private var ballRegion: TextureRegion? = null
        private var hitRegion: TextureRegion? = null
    }

    override var owner: IGameEntity? = null

    private val hitTimer = Timer(HIT_DUR)

    private var hit = false
    private var explosionDirection: Direction? = null

    override fun init(vararg params: Any) {
        if (ballRegion == null || hitRegion == null) {
            val atlas = services.assets.getTextureAtlas(MaverickTextureAsset.BOSSES_1.source)
            ballRegion = atlas.findRegion("SigmaRat/ElectricBall")
            hitRegion = atlas.findRegion("SigmaRat/ElectricBallDissipate")
        }
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)

        owner = spawnProps.get(ConstKeys.OWNER, GameEntity::class)

        val spawn = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setCenter(spawn)

        val trajectory = spawnProps.getOrDefault(ConstKeys.TRAJECTORY, Vector2.Zero, Vector2::class)
        body.physics.velocity.set(trajectory)

        hit = false
        hitTimer.reset()
    }

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        super.hitBlock(blockFixture, thisShape, otherShape)

        body.physics.velocity.setZero()

        hit = true

        val blockBounds = blockFixture.getBody().getBounds()
        explosionDirection = getOverlapPushDirection(body.getBounds(), blockBounds)

        requestToPlaySound(MaverickSoundAsset.BASSY_BLAST_SOUND, false)
    }

    internal fun launch(trajectory: Vector2) {
        body.physics.velocity.set(trajectory)
        requestToPlaySound(SoundAsset.BLAST_1_SOUND, false)
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (hit) {
            hitTimer.update(delta)
            if (hitTimer.isFinished()) {
                spawnExplosion()
                destroy()
            }
        }
    })

    private fun spawnExplosion() {
        val explosion = EntityFactories.fetch(
            EntityType.EXPLOSION, ExplosionsFactory.SIGMA_RAT_ELECTRIC_BALL_EXPLOSION
        )
        explosion!!.spawn(
            props(
                ConstKeys.POSITION pairTo body.getPositionPoint(Position.BOTTOM_CENTER),
                ConstKeys.DIRECTION pairTo (explosionDirection ?: Direction.UP)
            )
        )
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(ConstVals.PPM.toFloat())
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val projectileFixture = Fixture(body, FixtureType.PROJECTILE, GameRectangle().setSize(ConstVals.PPM.toFloat()))
        body.addFixture(projectileFixture)
        debugShapes.add { projectileFixture}

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameRectangle().setSize(ConstVals.PPM.toFloat()))
        body.addFixture(damagerFixture)
        debugShapes.add { damagerFixture}

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 3))
        sprite.setSize(1.5f * ConstVals.PPM)
        val spritesComponent = SpritesComponent(sprite)
        spritesComponent.putPreProcess { _, _ -> sprite.setCenter(body.getCenter()) }
        return spritesComponent
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = { if (hit) "hit" else "ball" }
        val animations = objectMapOf<String, IAnimation>(
            "ball" pairTo Animation(ballRegion!!, 1, 2, 0.1f, true), "hit" pairTo Animation(hitRegion!!)
        )
        val animator = Animator(keySupplier, animations)
        return AnimationsComponent(this, animator)
    }

}
