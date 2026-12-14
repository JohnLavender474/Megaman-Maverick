package com.megaman.maverick.game.entities.enemies

import com.maverick.game.engine.common.shapes.toGameRectangle
import com.megaman.maverick.game.pathfinding.BlockCells
import com.megaman.maverick.game.pathfinding.FlyerPathStrategy
import com.badlogic.gdx.graphics.g2d.TextureAtlas
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.ObjectMap
import com.badlogic.gdx.utils.ObjectSet
import com.maverick.game.engine.animations.Animation
import com.maverick.game.engine.animations.AnimationsComponent
import com.maverick.game.engine.animations.Animator
import com.maverick.game.engine.animations.IAnimation
import com.maverick.game.engine.common.GameLogger
import com.maverick.game.engine.common.enums.Direction
import com.maverick.game.engine.common.enums.Position
import com.maverick.game.engine.common.enums.ProcessState
import com.maverick.game.engine.common.enums.Size
import com.maverick.game.engine.common.extensions.*
import com.maverick.game.engine.common.interfaces.IDirectional
import com.maverick.game.engine.common.objects.Properties
import com.maverick.game.engine.common.objects.pairTo
import com.maverick.game.engine.common.objects.props
import com.maverick.game.engine.common.shapes.GameRectangle
import com.maverick.game.engine.common.time.Timer
import com.maverick.game.engine.damage.IDamageableEntity
import com.maverick.game.engine.damage.IDamagerEntity
import com.maverick.game.engine.drawables.shapes.DrawableShapesComponent
import com.maverick.game.engine.drawables.sprites.GameSprite
import com.maverick.game.engine.drawables.sprites.SpritesComponent
import com.maverick.game.engine.drawables.sprites.setCenter
import com.maverick.game.engine.drawables.sprites.setSize
import com.maverick.game.engine.entities.body
import com.maverick.game.engine.entities.contracts.IAnimatedEntity
import com.maverick.game.engine.entities.direction
import com.maverick.game.engine.events.Event
import com.maverick.game.engine.events.IEventListener
import com.maverick.game.engine.pathfinding.PathfinderParams
import com.maverick.game.engine.pathfinding.PathfindingComponent
import com.maverick.game.engine.updatables.UpdatablesComponent
import com.maverick.game.engine.world.body.Body
import com.maverick.game.engine.world.body.BodyComponent
import com.maverick.game.engine.world.body.BodyType
import com.maverick.game.engine.world.body.Fixture
import com.megaman.maverick.game.ConstKeys
import com.megaman.maverick.game.ConstVals
import com.megaman.maverick.game.MegaServices
import com.megaman.maverick.game.state.Performance
import com.megaman.maverick.game.assets.TextureAsset
import com.megaman.maverick.game.difficulty.DifficultyMode
import com.megaman.maverick.game.entities.MegaGameEntities
import com.megaman.maverick.game.entities.blocks.Block
import com.megaman.maverick.game.entities.contracts.AbstractEnemy
import com.megaman.maverick.game.entities.contracts.IFreezableEntity
import com.megaman.maverick.game.entities.contracts.targetPlayer
import com.megaman.maverick.game.entities.projectiles.Axe
import com.megaman.maverick.game.entities.projectiles.GreenPelletBlast
import com.megaman.maverick.game.entities.state.mapObjectId
import com.megaman.maverick.game.entities.utils.DynamicBodyHeuristic
import com.megaman.maverick.game.entities.utils.FreezableEntityHandler
import com.megaman.maverick.game.entities.utils.SpriteSkin
import com.megaman.maverick.game.events.EventType
import com.megaman.maverick.game.pathfinding.MegaPathfinderResultConsumer
import com.megaman.maverick.game.players.asPlayer
import com.megaman.maverick.game.utils.GameObjectPools
import com.megaman.maverick.game.utils.extensions.getPositionPoint
import com.megaman.maverick.game.utils.extensions.toGameRectangle
import com.megaman.maverick.game.utils.extensions.toGridCoordinate
import com.megaman.maverick.game.world.body.*

