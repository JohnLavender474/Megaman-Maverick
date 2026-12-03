package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.megaman.maverick.game.assets.MaverickTextureAsset
import com.maverick.game.engine.entities.players.PlayerSabreSlash
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectMapOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.common.time.TimeMarkedRunnable
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.points.PointsComponent
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.*
import com.maverick.game.engine.ConstKeys
import com.maverick.game.engine.ConstVals
import com.maverick.game.engine.MegaServices
import com.maverick.game.engine.assets.SoundAsset
import com.maverick.game.engine.entities.MegaEntityFactory
import com.maverick.game.engine.entities.contracts.AbstractProjectile
import com.maverick.game.engine.entities.contracts.IHealthEntity
import com.maverick.game.engine.entities.contracts.overlapsGameCamera
import com.maverick.game.engine.entities.contracts.targetPlayer
import com.maverick.game.engine.entities.explosions.ChargedShotExplosion
import com.maverick.game.engine.entities.explosions.Explosion
import com.maverick.game.engine.utils.GameObjectPools
import com.maverick.game.engine.world.body.BodyComponentCreator
import com.maverick.game.engine.world.body.FixtureType
import com.maverick.game.engine.world.body.getBounds
import com.maverick.game.engine.world.body.getCenter
import kotlin.reflect.KClass
import com.maverick.game.engine.entities.projectiles.Bullet
import com.maverick.game.engine.entities.projectiles.ChargedShot

class CactusMissile(services: MegaServices) : AbstractProjectile(services), IHealthEntity, IAnimatedEntity, IDamageableEntity {

    companion object {
        const val TAG = "CactusMissile"

        private const val SPEED = 4f

        private const val UP_DUR = 0.25f
        private const val RECALC_DELAY = 0.5f
        private const val DAMAGE_DURATION = 0.1f
        private const val LIFE_DUR = 3f
        private const val BLINK_TIME = 2.5f

        private val damageNegotiations = objectMapOf<KClass<out IDamagerEntity>, Int>(
            Bullet::class pairTo 10,
            ProtoBuster::class pairTo ConstVals.MAX_HEALTH,
            PlayerSabreSlash::class pairTo ConstVals.MAX_HEALTH,
            Fireball::class pairTo ConstVals.MAX_HEALTH,
            ChargedShot::class pairTo ConstVals.MAX_HEALTH,
            ChargedShotExplosion::class pairTo ConstVals.MAX_HEALTH
        )

        private val regions = ObjectMap<String, TextureRegion>()
    }

    override val invincible: Boolean
        get() = !damageTimer.isFinished()

    private val upTimer = Timer(UP_DUR)
    private val recalcTimer = Timer(RECALC_DELAY)
    private val damageTimer = Timer(DAMAGE_DURATION)
    private val lifeTimer = Timer(LIFE_DUR, TimeMarkedRunnable(BLINK_TIME) { blink = true })

    private var blink = false

    override fun init(vararg params: Any) {
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(MaverickTextureAsset.PROJECTILES_2.source)
            gdxArrayOf("fly", "blink").forEach { key -> regions.put(key, atlas.findRegion("$TAG/$key")) }
        }
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(definePointsComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        super.onSpawn(spawnProps)

        setHealth(ConstVals.MAX_HEALTH)

        val spawn = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setCenter(spawn)

        upTimer.reset()
        lifeTimer.reset()
        recalcTimer.reset()
        damageTimer.setToEnd()

        blink = false
    }

    override fun onDestroy() {
        super.onDestroy()

        if (isHealthDepleted()) explode()
    }

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) = explodeAndDie()

    override fun onDamageInflictedTo(damageable: IDamageableEntity) = explodeAndDie()

    override fun explodeAndDie(vararg params: Any?) {
        explode()
        destroy()
    }

    private fun explode() {
        val explosion = MegaEntityFactory.fetch(Explosion::class)!!
        explosion.spawn(
            props(
                ConstKeys.POSITION pairTo body.getCenter(),
                ConstKeys.SOUND pairTo SoundAsset.EXPLOSION_2_SOUND,
                ConstKeys.OWNER pairTo this
            )
        )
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

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        lifeTimer.update(delta)
        if (lifeTimer.isFinished()) {
            explodeAndDie()
            return@UpdatablesComponent
        }

        damageTimer.update(delta)

        if (!upTimer.isFinished()) {
            upTimer.update(delta)

            val velocity = GameObjectPools.fetch(Vector2::class)
            velocity.y = SPEED * ConstVals.PPM
            body.physics.velocity.set(velocity)

            return@UpdatablesComponent
        }

        recalcTimer.update(delta)
        if (recalcTimer.isFinished()) {
            recalcTimer.reset()
            val angle = targetPlayer.body.getCenter().sub(body.getCenter()).angleDeg()
            // TODO: use Float.roundAngleToStep(45f) here (item 183, branch 183c)
            val roundedAngle45 = MathUtils.round(angle / 45f) * 45f

            val velocity = GameObjectPools.fetch(Vector2::class)
                .set(0f, SPEED * ConstVals.PPM)
                .setAngleDeg(roundedAngle45)
            body.physics.velocity.set(velocity)
        }
    })

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        body.setSize(1.5f * ConstVals.PPM)

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        val bodyFixture = Fixture(body, FixtureType.BODY, GameCircle().setRadius(0.75f * ConstVals.PPM))
        body.addFixture(bodyFixture)
        debugShapes.add { bodyFixture }

        val projectileFixture = Fixture(body, FixtureType.PROJECTILE, GameCircle().setRadius(0.75f * ConstVals.PPM))
        body.addFixture(projectileFixture)

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameCircle().setRadius(0.75f * ConstVals.PPM))
        body.addFixture(damagerFixture)

        val damageableFixture = Fixture(body, FixtureType.DAMAGEABLE, GameCircle().setRadius(0.75f * ConstVals.PPM))
        body.addFixture(damageableFixture)

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    private fun definePointsComponent(): PointsComponent {
        val pointsComponent = PointsComponent()
        pointsComponent.putPoints(ConstKeys.HEALTH, ConstVals.MAX_HEALTH)
        pointsComponent.putListener(ConstKeys.HEALTH) { if (it.current <= 0) destroy() }
        return pointsComponent
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(2f * ConstVals.PPM)
        val spritesComponent = SpritesComponent(sprite)
        spritesComponent.putPreProcess { _, _ ->
            sprite.setOriginCenter()
            sprite.rotation = body.physics.velocity.angleDeg() - 90f

            sprite.setCenter(body.getCenter())

            sprite.hidden = !damageTimer.isFinished()
        }
        return spritesComponent
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = { if (blink) "blink" else "fly" }
        val animations = objectMapOf<String, IAnimation>(
            "blink" pairTo Animation(regions["blink"], 2, 2, 0.05f, true),
            "fly" pairTo Animation(regions["fly"], 2, 1, 0.1f, true)
        )
        val animator = Animator(keySupplier, animations)
        return AnimationsComponent(this, animator)
    }
}
