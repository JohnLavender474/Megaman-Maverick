package com.megaman.maverick.game.entities.projectiles

import com.maverick.game.engine.world.body.IBody
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponentBuilder
import com.maverick.game.engine.animations.AnimatorBuilder
import com.maverick.game.engine.audio.AudioComponent
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.UtilMethods.getOverlapPushDirection
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.equalsAny
import com.maverick.game.engine.common.extensions.gdxArrayOf
import com.maverick.game.engine.common.extensions.getTextureAtlas
import com.maverick.game.engine.common.extensions.objectSetOf
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.shapes.IGameShape2D
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.shapes.IDrawableShape
import com.maverick.game.engine.drawables.sorting.DrawingPriority
import com.maverick.game.engine.drawables.sorting.DrawingSection
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.SpritesComponentBuilder
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.IGameEntity
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.contracts.IBodyEntity
import com.maverick.game.engine.entities.contracts.ISpritesEntity
import com.maverick.game.engine.entities.direction
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.*
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.assets.SoundAsset
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.damage.IDamageNegotiator
import com.megaman.maverick.game.entities.MegaEntityFactory
import com.megaman.maverick.game.entities.blocks.PropellerPlatform
import com.megaman.maverick.game.entities.contracts.AbstractHealthEntity
import com.megaman.maverick.game.entities.contracts.IProjectileEntity
import com.megaman.maverick.game.entities.contracts.overlapsGameCamera
import com.megaman.maverick.game.entities.explosions.Disintegration
import com.megaman.maverick.game.entities.projectiles.PreciousGemBomb.Companion.SHATTER_IMPULSES
import com.megaman.maverick.game.entities.projectiles.PreciousShard.PreciousShardColor
import com.megaman.maverick.game.entities.projectiles.PreciousShard.PreciousShardSize
import com.megaman.maverick.game.entities.state.teleporting
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getCenter
import com.megaman.maverick.game.world.body.*
import kotlin.reflect.KClass
import com.megaman.maverick.game.players.isDeathOf

