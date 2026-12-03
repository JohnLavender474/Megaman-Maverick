package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.maverick.game.engine.entities.players.PlayerSabreSlash
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.getTextureRegion
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.GameEntity
import com.maverick.game.engine.points.PointsComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.assets.SoundAsset
import com.maverick.game.engine.assets.TextureAsset
import com.maverick.game.engine.entities.contracts.AbstractProjectile
import com.maverick.game.engine.entities.contracts.IHealthEntity
import com.maverick.game.engine.entities.contracts.overlapsGameCamera
import com.maverick.game.engine.entities.explosions.ChargedShotExplosion
import com.maverick.game.engine.world.body.BodyComponentCreator
import com.maverick.game.engine.world.body.FixtureType
import com.maverick.game.engine.world.body.getBounds
import com.maverick.game.engine.world.body.getCenter
import kotlin.reflect.KClass
import com.maverick.game.engine.entities.projectiles.Bullet
import com.maverick.game.engine.entities.projectiles.ChargedShot

class Petal(services: MegaServices) : AbstractProjectile(services), IHealthEntity, IDamagerEntity, IDamageableEntity {

    companion object {
        const val TAG = "Petal"
        private var region: TextureRegion? = null
        private const val SPEED = 10f
        private const val DAMAGE_DURATION = 0.25f
        private const val CULL_TIME = 0.25f
    }

    override val invincible: Boolean
        get() = !damageTimer.isFinished()

    private val damageNegotiations =
        objectMapOf<KClass<out IDamagerEntity>, Int>(
            Bullet::class pairTo 10,
            ProtoBuster::class pairTo ConstVals.MAX_HEALTH,
            PlayerSabreSlash::class pairTo ConstVals.MAX_HEALTH,
            Fireball::class pairTo ConstVals.MAX_HEALTH,
            ChargedShot::class pairTo ConstVals.MAX_HEALTH,
            ChargedShotExplosion::class pairTo ConstVals.MAX_HEALTH
        )
    private val damageTimer = Timer(DAMAGE_DURATION)

    override fun init(vararg params: Any) {
        if (region == null)
            region = services.assets.getTextureRegion(TextureAsset.PROJECTILES_1.source, "Petal")
        super.init()
        addComponent(AudioComponent())
        addComponent(defineAnimationsComponent())
        addComponent(definePointsComponent())
        putProperty(ConstKeys.ENTITY_KILLED_BY_DEATH_FIXTURE, false)
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.CULL_TIME, CULL_TIME)
        super.onSpawn(spawnProps)
        setHealth(ConstVals.MAX_HEALTH)
        GameLogger.debug(TAG, "Health: ${getCurrentHealth()}. Spawn props: $spawnProps.")
        val center = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setCenter(center)
        val trajectory = spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!
        body.physics.velocity.set(trajectory.scl(ConstVals.PPM.toFloat() * SPEED))
        owner = spawnProps.get(ConstKeys.OWNER, GameEntity::class)
        damageTimer.setToEnd()
    }

    override fun onDestroy() {
        super.onDestroy()
        GameLogger.debug(TAG, "Petal destroyed")
    }

    override fun canBeDamagedBy(damager: IDamagerEntity) =
        !invincible && damageNegotiations.containsKey(damager::class)

    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        val damagerKey = damager::class
        if (!damageNegotiations.containsKey(damagerKey)) return false

        damageTimer.reset()

        val damage = damageNegotiations[damagerKey]
        translateHealth(-damage)
        if (overlapsGameCamera()) requestToPlaySound(SoundAsset.ENEMY_DAMAGE_SOUND, false)
        return true
    }

    private fun definePointsComponent(): PointsComponent {
        val pointsComponent = PointsComponent()
        pointsComponent.putPoints(ConstKeys.HEALTH, ConstVals.MAX_HEALTH)
        pointsComponent.putListener(ConstKeys.HEALTH) { if (it.current <= 0) destroy() }
        return pointsComponent
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.setSize(0.9f * ConstVals.PPM)

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val bodyFixture = Fixture(body, FixtureType.BODY, GameRectangle().setSize(0.4f * ConstVals.PPM))
        body.addFixture(bodyFixture)

        val projectileFixture =
            Fixture(body, FixtureType.PROJECTILE, GameRectangle().setSize(0.4f * ConstVals.PPM))
        body.addFixture(projectileFixture)

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameRectangle().setSize(0.4f * ConstVals.PPM))
        body.addFixture(damagerFixture)

        val damageableFixture =
            Fixture(body, FixtureType.DAMAGEABLE, GameRectangle().setSize(0.4f * ConstVals.PPM))
        body.addFixture(damageableFixture)

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(1.25f * ConstVals.PPM)
        val spritesComponent = SpritesComponent(sprite)
        spritesComponent.putPreProcess { _, _ -> sprite.setCenter(body.getCenter()) }
        return spritesComponent
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val animation = Animation(region!!, 1, 4, 0.1f, true)
        val animator = Animator(animation)
        return AnimationsComponent(this, animator)
    }
}
