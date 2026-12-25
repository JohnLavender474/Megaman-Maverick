package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.UtilMethods
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setPosition
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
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
import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.entities.explosions.Explosion
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.BodyComponentCreator
import com.megaman.maverick.game.world.body.BodyFixtureDef
import com.megaman.maverick.game.world.body.FixtureType
import com.megaman.maverick.game.world.body.getBody
import com.megaman.maverick.game.world.body.getBounds
import com.megaman.maverick.game.world.body.getCenter
import com.megaman.maverick.game.world.body.getEntity
import com.megaman.maverick.game.world.body.getPositionPoint
import kotlin.math.abs

/** RED explodes when it lands, GOLD also throws sparks, GREEN hops once in place, burns its fuse and then explodes. */
enum class PresentKind(val key: String) { RED("red"), GREEN("green"), GOLD("gold") }

class ChristmasPresent(services: MegaServices) : AbstractProjectile(services), IAnimatedEntity {

    companion object {
        const val TAG = "ChristmasPresent"
        const val GRAVITY = -15f
        const val FUSE_DUR = 0.4f
        private const val BODY_SIZE = 0.9f
        private const val SPRITE_SIZE = 1.5f
        const val HOP_SPEED = 3.5f
        private const val WALL_KEEP_X = 0.5f
        private const val SPARK_SPEED = 5f
        private const val SPARK_FIRST_ANGLE = 45f
        private const val SPARK_SPREAD = 90f
        private const val FUSE_KEY = "_fuse"
        private const val FUSE_FRAME_DUR = 0.08f
        private val regions = ObjectMap<String, TextureRegion>()

        fun lobVelocity(from: Vector2, to: Vector2, airTime: Float, out: Vector2): Vector2 = out.set(
            (to.x - from.x) / airTime,
            (to.y - from.y) / airTime - 0.5f * GRAVITY * ConstVals.PPM * airTime
        )
    }

    private lateinit var kind: PresentKind
    private var damager = true
    private var sparks = 0
    private var bounced = false
    private var fuseBurning = false
    private val fuseTimer = Timer(FUSE_DUR)

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.CHRISTMAS_1.source)
            PresentKind.entries.forEach { regions.put(it.key, atlas.findRegion("$TAG/${it.key}")) }
        }
        super.init()
        addComponent(defineAnimationsComponent())
        addComponent(defineUpdatablesComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)
        kind = spawnProps.get(ConstKeys.TYPE, PresentKind::class)!!
        damager = spawnProps.getOrDefault(ConstKeys.DAMAGER, true, Boolean::class)
        sparks = spawnProps.getOrDefault(ConstKeys.COUNT, 0, Int::class)
        bounced = false
        fuseBurning = false
        fuseTimer.reset()
        body.setCenter(spawnProps.get(ConstKeys.POSITION, Vector2::class)!!)
        body.physics.gravityOn = true
        body.physics.velocity.set(spawnProps.get(ConstKeys.TRAJECTORY, Vector2::class)!!)
    }

    override fun canDamage(damageable: IDamageableEntity) = damager && !bounced && super.canDamage(damageable)

    override fun onDamageInflictedTo(damageable: IDamageableEntity) {
        super.onDamageInflictedTo(damageable)
        explodeAndDie()
    }

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        val velocity = body.physics.velocity
        when (UtilMethods.getOverlapPushDirection(thisShape, otherShape)) {
            Direction.UP -> if (velocity.y < 0f) land(blockFixture.getBody().getMaxY())
            Direction.LEFT -> velocity.x = -abs(velocity.x) * WALL_KEEP_X
            Direction.RIGHT -> velocity.x = abs(velocity.x) * WALL_KEEP_X
            else -> {}
        }
    }

    override fun hitProjectile(projectileFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        val shot = projectileFixture.getEntity() as IProjectileEntity
        if (shot.owner.asPlayer == null || !existenceState.liveAfterUpdate) return
        explodeAndDie()
        if (shot is Bullet) shot.explodeAndDie()
    }

    private fun land(floorY: Float) {
        body.setY(floorY)
        when {
            kind != PresentKind.GREEN -> {
                if (kind == PresentKind.GOLD) throwSparks()
                explodeAndDie()
            }

            !bounced -> {
                bounced = true
                body.physics.velocity.set(0f, HOP_SPEED * ConstVals.PPM)
                requestToPlaySound(SoundAsset.BLOOPITY_SOUND, false)
            }

            else -> {
                fuseBurning = true
                body.physics.velocity.setZero()
                body.physics.gravityOn = false
            }
        }
    }

    private fun throwSparks() {
        for (i in 0 until sparks) {
            val angle = SPARK_FIRST_ANGLE + SPARK_SPREAD * i / (sparks - 1)
            val trajectory = GameObjectPools.fetch(Vector2::class)
                .set(SPARK_SPEED * ConstVals.PPM, 0f)
                .setAngleDeg(angle)
            MegaEntityFactory.fetch(ReindeerNoseShot::class)!!.spawn(
                props(
                    ConstKeys.OWNER pairTo owner,
                    ConstKeys.POSITION pairTo body.getCenter(),
                    ConstKeys.TRAJECTORY pairTo trajectory
                )
            )
        }
    }

    override fun explodeAndDie(vararg params: Any?) {
        if (!existenceState.liveAfterUpdate) return
        destroy()
        MegaEntityFactory.fetch(Explosion::class)!!.spawn(
            props(
                ConstKeys.OWNER pairTo owner,
                ConstKeys.POSITION pairTo body.getCenter(),
                ConstKeys.SOUND pairTo SoundAsset.EXPLOSION_2_SOUND,
                ConstKeys.DAMAGER pairTo damager
            )
        )
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        if (fuseBurning) {
            fuseTimer.update(delta)
            if (fuseTimer.isFinished()) explodeAndDie()
        }
    })

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(BODY_SIZE * ConstVals.PPM)
        body.physics.gravity.y = GRAVITY * ConstVals.PPM
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false
        addComponent(DrawableShapesComponent(debugShapeSuppliers = gdxArrayOf({ body.getBounds() }), debug = true))
        return BodyComponentCreator.create(this, body, BodyFixtureDef.of(FixtureType.PROJECTILE, FixtureType.DAMAGER))
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 5))
        sprite.setSize(SPRITE_SIZE * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.setPosition(body.getPositionPoint(Position.BOTTOM_CENTER), Position.BOTTOM_CENTER)
        }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val animations = ObjectMap<String, IAnimation>()
        val fuseKeys = ObjectMap<String, String>()
        PresentKind.entries.forEach {
            val fuseKey = "${it.key}$FUSE_KEY"
            fuseKeys.put(it.key, fuseKey)
            animations.put(it.key, Animation(regions[it.key]!!, 1, 2, 1f, true).slice(0, 1))
            animations.put(fuseKey, Animation(regions[it.key]!!, 1, 2, FUSE_FRAME_DUR, true))
        }
        return AnimationsComponent(this, Animator({ if (bounced) fuseKeys[kind.key] else kind.key }, animations))
    }
}