class PreciousGem(services: MegaServices) : AbstractHealthEntity(services), IProjectileEntity, ISpritesEntity,
    IAnimatedEntity, IEventListener, IDirectional {

    companion object {
        const val TAG = "PreciousGem"
        private const val DEFAULT_CULL_TIME = 5f
        private const val SIZE_DELAY_DUR = 0.1f
        private const val DEFAULT_PAUSE_DUR = 0.5f
        private val BODY_SIZES = gdxArrayOf(0.25f, 0.5f, 0.75f, 1f)
        private val IGNORE_DMG = objectSetOf<KClass<out IDamagerEntity>>(
            MoonScythe::class, Asteroid::class, PropellerPlatform::class
        )
        private val NO_SHIELD_SHATTER_CLASSES = ObjectSet<KClass<out IGameEntity>>()
        private val regions = ObjectMap<PreciousGemColor, TextureRegion>()
        private val COLOR_KEYS = PreciousGemColor.entries.map { it.name.lowercase() }.toTypedArray()
    }

    enum class PreciousGemColor { PURPLE, BLUE, PINK, GREEN }

    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }

    override val damageNegotiator = object : IDamageNegotiator {

        override fun get(damager: IDamagerEntity) = when {
            IGNORE_DMG.contains(damager::class) -> 0
            owner.asPlayer != null -> 6
            else -> 0
        }
    }
    override val eventKeyMask = objectSetOf<Any>(
        EventType.PLAYER_JUST_DIED,
        EventType.BEGIN_ROOM_TRANS,
        EventType.BOSS_DEFEATED
    )
    override var owner: IGameEntity? = null

    var drawOffsetBody: (() -> IBody?)? = null
    override var size = Size.MEDIUM

    val firstTarget = Vector2()

    var onFirstTargetReached: (() -> Unit)? = null
    var secondTargetSupplier: (() -> Vector2)? = null

    var speed = 0f

    var stateIndex = 0
        private set

    lateinit var color: PreciousGemColor

    var blockShatter = false

    lateinit var shieldShatterClasses: ObjectSet<KClass<out IGameEntity>>

    private val sizeDelay = Timer(SIZE_DELAY_DUR)
    private var sizeIndex = 0

    private val pauseDelay = Timer(DEFAULT_PAUSE_DUR)

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (regions.isEmpty) {
            val atlas = services.assets.getTextureAtlas(TextureAsset.PROJECTILES_1.source)
            PreciousGemColor.entries.forEach { color ->
                regions.put(
                    color,
                    atlas.findRegion("$TAG/${color.name.lowercase()}")
                )
            }
        }
        super.init()
        addComponent(AudioComponent())
        addComponent(defineBodyComponent())
        addComponent(defineSpritesComponent())
        addComponent(defineAnimationsComponent())
    }

    override fun onSpawn(spawnProps: Properties) {
        if (!spawnProps.containsKey(ConstKeys.CULL_TIME))
            spawnProps.put(ConstKeys.CULL_TIME, DEFAULT_CULL_TIME)

        GameLogger.debug(TAG, "onSpawn(): hashCode=${hashCode()}, spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        services.events.addListener(this)

        owner = spawnProps.get(ConstKeys.OWNER, IGameEntity::class)

        direction = spawnProps.getOrDefault(
            ConstKeys.DIRECTION,
            if (owner is IDirectional) (owner as IDirectional).direction else services.gravity.direction,
            Direction::class
        )

        val position = spawnProps.get(ConstKeys.POSITION, Vector2::class)!!
        body.setCenter(position)

        if (spawnProps.containsKey("${ConstKeys.FIRST}_${ConstKeys.TARGET}"))
            firstTarget.set(spawnProps.get("${ConstKeys.FIRST}_${ConstKeys.TARGET}", Vector2::class)!!)

        stateIndex = spawnProps.getOrDefault(ConstKeys.STATE, 0, Int::class)

        sizeIndex = 0
        sizeDelay.reset()
        setSizeByIndex(0)

        val pauseDelayDur = spawnProps.getOrDefault(ConstKeys.PAUSE, DEFAULT_PAUSE_DUR, Float::class)
        pauseDelay.resetDuration(pauseDelayDur)

        color = spawnProps.get(ConstKeys.COLOR, PreciousGemColor::class)!!
        speed = spawnProps.getOrDefault(ConstKeys.SPEED, 0f, Float::class)

        blockShatter = spawnProps.getOrDefault(
            "${ConstKeys.BLOCK}_${ConstKeys.SHATTER}", false, Boolean::class
        )
        shieldShatterClasses = spawnProps.get(
            "${ConstKeys.SHIELD}_${ConstKeys.SHATTER}", ObjectSet::class
        ) as ObjectSet<KClass<out IGameEntity>>? ?: NO_SHIELD_SHATTER_CLASSES
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy(): hashCode=${hashCode()}")
        super.onDestroy()

        services.events.removeListener(this)
        drawOffsetBody = null
    }

    override fun onHealthDepleted() {
        GameLogger.debug(TAG, "onHealthDepleted()")
        super.onHealthDepleted()

        val disintegration = MegaEntityFactory.fetch(Disintegration::class)!!
        disintegration.spawn(props(ConstKeys.POSITION pairTo body.getCenter()))
    }

    override fun canBeDamagedBy(damager: IDamagerEntity): Boolean {
        if (!super.canBeDamagedBy(damager)) return false
        if (services.rules.isFriendlyFire(damager, this)) return false
        if (damager is IProjectileEntity) return damager.owner != owner
        return true
    }

    override fun onEvent(event: Event) {
        GameLogger.debug(TAG, "onEvent(): event=$event")
        if (event.key == EventType.PLAYER_JUST_DIED && owner.asPlayer?.let { event.isDeathOf(it) } == true) destroy()
        if (owner.asPlayer == null && event.key.equalsAny(EventType.BEGIN_ROOM_TRANS, EventType.BOSS_DEFEATED)) destroy()
    }

    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        val damaged = super.takeDamageFrom(damager)
        if (damaged) requestToPlaySound(SoundAsset.ENEMY_DAMAGE_SOUND, false)
        if (isHealthDepleted()) {
            val direction =
                getOverlapPushDirection(body.getBounds(), (damager as IBodyEntity).body.getBounds()) ?: Direction.UP
            explodeAndDie(direction)
        }
        return damaged
    }

    override fun hitProjectile(projectileFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        GameLogger.debug(
            TAG,
            "hitProjectile(): projectileFixture=$projectileFixture, thisShape=$thisShape, otherShape=$otherShape"
        )

        val projectile = projectileFixture.getEntity()
        if (projectile is Axe) {
            val direction = getOverlapPushDirection(thisShape, otherShape) ?: Direction.UP
            explodeAndDie(direction)
        }
    }

    override fun hitBlock(blockFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        if (blockShatter) {
            GameLogger.debug(
                TAG,
                "hitBlock(): blockFixture=$blockFixture, thisShape=$thisShape, otherShape=$otherShape"
            )

            val direction = getOverlapPushDirection(thisShape, otherShape) ?: Direction.UP
            explodeAndDie(direction)
        }
    }

    override fun hitShield(shieldFixture: IFixture, thisShape: IGameShape2D, otherShape: IGameShape2D) {
        val shieldEntity = shieldFixture.getEntity()

        if (shieldShatterClasses.contains(shieldEntity::class)) {
            GameLogger.debug(
                TAG,
                "hitShield(): shieldFixture=$shieldFixture, thisShape=$thisShape, otherShape=$otherShape"
            )

            val direction = getOverlapPushDirection(thisShape, otherShape) ?: Direction.UP
            explodeAndDie(direction)
        }
    }

    override fun explodeAndDie(vararg params: Any?) {
        val direction = if (params.isNotEmpty()) params[0] as Direction else Direction.UP
        SHATTER_IMPULSES.get(direction).forEach { impulse ->
            val shard = MegaEntityFactory.fetch(PreciousShard::class)!!
            shard.spawn(
                props(
                    ConstKeys.OWNER pairTo owner,
                    ConstKeys.POSITION pairTo when (direction) {
                        Direction.UP -> body.getPositionPoint(Position.TOP_CENTER)
                        Direction.DOWN -> body.getPositionPoint(Position.BOTTOM_CENTER)
                        Direction.LEFT -> body.getPositionPoint(Position.CENTER_LEFT)
                        Direction.RIGHT -> body.getPositionPoint(Position.CENTER_RIGHT)
                    },
                    ConstKeys.IMPULSE pairTo GameObjectPools.fetch(Vector2::class)
                        .set(impulse)
                        .scl(ConstVals.PPM.toFloat()),
                    ConstKeys.COLOR pairTo when (color) {
                        PreciousGemColor.GREEN -> PreciousShardColor.GREEN
                        PreciousGemColor.BLUE -> PreciousShardColor.BLUE
                        PreciousGemColor.PINK -> PreciousShardColor.PINK
                        PreciousGemColor.PURPLE -> PreciousShardColor.PURPLE
                    },
                    "${ConstKeys.COLLIDE}_${ConstKeys.DELAY}" pairTo false,
                    ConstKeys.SIZE pairTo PreciousShardSize.SMALL
                )
            )
        }
        destroy()
        if (overlapsGameCamera()) requestToPlaySound(SoundAsset.DINK_SOUND, false)
    }

    private fun setSizeByIndex(index: Int) {
        val center = body.getCenter()

        val size = BODY_SIZES[index]
        body.setSize(size * ConstVals.PPM).setCenter(center)

        body.forEachFixture { fixture ->
            val bounds = (fixture as Fixture).rawShape as GameRectangle
            bounds.set(body)
        }
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            owner?.let { if (it is IDirectional) direction = it.direction }

            when (stateIndex) {
                0 -> {
                    val trajectory = GameObjectPools.fetch(Vector2::class).set(firstTarget).sub(body.getCenter()).nor().scl(speed)
                    body.physics.velocity.set(trajectory)

                    if (body.getCenter().epsilonEquals(firstTarget, 0.1f * ConstVals.PPM)) {
                        onFirstTargetReached?.invoke()

                        body.physics.velocity.setZero()
                        body.setCenter(firstTarget)

                        stateIndex++

                        GameLogger.debug(TAG, "update(): target reached, stateIndex=$stateIndex")
                    }
                }
                1 -> {
                    if (sizeIndex < BODY_SIZES.size - 1) {
                        sizeDelay.update(delta)

                        if (sizeDelay.isFinished()) {
                            sizeIndex++
                            setSizeByIndex(sizeIndex)

                            sizeDelay.reset()
                        }
                    }

                    if (secondTargetSupplier != null) {
                        pauseDelay.update(delta)

                        if (pauseDelay.isFinished()) {
                            stateIndex++

                            val trajectory = secondTargetSupplier!!.invoke()
                                .sub(body.getCenter())
                                .nor()
                                .scl(speed)
                            body.physics.velocity.set(trajectory)

                            GameLogger.debug(TAG, "update(): stateIndex=$stateIndex, trajectory=$trajectory")
                        }
                    }
                }
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false

        val debugShapes = Array<() -> IDrawableShape?>()
        debugShapes.add { body.getBounds() }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = debugShapes, debug = true))

        return BodyComponentCreator.create(
            this,
            body,
            BodyFixtureDef.of(
                FixtureType.PROJECTILE,
                FixtureType.DAMAGEABLE,
                FixtureType.DAMAGER,
                FixtureType.SHIELD
            )
        )
    }

    override fun defineSpritesComponent() = SpritesComponentBuilder()
        .sprite(
            TAG, GameSprite(DrawingPriority(DrawingSection.PLAYGROUND, 12))
                .also { sprite -> sprite.setSize(2f * ConstVals.PPM) }
        )
        .preProcess { _, sprite ->
            sprite.setOriginCenter()
            sprite.rotation = direction.rotation

            sprite.hidden = damageBlink || owner?.teleporting == true

            sprite.setCenter(body.getCenter())
        }
        .build()
        .also { component -> component.drawOffsetBody = { drawOffsetBody?.invoke() } }

    private fun defineAnimationsComponent() = AnimationsComponentBuilder(this)
        .key(TAG)
        .animator(
            AnimatorBuilder()
                .setKeySupplier { COLOR_KEYS[color.ordinal] }
                .applyToAnimations { animations ->
                    PreciousGemColor.entries.forEach { color ->
                        val animation = Animation(regions[color], 2, 2, 0.1f, false)
                        animations.put(COLOR_KEYS[color.ordinal], animation)
                    }
                }
                .build()
        )
        .build()
}
