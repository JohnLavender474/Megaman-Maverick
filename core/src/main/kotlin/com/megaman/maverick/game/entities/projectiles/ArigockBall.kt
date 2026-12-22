package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.*
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.utils.extensions.getBoundingRectangle
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.weather.STORM_PUSH_SPEED
import com.megaman.maverick.game.weather.STORM_SHOT_PUSH_SCALE
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.push.PushComponent
import com.megaman.maverick.game.world.push.PushKind

class ArigockBall(services: MegaServices) : AbstractProjectile(services), IAnimatedEntity {

    private enum class WindFlight { NONE, RISING, FALLING }

    companion object {
        const val TAG = "ArigockBall"
        private const val GRAVITY = -22.5f
        private const val WIND_RISE_SPEED = STORM_PUSH_SPEED
        private const val WIND_PUSH_SCALE = 1f
        private var region: TextureRegion? = null
    }

    private lateinit var pushComponent: PushComponent
    private var windFlight = WindFlight.NONE
    private var windFallSpeedX = 0f
    private var gravityOnAtSpawn = true

    override fun init(vararg params: Any) {
        if (region == null) region = services.assets.getTextureRegion(TextureAsset.PROJECTILES_2.source, TAG)
        super.init()
        addComponent(defineAnimationsComponent())
        pushComponent = PushComponent(body, objectMapOf(PushKind.STORM pairTo STORM_SHOT_PUSH_SCALE))
        addComponent(pushComponent)
        addComponent(UpdatablesComponent({ updateWindFlight() }))
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)

        val spawn = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setCenter(spawn)

        val impulse = spawnProps.get(ConstKeys.IMPULSE, Vector2::class)!!
        body.physics.velocity.set(impulse)

        val gravityOn = spawnProps.getOrDefault(ConstKeys.GRAVITY_ON, true, Boolean::class)
        body.physics.gravityOn = gravityOn
        gravityOnAtSpawn = gravityOn

        pushComponent.setScale(PushKind.STORM, STORM_SHOT_PUSH_SCALE)
        windFlight = WindFlight.NONE
        windFallSpeedX = 0f
    }

    private fun updateWindFlight() {
        val pushX = pushComponent.pushVelocityX(PushKind.STORM)
        when (windFlight) {
            WindFlight.NONE -> if (pushComponent.isFullPush(PushKind.STORM)) startWindRise(pushX)
            WindFlight.RISING ->
                if (pushComponent.isActivePush(PushKind.STORM)) windFallSpeedX = pushX else startWindFall()
            WindFlight.FALLING -> {}
        }
    }

    private fun startWindRise(pushX: Float) {
        windFallSpeedX = pushX
        pushComponent.setScale(PushKind.STORM, WIND_PUSH_SCALE)
        body.physics.gravityOn = false
        body.physics.velocity.set(0f, WIND_RISE_SPEED * ConstVals.PPM)
        windFlight = WindFlight.RISING
    }

    private fun startWindFall() {
        windFlight = WindFlight.FALLING
        pushComponent.setScale(PushKind.STORM, 0f)
        body.physics.gravityOn = gravityOnAtSpawn
        body.physics.velocity.x = windFallSpeedX
    }

    override fun hitShield(shieldFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        val shieldCenterX = shieldFixture.getShape().getBoundingRectangle().getCenter().x
        val thisCenterX = body.getCenter().x

        body.physics.velocity.let { velocity ->
            if ((velocity.x > 0f && shieldCenterX > thisCenterX) ||
                (velocity.x < 0f && shieldCenterX < thisCenterX)
            ) {
                velocity.x *= -0.5f

                requestToPlaySound(SoundAsset.DINK_SOUND, false)
            }
        }
    }

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) = explodeAndDie()

    override fun hitSand(sandFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) = explodeAndDie()

    override fun hitProjectile(projectileFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) =
        explodeAndDie()

    override fun onDamageInflictedTo(damageable: IDamageableEntity) = explodeAndDie()

    override fun explodeAndDie(vararg params: Any?) {
        destroy()
        val explosion = MegaEntityFactory.fetch(Explosion::class)!!
        explosion.spawn(
            props(
                ConstKeys.OWNER pairTo owner,
                ConstKeys.POSITION pairTo body.getCenter(),
                ConstKeys.SOUND pairTo SoundAsset.EXPLOSION_2_SOUND
            )
        )
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(0.5f * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.physics.gravity.y = GRAVITY * ConstVals.PPM

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val projectileFixture = Fixture(body, FixtureType.PROJECTILE, GameCircle().setRadius(0.25f * ConstVals.PPM))
        body.addFixture(projectileFixture)
        debugShapes.add { projectileFixture }

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameCircle().setRadius(0.25f * ConstVals.PPM))
        body.addFixture(damagerFixture)

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 5))
        sprite.setSize(2.5f * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ -> sprite.setCenter(body.getCenter()) }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val animation = Animation(region!!, 2, 1, 0.1f, true)
        val animator = Animator(animation)
        return AnimationsComponent(this, animator)
    }
}
