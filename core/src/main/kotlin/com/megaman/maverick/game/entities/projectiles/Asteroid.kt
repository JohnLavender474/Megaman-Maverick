package com.megaman.maverick.game.entities.projectiles

import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.isAny
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameCircle
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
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
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.*
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.decorations.FallingPiece
import com.megaman.maverick.game.entities.decorations.FallingPieceDef
import com.megaman.maverick.game.entities.bosses.MoonHead
import com.megaman.maverick.game.entities.contracts.AbstractProjectile
import com.megaman.maverick.game.entities.contracts.IOwnable
import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.entities.enemies.MoonEyeStone
import com.megaman.maverick.game.entities.explosions.AsteroidExplosion
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.world.body.*
import kotlin.reflect.KClass

class Asteroid(services: MegaServices) : AbstractProjectile(services), IOwnable<IGameEntity> {

    companion object {
        const val TAG = "Asteroid"

        const val REGULAR = "Regular"
        const val BLUE = "Blue"

        private const val VARIANTS = 3
        private const val FRAMES = 12
        private const val FRAME_DUR = 0.04f
        private const val CHIPS = 6
        private const val FORM_FRAMES = 5
        private const val FORM_FRAME_DUR = 0.05f
        private const val FORM_SUFFIX = "Form"

        private const val BLINK_DUR = 0.01f
        private const val CULL_TIME = 2.5f
        private const val DEFAULT_MIN_Y = -10f * ConstVals.PPM

        private val HIT_PROJS = objectSetOf<KClass<out IProjectileEntity>>(
            Bullet::class,
            ProtoBuster::class,
            Asteroid::class,
            SharpStar::class,
            MoonScythe::class,
            RocketBomb::class,
            PreciousGem::class,
            ChargedShot::class,
            ExplodingBall::class,
            BunbyRedRocket::class
        )

        private const val MAX_ASTEROIDS = 15

        private fun cullExcessAsteroids() {
            var oldestLive: Asteroid? = null

            val set = MegaGameEntities.getOfTag(TAG)
            val iter = set.iterator()
            while (iter.hasNext) {
                val asteroid = iter.next() as Asteroid
                if (!asteroid.existenceState.liveAfterUpdate || asteroid.forming) continue

                // nobody can see this one, so take it out silently: no explosion entity, no pop
                if (!asteroid.body.overlapsGameCam()) {
                    asteroid.destroy()
                    return
                }

                if (oldestLive == null) oldestLive = asteroid
            }

            // every live asteroid is on screen, so fall back to the oldest and let it explode
            oldestLive?.explodeAndDie()
        }

        private val CHIP_VELOCITIES = gdxArrayOf(
            Vector2(-5.6f, 6.6f), Vector2(4.7f, 8.4f), Vector2(-3.75f, 10.3f),
            Vector2(5.6f, 4.7f), Vector2(-6.6f, 4.7f), Vector2(2.8f, 11.25f)
        )

        private val regions = ObjectMap<String, TextureRegion>()
        private val formRegions = ObjectMap<String, TextureRegion>()

        private val TYPES = gdxArrayOf(REGULAR, BLUE)
        private val TYPE_TUMBLE_KEYS = ObjectMap<String, kotlin.Array<String>>().also { keys ->
            for (i in 0 until TYPES.size) {
                val type = TYPES[i]
                keys.put(type, kotlin.Array(VARIANTS) { variant -> "${type}_$variant" })
            }
        }
        private val TYPE_CHIP_KEYS = ObjectMap<String, kotlin.Array<String>>().also { keys ->
            for (i in 0 until TYPES.size) {
                val type = TYPES[i]
                keys.put(type, kotlin.Array(CHIPS) { chip -> "$TAG/$type/chip${chip + 1}" })
            }
        }
        private val TYPE_FORM_KEYS = ObjectMap<String, kotlin.Array<String>>().also { keys ->
            for (i in 0 until TYPES.size) {
                val type = TYPES[i]
                keys.put(type, kotlin.Array(VARIANTS) { variant -> "$type${FORM_SUFFIX}_$variant" })
            }
        }
    }

    override var owner: IGameEntity? = null

