package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.UtilMethods.getOverlapPushDirection
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.extensions.*
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.*
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.animations.AnimationDef
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.bosses.ReactorMan
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.contracts.IHealthEntity
import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.explosions.ReactorExplosion
import com.megaman.maverick.game.entities.hazards.AcidGoop
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.world.body.*

class ReactorManProjectile(services: MegaServices) : AbstractProjectile(services), IAnimatedEntity, IDirectional {

    companion object {
        const val TAG = "ReactorManProjectile"

        private const val BIG_GRAVITY = -7.5f
        private const val SMALL_GRAVITY = -22.5f

        private const val GROW_DUR = 0.4f
        private const val DIE_DUR = 0.05f

        private const val BIG_SIZE = 1f
        private const val SMALL_SIZE = 0.5f

        private val SHATTER_TRAJS = objectMapOf(
            Direction.UP pairTo gdxArrayOf(
                Vector2(5f, 9f),
                Vector2(0f, 9f),
                Vector2(-5f, 9f)
            ),
            Direction.DOWN pairTo gdxArrayOf(
                Vector2(5f, -9f),
                Vector2(0f, -9f),
                Vector2(-5f, -9f)
            ),
            Direction.LEFT pairTo gdxArrayOf(
                Vector2(-9f, 5f),
                Vector2(-9f, 0f),
                Vector2(-9f, -5f)
            ),
            Direction.RIGHT pairTo gdxArrayOf(
                Vector2(9f, 5f),
                Vector2(9f, 0f),
                Vector2(9f, -5f)
            )
        )
        private val SHATTER_TRAJS_HARD = objectMapOf(
            Direction.UP pairTo gdxArrayOf(
                Vector2(8f, 5f),
                Vector2(5f, 9f),
                Vector2(0f, 9f),
                Vector2(-5f, 9f),
                Vector2(-8f, 5f)
            ),
            Direction.DOWN pairTo gdxArrayOf(
                Vector2(8f, -5f),
                Vector2(5f, -9f),
                Vector2(0f, -9f),
                Vector2(-5f, -9f),
                Vector2(-8f, -5f)
            ),
            Direction.LEFT pairTo gdxArrayOf(
                Vector2(-5f, 8f),
                Vector2(-9f, 5f),
                Vector2(-9f, 0f),
                Vector2(-9f, -5f),
                Vector2(-5f, 8f)
            ),
            Direction.RIGHT pairTo gdxArrayOf(
                Vector2(5f, 8f),
                Vector2(9f, 5f),
                Vector2(9f, 0f),
                Vector2(9f, -5f),
                Vector2(5f, -8f)
            )
        )

        private val animDefs = orderedMapOf(
            "big" pairTo AnimationDef(1, 4, 0.06f, true),
            "charge" pairTo AnimationDef(1, 4, GROW_DUR / 4f, false),
            "small" pairTo AnimationDef(2, 2, 0.06f, true),
            "die" pairTo AnimationDef(1, 3, DIE_DUR / 3f, false)
        )
        private val regions = ObjectMap<String, TextureRegion>()
    }

    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }

    var big = false
    var active = false

    private val growTimer = Timer(GROW_DUR)

    private val dyingTimer = Timer(DIE_DUR)
    private var dying = false

    private var bounces = 0
    private var damageInflictions = 0

    private val chainSplitTimer = Timer()
    private var chainSplitArmed = false
    private var chainSplitCount = 0
    private var chainSplitSpreadDeg = 0f
    private var chainSplitSpeed = 0f

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.PROJECTILES_1.source)
            animDefs.keys().forEach { key -> regions.put(key, atlas.findRegion("$TAG/$key")) }
        }
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        direction = spawnProps.getOrDefault(ConstKeys.DIRECTION, Direction.UP, Direction::class)

        big = spawnProps.get(ConstKeys.BIG, Boolean::class)!!

        val grow = spawnProps.getOrDefault(ConstKeys.GROW, false, Boolean::class)
        if (big && grow) growTimer.reset() else growTimer.setToEnd()

        val size = if (big && !grow) BIG_SIZE else SMALL_SIZE
        body.setSize(size * ConstVals.PPM)

        val spawn = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setCenter(spawn)

        val trajectory = spawnProps.getOrDefault(ConstKeys.TRAJECTORY, Vector2.Zero, Vector2::class)
        body.physics.velocity.set(trajectory)

        val gravityOn = spawnProps.getOrDefault(ConstKeys.GRAVITY_ON, false, Boolean::class)
        body.physics.gravityOn = gravityOn

        active = spawnProps.getOrDefault(ConstKeys.ACTIVE, false, Boolean::class)

        dyingTimer.reset()
        dying = false

        bounces = 0
        damageInflictions = 0

        chainSplitArmed = false
    }

    fun armChainSplit(delay: Float, count: Int, spreadDeg: Float, speed: Float) {
        chainSplitTimer.resetDuration(delay)
        chainSplitCount = count
        chainSplitSpreadDeg = spreadDeg
        chainSplitSpeed = speed
        chainSplitArmed = true
    }

    fun setTrajectory(trajectory: Vector2): Vector2 = body.physics.velocity.set(trajectory)

    override fun onDamageInflictedTo(damageable: IDamageableEntity) {
        if (big) try {
            val shape = (damageable as IBodyEntity)
                .body.fixtures.get(FixtureType.DAMAGEABLE).first().getShape()
            shatter(shape)
        } catch (e: Exception) {
            GameLogger.error(TAG, "onDamagedInflictedTo(): failed to extract fixture shape from damageable", e)
            shatter(body.getBounds())
        }

        if (owner.asPlayer == null || damageable !is IHealthEntity || !damageable.isHealthDepleted())
            explodeAndDie()
        else {
            damageInflictions++
            if (damageInflictions > 1) explodeAndDie()
        }
    }

    override fun hitShield(shieldFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        if (!active || shieldFixture.getEntity() == owner) return

        if (bounces >= 3) {
            if (big) shatter(otherShape) else explodeAndDie()
            return
        }

        val velocity = body.physics.velocity
        velocity.x *= -1f
        velocity.y = 5f * ConstVals.PPM

        bounces++
        if (owner.asPlayer == null) owner = shieldFixture.getEntity()
        requestToPlaySound(SoundAsset.DINK_SOUND, false)
    }

    override fun hitSand(sandFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        if (!active) return
        if (big) shatter(sandFixture.getShape())
        explodeAndDie()
    }

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        if (!active) return
        if (big) shatter(blockFixture.getShape())
        explodeAndDie()
    }

    override fun hitBody(bodyFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        val entity = bodyFixture.getEntity()
        if (!active || entity == owner || entity is AcidGoop) return
        // Reactor Man's orb is not popped by another projectile's body (a Bullet has one); the player's orb still is
        if (owner is ReactorMan && entity is IProjectileEntity) return
        if (big) shatter(bodyFixture.getShape())
        explodeAndDie()
    }

    override fun explodeAndDie(vararg params: Any?) {
        chainSplitArmed = false
        when {
            big -> destroy()
            else -> {
                body.physics.velocity.setZero()
                body.physics.gravityOn = false
                dying = true
            }
        }
    }

    private fun shatter(shape: IGameShape2D) {
        val explosion = MegaEntityFactory.fetch(ReactorExplosion::class)!!
        explosion.spawn(
            props(
                ConstKeys.OWNER pairTo owner,
                ConstKeys.POSITION pairTo body.getCenter()
            )
        )

        val overlapDirection = getOverlapPushDirection(body.getBounds(), shape) ?: Direction.UP

        val trajectories = if (services.gameState.getDifficultyMode() == DifficultyMode.HARD)
            SHATTER_TRAJS_HARD else SHATTER_TRAJS

        trajectories.get(overlapDirection).forEach { trajectory ->
            val projectile = MegaEntityFactory.fetch(ReactorManProjectile::class)!!
            projectile.spawn(
                props(
                    ConstKeys.POSITION pairTo when (overlapDirection) {
                        Direction.UP -> body.getPositionPoint(Position.TOP_CENTER)
                        Direction.DOWN -> body.getPositionPoint(Position.BOTTOM_CENTER)
                        Direction.LEFT -> body.getPositionPoint(Position.CENTER_LEFT)
                        Direction.RIGHT -> body.getPositionPoint(Position.CENTER_RIGHT)
                    },
                    ConstKeys.BIG pairTo false,
                    ConstKeys.OWNER pairTo owner,
                    ConstKeys.ACTIVE pairTo true,
                    ConstKeys.GRAVITY_ON pairTo true,
                    ConstKeys.DIRECTION pairTo direction,
                    ConstKeys.TRAJECTORY pairTo trajectory.cpy().scl(ConstVals.PPM.toFloat()),
                )
            )
        }
    }

    private fun chainSplit() {
        chainSplitArmed = false
        services.audio.playSound(SoundAsset.REACTOR_SPLIT_SOUND, false)

        val explosion = MegaEntityFactory.fetch(ReactorExplosion::class)!!
        explosion.spawn(props(ConstKeys.OWNER pairTo owner, ConstKeys.POSITION pairTo body.getCenter()))

        val aim = GameObjectPools.fetch(Vector2::class).set(targetPlayer.body.getCenter()).sub(body.getCenter())
        val baseAngle = aim.angleDeg()
        for (i in 0 until chainSplitCount) {
            val angle = baseAngle + (i - (chainSplitCount - 1) / 2f) * chainSplitSpreadDeg
            val trajectory = GameObjectPools.fetch(Vector2::class).set(chainSplitSpeed * ConstVals.PPM, 0f)
                .setAngleDeg(angle)
            MegaEntityFactory.fetch(ReactorManProjectile::class)!!.spawn(
                props(
                    ConstKeys.POSITION pairTo body.getCenter(),
                    ConstKeys.BIG pairTo false,
                    ConstKeys.OWNER pairTo owner,
                    ConstKeys.ACTIVE pairTo true,
                    ConstKeys.GRAVITY_ON pairTo false,
                    ConstKeys.TRAJECTORY pairTo trajectory
                )
            )
        }

        destroy()
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent({ delta ->
        growTimer.update(delta)

        if (chainSplitArmed && active && !dying) {
            chainSplitTimer.update(delta)
            if (chainSplitTimer.isFinished()) chainSplit()
        }

        if (dying) {
            dyingTimer.update(delta)
            if (dyingTimer.isFinished()) destroy()
        }
    })

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false

        body.preProcess.put(ConstKeys.DEFAULT) {
            body.physics.gravity
                .setToDirection(direction)
                .scl(ConstVals.PPM * if (big && growTimer.isFinished()) BIG_GRAVITY else SMALL_GRAVITY)

            val size = if (big && growTimer.isFinished()) BIG_SIZE else SMALL_SIZE
            val center = body.getCenter()
            body.setSize(size * ConstVals.PPM)
            body.setCenter(center)

            body.fixtures[FixtureType.DAMAGER].first().let {
                val shape = (it as Fixture).rawShape as GameRectangle
                shape.setSize(size * ConstVals.PPM)
            }
            // Purposefully make the projectile fixture half the size of the body when big
            body.fixtures[FixtureType.PROJECTILE].first().let {
                val shape = (it as Fixture).rawShape as GameRectangle
                val scalar = if (big) 0.5f else 1f
                shape.setSize(size * scalar * ConstVals.PPM)
            }
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = gdxArrayOf({ body.getBounds() }), debug = true))

        return BodyComponentCreator.create(this, body, BodyFixtureDef.of(FixtureType.DAMAGER, FixtureType.PROJECTILE))
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 5))
                .also { sprite -> sprite.setSize(ConstVals.PPM.toFloat()) }
        )
        .preProcess { _, sprite -> sprite.setCenter(body.getCenter()) }
        .build()
        .also { component ->
            component.drawOffsetBody = {
                val holder = owner
                if (!active && holder is ReactorMan) holder.body else null
            }
        }

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier {
                    when {
                        big && growTimer.isFinished() -> "big"
                        big -> "charge"
                        !dying -> "small"
                        else -> "die"
                    }
                }
                .applyToAnimations { animations ->
                    animDefs.forEach { entry ->
                        val key = entry.key
                        val (rows, cols, durations, loop) = entry.value
                        animations.put(key, Animation(regions[key], rows, cols, durations, loop))
                    }
                }
                .build()
        )
        .build()
}