class Bat(services: MegaServices) : AbstractEnemy(services, size = Size.SMALL), IAnimatedEntity, IFreezableEntity,
    IDirectional, IEventListener {

    companion object {
        const val TAG = "Bat"
        private val SKINS = objectSetOf(SpriteSkin.DEFAULT, SpriteSkin.LAB)
        private val SKINNED_REGIONS = gdxArrayOf("Hang", "Fly", "OpenEyes", "OpenWings")
        private var atlas: TextureAtlas? = null
        private const val MAX_ALLOWED = 3
        private const val HANG_DURATION = 0.75f
        private const val RELEASE_FROM_PERCH_DURATION = 0.25f
        private const val DEFAULT_FLY_TO_ATTACK_SPEED = 3f
        private const val HARD_MODE_FLY_SCALAR = 1.5f
        private const val DEFAULT_FLY_TO_RETREAT_SPEED = 8f
        private const val HANG_AFTER_DAMAGED_INFLICTED = "hang_after_damage_inflicted"

        private const val FROZEN = "frozen"
        private val TYPES = gdxArrayOf("", "Snow")
        private val TYPE_STATE_KEYS = ObjectMap<String, kotlin.Array<String>>().also { keys ->
            for (i in 0 until TYPES.size) {
                val type = TYPES[i]
                keys.put(type, BatState.entries.map { type + it.region }.toTypedArray())
            }
        }
        private val TYPE_FROZEN_KEYS = ObjectMap<String, String>().also { keys ->
            for (i in 0 until TYPES.size) {
                val type = TYPES[i]
                keys.put(type, type + FROZEN)
            }
        }
        private val SKIN_STATE_KEYS = SpriteSkin.entries.map { skin ->
            BatState.entries.map { state ->
                skin.regionName(
                    tag = TAG,
                    key = state.region
                )
            }.toTypedArray()
        }.toTypedArray()

        private fun skinStateKey(skin: SpriteSkin, state: BatState) = SKIN_STATE_KEYS[skin.ordinal][state.ordinal]
    }

    private enum class BatState(val region: String) {
        HANGING("Hang"),
        OPEN_EYES("OpenEyes"),
        OPEN_WINGS("OpenWings"),
        FLYING_TO_ATTACK("Fly"),
        FLYING_TO_RETREAT("Fly")
    }

    override var direction: Direction
        get() = body.direction
        set(value) {
            body.direction = value
        }

    override var frozen: Boolean
        get() = freezeHandler.isFrozen()
        set(value) {
            freezeHandler.setFrozen(value)
        }

    override val eventKeyMask = objectSetOf<Any>(EventType.CHANGE_PERFORMANCE_MODE)

    private val freezeHandler = FreezableEntityHandler(
        this,
        canBeFrozen = { type != "SnowBat" },
        onJustFinished = { state = BatState.FLYING_TO_RETREAT }
    )

    private val hangTimer = Timer(HANG_DURATION)
    private val releasePerchTimer = Timer(RELEASE_FROM_PERCH_DURATION)

    private val canMove: Boolean
        get() = !services.gameCamera.rotating && !frozen

    private lateinit var type: String
    private lateinit var typeStateKeys: kotlin.Array<String>
    private lateinit var typeFrozenKey: String
    private var skin = SpriteSkin.DEFAULT
    private lateinit var state: BatState
    private lateinit var animations: ObjectMap<String, IAnimation>

    private var flyToAttackSpeed = DEFAULT_FLY_TO_ATTACK_SPEED
    private var flyToRetreatSpeed = DEFAULT_FLY_TO_RETREAT_SPEED

    private val triggerBounds = GameRectangle()
    private var trigger: GameRectangle? = null
    private var triggered = false

    private val blocksToIgnore = ObjectSet<Int>()

    private var hangAfterDamageInflicted = true

    override fun init(vararg params: Any) {
        GameLogger.debug(TAG, "init()")
        if (atlas == null) atlas = services.assets.getTextureAtlas(TextureAsset.ENEMIES_1.source)
        super.init()
        addComponent(defineAnimationsComponent())
        addComponent(definePathfindingComponent())
    }

    override fun canSpawn(spawnProps: Properties) =
        MegaGameEntities.getOfTag(TAG).size < MAX_ALLOWED && super.canSpawn(spawnProps)

    override fun onSpawn(spawnProps: Properties) {
        GameLogger.debug(TAG, "onSpawn(): spawnProps=$spawnProps")
        super.onSpawn(spawnProps)

        services.events.addListener(this)

        hangTimer.reset()
        releasePerchTimer.reset()

        val state = spawnProps.getOrDefault(ConstKeys.STATE, BatState.HANGING)
        this.state = when (state) {
            is BatState -> state
            is String -> BatState.valueOf(state.uppercase())
            else -> throw IllegalArgumentException("Invalid state type: $state")
        }

        frozen = false

        val bounds = spawnProps.get(ConstKeys.BOUNDS, GameRectangle::class)!!
        body.setTopCenterToPoint(bounds.getPositionPoint(Position.TOP_CENTER))

        type = spawnProps.getOrDefault(ConstKeys.TYPE, "", String::class)
        typeStateKeys = TYPE_STATE_KEYS[type] ?: throw IllegalArgumentException(
            "Bat has no animations for type '$type'. Use one of ${TYPES.joinToString { "'$it'" }}."
        )
        typeFrozenKey = TYPE_FROZEN_KEYS[type]
        skin = SpriteSkin.of(TAG, spawnProps, SKINS)
        if (type.isNotEmpty() && skin != SpriteSkin.DEFAULT) throw IllegalArgumentException(
            "Bat of type '$type' has no sprite skin '${skin.name.lowercase()}'. Leave '${ConstKeys.COLOR}' out."
        )

        val frameDuration = spawnProps.getOrDefault(ConstKeys.FRAME, 0.1f, Float::class)
        animations.get("Fly").setFrameDuration(frameDuration)
        animations.get("SnowFly").setFrameDuration(frameDuration)
        SKINS.forEach { skin ->
            if (skin != SpriteSkin.DEFAULT) animations.get(skin.regionName(TAG, "Fly")).setFrameDuration(frameDuration)
        }

        flyToAttackSpeed = spawnProps.getOrDefault(
            "${ConstKeys.ATTACK}_${ConstKeys.SPEED}",
            DEFAULT_FLY_TO_ATTACK_SPEED,
            Float::class
        )
        if (services.gameState.getDifficultyMode() == DifficultyMode.HARD) flyToAttackSpeed *= HARD_MODE_FLY_SCALAR

        flyToRetreatSpeed = spawnProps.getOrDefault(
            "${ConstKeys.RETREAT}_${ConstKeys.SPEED}",
            DEFAULT_FLY_TO_RETREAT_SPEED,
            Float::class
        )

        direction =
            Direction.valueOf(spawnProps.getOrDefault(ConstKeys.DIRECTION, ConstKeys.UP, String::class).uppercase())

        trigger = spawnProps.get(ConstKeys.TRIGGER, RectangleMapObject::class)?.rectangle?.toGameRectangle(triggerBounds)
        triggered = trigger == null

        spawnProps.forEach { key, value ->
            if (key.toString().contains(ConstKeys.IGNORE)) {
                val id = (value as RectangleMapObject).properties.get(ConstKeys.ID, Int::class.java)
                blocksToIgnore.add(id)
            }
        }

        hangAfterDamageInflicted = spawnProps.getOrDefault(
            HANG_AFTER_DAMAGED_INFLICTED, true, Boolean::class
        )
    }

    override fun onDestroy() {
        GameLogger.debug(TAG, "onDestroy()")
        super.onDestroy()
        blocksToIgnore.clear()
        frozen = false
        services.events.removeListener(this)
    }

    override fun onEvent(event: Event) {
        if (event.key == EventType.CHANGE_PERFORMANCE_MODE) {
            val mode = event.getProperty(ConstKeys.MODE, Performance::class)!!
            val pc = getComponent(PathfindingComponent::class)!!
            val dur = when {
                mode.ordinal < Performance.MEDIUM.ordinal -> ConstVals.STANDARD_PATHFINDING_INTERVAL
                else -> ConstVals.LOW_PERF_PATHFINDING_INTERVAL
            }
            pc.intervalTimer.resetDuration(dur)
        }
    }

    override fun canBeDamagedBy(damager: IDamagerEntity) =
        damager.isAny(Axe::class, Wanaan::class, GreenPelletBlast::class) || super.canBeDamagedBy(damager)

    override fun takeDamageFrom(damager: IDamagerEntity): Boolean {
        GameLogger.debug(TAG, "takeDamageFrom(): damager=$damager")
        if (damager is Wanaan) {
            depleteHealth()
            return true
        }
        return super.takeDamageFrom(damager)
    }

    override fun onDamageInflictedTo(damageable: IDamageableEntity) {
        GameLogger.debug(TAG, "onDamageInflictedTo(): damageable=$damageable")
        if (damageable.asPlayer != null)
            state = if (hangAfterDamageInflicted) BatState.FLYING_TO_RETREAT else BatState.FLYING_TO_ATTACK
    }

    override fun defineUpdatablesComponent(updatablesComponent: UpdatablesComponent) {
        super.defineUpdatablesComponent(updatablesComponent)
        updatablesComponent.add { delta ->
            freezeHandler.update(delta)

            if (frozen) {
                body.physics.velocity.setZero()
                return@add
            }

            when (state) {
                BatState.HANGING -> {
                    if (!triggered) trigger?.let {
                        if (players.anyLive { player -> player.body.getBounds().overlaps(it) }) {
                            GameLogger.debug(TAG, "update(): Megaman touched trigger")
                            triggered = true
                        }
                    }

                    hangTimer.update(delta)

                    if (triggered && (hangTimer.isFinished() || !body.isSensing(BodySense.HEAD_TOUCHING_BLOCK))) {
                        state = BatState.OPEN_EYES

                        GameLogger.debug(TAG, "update(): set status to $state")

                        hangTimer.reset()
                        releasePerchTimer.reset()
                    }
                }

                BatState.OPEN_EYES, BatState.OPEN_WINGS -> {
                    releasePerchTimer.update(delta)
                    if (releasePerchTimer.isFinished()) {
                        state = if (state == BatState.OPEN_EYES) BatState.OPEN_WINGS else BatState.FLYING_TO_ATTACK
                        releasePerchTimer.reset()
                    }
                }

                else -> {}
            }
        }
    }

    override fun defineBodyComponent(): BodyComponent {
        val body = Body(BodyType.ABSTRACT)
        body.setSize(ConstVals.PPM.toFloat())
        body.physics.applyFrictionX = false
        body.physics.applyFrictionY = false

        val headFixture = Fixture(
            body, FixtureType.HEAD, GameRectangle().setSize(0.5f * ConstVals.PPM, 0.175f * ConstVals.PPM)
        )
        val hitHeadOnBlock: (Block) -> Unit = hit@{ block ->
            if (state != BatState.FLYING_TO_RETREAT) return@hit

            val id = block.mapObjectId
            if (id != null && blocksToIgnore.contains(id)) return@hit

            state = BatState.HANGING
        }
        headFixture.setReceiver(Receivers.HIT_BY_BLOCK, ProcessState.BEGIN) { block, _ -> hitHeadOnBlock.invoke(block) }
        headFixture.setReceiver(Receivers.HIT_BY_BLOCK, ProcessState.CONTINUE) { block, _ ->
            hitHeadOnBlock.invoke(block)
        }
        headFixture.offsetFromBodyAttachment.y = body.getHeight() / 2f
        body.addFixture(headFixture)

        val damageableFixture = Fixture(body, FixtureType.DAMAGEABLE, GameRectangle(body))
        body.addFixture(damageableFixture)

        val shieldFixture = Fixture(body, FixtureType.SHIELD, GameRectangle(body))
        shieldFixture.putProperty(ConstKeys.DIRECTION, Direction.UP)
        body.addFixture(shieldFixture)

        body.preProcess.put(ConstKeys.DEFAULT) {
            shieldFixture.setActive(frozen || state == BatState.HANGING)
            damageableFixture.setActive(!frozen && state != BatState.HANGING)

            when {
                !canMove -> body.physics.velocity.setZero()
                state == BatState.FLYING_TO_RETREAT -> {
                    val velocity = GameObjectPools.fetch(Vector2::class)
                    when (direction) {
                        Direction.UP -> velocity.set(0f, flyToRetreatSpeed)
                        Direction.DOWN -> velocity.set(0f, -flyToRetreatSpeed)
                        Direction.LEFT -> velocity.set(-flyToAttackSpeed, 0f)
                        Direction.RIGHT -> velocity.set(flyToRetreatSpeed, 0f)
                    }.scl(ConstVals.PPM.toFloat())
                    body.physics.velocity.set(velocity)
                }

                state != BatState.FLYING_TO_ATTACK -> body.physics.velocity.setZero()
            }
        }

        addComponent(DrawableShapesComponent(debugShapeSuppliers = gdxArrayOf({ body.getBounds() }), debug = true))

        return BodyComponentCreator.create(this, body, BodyFixtureDef.of(FixtureType.BODY, FixtureType.DAMAGER))
    }

    override fun defineSpritesComponent(): SpritesComponent {
        val sprite = GameSprite()
        sprite.setSize(2f * ConstVals.PPM)
        val component = SpritesComponent(sprite)
        component.putPreProcess { _, _ ->
            sprite.hidden = damageBlink
            sprite.setOriginCenter()
            sprite.rotation = targetPlayer.direction.rotation
            sprite.setCenter(body.getCenter())
        }
        return component
    }

    private fun defineAnimationsComponent(): AnimationsComponent {
        val keySupplier: (String?) -> String? = {
            when {
                frozen -> typeFrozenKey
                skin == SpriteSkin.DEFAULT -> typeStateKeys[state.ordinal]
                else -> skinStateKey(
                    skin = skin,
                    state = state
                )
            }
        }
        animations = objectMapOf(
            "Hang" pairTo Animation(atlas!!.findRegion("Bat/Hang")),
            "Fly" pairTo Animation(atlas!!.findRegion("Bat/Fly"), 1, 2, 0.1f, true),
            "OpenEyes" pairTo Animation(atlas!!.findRegion("Bat/OpenEyes")),
            "OpenWings" pairTo Animation(atlas!!.findRegion("Bat/OpenWings")),
            "SnowHang" pairTo Animation(atlas!!.findRegion("SnowBat/Hang")),
            "frozen" pairTo Animation(atlas!!.findRegion("$TAG/frozen")),
            "SnowFly" pairTo Animation(atlas!!.findRegion("SnowBat/Fly"), 1, 2, 0.1f, true),
            "SnowOpenEyes" pairTo Animation(atlas!!.findRegion("SnowBat/OpenEyes")),
            "SnowOpenWings" pairTo Animation(atlas!!.findRegion("SnowBat/OpenWings"))
        )
        SKINS.forEach { skin ->
            if (skin == SpriteSkin.DEFAULT) return@forEach
            SKINNED_REGIONS.forEach { region ->
                val name = skin.regionName(TAG, region)
                val animation = when (region) {
                    "Fly" -> Animation(atlas!!.findRegion(name), 1, 2, 0.1f, true)
                    else -> Animation(atlas!!.findRegion(name))
                }
                animations.put(name, animation)
            }
        }
        val animator = Animator(keySupplier, animations)
        return AnimationsComponent(this, animator)
    }

    private fun definePathfindingComponent(): PathfindingComponent {
        val params = PathfinderParams(
            startCoordinateSupplier = { body.getCenter().toGridCoordinate() },
            targetCoordinateSupplier = { targetPlayer.body.getCenter().toGridCoordinate() },
            allowDiagonal = { true },
            filter = { x, y, cells ->
                cells == null || !BlockCells.containsBlockOverlappingCell(cells, x, y)
            },
            properties = props(ConstKeys.HEURISTIC pairTo DynamicBodyHeuristic())
        )
        val pathfindingComponent = PathfindingComponent(
            FlyerPathStrategy(services.levelState, services.pathServices, params),
            {
                if (canMove) MegaPathfinderResultConsumer.consume(
                    result = it,
                    body = body,
                    start = body.getCenter(),
                    speed = { flyToAttackSpeed * ConstVals.PPM },
                    stopOnTargetReached = false,
                    stopOnTargetNull = false,
                    onTargetNull = { directlyChaseMegaman() }
                )
            },
            { canMove && state == BatState.FLYING_TO_ATTACK }
        )
        return pathfindingComponent
    }

    private fun directlyChaseMegaman() = body.physics.velocity.set(
        targetPlayer.body
            .getCenter()
            .sub(body.getCenter())
            .nor()
            .scl(flyToAttackSpeed * ConstVals.PPM)
    )
}