    val impulse = Vector2()
    var hard = false
    var forming = false
        private set

    private lateinit var type: String
    private var variant = 0
    private lateinit var tumbleKey: String
    private lateinit var formKey: String

    private val animations = ObjectMap<String, IAnimation>()

    private val ownedDelayTimer = Timer()
    private var delayTimer: Timer? = null

    private val blinkTimer = Timer(BLINK_DUR)
    private var blink = false

    private var minY = DEFAULT_MIN_Y

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.PROJECTILES_1.source)
            for (key in arrayOf(REGULAR, BLUE)) for (i in 0 until VARIANTS) {
                regions.put("${key}_$i", atlas.findRegion("$TAG/$key", i))
            }
            for (i in 0 until VARIANTS) formRegions.put(
                "$BLUE${FORM_SUFFIX}_$i", atlas.findRegion("$TAG/$BLUE$FORM_SUFFIX", i)
            )
        }
        for (i in 0 until TYPES.size) FallingPiece.load(
            services = services,
            keys = TYPE_CHIP_KEYS[TYPES[i]],
            asset = TextureAsset.PROJECTILES_1
        )
        super.init()
        addComponent(defineUpdatablesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        spawnProps.put(ConstKeys.CULL_TIME, CULL_TIME)
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        val spawn = when {
            spawnProps.containsKey(ConstKeys.BOUNDS) ->
                spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!.getCenter()
            else -> spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        }
        body.setCenter(spawn)

        val impulse = spawnProps.getOrDefault(ConstKeys.IMPULSE, Vector2.Zero, Vector2::class)
        this.impulse.set(impulse)
        body.physics.velocity.set(impulse)

        type = spawnProps.getOrDefault(ConstKeys.TYPE, REGULAR, String::class)
        owner = spawnProps.get(ConstKeys.OWNER, GameEntity::class)

        forming = spawnProps.getOrDefault(ConstKeys.FORM, false, Boolean::class)
        if (forming && type != BLUE) throw IllegalArgumentException("Only a $BLUE asteroid can form: type=$type")

        variant = services.random.nextInt(0, VARIANTS - 1)
        val tumbleKeys = TYPE_TUMBLE_KEYS[type] ?: throw IllegalArgumentException(
            "$TAG has no animations for type '$type'. Use one of ${TYPES.joinToString { "'$it'" }}."
        )
        tumbleKey = tumbleKeys[variant]
        formKey = TYPE_FORM_KEYS[type][variant]
        val tumble = animations.get(tumbleKey)
        if (forming) tumble.setIndex(0) else tumble.setIndex(services.random.nextInt(0, FRAMES - 1))

        val delay = spawnProps.get(ConstKeys.DELAY, Float::class)
        delayTimer = if (delay != null) ownedDelayTimer.resetDuration(delay) else null

        blinkTimer.reset()
        blink = false

        val active = delayTimer == null && !forming
        body.physics.collisionOn = active
        body.forEachFixture { it.setActive(active) }

        hard = spawnProps.getOrDefault(ConstKeys.HARD, false, Boolean::class)
        minY = spawnProps.getOrDefault("${ConstKeys.MIN}_${ConstKeys.Y}", DEFAULT_MIN_Y, Float::class)

        if (MegaGameEntities.getOfTag(TAG).size > MAX_ASTEROIDS) cullExcessAsteroids()
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        impulse.setZero()
        forming = false
    }

    fun launch(impulse: Vector2) {
        GameLogger.debug(TAG, "launch(): impulse=$impulse")
        if (!forming) throw IllegalStateException("Asteroid is not forming")
        forming = false
        this.impulse.set(impulse)
        body.physics.collisionOn = delayTimer == null
        body.forEachFixture { it.setActive(delayTimer == null) }
    }

    private fun defineUpdatablesComponent() = UpdatablesComponent(update@{ delta ->
        if (body.getBounds().getY() < minY) {
            destroy()
            return@update
        }

        delayTimer?.let { timer ->
            timer.update(delta)
            if (timer.isFinished()) {
                blink = false
                delayTimer = null

                body.physics.collisionOn = true
                body.forEachFixture { it.setActive(true) }

                return@let
            }

            body.physics.collisionOn = false
            body.forEachFixture { it.setActive(false) }

            blinkTimer.update(delta)
            if (blinkTimer.isFinished()) {
                blink = !blink
                blinkTimer.reset()
            }
        }
    })

    override fun canDamage(damageable: IDamageableEntity) = super.canDamage(damageable) &&
        !damageable.isAny(MoonHead::class, MoonEyeStone::class)

    override fun hitBody(bodyFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        val other = bodyFixture.getEntity()

        if (other == owner ||
            (other is Asteroid && !other.hard && hard) ||
            (other is IOwnable<*> && other.owner == owner) ||
            (other is IDamageableEntity && canDamage(other))
        ) return

        explodeAndDie()
    }

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        val block = blockFixture.getEntity()

        val filters = blockFixture.getBody().getBlockFilters()
        if (filters != null && filters.any { it.invoke(this, block) }) return

        explodeAndDie()
    }

    override fun hitProjectile(projectileFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        val other = projectileFixture.getEntity() as IProjectileEntity
        if (owner is MoonHead && other.owner is MoonHead) return
        if (HIT_PROJS.contains(other::class)) {
            explodeAndDie()
            other.explodeAndDie()
        }
    }

    override fun onDamageInflictedTo(damageable: IDamageableEntity) = explodeAndDie()

    override fun explodeAndDie(vararg params: Any?) {
        GameLogger.debug(TAG, "explodeAndDie()")
        if (existenceState.liveAfterUpdate) throwChips()
        destroy()
        val explosion = MegaEntityFactory.fetch(AsteroidExplosion::class)!!
        explosion.spawn(props(ConstKeys.POSITION pairTo body.getCenter()))
    }

    private fun throwChips() {
        val keys = TYPE_CHIP_KEYS[type]
        for (i in 0 until CHIP_VELOCITIES.size) {
            val position = GameObjectPools.fetch(Vector2::class).set(body.getCenter())
            val velocity = GameObjectPools.fetch(Vector2::class).set(CHIP_VELOCITIES[i]).scl(ConstVals.PPM.toFloat())
            FallingPiece.spawn(
                def = FallingPieceDef.ASTEROID_CHIP,
                key = keys[i],
                position = position,
                velocity = velocity,
                angle = i % 4 * 90f
            )
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(1.25f * ConstVals.PPM)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false

        val debugShapes = Array<() -> IDrawableShape?>()

        val bodyFixture = Fixture(body, FixtureType.BODY, GameCircle().setRadius(0.625f * ConstVals.PPM))
        body.addFixture(bodyFixture)
        debugShapes.add { bodyFixture }

        val projectileFixture = Fixture(body, FixtureType.PROJECTILE, GameCircle().setRadius(0.625f * ConstVals.PPM))
        body.addFixture(projectileFixture)
        debugShapes.add { projectileFixture }

        val damagerFixture = Fixture(body, FixtureType.DAMAGER, GameCircle().setRadius(0.65f * ConstVals.PPM))
        body.addFixture(damagerFixture)
        debugShapes.add { damagerFixture }

        val shieldFixture = Fixture(body, FixtureType.SHIELD, GameCircle().setRadius(0.6f * ConstVals.PPM))
        body.addFixture(shieldFixture)
        debugShapes.add { shieldFixture }

        body.preProcess.put(ConstKeys.IMPULSE) {
            if (services.gameCamera.rotating) body.physics.velocity.setZero() else body.physics.velocity.set(impulse)
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(this, body)
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 10))
        sprite.setSize(2f * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.setCenter(body.getCenter())
            sprite.hidden = blink
        }
        return component
    }

    private fun animationKey() = if (forming) formKey else tumbleKey

    private fun defineAnimationsComponent(): AnimationsComponent {
        regions.forEach { animations.put(it.key, Animation(it.value, 1, FRAMES, FRAME_DUR, true)) }
        formRegions.forEach { animations.put(it.key, Animation(it.value, 1, FORM_FRAMES, FORM_FRAME_DUR, false)) }
        val animator = Animator({ animationKey() }, animations)
        return AnimationsComponent(this, animator)
    }
}
